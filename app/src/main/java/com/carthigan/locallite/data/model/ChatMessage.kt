package com.carthigan.locallite.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = Conversation::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId")]
)
data class ChatMessage(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val conversationId: String,
    val role: Role,
    val content: String,
    val imageUri: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val tokensPerSecond: Float? = null
) {
    val isThinking: Boolean
        get() = content.contains("<think>") && !content.contains("</think>")

    fun parsedContent(): Pair<String?, String> {
        val startTag = "<think>"
        val endTag = "</think>"

        val startIndex = content.indexOf(startTag)
        if (startIndex == -1) return null to content

        val endIndex = content.indexOf(endTag)
        return if (endIndex != -1) {
            val thinking = content.substring(startIndex + startTag.length, endIndex).trim()
            val visible = (content.substring(0, startIndex) +
                    content.substring(endIndex + endTag.length)).trim()
            (thinking.ifEmpty { null }) to visible
        } else {
            val thinking = content.substring(startIndex + startTag.length).trim()
            thinking to ""
        }
    }
}
