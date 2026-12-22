package com.example.data.model

import android.graphics.Bitmap

enum class PipelineStepStatus {
    PENDING,
    RUNNING,
    RETRYING,
    DONE,
    VERIFIED,
    ERROR,
    CANCELLED
}

data class TaskStep(
    val id: Long = 0,
    val taskId: Long,
    val orderIndex: Int,
    val agentId: Int,
    val agentName: String,
    val stageTitle: String,
    val status: PipelineStepStatus,
    val outputPreview: String = "",
    val fullOutput: String = "",
    val retryCount: Int = 0,
    val durationMs: Long = 0,
    val tokensUsed: Int = 0
)

data class TaskRecord(
    val id: Long = 0,
    val sessionId: Long,
    val prompt: String,
    val mode: ExecutionMode,
    val status: String, // "PLANNING", "AWAITING_APPROVAL", "RUNNING", "VERIFYING", "COMPLETED", "FAILED", "CANCELLED"
    val selectedAgentsSummary: String,
    val planSummary: String,
    val finalOutput: String = "",
    val errorMessage: String? = null,
    val totalTokens: Int = 0,
    val verificationNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val steps: List<TaskStep> = emptyList()
)

data class ChatSession(
    val id: Long = 0,
    val title: String,
    val mode: ExecutionMode = ExecutionMode.AUTO,
    val pinnedAgentId: Int? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: Long = 0,
    val sessionId: Long,
    val sender: String, // "user", "assistant", "system"
    val agentId: Int? = null,
    val agentName: String = "Master AI",
    val text: String,
    val attachmentSummary: String = "",
    val localImagePath: String? = null,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class PendingAttachment(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val kind: AttachmentKind,
    val textContent: String? = null,
    val bitmap: Bitmap? = null,
    val rawBytes: ByteArray? = null,
    val zipEntries: List<String> = emptyList()
)

enum class AttachmentKind {
    IMAGE,
    PDF,
    ZIP,
    CODE,
    CSV,
    TEXT
}

data class ProjectWorkspace(
    val id: Long = 0,
    val name: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val fileCount: Int = 0
)

data class ProjectFileEntry(
    val id: Long = 0,
    val projectId: Long,
    val relativePath: String,
    val content: String,
    val backupContent: String? = null,
    val language: String = "text",
    val updatedAt: Long = System.currentTimeMillis()
)

data class MemoryFact(
    val id: Long = 0,
    val scope: String = "general", // "general" or "preference"
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class UsageSummary(
    val tokensToday: Int = 0,
    val tokensAllTime: Int = 0,
    val callsToday: Int = 0,
    val estimatedNote: String = "Estimate based on Gemini response metadata / length"
)

data class PendingExecutionPlan(
    val taskId: Long,
    val prompt: String,
    val mode: ExecutionMode,
    val taskType: String,
    val planSummary: String,
    val selectedAgentIds: List<Int>,
    val attachments: List<PendingAttachment> = emptyList()
)
