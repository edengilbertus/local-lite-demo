package com.carthigan.locallite.ui.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.carthigan.locallite.data.local.PreferencesManager
import com.carthigan.locallite.data.model.AppModel
import com.carthigan.locallite.data.model.ChatMessage
import com.carthigan.locallite.data.model.Conversation
import com.carthigan.locallite.data.model.Role
import com.carthigan.locallite.data.repository.ChatRepository
import com.carthigan.locallite.inference.GenerationToken
import com.carthigan.locallite.inference.ModelManager
import com.carthigan.locallite.inference.ModelState
import com.carthigan.locallite.navigation.ChatRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val conversationId: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ChatRepository,
    private val modelManager: ModelManager,
    private val preferences: PreferencesManager
) : ViewModel() {

    private val chatRoute: ChatRoute = savedStateHandle.toRoute()

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    val modelState: StateFlow<ModelState> = modelManager.modelState
    val currentModel: StateFlow<AppModel?> = modelManager.currentModel

    private var generationJob: Job? = null
    private var conversationId: String? = chatRoute.conversationId

    init {
        // Load existing conversation if navigated with an ID
        chatRoute.conversationId?.let { id ->
            viewModelScope.launch {
                repository.getMessages(id).collect { messages ->
                    _uiState.update { it.copy(messages = messages, conversationId = id) }
                }
            }
        }

        // Try to load the last used model
        val lastModelId = preferences.lastModelId
        if (lastModelId != null) {
            val model = try { AppModel.valueOf(lastModelId) } catch (_: Exception) { null }
            if (model != null && modelManager.isModelDownloaded(model)) {
                viewModelScope.launch {
                    modelManager.loadModel(model, preferences.temperature)
                }
            }
        }
    }

    fun sendMessage(text: String, imageUri: String? = null) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && imageUri == null) return
        if (_uiState.value.isGenerating) return

        viewModelScope.launch {
            // Create conversation if this is the first message
            if (conversationId == null) {
                val conversation = Conversation(
                    title = trimmed.take(50),
                    modelId = currentModel.value?.name ?: ""
                )
                repository.createConversation(conversation)
                conversationId = conversation.id
                _uiState.update { it.copy(conversationId = conversation.id) }
            }

            val convId = conversationId ?: return@launch

            // Insert user message
            val userMessage = ChatMessage(
                conversationId = convId,
                role = Role.USER,
                content = trimmed,
                imageUri = imageUri
            )
            repository.insertMessage(userMessage)

            // Update conversation timestamp
            repository.getConversation(convId)?.let { conv ->
                repository.updateConversation(conv.copy(updatedAt = System.currentTimeMillis()))
            }

            // Refresh messages from DB
            refreshMessages(convId)

            // Start generation
            generate(convId)
        }
    }

    private fun generate(convId: String) {
        generationJob = viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null) }

            // Build the prompt using chat template
            val messages = repository.getMessagesOnce(convId)
            val prompt = buildPrompt(messages)

            // Insert placeholder assistant message
            val assistantMessage = ChatMessage(
                conversationId = convId,
                role = Role.ASSISTANT,
                content = ""
            )
            repository.insertMessage(assistantMessage)
            refreshMessages(convId)

            val contentBuilder = StringBuilder()
            var lastTps: Float? = null

            try {
                modelManager.currentModel.value ?: run {
                    updateAssistantMessage(assistantMessage, "Error: No model loaded", null)
                    _uiState.update { it.copy(isGenerating = false) }
                    return@launch
                }

                val tokenFlow = modelManager.generate(prompt, preferences.maxTokens)

                tokenFlow.collect { token ->
                    when (token) {
                        is GenerationToken.Token -> {
                            contentBuilder.append(token.text)
                            updateAssistantMessage(assistantMessage, contentBuilder.toString(), lastTps)
                            refreshMessages(convId)
                        }
                        is GenerationToken.Stats -> {
                            lastTps = token.stats.tokensPerSecond
                        }
                        is GenerationToken.Done -> {
                            updateAssistantMessage(assistantMessage, contentBuilder.toString(), lastTps)
                            refreshMessages(convId)
                        }
                    }
                }
            } catch (e: Exception) {
                val errorContent = if (contentBuilder.isEmpty()) {
                    "Error: ${e.message}"
                } else {
                    contentBuilder.toString()
                }
                updateAssistantMessage(assistantMessage, errorContent, lastTps)
                _uiState.update { it.copy(errorMessage = e.message) }
            }

            refreshMessages(convId)
            _uiState.update { it.copy(isGenerating = false) }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        modelManager.stopGeneration()
        _uiState.update { it.copy(isGenerating = false) }
    }

    fun switchModel(model: AppModel) {
        viewModelScope.launch {
            stopGeneration()
            modelManager.switchModel(model, preferences.temperature)
            preferences.lastModelId = model.name
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private suspend fun updateAssistantMessage(
        original: ChatMessage,
        content: String,
        tps: Float?
    ) {
        repository.updateMessage(original.copy(content = content, tokensPerSecond = tps))
    }

    private suspend fun refreshMessages(convId: String) {
        val messages = repository.getMessagesOnce(convId)
        _uiState.update { it.copy(messages = messages) }
    }

    private fun buildPrompt(messages: List<ChatMessage>): String {
        val sb = StringBuilder()
        sb.appendLine("<|im_start|>system")
        sb.appendLine(preferences.systemPrompt)
        sb.appendLine("<|im_end|>")

        for (msg in messages) {
            when (msg.role) {
                Role.USER -> {
                    sb.appendLine("<|im_start|>user")
                    sb.appendLine(msg.content)
                    sb.appendLine("<|im_end|>")
                }
                Role.ASSISTANT -> {
                    if (msg.content.isNotEmpty()) {
                        sb.appendLine("<|im_start|>assistant")
                        sb.appendLine(msg.content)
                        sb.appendLine("<|im_end|>")
                    }
                }
                Role.SYSTEM -> { /* Already added above */ }
            }
        }

        sb.appendLine("<|im_start|>assistant")
        return sb.toString()
    }
}
