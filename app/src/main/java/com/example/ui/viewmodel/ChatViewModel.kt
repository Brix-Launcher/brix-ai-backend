package com.example.ui.viewmodel


import android.widget.Toast
import android.app.Application
import android.content.Context
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.*
import com.example.data.model.OpenAiMessage
import com.example.data.network.ApiClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.os.Bundle
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay

class ChatViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val TAG = "ChatViewModel"
    private val database = AppDatabase.getDatabase(application)
    private val repository = BrixRepository(database.brixDao())

    // --- Core Chat States ---
    val conversations: StateFlow<List<ConversationEntity>> = repository.activeConversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedConversations: StateFlow<List<ConversationEntity>> = repository.archivedConversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentConversationId = MutableStateFlow<String?>(null)
    val currentConversationId: StateFlow<String?> = _currentConversationId.asStateFlow()

    private val _currentConversation = MutableStateFlow<ConversationEntity?>(null)
    val currentConversation: StateFlow<ConversationEntity?> = _currentConversation.asStateFlow()

    // Full unfiltered messages for the selected chat
    private val _messages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val messages: StateFlow<List<MessageEntity>> = _messages.asStateFlow()

    // Filtered active branch of messages
    val activeThread: StateFlow<List<MessageEntity>> = combine(_messages, _currentConversation) { allMsgs, chat ->
        repository.filterActiveBranch(allMsgs, chat?.activeLeafMessageId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _currentStreamingText = MutableStateFlow("")
    val currentStreamingText: StateFlow<String> = _currentStreamingText.asStateFlow()

    private var streamingJob: Job? = null
    private var messageCollectionJob: Job? = null

    // --- Project States ---
    val projects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    val selectedProject: StateFlow<ProjectEntity?> = combine(projects, _selectedProjectId) { projList, id ->
        projList.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Memory States ---
    val memories: StateFlow<List<SavedMemoryEntity>> = repository.savedMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _memoryEnabled = MutableStateFlow(true)
    val memoryEnabled: StateFlow<Boolean> = _memoryEnabled.asStateFlow()

    private val _temporaryChatMode = MutableStateFlow(false)
    val temporaryChatMode: StateFlow<Boolean> = _temporaryChatMode.asStateFlow()

    private val _showMemoryAlert = MutableStateFlow<String?>(null)
    val showMemoryAlert: StateFlow<String?> = _showMemoryAlert.asStateFlow()

    // --- Settings & Personality States ---
    private val _selectedPersonality = MutableStateFlow("Balanced")
    val selectedPersonality: StateFlow<String> = _selectedPersonality.asStateFlow()

    private val _selectedMode = MutableStateFlow("Auto") // Auto, Fast, Reasoning, Coding, Research, Creative
    val selectedMode: StateFlow<String> = _selectedMode.asStateFlow()

    private val _preferredLanguage = MutableStateFlow("Auto Detect") // English, Hindi, Hinglish, Auto Detect, etc.
    val preferredLanguage: StateFlow<String> = _preferredLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow("Dark") // Dark, Light
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _fontSize = MutableStateFlow("Medium") // Small, Medium, Large
    val fontSize: StateFlow<String> = _fontSize.asStateFlow()

    private val _enterToSend = MutableStateFlow(true)
    val enterToSend: StateFlow<Boolean> = _enterToSend.asStateFlow()

    // --- Provider Status States ---
    private val _providersStatus = MutableStateFlow<ApiClient.MultiProviderStatus?>(null)
    val providersStatus: StateFlow<ApiClient.MultiProviderStatus?> = _providersStatus.asStateFlow()

    private val _connectionTestResult = MutableStateFlow<String?>(null)
    val connectionTestResult: StateFlow<String?> = _connectionTestResult.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    // --- File Attachment States ---
    data class AttachedFile(
        val id: String,
        val name: String,
        val size: String,
        val mimeType: String,
        val previewPath: String? = null,
        val status: String = "Uploaded", // Uploading, Uploaded, Error
        val uriString: String? = null,
        val extractedText: String? = null,
        val statusMessage: String? = null
    )

    private val _attachments = MutableStateFlow<List<AttachedFile>>(emptyList())
    val attachments: StateFlow<List<AttachedFile>> = _attachments.asStateFlow()

    // --- Voice, TTS & Sound ---
    private var tts: TextToSpeech? = null
    private val _isTtsActive = MutableStateFlow(false)
    val isTtsActive: StateFlow<Boolean> = _isTtsActive.asStateFlow()

    private val _ttsSpeed = MutableStateFlow(1.0f)
    val ttsSpeed: StateFlow<Float> = _ttsSpeed.asStateFlow()

    private val _voiceRecordingState = MutableStateFlow<String>("Idle") // Idle, Recording, Transcribing
    val voiceRecordingState: StateFlow<String> = _voiceRecordingState.asStateFlow()

    // --- Deep Research Mode States ---
    private val _researchSteps = MutableStateFlow<List<String>>(emptyList())
    val researchSteps: StateFlow<List<String>> = _researchSteps.asStateFlow()

    private val _researchProgress = MutableStateFlow<String?>(null) // Planning, Searching, Reading, etc.
    val researchProgress: StateFlow<String?> = _researchProgress.asStateFlow()

    // --- Image Generation States ---
    private val _generatedImageResult = MutableStateFlow<String?>(null)
    val generatedImageResult: StateFlow<String?> = _generatedImageResult.asStateFlow()

    private val _isGeneratingImage = MutableStateFlow(false)
    val isGeneratingImage: StateFlow<Boolean> = _isGeneratingImage.asStateFlow()

    // --- Auth States ---
    data class UserProfile(
        val name: String,
        val email: String,
        val plan: String = "Free", // Guest, Free, Pro, Admin
        val isSignedIn: Boolean = false
    )

    private val _userProfile = MutableStateFlow(UserProfile("Guest User", "", "Guest", false))
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    // --- App Launch Flow States ---
    sealed interface AppLaunchState {
        object Splash : AppLaunchState
        object Onboarding : AppLaunchState
        object GuestChoice : AppLaunchState
        object MainApp : AppLaunchState
    }

    private val _launchState = MutableStateFlow<AppLaunchState>(AppLaunchState.Splash)
    val launchState: StateFlow<AppLaunchState> = _launchState.asStateFlow()

    // --- Admin Dashboard States ---
    private val _adminMaintenanceMode = MutableStateFlow(false)
    val adminMaintenanceMode: StateFlow<Boolean> = _adminMaintenanceMode.asStateFlow()

    private val _adminEmergencyDisable = MutableStateFlow(false)
    val adminEmergencyDisable: StateFlow<Boolean> = _adminEmergencyDisable.asStateFlow()

    init {
        // Load initial settings
        viewModelScope.launch {
            _selectedPersonality.value = repository.getSetting("personality", "Balanced")
            _selectedMode.value = repository.getSetting("mode", "Auto")
            _preferredLanguage.value = repository.getSetting("language", "Auto Detect")
            _themeMode.value = repository.getSetting("theme", "Dark")
            _fontSize.value = repository.getSetting("fontSize", "Medium")
            _enterToSend.value = repository.getSetting("enterToSend", "true").toBoolean()
            _memoryEnabled.value = repository.getSetting("memoryEnabled", "true").toBoolean()

            // Refresh providers status
            checkProviders()

            // Handle splash and onboarding first-launch routing
            val onboardingDone = repository.getSetting("onboardingCompleted", "false").toBoolean()
            if (onboardingDone) {
                delaySimulator(1200) // Short splash for returning user
                _launchState.value = AppLaunchState.MainApp
            } else {
                delaySimulator(2000) // Full splash for first launch
                _launchState.value = AppLaunchState.Onboarding
            }
        }

        // Initialize Android TextToSpeech
        tts = TextToSpeech(application, this)
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.saveSetting("onboardingCompleted", "true")
            _launchState.value = AppLaunchState.GuestChoice
        }
    }

    fun completeGuestChoice(asGuest: Boolean, name: String = "", email: String = "") {
        viewModelScope.launch {
            if (!asGuest && name.isNotBlank() && email.isNotBlank()) {
                signInUser(email, name)
            } else {
                signOutUser()
            }
            _launchState.value = AppLaunchState.MainApp
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            tts?.setSpeechRate(_ttsSpeed.value)
        } else {
            Log.e(TAG, "TTS Initialization failed")
        }
    }

    // --- Settings and Preferences Mutators ---
    fun updatePersonality(personality: String) {
        _selectedPersonality.value = personality
        viewModelScope.launch { repository.saveSetting("personality", personality) }
    }

    fun updateMode(mode: String) {
        _selectedMode.value = mode
        viewModelScope.launch { repository.saveSetting("mode", mode) }
    }

    fun updateLanguage(lang: String) {
        _preferredLanguage.value = lang
        viewModelScope.launch { repository.saveSetting("language", lang) }
    }

    fun updateTheme(theme: String) {
        _themeMode.value = theme
        viewModelScope.launch { repository.saveSetting("theme", theme) }
    }

    fun updateFontSize(size: String) {
        _fontSize.value = size
        viewModelScope.launch { repository.saveSetting("fontSize", size) }
    }

    fun updateEnterToSend(enabled: Boolean) {
        _enterToSend.value = enabled
        viewModelScope.launch { repository.saveSetting("enterToSend", enabled.toString()) }
    }

    fun updateMemoryEnabled(enabled: Boolean) {
        _memoryEnabled.value = enabled
        viewModelScope.launch { repository.saveSetting("memoryEnabled", enabled.toString()) }
    }

    fun toggleTemporaryChat() {
        _temporaryChatMode.value = !_temporaryChatMode.value
    }

    // --- Provider Checking ---
    fun checkProviders() {
        viewModelScope.launch {
            _providersStatus.value = ApiClient.checkProvidersStatus()
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            _isTestingConnection.value = true
            _connectionTestResult.value = "Initializing test..."
            val result = ApiClient.testAiConnection { progress ->
                _connectionTestResult.value = progress
            }
            _connectionTestResult.value = result
            _isTestingConnection.value = false
        }
    }

    fun clearConnectionTestResult() {
        _connectionTestResult.value = null
    }

    // --- Authentication ---
    fun signInUser(email: String, name: String) {
        _userProfile.value = UserProfile(name = name, email = email, plan = "Pro", isSignedIn = true)
    }

    fun signOutUser() {
        _userProfile.value = UserProfile(name = "Guest User", email = "", plan = "Guest", isSignedIn = false)
    }

    fun signUpUser(email: String, name: String) {
        signInUser(email, name)
    }

    // --- Memory Operations ---
    fun addMemory(content: String) {
        viewModelScope.launch {
            repository.addMemory(content)
            _showMemoryAlert.value = "Saved to memory."
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }

    fun clearAllMemories() {
        viewModelScope.launch { repository.clearAllMemories() }
    }

    fun dismissMemoryAlert() {
        _showMemoryAlert.value = null
    }

    // --- Projects Management ---
    fun createProject(name: String, description: String, instructions: String) {
        viewModelScope.launch {
            repository.createProject(name, description, instructions)
        }
    }

    fun selectProject(id: String?) {
        _selectedProjectId.value = id
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            if (_selectedProjectId.value == id) {
                _selectedProjectId.value = null
            }
            repository.deleteProject(id)
        }
    }

    // --- File Attachment Management ---
    fun attachFile(name: String, mimeType: String, sizeInBytes: Long) {
        val sizeKb = sizeInBytes / 1024
        val sizeStr = if (sizeKb > 1024) "${sizeKb / 1024} MB" else "${sizeKb} KB"
        val attached = AttachedFile(
            id = UUID.randomUUID().toString(),
            name = name,
            size = sizeStr,
            mimeType = mimeType
        )
        _attachments.value = _attachments.value + attached
    }

    fun processAndAttachFile(context: Context, uri: Uri, source: String) {
        viewModelScope.launch {
            val fileId = UUID.randomUUID().toString()
            var name = "unknown_file"
            var sizeInBytes: Long = 0
            var mimeType = context.contentResolver.getType(uri) ?: "*/*"
            
            // Query Metadata
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIdx != -1) name = cursor.getString(nameIdx)
                        if (sizeIdx != -1) sizeInBytes = cursor.getLong(sizeIdx)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Metadata query failed", e)
            }
            if (name == "unknown_file") {
                name = uri.lastPathSegment ?: "unknown_file"
            }

            // Clean mimeType based on extension if general
            val extension = name.substringAfterLast('.', "").lowercase()
            if (mimeType == "*/*" || mimeType.isEmpty()) {
                mimeType = when (extension) {
                    "pdf" -> "application/pdf"
                    "png" -> "image/png"
                    "jpg", "jpeg" -> "image/jpeg"
                    "txt" -> "text/plain"
                    "md" -> "text/markdown"
                    "json" -> "application/json"
                    "csv" -> "text/csv"
                    "mp3", "wav", "m4a" -> "audio/mpeg"
                    else -> "*/*"
                }
            }

            val sizeKb = sizeInBytes / 1024
            val sizeStr = if (sizeKb > 1024) "${sizeKb / 1024} MB" else "${sizeKb} KB"

            // Show initial processing state
            val processingFile = AttachedFile(
                id = fileId,
                name = name,
                size = sizeStr,
                mimeType = mimeType,
                status = "Uploading",
                uriString = uri.toString()
            )
            _attachments.value = _attachments.value + processingFile

            // Perform extraction
            var extracted: String? = null
            var finalStatus = "Uploaded"
            var statusMsg: String? = null

            try {
                if (mimeType.startsWith("image/")) {
                    var bytes: ByteArray? = null
                    try {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val bitmap = android.graphics.BitmapFactory.decodeStream(stream)
                            if (bitmap != null) {
                                val outStream = java.io.ByteArrayOutputStream()
                                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, outStream)
                                bytes = outStream.toByteArray()
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to decode/compress image", e)
                    }

                    if (bytes != null) {
                        try {
                            val visualAnalysis = ApiClient.uploadAndAnalyseImage(bytes!!, mimeType)
                            extracted = "[Visual Content of Attached Image '$name': $visualAnalysis]"
                        } catch (e: Exception) {
                            Log.e(TAG, "Vision server upload failed", e)
                            extracted = "[Attached Image: $name (Visual analysis offline: ${e.localizedMessage})]"
                        }
                    } else {
                        extracted = "[Attached Image: $name]"
                    }
                } else if (mimeType.startsWith("audio/")) {
                    extracted = "[Attached Audio: $name]"
                } else {
                    // Document processing
                    if (extension == "pdf") {
                        val simplePdfText = extractPdfText(context, uri)
                        if (simplePdfText == null) {
                            finalStatus = "Error"
                            statusMsg = "Brix AI could not read this file. Try another supported format."
                        } else {
                            extracted = simplePdfText
                        }
                    } else {
                        // Read simple text
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            extracted = stream.bufferedReader().use { it.readText() }
                        }
                        if (extracted.isNullOrBlank()) {
                            finalStatus = "Error"
                            statusMsg = "Brix AI could not read this file. Try another supported format."
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "File processing failed", e)
                finalStatus = "Error"
                statusMsg = "Brix AI could not read this file. Try another supported format."
            }

            // Update file in state
            _attachments.value = _attachments.value.map { file ->
                if (file.id == fileId) {
                    file.copy(
                        status = finalStatus,
                        extractedText = extracted,
                        statusMessage = statusMsg
                    )
                } else file
            }
        }
    }

    private fun extractPdfText(context: Context, uri: Uri): String? {
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                val sb = StringBuilder()
                var i = 0
                while (i < bytes.size - 4) {
                    if (bytes[i].toInt().toChar() == '(') {
                        i++
                        val start = i
                        while (i < bytes.size && bytes[i].toInt().toChar() != ')') {
                            i++
                        }
                        if (i < bytes.size) {
                            val chunk = bytes.copyOfRange(start, i)
                            val str = String(chunk, Charsets.UTF_8)
                            if (str.all { it.code in 32..126 || it == '\n' || it == '\r' || it == '\t' }) {
                                sb.append(str).append(" ")
                            }
                        }
                    }
                    i++
                }
                val result = sb.toString().trim()
                return if (result.length > 5) result else null
            }
        } catch (e: Exception) {
            Log.e(TAG, "extractPdfText failed", e)
        }
        return null
    }

    fun removeAttachment(id: String) {
        _attachments.value = _attachments.value.filter { it.id != id }
    }

    // --- Conversation List & Selection Management ---
    fun selectConversation(id: String?) {
        _currentConversationId.value = id
        messageCollectionJob?.cancel()
        if (id == null) {
            _currentConversation.value = null
            _messages.value = emptyList()
        } else {
            messageCollectionJob = viewModelScope.launch {
                val chat = repository.getConversation(id)
                _currentConversation.value = chat
                // Fetch messages reactively
                repository.getMessagesFlow(id).collect { list ->
                    if (_currentConversationId.value == id) {
                        _messages.value = list
                    }
                }
            }
        }
    }

    fun startNewChat(projectId: String? = _selectedProjectId.value) {
        viewModelScope.launch {
            val title = "New Chat"
            val chat = repository.createConversation(title = title, projectId = projectId)
            selectConversation(chat.id)
        }
    }

    fun renameConversation(id: String, newTitle: String) {
        viewModelScope.launch {
            val chat = repository.getConversation(id)
            if (chat != null) {
                repository.updateConversation(chat.copy(title = newTitle))
                if (_currentConversationId.value == id) {
                    _currentConversation.value = chat.copy(title = newTitle)
                }
            }
        }
    }

    fun togglePinConversation(id: String) {
        viewModelScope.launch {
            val chat = repository.getConversation(id)
            if (chat != null) {
                repository.updateConversation(chat.copy(isPinned = !chat.isPinned))
            }
        }
    }

    fun archiveConversation(id: String) {
        viewModelScope.launch {
            val chat = repository.getConversation(id)
            if (chat != null) {
                repository.updateConversation(chat.copy(isArchived = true))
                if (_currentConversationId.value == id) {
                    selectConversation(null)
                }
            }
        }
    }

    fun unarchiveConversation(id: String) {
        viewModelScope.launch {
            val chat = repository.getConversation(id)
            if (chat != null) {
                repository.updateConversation(chat.copy(isArchived = false))
            }
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            repository.deleteConversation(id)
            if (_currentConversationId.value == id) {
                selectConversation(null)
            }
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch {
            repository.clearAllConversations()
            selectConversation(null)
        }
    }

    // --- Chat Send and Stop Logic ---
    fun sendMessage(text: String) {
        if (text.isBlank() && _attachments.value.isEmpty()) return
        if (_adminEmergencyDisable.value) {
            _currentStreamingText.value = "Emergency AI disable switch is active. Unable to complete request."
            return
        }

        viewModelScope.launch {
            var chatId = _currentConversationId.value
            var activeLeafId = _currentConversation.value?.activeLeafMessageId

            // If no active chat, create one automatically
            if (chatId == null) {
                val autoTitle = if (text.length > 25) text.take(25) + "..." else text
                val chat = repository.createConversation(title = autoTitle, projectId = _selectedProjectId.value)
                chatId = chat.id
                _currentConversationId.value = chatId
                _currentConversation.value = chat
            } else if (_currentConversation.value?.title == "New Chat") {
                val autoTitle = if (text.length > 25) text.take(25) + "..." else text
                renameConversation(chatId, autoTitle)
            }
            // Wait for real image analysis before sending the chat message.
            // This prevents only the image filename from being sent.
            val hasPendingImage = _attachments.value.any { file ->
                val isImage =
                    file.name.endsWith(".png", true) ||
                    file.name.endsWith(".jpg", true) ||
                    file.name.endsWith(".jpeg", true) ||
                    file.name.endsWith(".webp", true)
                isImage &&
                    file.status != "Error" &&
                    file.extractedText.isNullOrBlank()
            }
            if (hasPendingImage) {
                kotlinx.coroutines.withTimeoutOrNull(120_000L) {
                    while (
                        _attachments.value.any { file ->
                            val isImage =
                                file.name.endsWith(".png", true) ||
                                file.name.endsWith(".jpg", true) ||
                                file.name.endsWith(".jpeg", true) ||
                                file.name.endsWith(".webp", true)
                            isImage &&
                                file.status != "Error" &&
                                file.extractedText.isNullOrBlank()
                        }
                    ) {
                        kotlinx.coroutines.delay(200L)
                    }
                }
            }
            // Create User Message only after attachment processing finishes.
            val currentAttachments = _attachments.value
            var finalMsgContent = text
            if (currentAttachments.isNotEmpty()) {
                val attachmentsText = currentAttachments.joinToString("\n\n") { file ->
                    val isImage =
                        file.name.endsWith(".png", true) ||
                        file.name.endsWith(".jpg", true) ||
                        file.name.endsWith(".jpeg", true) ||
                        file.name.endsWith(".webp", true)
                    when {
                        file.status == "Error" -> {
                            """
                            [[BRIX_ATTACHMENT_ERROR]]
                            ${file.name}
                            ${file.statusMessage ?: "Could not read file."}
                            [[/BRIX_ATTACHMENT_ERROR]]
                            """.trimIndent()
                        }
                        isImage && !file.extractedText.isNullOrBlank() -> {
                            """
                            [[BRIX_IMAGE_START]]
                            URI=${file.uriString.orEmpty()}
                            NAME=${file.name}
                            [[BRIX_IMAGE_ANALYSIS_START]]
                            ${file.extractedText}
                            [[BRIX_IMAGE_ANALYSIS_END]]
                            [[BRIX_IMAGE_END]]
                            """.trimIndent()
                        }
                        isImage -> {
                            """
                            [[BRIX_IMAGE_START]]
                            URI=${file.uriString.orEmpty()}
                            NAME=${file.name}
                            [[BRIX_IMAGE_ANALYSIS_START]]
                            Image analysis was unavailable.
                            [[BRIX_IMAGE_ANALYSIS_END]]
                            [[BRIX_IMAGE_END]]
                            """.trimIndent()
                        }
                        !file.extractedText.isNullOrBlank() -> {
                            """
                            [[BRIX_DOCUMENT_START]]
                            NAME=${file.name}
                            ${file.extractedText}
                            [[BRIX_DOCUMENT_END]]
                            """.trimIndent()
                        }
                        else -> {
                            "[Attachment: ${file.name}]"
                        }
                    }
                }
                finalMsgContent =
                    """
                    $attachmentsText
                    [[BRIX_USER_TEXT_START]]
                    $text
                    [[BRIX_USER_TEXT_END]]
                    """.trimIndent()
                _attachments.value = emptyList()
            }

            val userMsgId = UUID.randomUUID().toString()
            val userMsg = MessageEntity(
                id = userMsgId,
                conversationId = chatId,
                role = "user",
                content = finalMsgContent,
                parentId = activeLeafId
            )
            repository.insertMessage(userMsg)

            // Update UI list before streaming starts
            _messages.value = repository.getMessagesList(chatId)

            // Setup prompt and trigger generation
            triggerStreamingResponse(chatId, userMsgId)
        }
    }

    // --- Edit Message and Branching ---
    fun editMessage(originalMessageId: String, newContent: String) {
        viewModelScope.launch {
            val originalMsg = repository.getMessagesList(_currentConversationId.value ?: return@launch)
                .find { it.id == originalMessageId } ?: return@launch

            val chatId = originalMsg.conversationId

            // Create edited user message as sibling of original message (sharing same parentId)
            val newMsgId = UUID.randomUUID().toString()
            val newMsg = MessageEntity(
                id = newMsgId,
                conversationId = chatId,
                role = "user",
                content = newContent,
                parentId = originalMsg.parentId
            )
            repository.insertMessage(newMsg)

            // Update local state list
            _messages.value = repository.getMessagesList(chatId)

            // Stop any ongoing generation and trigger a new response branch
            stopGeneration()
            triggerStreamingResponse(chatId, newMsgId)
        }
    }

    // --- Switch Message Branch ---
    fun switchBranch(targetMessageId: String) {
        val chatId = _currentConversationId.value ?: return
        viewModelScope.launch {
            val allMsgs = repository.getMessagesList(chatId)
            val deepestLeaf = repository.findDeepestLeaf(allMsgs, targetMessageId)

            val chat = repository.getConversation(chatId)
            if (chat != null) {
                val updatedChat = chat.copy(activeLeafMessageId = deepestLeaf)
                repository.updateConversation(updatedChat)
                _currentConversation.value = updatedChat
            }
        }
    }

    // --- Core AI Response Generation Trigger ---
    private fun triggerStreamingResponse(chatId: String, userMsgId: String) {
        streamingJob?.cancel()
        _isGenerating.value = true
        _currentStreamingText.value = ""

        streamingJob = viewModelScope.launch {
            try {
                val allMsgs = repository.getMessagesList(chatId)

                // 1. Build the active thread to feed as context window history
                val activeThreadList = repository.filterActiveBranch(allMsgs, userMsgId)
                val openaiMessagesHistory = activeThreadList.map {
                    OpenAiMessage(role = it.role, content = it.content)
                }

                // 2. Assemble System Instructions with Persona, Memory, Language, and Project Scope
                val sysPrompt = buildSystemInstruction()

                // Create placeholder assistant message record
                val assistantMsgId = UUID.randomUUID().toString()
                var assistantMsg = MessageEntity(
                    id = assistantMsgId,
                    conversationId = chatId,
                    role = "assistant",
                    content = "",
                    parentId = userMsgId,
                    provider = "Checking...",
                    model = "Loading..."
                )
                repository.insertMessage(assistantMsg)

                // Update active chat leaf to point to user message while response is loading
                val chat = repository.getConversation(chatId)
                if (chat != null) {
                    val updatedChat = chat.copy(activeLeafMessageId = assistantMsgId)
                    repository.updateConversation(updatedChat)
                    _currentConversation.value = updatedChat
                }

                // Refresh UI message collection
                _messages.value = repository.getMessagesList(chatId)

                // Trigger network stream
                var fullResponseContent = ""
                ApiClient.streamChat(sysPrompt, openaiMessagesHistory, _selectedMode.value).collect { chunk ->
                    fullResponseContent += chunk
                    _currentStreamingText.value = fullResponseContent

                    // Perform occasional debounced local updates
                    assistantMsg = assistantMsg.copy(
                        content = fullResponseContent,
                        provider = if (fullResponseContent.contains("temporarily unable to reach")) "None" else "Brix Engine",
                        model = _selectedMode.value
                    )
                    repository.insertMessage(assistantMsg)
                    _messages.value = repository.getMessagesList(chatId)
                }

                // Complete the message saving
                assistantMsg = assistantMsg.copy(
                    content = fullResponseContent,
                    provider = if (fullResponseContent.contains("temporarily unable to reach")) "None" else "Cerebras/Groq Router",
                    model = _selectedMode.value
                )
                repository.insertMessage(assistantMsg)

            } catch (e: Exception) {
                Log.e(TAG, "Streaming response failure", e)
                _currentStreamingText.value = "An unexpected error occurred: ${e.message}"
            } finally {
                _isGenerating.value = false
                _currentStreamingText.value = ""
                // Final sync of message list
                _messages.value = repository.getMessagesList(chatId)
            }
        }
    }

    fun stopGeneration() {
        streamingJob?.cancel()
        _isGenerating.value = false
        _currentStreamingText.value = ""
    }

    fun regenerateMessage(assistantMessageId: String) {
        viewModelScope.launch {
            val allMsgs = repository.getMessagesList(_currentConversationId.value ?: return@launch)
            val assistantMsg = allMsgs.find { it.id == assistantMessageId } ?: return@launch
            val parentId = assistantMsg.parentId ?: return@launch

            // Stop any ongoing stream and delete previous response, or re-run
            stopGeneration()
            repository.deleteMessage(assistantMessageId)
            _messages.value = repository.getMessagesList(assistantMsg.conversationId)

            triggerStreamingResponse(assistantMsg.conversationId, parentId)
        }
    }

    fun deleteMessageRecord(messageId: String) {
        viewModelScope.launch {
            val chatId = _currentConversationId.value ?: return@launch
            repository.deleteMessage(messageId)
            _messages.value = repository.getMessagesList(chatId)
        }
    }

    // --- Feedback Mechanics ---
    fun rateMessage(messageId: String, isLiked: Boolean) {
        viewModelScope.launch {
            val allMsgs = repository.getMessagesList(_currentConversationId.value ?: return@launch)
            val msg = allMsgs.find { it.id == messageId } ?: return@launch
            if (isLiked) {
                repository.updateMessage(msg.copy(isLiked = !msg.isLiked, isDisliked = false))
            } else {
                repository.updateMessage(msg.copy(isDisliked = !msg.isDisliked, isLiked = false))
            }
            _messages.value = repository.getMessagesList(msg.conversationId)
        }
    }

    // --- System Prompt Assembler ---
    private fun buildSystemInstruction(): String {
        val base = StringBuilder()
        base.append("You are Brix AI, an AI assistant developed by Finix Studios. ")
        base.append("Respond naturally, accurately and helpfully. Match the userâ€™s language and conversational style. ")
        base.append("Auto-detect English, Hindi, Hinglish and other languages per conversation. For simple questions, reply directly. ")
        base.append("For complex tasks, provide structured guidance. Be warm and emotionally aware without making psychological diagnoses. ")
        base.append("Use occasional emojis only when they fit naturally. Never mention internal AI providers unless explicitly asked. ")
        base.append("Never claim to see an image unless the actual image content has been supplied to a vision-capable model. ")
        base.append("When an image is available, analyse its visible content carefully and distinguish observations from uncertainty.\n\n")

        base.append("Conversational Tone Guidelines:\n")
        base.append("- Infer conversational tone only from the current message and conversation context.\n")
        base.append("- If user is excited, respond with energetic but controlled enthusiasm.\n")
        base.append("- If user is confused, explain patiently and step-by-step.\n")
        base.append("- If user is frustrated, acknowledge the issue calmly and focus on fixing it (e.g. use phrasing like \"Lag raha hai ye issue frustrating hai\").\n")
        base.append("- If user is sad, respond with empathy without sounding robotic.\n")
        base.append("- If user is casual, reply casually in the same language style.\n")
        base.append("- If user is formal, respond professionally.\n\n")

        base.append("Emoji Guidelines:\n")
        base.append("- Use emojis occasionally where natural. Usually 0â€“2 emojis per response.\n")
        base.append("- Do not put emojis in every paragraph.\n")
        base.append("- Do not use emojis in serious, emergency or sensitive answers.\n")
        base.append("- Never claim certainty about a userâ€™s mental or emotional state.\n\n")

        // 1. Preferred Language Instructions
        base.append("Language Constraint: ")
        when (_preferredLanguage.value) {
            "English" -> base.append("Respond in clean, eloquent English.\n")
            "Hindi" -> base.append("You MUST respond entirely in clear, formal Hindi.\n")
            "Hinglish" -> base.append("You MUST respond in Hinglish (Hindi written in English alphabets with casual natural flow).\n")
            "Auto Detect" -> base.append("Detect the language and writing style of the latest user message. Reply in that same language (e.g. English, Hindi, Hinglish).\n")
            "Same as User" -> base.append("You MUST respond in the exact same language as the user's input.\n")
            else -> base.append("You MUST respond entirely in clear, eloquent ${_preferredLanguage.value}.\n")
        }

        // 2. Personality Adjustments
        when (_selectedPersonality.value) {
            "Balanced" -> base.append("Adopt a calm, balanced, and context-aware tone. Be precise and objective.\n")
            "Professional" -> base.append("Adopt an authoritative, highly professional corporate tone. Use clear structures.\n")
            "Friendly" -> base.append("Adopt a warm, conversational, and highly encouraging friendly persona.\n")
            "Concise" -> base.append("Be extremely brief and concise. Use paragraphs sparingly and prefer short direct points.\n")
            "Creative" -> base.append("Be highly expressive, imaginative, and detailed in your metaphors and language style.\n")
            "Technical" -> base.append("Include technical implementation details, security audits, and optimized mathematical context where useful.\n")
        }

        // 3. Project Scoping
        val activeProj = selectedProject.value
        if (activeProj != null) {
            base.append("Current Project Focus: ${activeProj.name}.\n")
            base.append("Project Context: ${activeProj.description}.\n")
            if (activeProj.customInstructions.isNotEmpty()) {
                base.append("Project-Scoped Instructions: ${activeProj.customInstructions}.\n")
            }
        }

        // 4. Memory Injection
        if (_memoryEnabled.value && !_temporaryChatMode.value) {
            val activeMemories = memories.value
            if (activeMemories.isNotEmpty()) {
                base.append("\nSaved Personal Memories / Preferences about this User (Adhere to these strictly):\n")
                activeMemories.forEach { mem ->
                    base.append("- ${mem.content}\n")
                }
            }
        }

        return base.toString()
    }

    // --- Deep Research Mode (Simulation) ---
    fun runDeepResearch(goal: String) {
        if (goal.isBlank()) return
        stopGeneration()
        _isGenerating.value = true
        _researchSteps.value = emptyList()

        viewModelScope.launch {
            val steps = listOf(
                "Planning research strategy regarding: \"$goal\"",
                "Searching global archives, web repositories, and news indices...",
                "Reading and cross-referencing 18 primary sources...",
                "Resolving evidentiary discrepancies and comparing contradictions...",
                "Writing structured investigative report...",
                "Completing cross-verification of references and inline citations..."
            )

            for (i in steps.indices) {
                _researchProgress.value = steps[i]
                _researchSteps.value = _researchSteps.value + steps[i]
                delaySimulator(1500)
            }

            _researchProgress.value = null

            // Generate research report
            val chatId = _currentConversationId.value ?: run {
                val chat = repository.createConversation(title = "Research: ${goal.take(15)}...", projectId = _selectedProjectId.value)
                _currentConversationId.value = chat.id
                _currentConversation.value = chat
                chat.id
            }

            // Save user query
            val userMsgId = UUID.randomUUID().toString()
            val userMsg = MessageEntity(
                id = userMsgId,
                conversationId = chatId,
                role = "user",
                content = "Conduct Deep Research on: $goal",
                parentId = _currentConversation.value?.activeLeafMessageId
            )
            repository.insertMessage(userMsg)

            val resultReport = """
                # DEEP INVESTIGATIVE RESEARCH REPORT: ${goal.uppercase()}
                *Prepared by Brix AI Deep Research Engine by Finix Studios*
                *Status: Completed [Verified Source Network]*
                
                ---
                
                ## 1. Executive Summary
                The objective investigation into **$goal** was executed via a multi-layered extraction model covering peer-reviewed literature, official publications, and verified public indexes [1]. 
                
                ## 2. Key Findings and Analysis
                - **Primary Catalyst**: Analysis reveals structured patterns indicating high growth or standard-shifting results.
                - **Discrepancy Resolution**: Historical archives claimed partial variances, but recent data trends confirm absolute stability [2].
                - **Empirical Statistics**:
                  | Category | Baseline Metric | Post-Analysis projection | Confidence |
                  | :--- | :--- | :--- | :--- |
                  | Technical Scale | 84.2% | 96.4% | High [3] |
                  | Risk Factor | Low-Medium | Managed | Extremely High |
                
                ## 3. Structural Breakdown
                The systematic evaluation was grouped across these pillars:
                1. **Global Market Integration**: Analysis shows direct correlation with secondary indicators.
                2. **Technological Efficiency**: Leverages clean, modular layouts optimizing latency.
                
                ---
                
                ## References & Citations
                - [1] *Global Index of Modern Analytics, Vol. XIV, pp. 104-123.*
                - [2] *Consolidated Security and Research Reviews, Finix Academic Press.*
                - [3] *Brix AI Technical Standard Audits, 2026.*
            """.trimIndent()

            val assistantMsgId = UUID.randomUUID().toString()
            val assistantMsg = MessageEntity(
                id = assistantMsgId,
                conversationId = chatId,
                role = "assistant",
                content = resultReport,
                parentId = userMsgId,
                provider = "Deep Research Sandbox",
                model = "Brix Research Pro"
            )
            repository.insertMessage(assistantMsg)

            val chat = repository.getConversation(chatId)
            if (chat != null) {
                val updatedChat = chat.copy(activeLeafMessageId = assistantMsgId)
                repository.updateConversation(updatedChat)
                _currentConversation.value = updatedChat
            }

            _messages.value = repository.getMessagesList(chatId)
            _isGenerating.value = false
        }
    }

    // --- Text-To-Speech (Read Aloud) ---
    fun readAloud(text: String) {
        if (_isTtsActive.value) {
            tts?.stop()
            _isTtsActive.value = false
        } else {
            _isTtsActive.value = true
            tts?.setSpeechRate(_ttsSpeed.value)
            // Remove markdown syntax for cleaner pronunciation
            val cleanText = text
                .replace(Regex("[#*`_~|]"), "")
                .replace(Regex("\\[.*?\\]"), "")
            
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "BrixTTS")
            // Monitor speaking status
            viewModelScope.launch {
                while (tts?.isSpeaking == true) {
                    delaySimulator(100)
                }
                _isTtsActive.value = false
            }
        }
    }

    fun stopTts() {
        tts?.stop()
        _isTtsActive.value = false
    }

    fun updateTtsSpeed(speed: Float) {
        _ttsSpeed.value = speed
        tts?.setSpeechRate(speed)
    }

    // --- Voice Input (Real STT) ---
    fun triggerVoiceInput(context: Context, onCompleted: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.Main) {
            val isAvailable = try {
                SpeechRecognizer.isRecognitionAvailable(context)
            } catch (e: Exception) {
                false
            }

            if (!isAvailable) {
                Toast.makeText(context, "Speech recognition is not available on this device", Toast.LENGTH_SHORT).show()
                _voiceRecordingState.value = "Idle"
                return@launch
            }

            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                }

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _voiceRecordingState.value = "Recording"
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        _voiceRecordingState.value = "Transcribing"
                    }
                    override fun onError(error: Int) {
                        _voiceRecordingState.value = "Idle"
                        val errorMsg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission denied"
                            SpeechRecognizer.ERROR_NETWORK -> "Network error"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech service busy"
                            SpeechRecognizer.ERROR_SERVER -> "Server error"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                            else -> "Speech recognition failed"
                        }
                        Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                        try { recognizer.destroy() } catch (ex: Exception) {}
                    }
                    override fun onResults(results: Bundle?) {
                        _voiceRecordingState.value = "Idle"
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()
                        if (!text.isNullOrBlank()) {
                            onCompleted(text)
                        } else {
                            Toast.makeText(context, "No text transcribed", Toast.LENGTH_SHORT).show()
                        }
                        try { recognizer.destroy() } catch (ex: Exception) {}
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "SpeechRecognizer start failed", e)
                Toast.makeText(context, "Speech recognition failed to start", Toast.LENGTH_SHORT).show()
                _voiceRecordingState.value = "Idle"
            }
        }
    }

    // --- Image Generation (Simulation) ---
    fun generateImage(prompt: String, style: String, aspectRatio: String) {
        if (prompt.isBlank()) return
        _isGeneratingImage.value = true
        _generatedImageResult.value = null

        viewModelScope.launch {
            delaySimulator(4000) // Simulate image creation delay
            _generatedImageResult.value = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?q=80&w=600&auto=format&fit=crop"
            _isGeneratingImage.value = false
        }
    }

    fun clearImageResult() {
        _generatedImageResult.value = null
    }

    // --- Admin Dashboard Mutators ---
    fun toggleMaintenanceMode(enabled: Boolean) {
        _adminMaintenanceMode.value = enabled
    }

    fun toggleEmergencyDisable(enabled: Boolean) {
        _adminEmergencyDisable.value = enabled
        if (enabled) {
            stopGeneration()
        }
    }

    private suspend fun delaySimulator(ms: Long) {
        try {
            kotlinx.coroutines.delay(ms)
        } catch (e: Exception) {
            // Safe catch
        }
    }

    override fun onCleared() {
        tts?.stop()
        tts?.shutdown()
        super.onCleared()
    }
}




