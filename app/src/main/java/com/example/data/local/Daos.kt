package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentDao {
    @Query("SELECT * FROM agents ORDER BY id ASC")
    fun observeAllAgents(): Flow<List<AgentEntity>>

    @Query("SELECT * FROM agents ORDER BY id ASC")
    suspend fun getAllAgentsOnce(): List<AgentEntity>

    @Query("SELECT COUNT(*) FROM agents")
    suspend fun countAgents(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(agents: List<AgentEntity>)

    @Update
    suspend fun updateAgent(agent: AgentEntity)

    @Query("UPDATE agents SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Int, enabled: Boolean)

    @Query("UPDATE agents SET enabled = :enabled")
    suspend fun setAllEnabled(enabled: Boolean)

    @Query("UPDATE agents SET modelName = :modelName WHERE categoryId != 'image_design' OR id = 55")
    suspend fun applyGlobalTextModel(modelName: String)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    suspend fun getMessagesOnce(sessionId: Long): List<ChatMessageEntity>

    @Insert
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Query("UPDATE chat_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :sessionId")
    suspend fun updateSessionTitle(sessionId: Long, title: String, updatedAt: Long)

    @Query("UPDATE chat_sessions SET updatedAt = :updatedAt, modeCode = :modeCode, pinnedAgentId = :pinnedAgentId WHERE id = :sessionId")
    suspend fun updateSessionMeta(sessionId: Long, modeCode: String, pinnedAgentId: Int?, updatedAt: Long)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Insert
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun clearMessagesForSession(sessionId: Long)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC LIMIT 100")
    fun observeTasks(): Flow<List<TaskRecordEntity>>

    @Query("SELECT * FROM task_steps ORDER BY taskId DESC, orderIndex ASC")
    fun observeAllSteps(): Flow<List<TaskStepEntity>>

    @Insert
    suspend fun insertTask(task: TaskRecordEntity): Long

    @Update
    suspend fun updateTask(task: TaskRecordEntity)

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Long): TaskRecordEntity?

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: Long)

    @Query("DELETE FROM tasks")
    suspend fun clearAllTasks()

    @Insert
    suspend fun insertStep(step: TaskStepEntity): Long

    @Update
    suspend fun updateStep(step: TaskStepEntity)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_facts ORDER BY createdAt DESC")
    fun observeMemories(): Flow<List<MemoryFactEntity>>

    @Query("SELECT * FROM memory_facts ORDER BY createdAt DESC LIMIT 20")
    suspend fun getRecentMemoriesOnce(): List<MemoryFactEntity>

    @Insert
    suspend fun insertMemory(fact: MemoryFactEntity): Long

    @Query("DELETE FROM memory_facts WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Query("DELETE FROM memory_facts")
    suspend fun clearAllMemories()
}

@Dao
interface UsageDao {
    @Query("SELECT COALESCE(SUM(tokensEstimated), 0) FROM token_usage WHERE dayKey = :dayKey")
    fun observeTokensForDay(dayKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(tokensEstimated), 0) FROM token_usage")
    fun observeTotalTokens(): Flow<Int>

    @Query("SELECT COUNT(*) FROM token_usage WHERE dayKey = :dayKey")
    fun observeCallsForDay(dayKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(tokensEstimated), 0) FROM token_usage WHERE dayKey = :dayKey")
    suspend fun getTokensForDayOnce(dayKey: String): Int

    @Insert
    suspend fun recordUsage(entry: TokenUsageEntity)

    @Query("DELETE FROM token_usage")
    suspend fun clearUsage()
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM project_files ORDER BY relativePath ASC")
    fun observeAllFiles(): Flow<List<ProjectFileEntity>>

    @Query("SELECT * FROM project_files WHERE projectId = :projectId ORDER BY relativePath ASC")
    fun observeFilesForProject(projectId: Long): Flow<List<ProjectFileEntity>>

    @Query("SELECT * FROM project_files WHERE projectId = :projectId ORDER BY relativePath ASC")
    suspend fun getFilesOnce(projectId: Long): List<ProjectFileEntity>

    @Insert
    suspend fun insertProject(project: ProjectEntity): Long

    @Query("UPDATE projects SET updatedAt = :updatedAt WHERE id = :projectId")
    suspend fun touchProject(projectId: Long, updatedAt: Long)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: Long)

    @Query("SELECT * FROM project_files WHERE projectId = :projectId AND relativePath = :path LIMIT 1")
    suspend fun findFile(projectId: Long, path: String): ProjectFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFile(file: ProjectFileEntity): Long

    @Query("DELETE FROM project_files WHERE id = :fileId")
    suspend fun deleteFile(fileId: Long)
}
