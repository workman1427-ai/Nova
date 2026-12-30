package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NovaFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before accessing NOVA cloud memory.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeUserCollection(
        collectionName: String,
        clazz: Class<T>,
        orderByField: String = "createdAt",
        descending: Boolean = true,
        limitCount: Long = 100L,
        subPathOverride: String? = null,
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val fullPath = subPathOverride ?: "users/$uid/$collectionName"
        val colRef = if (subPathOverride != null) {
            db.collection(subPathOverride)
        } else {
            userDoc(uid).collection(collectionName)
        }
        emitAll(
            colRef
                .orderBy(
                    orderByField,
                    if (descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING
                )
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val loggable = firestoreError ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(loggable, OperationType.LIST, fullPath)
                    }
                    throw error
                }
        )
    }

    // --- Conversations & Messages ---

    fun observeConversations(): Flow<List<NovaConversation>> =
        observeUserCollection(
            collectionName = "conversations",
            clazz = NovaConversation::class.java,
            orderByField = "updatedAt",
            descending = true,
            limitCount = 40L
        )

    fun observeMessages(conversationId: String): Flow<List<NovaMessage>> = flow {
        val uid = requireUserId()
        if (conversationId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            observeUserCollection(
                collectionName = "messages",
                clazz = NovaMessage::class.java,
                orderByField = "createdAt",
                descending = false,
                limitCount = 200L,
                subPathOverride = "users/$uid/conversations/$conversationId/messages"
            )
        )
    }

    suspend fun createConversation(
        title: String,
        languageCode: String = "en",
        initialPreview: String = ""
    ): Result<String> {
        var path = "users/unauthenticated/conversations"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("conversations").document()
            path = ref.path
            val safeTitle = title.trim().ifBlank { "New Conversation" }.take(150)
            val safeLang = languageCode.trim().ifBlank { "en" }.take(12)
            val safePreview = initialPreview.trim().take(380)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "languageCode" to safeLang,
                    "lastPreview" to safePreview,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        conversationId: String,
        role: MessageRole,
        text: String,
        emotion: AvatarEmotion = AvatarEmotion.NEUTRAL,
        languageCode: String = "en",
        updateTitleIfNeeded: String? = null,
    ): Result<String> {
        var path = "users/unauthenticated/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank()) { "Conversation ID cannot be blank" }
            val safeText = text.trim().take(15500)
            require(safeText.isNotEmpty()) { "Message text cannot be empty" }
            val safeLang = languageCode.trim().ifBlank { "en" }.take(12)
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            path = msgRef.path
            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to role.name,
                    "text" to safeText,
                    "emotion" to emotion.name,
                    "languageCode" to safeLang,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val convUpdate = mutableMapOf<String, Any>(
                "lastPreview" to safeText.replace("\n", " ").take(380),
                "languageCode" to safeLang,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!updateTitleIfNeeded.isNullOrBlank()) {
                convUpdate["title"] = updateTitleIfNeeded.trim().take(150)
            }
            convRef.update(convUpdate).await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/unauthenticated/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("conversations").document(conversationId)
            path = ref.path
            val messages = ref.collection("messages").limit(200).get().await()
            for (doc in messages.documents) {
                doc.reference.delete().await()
            }
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Persistent Memory ---

    fun observeMemories(): Flow<List<NovaMemory>> =
        observeUserCollection(
            collectionName = "memories",
            clazz = NovaMemory::class.java,
            orderByField = "updatedAt",
            descending = true,
            limitCount = 150L
        )

    suspend fun addMemory(
        category: MemoryCategory,
        title: String,
        content: String,
        pinned: Boolean = false,
        source: String = "USER"
    ): Result<String> {
        var path = "users/unauthenticated/memories"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(155)
            val safeContent = content.trim().take(3900)
            require(safeTitle.isNotEmpty() && safeContent.isNotEmpty()) {
                "Memory title and content are required."
            }
            val ref = userDoc(uid).collection("memories").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "category" to category.name,
                    "title" to safeTitle,
                    "content" to safeContent,
                    "pinned" to pinned,
                    "source" to source.trim().ifBlank { "USER" }.take(55),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryPin(memoryId: String, pinned: Boolean): Result<Unit> {
        var path = "users/unauthenticated/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/unauthenticated/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllMemories(): Result<Unit> {
        var path = "users/unauthenticated/memories"
        return try {
            val uid = requireUserId()
            path = "users/$uid/memories"
            val docs = userDoc(uid).collection("memories").limit(200).get().await()
            docs.documents.forEach { it.reference.delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Autonomous Tasks ---

    fun observeTasks(): Flow<List<NovaTask>> =
        observeUserCollection(
            collectionName = "tasks",
            clazz = NovaTask::class.java,
            orderByField = "updatedAt",
            descending = true,
            limitCount = 80L
        )

    suspend fun addTask(
        title: String,
        goal: String,
        agentRole: String,
        steps: List<String>,
        requiresApproval: Boolean,
        outputSummary: String,
        status: NovaTaskStatus = if (requiresApproval) NovaTaskStatus.AWAITING_APPROVAL else NovaTaskStatus.PENDING
    ): Result<String> {
        var path = "users/unauthenticated/tasks"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document()
            path = ref.path
            val safeSteps = steps.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(20)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "Autonomous Task" }.take(175),
                    "goal" to goal.trim().ifBlank { title }.take(980),
                    "agentRole" to agentRole.trim().ifBlank { "General Orchestrator" }.take(95),
                    "status" to status.name,
                    "steps" to safeSteps,
                    "completedSteps" to 0L,
                    "requiresApproval" to requiresApproval,
                    "outputSummary" to outputSummary.trim().take(3900),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTaskProgress(
        taskId: String,
        completedSteps: Long,
        status: NovaTaskStatus,
        outputSummary: String? = null
    ): Result<Unit> {
        var path = "users/unauthenticated/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(taskId)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "completedSteps" to completedSteps.coerceIn(0L, 20L),
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (outputSummary != null) {
                updates["outputSummary"] = outputSummary.trim().take(3900)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var path = "users/unauthenticated/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(taskId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Studio Projects ---

    fun observeStudioProjects(): Flow<List<NovaStudioProject>> =
        observeUserCollection(
            collectionName = "studioProjects",
            clazz = NovaStudioProject::class.java,
            orderByField = "updatedAt",
            descending = true,
            limitCount = 50L
        )

    suspend fun saveStudioProject(
        title: String,
        prompt: String,
        format: VideoFormat,
        resolution: String,
        voiceStyle: String,
        script: String,
        scenes: List<String>,
        subtitles: String,
        musicCue: String,
        thumbnailPrompt: String,
        description: String,
    ): Result<String> {
        var path = "users/unauthenticated/studioProjects"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("studioProjects").document()
            path = ref.path
            val safeRes = if (resolution in listOf("720p", "1080p", "4K")) resolution else "1080p"
            val safeScenes = scenes.map { it.trim().take(350) }.filter { it.isNotEmpty() }.take(20)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "Video Blueprint" }.take(195),
                    "prompt" to prompt.trim().ifBlank { title }.take(1950),
                    "format" to format.name,
                    "resolution" to safeRes,
                    "voiceStyle" to voiceStyle.trim().ifBlank { "Natural Female" }.take(75),
                    "script" to script.trim().take(15500),
                    "scenes" to safeScenes,
                    "subtitles" to subtitles.trim().take(7800),
                    "musicCue" to musicCue.trim().take(480),
                    "thumbnailPrompt" to thumbnailPrompt.trim().take(980),
                    "description" to description.trim().take(1950),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudioProject(projectId: String): Result<Unit> {
        var path = "users/unauthenticated/studioProjects/$projectId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("studioProjects").document(projectId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Tool Integrations ---

    fun observeTools(): Flow<List<NovaToolConnection>> =
        observeUserCollection(
            collectionName = "tools",
            clazz = NovaToolConnection::class.java,
            orderByField = "displayName",
            descending = false,
            limitCount = 40L
        )

    suspend fun seedDefaultToolsIfEmpty(): Result<Unit> {
        var path = "users/unauthenticated/tools"
        return try {
            val uid = requireUserId()
            path = "users/$uid/tools"
            val existing = userDoc(uid).collection("tools").limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)

            val defaults = listOf(
                Triple("android_control", "Android Mobile Control", "Device") to ("Active (Approval Gate)" to "System intents: Apps, Settings, Calendar, Alarms, Share"),
                Triple("browser_agent", "Universal Browser Agent", "Automation") to ("Active (Sandboxed)" to "Built-in WebView with AI summarization & link scan"),
                Triple("speech_engine", "Voice STT & Neural TTS", "Voice") to ("Active (On-Device)" to "Android SpeechRecognizer + multilingual TextToSpeech"),
                Triple("video_studio", "AI Video Blueprint Studio", "Creative") to ("Active (Script/SRT)" to "Connect Runway/Veo provider backend for MP4 render"),
                Triple("gmail", "Gmail", "Google Workspace") to ("OAuth Required" to "Requires Google OAuth consent to read/draft emails"),
                Triple("drive", "Google Drive", "Google Workspace") to ("OAuth Required" to "Requires Drive scope for cloud document sync"),
                Triple("calendar", "Google Calendar", "Google Workspace") to ("Intent Ready" to "Creates events directly via Android Calendar intent"),
                Triple("youtube", "YouTube Studio", "Google Workspace") to ("OAuth Required" to "Prepares metadata & scripts locally; OAuth for upload"),
                Triple("github", "GitHub", "Developer") to ("Token Required" to "Connect OAuth app for repository automation"),
                Triple("custom_api", "Custom Webhook / API", "Extensibility") to ("Configurable" to "Bring your own HTTPS endpoint via secure backend"),
            )
            for ((meta, status) in defaults) {
                val (key, name, cat) = meta
                val (label, note) = status
                val docRef = userDoc(uid).collection("tools").document("tool_$key")
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "toolKey" to key,
                        "displayName" to name,
                        "category" to cat,
                        "enabled" to (label.startsWith("Active") || label.startsWith("Intent")),
                        "statusLabel" to label,
                        "endpointNote" to note,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTool(toolId: String, enabled: Boolean, statusLabel: String): Result<Unit> {
        var path = "users/unauthenticated/tools/$toolId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tools").document(toolId)
            path = ref.path
            ref.update(
                mapOf(
                    "enabled" to enabled,
                    "statusLabel" to statusLabel.trim().take(78),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Audit Logs ---

    fun observeAuditLogs(): Flow<List<NovaAuditLog>> =
        observeUserCollection(
            collectionName = "auditLogs",
            clazz = NovaAuditLog::class.java,
            orderByField = "createdAt",
            descending = true,
            limitCount = 100L
        )

    suspend fun logAudit(
        category: String,
        action: String,
        outcome: String,
        detail: String
    ): Result<Unit> {
        var path = "users/unauthenticated/auditLogs"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("auditLogs").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "category" to category.trim().ifBlank { "SYSTEM" }.take(55),
                    "action" to action.trim().ifBlank { "Action" }.take(195),
                    "outcome" to outcome.trim().ifBlank { "LOGGED" }.take(55),
                    "detail" to detail.trim().take(980),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Self-Improvement Proposals ---

    fun observeProposals(): Flow<List<NovaImprovementProposal>> =
        observeUserCollection(
            collectionName = "proposals",
            clazz = NovaImprovementProposal::class.java,
            orderByField = "updatedAt",
            descending = true,
            limitCount = 50L
        )

    suspend fun addProposal(
        module: String,
        title: String,
        finding: String,
        recommendation: String,
        riskLevel: String
    ): Result<String> {
        var path = "users/unauthenticated/proposals"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("proposals").document()
            path = ref.path
            val safeRisk = if (riskLevel in listOf("LOW", "MEDIUM", "HIGH")) riskLevel else "MEDIUM"
            ref.set(
                mapOf(
                    "userId" to uid,
                    "module" to module.trim().ifBlank { "CoreBrain" }.take(95),
                    "title" to title.trim().ifBlank { "Improvement Proposal" }.take(175),
                    "finding" to finding.trim().take(1950),
                    "recommendation" to recommendation.trim().take(3900),
                    "riskLevel" to safeRisk,
                    "status" to ProposalStatus.PENDING_REVIEW.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun decideProposal(proposalId: String, status: ProposalStatus): Result<Unit> {
        var path = "users/unauthenticated/proposals/$proposalId"
        return try {
            require(status == ProposalStatus.APPROVED || status == ProposalStatus.REJECTED) {
                "Decision must be APPROVED or REJECTED"
            }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("proposals").document(proposalId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
