package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "agents")
data class AgentEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val iconKey: String,
    val categoryId: String,
    val roleEn: String,
    val roleBn: String,
    val systemPrompt: String,
    val modelName: String,
    val enabled: Boolean,
    val priority: Int,
    val taskTypes: String,
    val collaborators: String,
    val maxTimeoutSeconds: Int,
    val maxRetries: Int
)

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val modeCode: String,
    val pinnedAgentId: Int?,
    val updatedAt: Long
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val sender: String,
    val agentId: Int?,
    val agentName: String,
    val text: String,
    val attachmentSummary: String,
    val localImagePath: String?,
    val isError: Boolean,
    val timestamp: Long
)

@Entity(tableName = "tasks")
data class TaskRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val prompt: String,
    val modeCode: String,
    val status: String,
    val selectedAgentsSummary: String,
    val planSummary: String,
    val finalOutput: String,
    val errorMessage: String?,
    val totalTokens: Int,
    val verificationNote: String,
    val createdAt: Long,
    val completedAt: Long?
)

@Entity(
    tableName = "task_steps",
    foreignKeys = [
        ForeignKey(
            entity = TaskRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class TaskStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val orderIndex: Int,
    val agentId: Int,
    val agentName: String,
    val stageTitle: String,
    val status: String,
    val outputPreview: String,
    val fullOutput: String,
    val retryCount: Int,
    val durationMs: Long,
    val tokensUsed: Int
)

@Entity(tableName = "memory_facts")
data class MemoryFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scope: String,
    val content: String,
    val createdAt: Long
)

@Entity(tableName = "token_usage")
data class TokenUsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayKey: String,
    val agentId: Int,
    val modelName: String,
    val tokensEstimated: Int,
    val timestamp: Long
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "project_files",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index(value = ["projectId", "relativePath"], unique = true)]
)
data class ProjectFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val relativePath: String,
    val content: String,
    val backupContent: String?,
    val language: String,
    val updatedAt: Long
)
