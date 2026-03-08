package com.carthigan.locallite.inference

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import org.pytorch.executorch.extension.llm.LlmCallback
import org.pytorch.executorch.extension.llm.LlmModule
import javax.inject.Inject
import javax.inject.Singleton

data class GenerationStats(
    val tokensPerSecond: Float
)

sealed class GenerationToken {
    data class Token(val text: String) : GenerationToken()
    data class Stats(val stats: GenerationStats) : GenerationToken()
    data object Done : GenerationToken()
}

@Singleton
class InferenceEngine @Inject constructor() {

    private var llmModule: LlmModule? = null

    @Volatile
    private var isLoaded = false

    @Volatile
    private var shouldStop = false

    val loaded: Boolean get() = isLoaded

    suspend fun loadModel(
        modelPath: String,
        tokenizerPath: String,
        temperature: Float = 0.7f
    ) = withContext(Dispatchers.IO) {
        release()
        llmModule = LlmModule(modelPath, tokenizerPath, temperature)
        llmModule?.load()
        isLoaded = true
    }

    fun generate(
        prompt: String,
        maxTokens: Int = 1024
    ): Flow<GenerationToken> = callbackFlow {
        shouldStop = false
        val module = llmModule ?: run {
            close(IllegalStateException("Model not loaded"))
            return@callbackFlow
        }

        val callback = object : LlmCallback {
            override fun onResult(result: String) {
                if (!shouldStop) {
                    trySend(GenerationToken.Token(result))
                }
            }

            override fun onStats(stats: String) {
                val tps = stats.replace(Regex("[^0-9.]"), "").toFloatOrNull() ?: 0f
                trySend(GenerationToken.Stats(GenerationStats(tps)))
            }
        }

        try {
            withContext(Dispatchers.IO) {
                module.generate(prompt, maxTokens, callback)
            }
            trySend(GenerationToken.Done)
        } catch (e: Exception) {
            close(e)
        }

        awaitClose {
            stop()
        }
    }

    fun stop() {
        shouldStop = true
        try {
            llmModule?.stop()
        } catch (_: Exception) {}
    }

    fun resetContext() {
        try {
            llmModule?.resetContext()
        } catch (_: Exception) {}
    }

    fun release() {
        shouldStop = true
        isLoaded = false
        llmModule = null
    }
}
