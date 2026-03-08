# Local Lite - Design Document

**Date:** 2026-03-08
**Status:** Approved

## Overview

Local Lite is an Android app for on-device LLM inference, built as the Android counterpart to the QwenChat iOS app. It uses ExecuTorch as the ML runtime and Jetpack Compose for the UI, providing a clean chat interface with streaming responses, conversation persistence, and model management.

## Goals

- Run Qwen 3 (0.6B, 1.7B, 4B) models entirely on-device via ExecuTorch
- Match QwenChat iOS feature set: chat bubbles, model switching, streaming, thinking blocks
- Add conversation persistence (Room database) and a settings screen
- Support vision-capable models when available (e.g., Gemma 3)
- Never auto-download models -- user must explicitly opt in

## Non-Goals

- Audio input/output
- Function calling
- Cloud/API-based inference
- Model conversion tooling (`.pte` files are pre-exported)

## Architecture

### Package Structure

```
com.carthigan.locallite/
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt
│   │   ├── ConversationDao.kt
│   │   └── MessageDao.kt
│   ├── model/
│   │   ├── ChatMessage.kt
│   │   ├── Conversation.kt
│   │   └── AppModel.kt
│   └── repository/
│       └── ChatRepository.kt
├── di/
│   └── AppModule.kt
├── inference/
│   ├── InferenceEngine.kt
│   └── ModelManager.kt
├── ui/
│   ├── chat/
│   │   ├── ChatScreen.kt
│   │   ├── ChatViewModel.kt
│   │   ├── ChatBubble.kt
│   │   ├── MessageInput.kt
│   │   └── ThinkingBlock.kt
│   ├── conversations/
│   │   ├── ConversationListScreen.kt
│   │   └── ConversationListViewModel.kt
│   ├── settings/
│   │   ├── SettingsScreen.kt
│   │   └── SettingsViewModel.kt
│   └── theme/
│       ├── Color.kt
│       ├── Type.kt
│       └── Theme.kt
├── navigation/
│   └── NavGraph.kt
├── worker/
│   └── ModelDownloadWorker.kt
├── LocalLiteApp.kt
└── MainActivity.kt
```

### Key Decisions

- **MVVM** with Hilt DI
- **Room** for conversation/message persistence
- **ExecuTorch LlmModule** wrapped in `InferenceEngine` for clean separation
- **Compose Navigation** with 3 destinations
- **WorkManager** for background model downloads
- Models are NEVER auto-downloaded

## Data Models

### Conversation Entity

```kotlin
@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,           // Auto-generated from first user message
    val modelId: String,         // Which model was used
    val createdAt: Long,
    val updatedAt: Long
)
```

### Message Entity

```kotlin
@Entity(tableName = "messages")
data class ChatMessage(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val conversationId: String,
    val role: Role,              // USER, ASSISTANT, SYSTEM
    val content: String,
    val imageUri: String?,       // Content URI for attached images
    val timestamp: Long,
    val tokensPerSecond: Float?  // Performance stats for assistant messages
)
```

### Model Definitions

```kotlin
enum class AppModel(
    val displayName: String,
    val fileName: String,
    val tokenizerFile: String,
    val paramCount: String,
    val sizeOnDisk: String,
    val supportsVision: Boolean,
    val downloadUrl: String?
) {
    QWEN3_0_6B("Qwen 3 0.6B", "qwen3_0_6b.pte", ...),
    QWEN3_1_7B("Qwen 3 1.7B", "qwen3_1_7b.pte", ...),
    QWEN3_4B("Qwen 3 4B", "qwen3_4b.pte", ...)
}
```

## Inference Layer

### InferenceEngine

Wraps ExecuTorch's `LlmModule`:
- `loadModel(path, tokenizerPath, temperature)` - loads `.pte` file
- `generate(prompt, maxTokens, callback)` - streaming generation via `LlmCallback`
- `stop()` - cancels active generation
- `release()` - frees model and GPU memory

### ModelManager

Handles model lifecycle:
- Downloads `.pte` files from HuggingFace (user-initiated only)
- Manages model switching (release old, load new)
- Tracks download progress via StateFlow
- Checks if models are already downloaded on device

### Chat Template

Qwen 3 uses:
```
<|im_start|>system
You are a helpful assistant.<|im_end|>
<|im_start|>user
{message}<|im_end|>
<|im_start|>assistant
```

## UI Design

### Screen 1: Conversation List (Home)

- List of saved conversations (title, model, preview, timestamp)
- FAB to start new conversation
- Swipe-to-delete
- Settings gear icon in top bar

### Screen 2: Chat

- Right-aligned blue bubbles (user), left-aligned gray bubbles (assistant)
- Model selector dropdown in toolbar
- Token-by-token streaming with auto-scroll
- Thinking block parsing (`<think>...</think>`) with collapsible disclosure
- Photo picker (vision-capable models only)
- Send/Stop toggle button
- Tokens/second per assistant message
- Image preview (200dp max, rounded)
- Model loading progress bar

### Screen 3: Settings

- Temperature slider (0.0-2.0)
- Max tokens slider (128-4096)
- System prompt text field
- Model management: list with download/delete buttons, progress, sizes
- App info

### Navigation

- ConversationList -> Chat (tap or new chat FAB)
- ConversationList -> Settings (gear icon)
- Chat -> ConversationList (back)

## Memory & Background Behavior

- Release model + clear GPU cache on background (ON_STOP)
- Reload model on foreground return (ON_START)
- Compress images to JPEG at 0.5 quality
- Request `android:largeHeap="true"` in manifest
- Model downloads continue via WorkManager

## Error Handling

- Model load failures: display error, suggest smaller model
- Generation errors: replace assistant message with error text
- OOM: catch and suggest smaller model
- Download failures: retry with backoff, show error in UI

## Tech Stack

| Component | Technology |
|-----------|------------|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM |
| DI | Hilt |
| Navigation | Compose Navigation |
| Database | Room |
| Async | Kotlin Coroutines + Flow |
| ML Runtime | ExecuTorch LlmModule |
| Model Download | WorkManager + OkHttp |
| Image Loading | Coil |
| Min SDK | 29 (Android 10) |
| Target SDK | 36 |
| Models | Qwen 3 (0.6B, 1.7B, 4B) |

## Future Considerations

- Add Qwen 3.5 support when ExecuTorch adds it
- Vision model support (Gemma 3, Llava) via MultiModalRunner
- Swappable inference layer for llama.cpp if needed
- GGUF model support as alternative format
