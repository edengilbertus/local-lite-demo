package com.carthigan.locallite.data.repository

import com.carthigan.locallite.data.local.ConversationDao
import com.carthigan.locallite.data.local.MessageDao
import com.carthigan.locallite.data.model.ChatMessage
import com.carthigan.locallite.data.model.Conversation
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao
) {
    fun getAllConversations(): Flow<List<Conversation>> =
        conversationDao.getAllConversations()

    suspend fun getConversation(id: String): Conversation? =
        conversationDao.getConversationById(id)

    suspend fun createConversation(conversation: Conversation) =
        conversationDao.insertConversation(conversation)

    suspend fun updateConversation(conversation: Conversation) =
        conversationDao.updateConversation(conversation)

    suspend fun deleteConversation(id: String) =
        conversationDao.deleteConversationById(id)

    fun getMessages(conversationId: String): Flow<List<ChatMessage>> =
        messageDao.getMessagesForConversation(conversationId)

    suspend fun getMessagesOnce(conversationId: String): List<ChatMessage> =
        messageDao.getMessagesForConversationOnce(conversationId)

    suspend fun insertMessage(message: ChatMessage) =
        messageDao.insertMessage(message)

    suspend fun updateMessage(message: ChatMessage) =
        messageDao.updateMessage(message)
}
