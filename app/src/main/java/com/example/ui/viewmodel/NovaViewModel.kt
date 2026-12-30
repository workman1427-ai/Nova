package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.control.AndroidControlManager
import com.example.core.NovaPreferences
import com.example.core.NovaSettings
import com.example.data.model.AvatarEmotion
import com.example.data.model.MemoryCategory
import com.example.data.model.MessageRole
import com.example.data.model.NovaAuditLog
import com.example.data.model.NovaConversation
import com.example.data.model.NovaImprovementProposal
import com.example.data.model.NovaMemory
import com.example.data.model.NovaMessage
import com.example.data.model.NovaStudioProject
import com.example.data.model.NovaTask
import com.example.data.model.NovaTaskStatus
import com.example.data.model.NovaToolConnection
import com.example.data.model.ProposalStatus
import com.example.data.model.VideoFormat
import com.example.data.providers.AiChatProvider
import com.example.data.providers.ProviderKeys
import com.example.data.providers.ThirdPartyProviders
import com.example.data.providers.WebSearchResult
import com.example.data.repository.NovaAiRepository
import com.example.data.repository.NovaFirestoreRepository
import com.example.voice.NovaVoiceEngine
import com.example.voice.VoiceStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "NovaViewModel"

data class BrowserTab(
    val id: String,
    val title: String,
    val url: String,
    val workspace: String = "Research"
)

data class PendingDeviceAction(
    val title: String,
    val description: String,
    val category: String,
    val execute: () -> Result<String>
)

sealed interface StreamState {
    data object Idle : StreamState
    data object Thinking : StreamState
    data class Streaming(val text: String) : StreamState
    data class Error(val message: String) : StreamState
}

@OptIn(ExperimentalCoroutinesApi::class)
class NovaViewModel(
    val uid: String,
    private val displayName: String,
    private val repo: NovaFirestoreRepository,
    private val aiRepo: NovaAiRepository,
    val preferences: NovaPreferences,
    val voiceEngine: NovaVoiceEngine,
    val controlManager: AndroidControlManager,
    private val providers: ThirdPartyProviders = ThirdPartyProviders(),
) : ViewModel() {

    val userFirstName: String = displayName.substringBefore(" ").ifBlank { "Friend" }

    val settings: StateFlow<NovaSettings> = preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NovaSettings())

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _avatarEmotion = MutableStateFlow(AvatarEmotion.SMILING)
    val avatarEmotion: StateFlow<AvatarEmotion> = _avatarEmotion.asStateFlow()

    private val _chatStreamState = MutableStateFlow<StreamState>(StreamState.Idle)
    val chatStreamState: StateFlow<StreamState> = _chatStreamState.asStateFlow()

    private val _voiceOverlayOpen = MutableStateFlow(false)
    val voiceOverlayOpen: StateFlow<Boolean> = _voiceOverlayOpen.asStateFlow()

    private val _voiceLastReply = MutableStateFlow("")
    val voiceLastReply: StateFlow<String> = _voiceLastReply.asStateFlow()

    private val _browserTabs = MutableStateFlow(
        listOf(
            BrowserTab("tab_1", "Google Search", "https://www.google.com", "Research"),
            BrowserTab("tab_2", "YouTube", "https://m.youtube.com", "Media"),
        )
    )
    val browserTabs: StateFlow<List<BrowserTab>> = _browserTabs.asStateFlow()

    private val _activeTabId = MutableStateFlow("tab_1")
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _browserSummaryState = MutableStateFlow<StreamState>(StreamState.Idle)
    val browserSummaryState: StateFlow<StreamState> = _browserSummaryState.asStateFlow()

    private val _browserHistory = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val browserHistory: StateFlow<List<Pair<String, String>>> = _browserHistory.asStateFlow()

    private val _webSearchResults = MutableStateFlow<List<WebSearchResult>>(emptyList())
    val webSearchResults: StateFlow<List<WebSearchResult>> = _webSearchResults.asStateFlow()

    private val _webSearchBusy = MutableStateFlow(false)
    val webSearchBusy: StateFlow<Boolean> = _webSearchBusy.asStateFlow()

    private val _webSearchError = MutableStateFlow<String?>(null)
    val webSearchError: StateFlow<String?> = _webSearchError.asStateFlow()

    private val _writingStreamState = MutableStateFlow<StreamState>(StreamState.Idle)
    val writingStreamState: StateFlow<StreamState> = _writingStreamState.asStateFlow()

    private val _videoGenBusy = MutableStateFlow(false)
    val videoGenBusy: StateFlow<Boolean> = _videoGenBusy.asStateFlow()

    private val _taskGenBusy = MutableStateFlow(false)
    val taskGenBusy: StateFlow<Boolean> = _taskGenBusy.asStateFlow()

    private val _proposalGenBusy = MutableStateFlow(false)
    val proposalGenBusy: StateFlow<Boolean> = _proposalGenBusy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingDeviceAction?>(null)
    val pendingAction: StateFlow<PendingDeviceAction?> = _pendingAction.asStateFlow()

    private val _activeError = MutableStateFlow<String?>(null)
    val activeError: StateFlow<String?> = _activeError.asStateFlow()

    // --- Firestore Realtime Streams (Two-Tier Unwrapping) ---

    private fun <T> safeFlow(
        source: kotlinx.coroutines.flow.Flow<List<T>>,
        fallbackLabel: String
    ): StateFlow<List<T>> = source
        .map { it }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.e(VM_TAG, "$fallbackLabel stream error", fsErr ?: error)
            _activeError.value = fsErr?.message ?: "Unable to sync $fallbackLabel."
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val conversations: StateFlow<List<NovaConversation>> =
        safeFlow(repo.observeConversations(), "conversations")

    val messages: StateFlow<List<NovaMessage>> = _selectedConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repo.observeMessages(convId)
        }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.e(VM_TAG, "messages stream error", fsErr ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val memories: StateFlow<List<NovaMemory>> =
        safeFlow(repo.observeMemories(), "memories")

    val tasks: StateFlow<List<NovaTask>> =
        safeFlow(repo.observeTasks(), "tasks")

    val studioProjects: StateFlow<List<NovaStudioProject>> =
        safeFlow(repo.observeStudioProjects(), "studio projects")

    val tools: StateFlow<List<NovaToolConnection>> =
        safeFlow(repo.observeTools(), "tools")

    val auditLogs: StateFlow<List<NovaAuditLog>> =
        safeFlow(repo.observeAuditLogs(), "audit logs")

    val proposals: StateFlow<List<NovaImprovementProposal>> =
        safeFlow(repo.observeProposals(), "proposals")

    val voiceStatus: StateFlow<VoiceStatus> = voiceEngine.status
    val voiceAmplitude: StateFlow<Float> = voiceEngine.amplitude
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val voiceError: StateFlow<String?> = voiceEngine.errorMessage

    init {
        viewModelScope.launch {
            repo.seedDefaultToolsIfEmpty()
        }
        viewModelScope.launch {
            conversations.collect { list ->
                if (_selectedConversationId.value == null && list.isNotEmpty()) {
                    _selectedConversationId.value = list.first().id
                }
            }
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearError() {
        _activeError.value = null
    }

    fun openVoiceOverlay() {
        _voiceOverlayOpen.value = true
    }

    fun closeVoiceOverlay() {
        voiceEngine.stopListening()
        _voiceOverlayOpen.value = false
    }

    fun selectConversation(convId: String) {
        _selectedConversationId.value = convId
        _chatStreamState.value = StreamState.Idle
    }

    fun startNewConversation(initialTitle: String = "New Conversation") {
        viewModelScope.launch {
            val res = repo.createConversation(initialTitle, settings.value.languageCode, "")
            res.onSuccess { newId ->
                _selectedConversationId.value = newId
                _chatStreamState.value = StreamState.Idle
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to create conversation.")
            }
        }
    }

    fun deleteConversation(convId: String) {
        viewModelScope.launch {
            repo.deleteConversation(convId).onSuccess {
                if (_selectedConversationId.value == convId) {
                    _selectedConversationId.value = conversations.value.firstOrNull { it.id != convId }?.id
                }
                showMessage("Conversation deleted.")
            }
        }
    }

    fun sendChatMessage(
        text: String,
        fromVoice: Boolean = false,
        autoSpeakOverride: Boolean? = null
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (_chatStreamState.value is StreamState.Thinking || _chatStreamState.value is StreamState.Streaming) {
            voiceEngine.stopSpeaking()
        }

        viewModelScope.launch {
            _avatarEmotion.value = AvatarEmotion.THINKING
            _chatStreamState.value = StreamState.Thinking

            val detectedLang = if (settings.value.languageCode == "auto") {
                aiRepo.detectLanguageCode(trimmed)
            } else settings.value.languageCode

            val convId = _selectedConversationId.value ?: run {
                val created = repo.createConversation(
                    title = trimmed.take(48),
                    languageCode = detectedLang,
                    initialPreview = trimmed
                )
                created.getOrNull()?.also { _selectedConversationId.value = it }
            }

            if (convId == null) {
                _chatStreamState.value = StreamState.Error("Could not initialize conversation in Firestore.")
                _avatarEmotion.value = AvatarEmotion.EMPATHETIC
                return@launch
            }

            val historySnapshot = messages.value
            val isFirstTurn = historySnapshot.isEmpty()

            repo.addMessage(
                conversationId = convId,
                role = MessageRole.USER,
                text = trimmed,
                emotion = AvatarEmotion.LISTENING,
                languageCode = detectedLang,
                updateTitleIfNeeded = if (isFirstTurn) trimmed.take(48) else null
            )

            try {
                val selectedProvider = AiChatProvider.fromId(settings.value.aiProvider)
                val finalReply = if (selectedProvider != AiChatProvider.GEMINI) {
                    if (!ProviderKeys.isConfigured(selectedProvider)) {
                        _chatStreamState.value = StreamState.Error(
                            "${selectedProvider.displayName} API key is not configured. Add ${selectedProvider.envVarName} in the Secrets panel in AI Studio, or switch back to Gemini in Hub → Privacy."
                        )
                        _avatarEmotion.value = AvatarEmotion.EMPATHETIC
                        return@launch
                    }
                    val memoryNotes = memories.value.take(8).joinToString("\n") { "- ${it.title}: ${it.content.take(120)}" }
                    val langNote = when (settings.value.languageCode) {
                        "ur" -> "Respond naturally in Urdu (Nastaliq script) unless the user asks otherwise."
                        "hi" -> "Respond naturally in Hindi (Devanagari script) unless the user asks otherwise."
                        "en" -> "Respond naturally in English."
                        else -> "Match the user's language naturally (supports English, Urdu, Hindi, and others)."
                    }
                    val systemPrompt = buildString {
                        append("You are NOVA, an empathetic, intelligent, human-like personal AI assistant. ")
                        append(langNote)
                        if (memoryNotes.isNotBlank()) {
                            append("\nUser memory context:\n$memoryNotes")
                        }
                    }
                    val mappedHistory = historySnapshot.map { msg ->
                        val role = if (msg.role == MessageRole.USER.name) "user" else "assistant"
                        role to msg.text
                    }
                    val reply = providers.chatWithProvider(
                        provider = selectedProvider,
                        history = mappedHistory,
                        userPrompt = trimmed,
                        systemPrompt = systemPrompt
                    )
                    _chatStreamState.value = StreamState.Streaming(reply)
                    _voiceLastReply.value = reply
                    reply
                } else {
                    aiRepo.streamChatReply(
                        historyMessages = historySnapshot,
                        userPrompt = trimmed,
                        memories = memories.value,
                        preferredLanguage = settings.value.languageCode,
                        onChunk = { accumulated ->
                            _chatStreamState.value = StreamState.Streaming(accumulated)
                            _voiceLastReply.value = accumulated
                            _avatarEmotion.value = AvatarEmotion.SPEAKING
                        }
                    )
                }

                if (finalReply.isNotBlank()) {
                    val replyLang = if (settings.value.languageCode == "auto") {
                        aiRepo.detectLanguageCode(finalReply)
                    } else settings.value.languageCode
                    val inferredEmotion = aiRepo.inferEmotion(finalReply)
                    _avatarEmotion.value = inferredEmotion
                    _voiceLastReply.value = finalReply
                    _chatStreamState.value = StreamState.Idle

                    repo.addMessage(
                        conversationId = convId,
                        role = MessageRole.ASSISTANT,
                        text = finalReply,
                        emotion = inferredEmotion,
                        languageCode = replyLang
                    )

                    val shouldSpeak = autoSpeakOverride ?: (fromVoice || settings.value.autoSpeakReplies)
                    if (shouldSpeak) {
                        speakText(finalReply, replyLang) {
                            if (fromVoice && settings.value.continuousVoiceMode && _voiceOverlayOpen.value) {
                                startVoiceInput()
                            }
                        }
                    }

                    // Opportunistically extract durable memory from substantive user messages
                    if (trimmed.length >= 24 && listOf("remember", "prefer", "my name", "i am", "i work", "project", "always", "favorite", "یاद", "میرا").any {
                            it in trimmed.lowercase()
                        }
                    ) {
                        launch {
                            try {
                                val extracted = aiRepo.extractMemoryFromText(trimmed)
                                if (extracted.shouldSave) {
                                    repo.addMemory(
                                        category = extracted.category,
                                        title = extracted.title,
                                        content = extracted.content,
                                        pinned = false,
                                        source = "AUTO_CHAT"
                                    )
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                            }
                        }
                    }
                } else {
                    _chatStreamState.value = StreamState.Error("NOVA returned an empty response. Please try again.")
                    _avatarEmotion.value = AvatarEmotion.NEUTRAL
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Chat timed out", e)
                _chatStreamState.value = StreamState.Error("Response timed out. Please retry.")
                _avatarEmotion.value = AvatarEmotion.EMPATHETIC
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Chat generation failed", e)
                _chatStreamState.value = StreamState.Error(e.localizedMessage ?: "AI response failed.")
                _avatarEmotion.value = AvatarEmotion.EMPATHETIC
            }
        }
    }

    fun analyzePhoto(bitmap: Bitmap, prompt: String) {
        viewModelScope.launch {
            _avatarEmotion.value = AvatarEmotion.FOCUSED
            _chatStreamState.value = StreamState.Thinking
            val question = prompt.ifBlank { "Analyze this image clearly and tell me what you notice." }

            val convId = _selectedConversationId.value ?: repo.createConversation(
                title = "Image Analysis",
                languageCode = settings.value.languageCode,
                initialPreview = question
            ).getOrNull()?.also { _selectedConversationId.value = it } ?: return@launch

            repo.addMessage(
                conversationId = convId,
                role = MessageRole.USER,
                text = "[Image attached] $question",
                emotion = AvatarEmotion.FOCUSED,
                languageCode = settings.value.languageCode
            )

            try {
                val reply = aiRepo.analyzeImageMultimodal(
                    bitmap = bitmap,
                    prompt = question,
                    memories = memories.value,
                    preferredLanguage = settings.value.languageCode,
                    onChunk = { accumulated ->
                        _chatStreamState.value = StreamState.Streaming(accumulated)
                    }
                )
                if (reply.isNotBlank()) {
                    _chatStreamState.value = StreamState.Idle
                    _avatarEmotion.value = AvatarEmotion.SMILING
                    repo.addMessage(
                        conversationId = convId,
                        role = MessageRole.ASSISTANT,
                        text = reply,
                        emotion = AvatarEmotion.SMILING,
                        languageCode = aiRepo.detectLanguageCode(reply)
                    )
                    repo.logAudit("VISION", "Multimodal Image Analysis", "COMPLETED", question.take(120))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Image analysis failed", e)
                _chatStreamState.value = StreamState.Error(e.localizedMessage ?: "Image analysis failed.")
            }
        }
    }

    // --- Voice Controls ---

    fun startVoiceInput() {
        _avatarEmotion.value = AvatarEmotion.LISTENING
        voiceEngine.startListening(settings.value.languageCode) { finalText ->
            sendChatMessage(finalText, fromVoice = true, autoSpeakOverride = true)
        }
    }

    fun stopVoiceInput() {
        voiceEngine.stopListening()
        _avatarEmotion.value = AvatarEmotion.NEUTRAL
    }

    fun speakText(text: String, languageCode: String? = null, onFinished: (() -> Unit)? = null) {
        val lang = languageCode ?: aiRepo.detectLanguageCode(text)
        _avatarEmotion.value = AvatarEmotion.SPEAKING
        voiceEngine.speak(
            text = text,
            languageCode = lang,
            speed = settings.value.voiceSpeed,
            pitch = settings.value.voicePitch,
            useElevenLabs = settings.value.useElevenLabsVoice,
            onFinished = {
                _avatarEmotion.value = AvatarEmotion.SMILING
                onFinished?.invoke()
            }
        )
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
        _avatarEmotion.value = AvatarEmotion.NEUTRAL
    }

    // --- Memory ---

    fun saveMemory(
        category: MemoryCategory,
        title: String,
        content: String,
        pinned: Boolean = false,
        source: String = "USER"
    ) {
        viewModelScope.launch {
            repo.addMemory(category, title, content, pinned, source)
                .onSuccess {
                    showMessage("Saved to persistent memory.")
                    repo.logAudit("MEMORY", "Save Memory: ${title.take(40)}", "SAVED", category.label)
                }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save memory.") }
        }
    }

    fun toggleMemoryPin(memoryId: String, pinned: Boolean) {
        viewModelScope.launch { repo.toggleMemoryPin(memoryId, pinned) }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repo.deleteMemory(memoryId).onSuccess {
                showMessage("Memory removed.")
                repo.logAudit("MEMORY", "Delete Memory", "DELETED", memoryId)
            }
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repo.deleteAllMemories().onSuccess {
                showMessage("All memories cleared.")
                repo.logAudit("PRIVACY", "Purge All Memories", "COMPLETED", "User requested wipe")
            }
        }
    }

    // --- Browser ---

    fun addBrowserTab(url: String, workspace: String = "Research") {
        val id = "tab_${System.currentTimeMillis()}"
        val tab = BrowserTab(id = id, title = url.removePrefix("https://").take(22), url = url, workspace = workspace)
        _browserTabs.value = _browserTabs.value + tab
        _activeTabId.value = id
    }

    fun selectBrowserTab(tabId: String) {
        _activeTabId.value = tabId
    }

    fun closeBrowserTab(tabId: String) {
        if (_browserTabs.value.size <= 1) return
        val remaining = _browserTabs.value.filterNot { it.id == tabId }
        _browserTabs.value = remaining
        if (_activeTabId.value == tabId) {
            _activeTabId.value = remaining.last().id
        }
    }

    fun updateActiveTab(url: String, title: String) {
        _browserTabs.value = _browserTabs.value.map { tab ->
            if (tab.id == _activeTabId.value) tab.copy(url = url, title = title.ifBlank { tab.title })
            else tab
        }
        val entry = title.ifBlank { url } to url
        if (_browserHistory.value.firstOrNull()?.second != url) {
            _browserHistory.value = (listOf(entry) + _browserHistory.value).take(30)
        }
    }

    fun summarizePage(url: String, title: String, pageText: String) {
        viewModelScope.launch {
            _browserSummaryState.value = StreamState.Thinking
            try {
                val summary = aiRepo.summarizeWebPage(
                    url = url,
                    title = title,
                    pageText = pageText.ifBlank { "No readable text extracted from $url." },
                    preferredLanguage = settings.value.languageCode,
                    onChunk = { accumulated ->
                        _browserSummaryState.value = StreamState.Streaming(accumulated)
                    }
                )
                if (summary.isNotBlank()) {
                    _browserSummaryState.value = StreamState.Streaming(summary)
                    repo.logAudit("BROWSER", "AI Summarize Page", "COMPLETED", url.take(120))
                } else {
                    _browserSummaryState.value = StreamState.Error("No summary generated.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _browserSummaryState.value = StreamState.Error(e.localizedMessage ?: "Failed to summarize page.")
            }
        }
    }

    fun clearBrowserSummary() {
        _browserSummaryState.value = StreamState.Idle
    }

    fun runWebSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _webSearchError.value = "Enter a search query first."
            return
        }
        if (!ProviderKeys.isSearchApiConfigured) {
            _webSearchError.value = "Add SEARCH_API_KEY in the Secrets panel in AI Studio to enable live Google search."
            _webSearchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            _webSearchBusy.value = true
            _webSearchError.value = null
            try {
                val results = providers.searchWeb(trimmed)
                _webSearchResults.value = results
                if (results.isEmpty()) {
                    _webSearchError.value = "No web results found for \"$trimmed\"."
                }
                repo.logAudit("BROWSER", "SearchAPI Web Search", "COMPLETED", trimmed.take(100))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _webSearchError.value = e.localizedMessage ?: "Web search failed."
            } finally {
                _webSearchBusy.value = false
            }
        }
    }

    fun clearWebSearch() {
        _webSearchError.value = null
        _webSearchResults.value = emptyList()
    }

    // --- Video Studio & Writing Studio ---

    fun generateVideoBlueprint(
        prompt: String,
        format: VideoFormat,
        resolution: String,
        voiceStyle: String
    ) {
        if (prompt.isBlank()) {
            showMessage("Enter a video topic or story prompt first.")
            return
        }
        viewModelScope.launch {
            _videoGenBusy.value = true
            try {
                val blueprint = aiRepo.generateVideoBlueprint(prompt, format, resolution, voiceStyle)
                repo.saveStudioProject(
                    title = blueprint.title,
                    prompt = prompt,
                    format = format,
                    resolution = resolution,
                    voiceStyle = voiceStyle,
                    script = blueprint.script,
                    scenes = blueprint.scenes,
                    subtitles = blueprint.subtitles,
                    musicCue = blueprint.musicCue,
                    thumbnailPrompt = blueprint.thumbnailPrompt,
                    description = blueprint.description
                ).onSuccess {
                    showMessage("Video blueprint generated & saved!")
                    repo.logAudit("STUDIO", "Generate Video Blueprint", "CREATED", blueprint.title)
                }.onFailure {
                    showMessage(it.localizedMessage ?: "Failed to save video blueprint.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Video generation failed", e)
                showMessage(e.localizedMessage ?: "Video blueprint generation failed.")
            } finally {
                _videoGenBusy.value = false
            }
        }
    }

    fun deleteStudioProject(projectId: String) {
        viewModelScope.launch {
            repo.deleteStudioProject(projectId).onSuccess { showMessage("Studio project deleted.") }
        }
    }

    fun runWritingAssistant(mode: String, inputText: String, targetLang: String) {
        if (inputText.isBlank()) {
            showMessage("Enter text or a prompt first.")
            return
        }
        viewModelScope.launch {
            _writingStreamState.value = StreamState.Thinking
            try {
                val result = aiRepo.assistWriting(mode, inputText, targetLang) { accumulated ->
                    _writingStreamState.value = StreamState.Streaming(accumulated)
                }
                if (result.isBlank()) {
                    _writingStreamState.value = StreamState.Error("No text returned.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _writingStreamState.value = StreamState.Error(e.localizedMessage ?: "Writing assistant failed.")
            }
        }
    }

    // --- Autonomous Tasks ---

    fun planTask(goal: String) {
        if (goal.isBlank()) {
            showMessage("Describe the task you want NOVA to plan.")
            return
        }
        viewModelScope.launch {
            _taskGenBusy.value = true
            try {
                val planned = aiRepo.planAutonomousTask(goal)
                repo.addTask(
                    title = planned.title,
                    goal = goal,
                    agentRole = planned.agentRole,
                    steps = planned.steps,
                    requiresApproval = planned.requiresApproval,
                    outputSummary = planned.outputSummary
                ).onSuccess {
                    showMessage("Task plan created: ${planned.title}")
                    repo.logAudit("TASK", "Plan Autonomous Task", "CREATED", planned.title)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Failed to generate task plan.")
            } finally {
                _taskGenBusy.value = false
            }
        }
    }

    fun advanceTask(task: NovaTask, nextCompleted: Long) {
        viewModelScope.launch {
            val total = task.steps.size.toLong().coerceAtLeast(1L)
            val clamped = nextCompleted.coerceIn(0L, total)
            val newStatus = when {
                clamped >= total -> NovaTaskStatus.COMPLETED
                clamped > 0L -> NovaTaskStatus.RUNNING
                else -> NovaTaskStatus.PENDING
            }
            repo.updateTaskProgress(task.id, clamped, newStatus)
        }
    }

    fun approveTask(task: NovaTask) {
        viewModelScope.launch {
            repo.updateTaskProgress(
                task.id,
                task.completedSteps,
                NovaTaskStatus.RUNNING,
                outputSummary = "${task.outputSummary}\n\n[User approved execution]"
            ).onSuccess {
                repo.logAudit("TASK", "Approve Task: ${task.title}", "APPROVED", task.agentRole)
                showMessage("Task approved & running.")
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repo.deleteTask(taskId).onSuccess { showMessage("Task removed.") }
        }
    }

    // --- Tool Integrations ---

    fun toggleTool(tool: NovaToolConnection, enabled: Boolean) {
        viewModelScope.launch {
            val newLabel = when {
                !enabled -> "Paused"
                tool.toolKey in listOf("gmail", "drive", "youtube", "github") -> "OAuth Required"
                tool.toolKey == "custom_api" -> "Configurable"
                else -> "Active"
            }
            repo.toggleTool(tool.id, enabled, newLabel)
            repo.logAudit("INTEGRATION", "Toggle ${tool.displayName}", if (enabled) "ENABLED" else "PAUSED", newLabel)
        }
    }

    // --- Controlled Self-Development Engine ---

    fun generateProposal(moduleName: String, observation: String) {
        if (observation.isBlank()) {
            showMessage("Describe an optimization goal or bug observation.")
            return
        }
        viewModelScope.launch {
            _proposalGenBusy.value = true
            try {
                val draft = aiRepo.generateImprovementProposal(moduleName, observation)
                repo.addProposal(
                    module = draft.module,
                    title = draft.title,
                    finding = draft.finding,
                    recommendation = draft.recommendation,
                    riskLevel = draft.riskLevel
                ).onSuccess {
                    showMessage("Proposal ready for review.")
                    repo.logAudit("SELF_DEV", "Generate Proposal: ${draft.title}", "PENDING_REVIEW", draft.riskLevel)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "Failed to generate proposal.")
            } finally {
                _proposalGenBusy.value = false
            }
        }
    }

    fun decideProposal(proposal: NovaImprovementProposal, approved: Boolean) {
        viewModelScope.launch {
            val status = if (approved) ProposalStatus.APPROVED else ProposalStatus.REJECTED
            repo.decideProposal(proposal.id, status).onSuccess {
                showMessage("Proposal ${status.label}.")
                repo.logAudit("SELF_DEV", "Proposal Decision: ${proposal.title}", status.name, proposal.module)
            }
        }
    }

    // --- Authorized Android Mobile Controls ---

    fun requestDeviceAction(
        title: String,
        description: String,
        category: String = "ANDROID_CONTROL",
        execute: () -> Result<String>
    ) {
        if (settings.value.requireActionApproval) {
            _pendingAction.value = PendingDeviceAction(title, description, category, execute)
        } else {
            runConfirmedAction(PendingDeviceAction(title, description, category, execute))
        }
    }

    fun confirmPendingAction() {
        val action = _pendingAction.value ?: return
        _pendingAction.value = null
        runConfirmedAction(action)
    }

    fun dismissPendingAction() {
        val action = _pendingAction.value
        _pendingAction.value = null
        if (action != null) {
            viewModelScope.launch {
                repo.logAudit(action.category, action.title, "DECLINED", action.description)
            }
        }
    }

    private fun runConfirmedAction(action: PendingDeviceAction) {
        val result = action.execute()
        viewModelScope.launch {
            result.onSuccess { info ->
                showMessage(info)
                repo.logAudit(action.category, action.title, "EXECUTED", info)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Action could not be executed."
                showMessage(msg)
                repo.logAudit(action.category, action.title, "FAILED", msg)
            }
        }
    }

    // --- Settings updaters ---

    fun updateLanguage(code: String) { viewModelScope.launch { preferences.setLanguage(code) } }
    fun updateVoiceSpeed(speed: Float) { viewModelScope.launch { preferences.setVoiceSpeed(speed) } }
    fun updateVoicePitch(pitch: Float) { viewModelScope.launch { preferences.setVoicePitch(pitch) } }
    fun updateAutoSpeak(enabled: Boolean) { viewModelScope.launch { preferences.setAutoSpeak(enabled) } }
    fun updateContinuousVoice(enabled: Boolean) { viewModelScope.launch { preferences.setContinuousVoice(enabled) } }
    fun updateRequireApproval(enabled: Boolean) { viewModelScope.launch { preferences.setRequireApproval(enabled) } }
    fun updateSafeBrowsing(enabled: Boolean) { viewModelScope.launch { preferences.setSafeBrowsing(enabled) } }
    fun updateVoiceVisualMode(mode: String) { viewModelScope.launch { preferences.setVoiceVisualMode(mode) } }
    fun updateAiProvider(provider: String) { viewModelScope.launch { preferences.setAiProvider(provider) } }
    fun updateUseElevenLabsVoice(enabled: Boolean) { viewModelScope.launch { preferences.setUseElevenLabsVoice(enabled) } }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
