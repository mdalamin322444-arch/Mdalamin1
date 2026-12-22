package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.agents.DefaultAgentsCatalog
import com.example.data.model.AgentCategory
import com.example.data.model.AiAgentConfig

@Database(
    entities = [
        AgentEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        TaskRecordEntity::class,
        TaskStepEntity::class,
        MemoryFactEntity::class,
        TokenUsageEntity::class,
        ProjectEntity::class,
        ProjectFileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun agentDao(): AgentDao
    abstract fun chatDao(): ChatDao
    abstract fun taskDao(): TaskDao
    abstract fun memoryDao(): MemoryDao
    abstract fun usageDao(): UsageDao
    abstract fun projectDao(): ProjectDao

    suspend fun ensureSeeded() {
        if (agentDao().countAgents() < DefaultAgentsCatalog.all100.size) {
            val existingIds = agentDao().getAllAgentsOnce().map { it.id }.toSet()
            val missing = DefaultAgentsCatalog.all100
                .filter { it.id !in existingIds }
                .map { it.toEntity() }
            if (missing.isNotEmpty()) {
                agentDao().insertAll(missing)
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ai_master_100.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

fun AiAgentConfig.toEntity(): AgentEntity = AgentEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    categoryId = category.id,
    roleEn = roleEn,
    roleBn = roleBn,
    systemPrompt = systemPrompt,
    modelName = modelName,
    enabled = enabled,
    priority = priority,
    taskTypes = taskTypes,
    collaborators = collaborators,
    maxTimeoutSeconds = maxTimeoutSeconds,
    maxRetries = maxRetries
)

fun AgentEntity.toDomain(busyMap: Map<Int, String> = emptyMap()): AiAgentConfig = AiAgentConfig(
    id = id,
    name = name,
    iconKey = iconKey,
    category = AgentCategory.entries.find { it.id == categoryId } ?: AgentCategory.SPECIAL,
    roleEn = roleEn,
    roleBn = roleBn,
    systemPrompt = systemPrompt,
    modelName = modelName,
    enabled = enabled,
    priority = priority,
    taskTypes = taskTypes,
    collaborators = collaborators,
    maxTimeoutSeconds = maxTimeoutSeconds,
    maxRetries = maxRetries,
    isBusy = busyMap.containsKey(id),
    currentTask = busyMap[id].orEmpty()
)
