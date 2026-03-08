package com.carthigan.locallite.inference

import com.carthigan.locallite.data.model.AppModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

sealed class ModelState {
    data object Idle : ModelState()
    data class Loading(val model: AppModel, val progress: String) : ModelState()
    data class Ready(val model: AppModel) : ModelState()
    data class Error(val message: String) : ModelState()
}

@Singleton
class ModelManager @Inject constructor(
    private val modelsDir: File,
    private val inferenceEngine: InferenceEngine
) {
    private val _modelState = MutableStateFlow<ModelState>(ModelState.Idle)
    val modelState: StateFlow<ModelState> = _modelState.asStateFlow()

    private val _currentModel = MutableStateFlow<AppModel?>(null)
    val currentModel: StateFlow<AppModel?> = _currentModel.asStateFlow()

    fun isModelDownloaded(model: AppModel): Boolean {
        return File(modelsDir, model.fileName).exists() &&
                File(modelsDir, model.tokenizerFile).exists()
    }

    fun getDownloadedModels(): List<AppModel> {
        return AppModel.entries.filter { isModelDownloaded(it) }
    }

    suspend fun loadModel(model: AppModel, temperature: Float = 0.7f) {
        val modelFile = File(modelsDir, model.fileName)
        val tokenizerFile = File(modelsDir, model.tokenizerFile)

        if (!modelFile.exists()) {
            _modelState.value = ModelState.Error("Model file not found. Download it first.")
            return
        }

        if (!tokenizerFile.exists()) {
            _modelState.value = ModelState.Error("Tokenizer file not found. Download it first.")
            return
        }

        _modelState.value = ModelState.Loading(model, "Loading ${model.displayName}...")

        try {
            inferenceEngine.loadModel(
                modelPath = modelFile.absolutePath,
                tokenizerPath = tokenizerFile.absolutePath,
                temperature = temperature
            )
            _currentModel.value = model
            _modelState.value = ModelState.Ready(model)
        } catch (e: Exception) {
            _modelState.value = ModelState.Error(
                "Failed to load ${model.displayName}: ${e.message}"
            )
        }
    }

    suspend fun switchModel(newModel: AppModel, temperature: Float = 0.7f) {
        if (_currentModel.value == newModel && inferenceEngine.loaded) return
        releaseModel()
        loadModel(newModel, temperature)
    }

    fun releaseModel() {
        inferenceEngine.release()
        _currentModel.value = null
        _modelState.value = ModelState.Idle
    }

    suspend fun deleteModel(model: AppModel) = withContext(Dispatchers.IO) {
        if (_currentModel.value == model) {
            releaseModel()
        }
        File(modelsDir, model.fileName).delete()
        // Only delete tokenizer if no other downloaded model uses the same tokenizer file
        val otherModelsUsingTokenizer = AppModel.entries
            .filter { it != model && it.tokenizerFile == model.tokenizerFile }
            .any { File(modelsDir, it.fileName).exists() }
        if (!otherModelsUsingTokenizer) {
            File(modelsDir, model.tokenizerFile).delete()
        }
    }

    fun generate(prompt: String, maxTokens: Int): Flow<GenerationToken> {
        return inferenceEngine.generate(prompt, maxTokens)
    }

    fun stopGeneration() {
        inferenceEngine.stop()
    }
}
