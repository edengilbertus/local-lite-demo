package com.carthigan.locallite.data.model

private const val HF_BASE = "https://huggingface.co/larryliu0820"

enum class AppModel(
    val displayName: String,
    val fileName: String,
    val tokenizerFile: String,
    val paramCount: String,
    val sizeOnDisk: String,
    val supportsVision: Boolean,
    val downloadUrl: String,
    val tokenizerUrl: String
) {
    QWEN3_0_6B(
        displayName = "Qwen 3 0.6B",
        fileName = "qwen3_0_6b.pte",
        tokenizerFile = "tokenizer.json",
        paramCount = "0.6B",
        sizeOnDisk = "~492 MB",
        supportsVision = false,
        downloadUrl = "$HF_BASE/Qwen3-0.6B-INT8-INT4-ExecuTorch-XNNPACK/resolve/main/model.pte",
        tokenizerUrl = "$HF_BASE/Qwen3-0.6B-INT8-INT4-ExecuTorch-XNNPACK/resolve/main/tokenizer.json"
    ),
    QWEN3_1_7B(
        displayName = "Qwen 3 1.7B",
        fileName = "qwen3_1_7b.pte",
        tokenizerFile = "tokenizer.json",
        paramCount = "1.7B",
        sizeOnDisk = "~1.3 GB",
        supportsVision = false,
        downloadUrl = "$HF_BASE/Qwen3-1.7B-INT8-INT4-ExecuTorch-XNNPACK/resolve/main/model.pte",
        tokenizerUrl = "$HF_BASE/Qwen3-1.7B-INT8-INT4-ExecuTorch-XNNPACK/resolve/main/tokenizer.json"
    );

    companion object {
        fun fromFileName(name: String): AppModel? = entries.find { it.fileName == name }
    }
}
