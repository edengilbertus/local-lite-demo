package com.carthigan.locallite.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.carthigan.locallite.data.local.PreferencesManager
import com.carthigan.locallite.data.model.AppModel
import com.carthigan.locallite.inference.ModelManager
import com.carthigan.locallite.worker.ModelDownloadWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModelDownloadState(
    val model: AppModel,
    val isDownloaded: Boolean,
    val isDownloading: Boolean = false,
    val progress: Int = 0,
    val error: String? = null
)

data class SettingsUiState(
    val temperature: Float = 0.7f,
    val maxTokens: Int = 1024,
    val systemPrompt: String = PreferencesManager.DEFAULT_SYSTEM_PROMPT,
    val models: List<ModelDownloadState> = emptyList()
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesManager,
    private val modelManager: ModelManager,
    private val workManager: WorkManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        _uiState.update {
            it.copy(
                temperature = preferences.temperature,
                maxTokens = preferences.maxTokens,
                systemPrompt = preferences.systemPrompt,
                models = AppModel.entries.map { model ->
                    ModelDownloadState(
                        model = model,
                        isDownloaded = modelManager.isModelDownloaded(model)
                    )
                }
            )
        }
    }

    fun updateTemperature(value: Float) {
        preferences.temperature = value
        _uiState.update { it.copy(temperature = value) }
    }

    fun updateMaxTokens(value: Int) {
        preferences.maxTokens = value
        _uiState.update { it.copy(maxTokens = value) }
    }

    fun updateSystemPrompt(value: String) {
        preferences.systemPrompt = value
        _uiState.update { it.copy(systemPrompt = value) }
    }

    fun downloadModel(model: AppModel) {
        if (model.downloadUrl.isEmpty()) {
            _uiState.update { state ->
                state.copy(models = state.models.map {
                    if (it.model == model) it.copy(error = "Download URL not configured yet")
                    else it
                })
            }
            return
        }

        // Download model and tokenizer as independent work requests (not chained,
        // because WorkManager's OverwritingInputMerger would overwrite KEY_FILE_NAME
        // in the second worker with the first worker's output, causing the tokenizer
        // to be saved with the wrong filename).
        val modelWorkRequest = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setInputData(
                workDataOf(
                    ModelDownloadWorker.KEY_DOWNLOAD_URL to model.downloadUrl,
                    ModelDownloadWorker.KEY_FILE_NAME to model.fileName
                )
            )
            .addTag("download_${model.name}")
            .build()

        val tokenizerWorkRequest = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setInputData(
                workDataOf(
                    ModelDownloadWorker.KEY_DOWNLOAD_URL to model.tokenizerUrl,
                    ModelDownloadWorker.KEY_FILE_NAME to model.tokenizerFile
                )
            )
            .addTag("download_${model.name}_tokenizer")
            .build()

        workManager.enqueueUniqueWork(
            "download_${model.name}",
            ExistingWorkPolicy.KEEP,
            modelWorkRequest
        )
        workManager.enqueueUniqueWork(
            "download_${model.name}_tokenizer",
            ExistingWorkPolicy.KEEP,
            tokenizerWorkRequest
        )

        // Update UI to show downloading
        _uiState.update { state ->
            state.copy(models = state.models.map {
                if (it.model == model) it.copy(isDownloading = true, progress = 0, error = null)
                else it
            })
        }

        // Track completion of both downloads
        var modelDone = false
        var tokenizerDone = false

        // Observe model download progress (the large file)
        viewModelScope.launch {
            workManager.getWorkInfoByIdFlow(modelWorkRequest.id).collect { workInfo ->
                when (workInfo?.state) {
                    WorkInfo.State.RUNNING -> {
                        val progress = workInfo.progress.getInt(ModelDownloadWorker.KEY_PROGRESS, 0)
                        // Model download is ~95% of total progress, tokenizer is tiny
                        val scaledProgress = (progress * 0.95f).toInt()
                        _uiState.update { state ->
                            state.copy(models = state.models.map {
                                if (it.model == model) it.copy(progress = scaledProgress)
                                else it
                            })
                        }
                    }
                    WorkInfo.State.SUCCEEDED -> {
                        modelDone = true
                        if (tokenizerDone) {
                            _uiState.update { state ->
                                state.copy(models = state.models.map {
                                    if (it.model == model) it.copy(
                                        isDownloaded = true,
                                        isDownloading = false,
                                        progress = 100
                                    )
                                    else it
                                })
                            }
                        }
                    }
                    WorkInfo.State.FAILED -> {
                        val error = workInfo.outputData.getString(ModelDownloadWorker.KEY_ERROR)
                            ?: "Model download failed"
                        _uiState.update { state ->
                            state.copy(models = state.models.map {
                                if (it.model == model) it.copy(
                                    isDownloading = false,
                                    error = error
                                )
                                else it
                            })
                        }
                    }
                    else -> {}
                }
            }
        }

        // Observe tokenizer download completion
        viewModelScope.launch {
            workManager.getWorkInfoByIdFlow(tokenizerWorkRequest.id).collect { workInfo ->
                when (workInfo?.state) {
                    WorkInfo.State.RUNNING -> {
                        _uiState.update { state ->
                            state.copy(models = state.models.map {
                                if (it.model == model) it.copy(progress = 97)
                                else it
                            })
                        }
                    }
                    WorkInfo.State.SUCCEEDED -> {
                        tokenizerDone = true
                        if (modelDone) {
                            _uiState.update { state ->
                                state.copy(models = state.models.map {
                                    if (it.model == model) it.copy(
                                        isDownloaded = true,
                                        isDownloading = false,
                                        progress = 100
                                    )
                                    else it
                                })
                            }
                        }
                    }
                    WorkInfo.State.FAILED -> {
                        val error = workInfo.outputData.getString(ModelDownloadWorker.KEY_ERROR)
                            ?: "Tokenizer download failed"
                        _uiState.update { state ->
                            state.copy(models = state.models.map {
                                if (it.model == model) it.copy(
                                    isDownloading = false,
                                    error = error
                                )
                                else it
                            })
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    fun deleteModel(model: AppModel) {
        viewModelScope.launch {
            modelManager.deleteModel(model)
            _uiState.update { state ->
                state.copy(models = state.models.map {
                    if (it.model == model) it.copy(isDownloaded = false)
                    else it
                })
            }
        }
    }
}
