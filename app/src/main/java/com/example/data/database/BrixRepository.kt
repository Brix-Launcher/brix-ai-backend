package com.example.data.database

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class BrixRepository(private val brixDao: BrixDao) {

    // --- Conversations ---
    val activeConversations: Flow<List<ConversationEntity>> = brixDao.getActiveConversationsFlow()
    val archivedConversations: Flow<List<ConversationEntity>> = brixDao.getArchivedConversationsFlow()

    suspend fun getConversation(id: String): ConversationEntity? = brixDao.getConversationById(id)

    suspend fun createConversation(id: String = UUID.randomUUID().toString(), title: String, projectId: String? = null): ConversationEntity {
        val entity = ConversationEntity(
            id = id,
            title = title,
            projectId = projectId
        )
        brixDao.insertConversation(entity)
        return entity
    }

    suspend fun updateConversation(conversation: ConversationEntity) {
        brixDao.updateConversation(conversation)
    }

    suspend fun deleteConversation(id: String) {
        brixDao.deleteMessagesForConversation(id)
        brixDao.deleteConversationById(id)
    }

    suspend fun clearAllConversations() {
        brixDao.deleteAllConversations()
    }

    // --- Messages & Branching ---
    fun getMessagesFlow(conversationId: String): Flow<List<MessageEntity>> =
        brixDao.getMessagesForConversationFlow(conversationId)

    suspend fun getMessagesList(conversationId: String): List<MessageEntity> =
        brixDao.getMessagesForConversation(conversationId)

    suspend fun insertMessage(message: MessageEntity) {
        brixDao.insertMessage(message)
    }

    suspend fun updateMessage(message: MessageEntity) {
        brixDao.updateMessage(message)
    }

    suspend fun deleteMessage(id: String) {
        brixDao.deleteMessageById(id)
    }

    /**
     * Rebuilds the active thread branch from the current active leaf backwards to the root.
     */
    fun filterActiveBranch(allMessages: List<MessageEntity>, activeLeafId: String?): List<MessageEntity> {
        if (allMessages.isEmpty()) return emptyList()
        val leafId = activeLeafId ?: allMessages.lastOrNull()?.id ?: return emptyList()

        val messageMap = allMessages.associateBy { it.id }
        val thread = mutableListOf<MessageEntity>()
        var current: MessageEntity? = messageMap[leafId] ?: allMessages.lastOrNull()

        while (current != null) {
            thread.add(0, current) // Add to front to preserve forward chronological order
            current = current.parentId?.let { messageMap[it] }
        }

        return thread
    }

    /**
     * Utility to find siblings of a message (messages that share the same parentId).
     * Used in UI to draw the "1/2", "2/2" branch switchers.
     */
    fun findSiblings(allMessages: List<MessageEntity>, messageId: String): List<MessageEntity> {
        val target = allMessages.find { it.id == messageId } ?: return emptyList()
        return allMessages.filter { it.conversationId == target.conversationId && it.parentId == target.parentId }
    }

    /**
     * Traverses down a message subtree to find its deepest leaf message.
     * Used when switching branches to establish the new active leaf.
     */
    fun findDeepestLeaf(allMessages: List<MessageEntity>, rootMessageId: String): String {
        val childrenMap = allMessages.groupBy { it.parentId }
        var currentId = rootMessageId
        while (true) {
            val children = childrenMap[currentId]
            if (children.isNullOrEmpty()) {
                break
            }
            // Follow the latest chronological child
            currentId = children.maxByOrNull { it.timestamp }!!.id
        }
        return currentId
    }

    // --- Projects ---
    val allProjects: Flow<List<ProjectEntity>> = brixDao.getProjectsFlow()

    suspend fun getProject(id: String): ProjectEntity? = brixDao.getProjectById(id)

    suspend fun createProject(name: String, description: String, instructions: String = ""): ProjectEntity {
        val project = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = name,
            description = description,
            customInstructions = instructions
        )
        brixDao.insertProject(project)
        return project
    }

    suspend fun deleteProject(id: String) {
        brixDao.deleteProjectById(id)
    }

    // --- Saved Memories ---
    val savedMemories: Flow<List<SavedMemoryEntity>> = brixDao.getSavedMemoriesFlow()

    suspend fun addMemory(content: String) {
        val memory = SavedMemoryEntity(
            id = UUID.randomUUID().toString(),
            content = content
        )
        brixDao.insertMemory(memory)
    }

    suspend fun deleteMemory(id: String) {
        brixDao.deleteMemoryById(id)
    }

    suspend fun clearAllMemories() {
        brixDao.deleteAllMemories()
    }

    // --- Settings Key/Value ---
    val allSettings: Flow<List<UserSettingEntity>> = brixDao.getSettingsFlow()

    suspend fun getSetting(key: String, defaultValue: String): String {
        return brixDao.getSettingValue(key) ?: defaultValue
    }

    suspend fun saveSetting(key: String, value: String) {
        brixDao.insertSetting(UserSettingEntity(key, value))
    }
}
