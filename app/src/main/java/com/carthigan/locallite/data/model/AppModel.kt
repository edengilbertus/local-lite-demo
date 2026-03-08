package com.carthigan.locallite.data.model

enum class AppModel(
    val displayName: String,
    val fileName: String,
    val tokenizerFile: String,
    val paramCount: String,
    val sizeOnDisk: String,
    val supportsVision: Boolean,
    val downloadUrl: String
) {
    QWEN3_0_6B(
        displayName = "Qwen 3 0.6B",
        fileName = "qwen3_0_6b.pte",
        tokenizerFile = "qwen3_tokenizer.bin",
        paramCount = "0.6B",
        sizeOnDisk = "~400 MB",
        supportsVision = false,
        downloadUrl = ""
    ),
    QWEN3_1_7B(
        displayName = "Qwen 3 1.7B",
        fileName = "qwen3_1_7b.pte",
        tokenizerFile = "qwen3_tokenizer.bin",
        paramCount = "1.7B",
        sizeOnDisk = "~1.0 GB",
        supportsVision = false,
        downloadUrl = ""
    ),
    QWEN3_4B(
        displayName = "Qwen 3 4B",
        fileName = "qwen3_4b.pte",
        tokenizerFile = "qwen3_tokenizer.bin",
        paramCount = "4B",
        sizeOnDisk = "~2.3 GB",
        supportsVision = false,
        downloadUrl = ""
    );

    companion object {
        fun fromFileName(name: String): AppModel? = entries.find { it.fileName == name }
    }
}
