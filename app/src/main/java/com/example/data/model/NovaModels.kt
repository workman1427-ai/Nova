package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AvatarEmotion(val label: String) {
    NEUTRAL("Calm"),
    SMILING("Warm"),
    THINKING("Reasoning"),
    LISTENING("Listening"),
    SPEAKING("Speaking"),
    FOCUSED("Focused"),
    EMPATHETIC("Supportive");

    companion object {
        fun fromRaw(raw: String?): AvatarEmotion =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEUTRAL
    }
}

enum class MessageRole {
    USER, ASSISTANT, SYSTEM;

    companion object {
        fun fromRaw(raw: String?): MessageRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ASSISTANT
    }
}

enum class MemoryCategory(val label: String) {
    PROFILE("Profile"),
    PREFERENCE("Preferences"),
    PROJECT("Projects"),
    KNOWLEDGE("Knowledge"),
    TASK_HISTORY("Tasks");

    companion object {
        fun fromRaw(raw: String?): MemoryCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: KNOWLEDGE
    }
}

enum class NovaTaskStatus(val label: String) {
    PENDING("Pending"),
    RUNNING("Running"),
    AWAITING_APPROVAL("Needs Approval"),
    COMPLETED("Completed"),
    FAILED("Failed");

    companion object {
        fun fromRaw(raw: String?): NovaTaskStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class VideoFormat(val label: String, val ratioLabel: String) {
    SHORTS("YouTube Shorts", "9:16"),
    LONG_FORM("Long-Form", "16:9"),
    SQUARE("Social Post", "1:1");

    companion object {
        fun fromRaw(raw: String?): VideoFormat =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SHORTS
    }
}

enum class ProposalStatus(val label: String) {
    PENDING_REVIEW("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): ProposalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING_REVIEW
    }
}

@Keep
@IgnoreExtraProperties
data class NovaConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Conversation",
    val languageCode: String = "en",
    val lastPreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NovaMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = MessageRole.USER.name,
    val text: String = "",
    val emotion: String = AvatarEmotion.NEUTRAL.name,
    val languageCode: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NovaMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = MemoryCategory.KNOWLEDGE.name,
    val title: String = "",
    val content: String = "",
    val pinned: Boolean = false,
    val source: String = "USER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NovaTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val goal: String = "",
    val agentRole: String = "General Orchestrator",
    val status: String = NovaTaskStatus.PENDING.name,
    val steps: List<String> = emptyList(),
    val completedSteps: Long = 0L,
    val requiresApproval: Boolean = true,
    val outputSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NovaStudioProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val prompt: String = "",
    val format: String = VideoFormat.SHORTS.name,
    val resolution: String = "1080p",
    val voiceStyle: String = "Natural Female (Warm)",
    val script: String = "",
    val scenes: List<String> = emptyList(),
    val subtitles: String = "",
    val musicCue: String = "",
    val thumbnailPrompt: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NovaToolConnection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toolKey: String = "",
    val displayName: String = "",
    val category: String = "",
    val enabled: Boolean = false,
    val statusLabel: String = "Requires Setup",
    val endpointNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NovaAuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "SYSTEM",
    val action: String = "",
    val outcome: String = "LOGGED",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NovaImprovementProposal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val module: String = "",
    val title: String = "",
    val finding: String = "",
    val recommendation: String = "",
    val riskLevel: String = "LOW",
    val status: String = ProposalStatus.PENDING_REVIEW.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
