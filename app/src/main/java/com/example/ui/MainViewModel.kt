package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.BackupSerializer
import com.example.data.ai.CodeOutputParser
import com.example.data.ai.CodingPipeline
import com.example.data.ai.FirebaseAiRepository
import com.example.data.ai.PromptBuilder
import com.example.data.agents.DefaultAgentsCatalog
import com.example.data.local.AppDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.MemoryFactEntity
import com.example.data.local.NetworkUtils
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProjectFileManager
import com.example.data.local.SettingsDataStore
import com.example.data.local.TaskRecordEntity
import com.example.data.local.TaskStepEntity
import com.example.data.local.TokenUsageEntity
import com.example.data.local.detectLanguageFromPath
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.AiAgentConfig
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AttachmentKind
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ExecutionMode
import com.example.data.model.MemoryFact
import com.example.data.model.PendingAttachment
import com.example.data.model.PendingExecutionPlan
import com.example.data.model.PipelineStepStatus
import com.example.data.model.ProjectWorkspace
import com.example.data.model.TaskRecord
import com.example.data.model.TaskStep
import com.example.data.model.UsageSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "MainViewModel"

sealed interface ImageStudioState {
    data object Idle : ImageStudioState
    data object Loading : ImageStudioState
    data class Success(val bitmap: Bitmap, val prompt: String, val savedPath: String?) : ImageStudioState
    data class Error(val message: String) : ImageStudioState
}

enum class AppTab {
    HOME,
    AGENTS,
    TASKS,
    SETTINGS
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    private val fileManager = ProjectFileManager(application)
    private val aiRepository: AiRepository = FirebaseAiRepository()

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _executionMode = MutableStateFlow(ExecutionMode.AUTO)
    val executionMode: StateFlow<ExecutionMode> = _executionMode.asStateFlow()

    private val _selectedAgentId = MutableStateFlow(1)
    val selectedAgentId: StateFlow<Int> = _selectedAgentId.asStateFlow()

    private val _activeSessionId = MutableStateFlow<Long?>(null)
    val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

    private val _busyAgentsMap = MutableStateFlow<Map<Int, String>>(emptyMap())
    private val _pendingAttachments = MutableStateFlow<List<PendingAttachment>>(emptyList())
    val pendingAttachments: StateFlow<List<PendingAttachment>> = _pendingAttachments.asStateFlow()

    private val _isRunningTask = MutableStateFlow(false)
    val isRunningTask: StateFlow<Boolean> = _isRunningTask.asStateFlow()

    private val _streamingAgentName = MutableStateFlow("")
    val streamingAgentName: StateFlow<String> = _streamingAgentName.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _pendingPlan = MutableStateFlow<PendingExecutionPlan?>(null)
    val pendingPlan: StateFlow<PendingExecutionPlan?> = _pendingPlan.asStateFlow()

    private val _imageStudioState = MutableStateFlow<ImageStudioState>(ImageStudioState.Idle)
    val imageStudioState: StateFlow<ImageStudioState> = _imageStudioState.asStateFlow()

    private val _showImageSheet = MutableStateFlow(false)
    val showImageSheet: StateFlow<Boolean> = _showImageSheet.asStateFlow()

    private val _showVoiceSheet = MutableStateFlow(false)
    val showVoiceSheet: StateFlow<Boolean> = _showVoiceSheet.asStateFlow()

    private val _voiceReplyState = MutableStateFlow<String?>(null)
    val voiceReplyState: StateFlow<String?> = _voiceReplyState.asStateFlow()

    private val _voiceLoading = MutableStateFlow(false)
    val voiceLoading: StateFlow<Boolean> = _voiceLoading.asStateFlow()

    private val _openProjectId = MutableStateFlow<Long?>(null)
    val openProjectId: StateFlow<Long?> = _openProjectId.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _ttsSpeakEvent = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val ttsSpeakEvent = _ttsSpeakEvent.asSharedFlow()

    private var activeJob: Job? = null
    private var currentTaskIdForCancel: Long? = null

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val agents: StateFlow<List<AiAgentConfig>> = combine(
        db.agentDao().observeAllAgents(),
        _busyAgentsMap
    ) { entities, busy ->
        if (entities.isEmpty()) DefaultAgentsCatalog.all100
        else entities.map { it.toDomain(busy) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DefaultAgentsCatalog.all100)

    val sessions: StateFlow<List<ChatSession>> = db.chatDao().observeSessions()
        .map { list ->
            list.map { e ->
                ChatSession(
                    id = e.id,
                    title = e.title,
                    mode = ExecutionMode.entries.find { it.code == e.modeCode } ?: ExecutionMode.AUTO,
                    pinnedAgentId = e.pinnedAgentId,
                    updatedAt = e.updatedAt
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<ChatMessage>> = _activeSessionId
        .flatMapLatest { sid ->
            if (sid == null) flowOf(emptyList())
            else db.chatDao().observeMessages(sid).map { list ->
                list.map { m ->
                    ChatMessage(
                        id = m.id,
                        sessionId = m.sessionId,
                        sender = m.sender,
                        agentId = m.agentId,
                        agentName = m.agentName,
                        text = m.text,
                        attachmentSummary = m.attachmentSummary,
                        localImagePath = m.localImagePath,
                        isError = m.isError,
                        timestamp = m.timestamp
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskRecord>> = combine(
        db.taskDao().observeTasks(),
        db.taskDao().observeAllSteps()
    ) { taskEntities, stepEntities ->
        val stepsByTask = stepEntities.groupBy { it.taskId }
        taskEntities.map { t ->
            TaskRecord(
                id = t.id,
                sessionId = t.sessionId,
                prompt = t.prompt,
                mode = ExecutionMode.entries.find { it.code == t.modeCode } ?: ExecutionMode.AUTO,
                status = t.status,
                selectedAgentsSummary = t.selectedAgentsSummary,
                planSummary = t.planSummary,
                finalOutput = t.finalOutput,
                errorMessage = t.errorMessage,
                totalTokens = t.totalTokens,
                verificationNote = t.verificationNote,
                createdAt = t.createdAt,
                completedAt = t.completedAt,
                steps = stepsByTask[t.id].orEmpty().map { s ->
                    TaskStep(
                        id = s.id,
                        taskId = s.taskId,
                        orderIndex = s.orderIndex,
                        agentId = s.agentId,
                        agentName = s.agentName,
                        stageTitle = s.stageTitle,
                        status = runCatching { PipelineStepStatus.valueOf(s.status) }
                            .getOrDefault(PipelineStepStatus.PENDING),
                        outputPreview = s.outputPreview,
                        fullOutput = s.fullOutput,
                        retryCount = s.retryCount,
                        durationMs = s.durationMs,
                        tokensUsed = s.tokensUsed
                    )
                }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryFact>> = db.memoryDao().observeMemories()
        .map { list -> list.map { MemoryFact(it.id, it.scope, it.content, it.createdAt) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val usageSummary: StateFlow<UsageSummary> = combine(
        db.usageDao().observeTokensForDay(todayKey()),
        db.usageDao().observeTotalTokens(),
        db.usageDao().observeCallsForDay(todayKey())
    ) { today, total, calls ->
        UsageSummary(tokensToday = today, tokensAllTime = total, callsToday = calls)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UsageSummary())

    val projects: StateFlow<List<ProjectWorkspace>> = combine(
        db.projectDao().observeProjects(),
        db.projectDao().observeAllFiles()
    ) { projs, files ->
        val countMap = files.groupingBy { it.projectId }.eachCount()
        projs.map { p ->
            ProjectWorkspace(
                id = p.id,
                name = p.name,
                description = p.description,
                createdAt = p.createdAt,
                updatedAt = p.updatedAt,
                fileCount = countMap[p.id] ?: 0
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openProjectFiles: StateFlow<List<com.example.data.model.ProjectFileEntry>> = _openProjectId
        .flatMapLatest { pid ->
            if (pid == null) flowOf(emptyList())
            else db.projectDao().observeFilesForProject(pid).map { list ->
                list.map { f ->
                    com.example.data.model.ProjectFileEntry(
                        id = f.id,
                        projectId = f.projectId,
                        relativePath = f.relativePath,
                        content = f.content,
                        backupContent = f.backupContent,
                        language = f.language,
                        updatedAt = f.updatedAt
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            db.ensureSeeded()
            val existing = db.chatDao().observeSessions()
            existing.collect { list ->
                if (_activeSessionId.value == null) {
                    if (list.isNotEmpty()) {
                        _activeSessionId.value = list.first().id
                    } else {
                        val id = db.chatDao().insertSession(
                            ChatSessionEntity(
                                title = "New Multi-Agent Chat",
                                modeCode = ExecutionMode.AUTO.code,
                                pinnedAgentId = null,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        _activeSessionId.value = id
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun selectMode(mode: ExecutionMode) {
        _executionMode.value = mode
        if (mode == ExecutionMode.IMAGE) {
            _showImageSheet.value = true
        } else if (mode == ExecutionMode.VOICE) {
            _showVoiceSheet.value = true
        }
    }

    fun openImageSheet(show: Boolean) {
        _showImageSheet.value = show
    }

    fun openVoiceSheet(show: Boolean) {
        _showVoiceSheet.value = show
    }

    fun openProject(projectId: Long?) {
        _openProjectId.value = projectId
    }

    fun startChatWithAgent(agentId: Int) {
        val agent = agents.value.find { it.id == agentId }
        if (agent == null || !agent.enabled) {
            emitToast(
                if (settings.value.language == AppLanguage.BENGALI)
                    "এই AI সহকারীটি বর্তমানে বন্ধ আছে। আগে Settings থেকে চালু করুন।"
                else "This AI assistant is disabled. Enable it in Settings first."
            )
            return
        }
        _selectedAgentId.value = agentId
        _executionMode.value = ExecutionMode.MANUAL
        _activeTab.value = AppTab.HOME
        viewModelScope.launch {
            val sid = db.chatDao().insertSession(
                ChatSessionEntity(
                    title = "${agent.name} (#${agent.id})",
                    modeCode = ExecutionMode.MANUAL.code,
                    pinnedAgentId = agentId,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _activeSessionId.value = sid
        }
    }

    fun createNewChat() {
        viewModelScope.launch {
            val lang = settings.value.language
            val sid = db.chatDao().insertSession(
                ChatSessionEntity(
                    title = if (lang == AppLanguage.BENGALI) "নতুন চ্যাট" else "New Chat",
                    modeCode = _executionMode.value.code,
                    pinnedAgentId = if (_executionMode.value == ExecutionMode.MANUAL) _selectedAgentId.value else null,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _activeSessionId.value = sid
            _pendingPlan.value = null
            _streamingText.value = ""
        }
    }

    fun selectSession(sessionId: Long) {
        _activeSessionId.value = sessionId
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            db.chatDao().deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = null
                createNewChat()
            }
        }
    }

    fun addAttachment(uri: Uri) {
        viewModelScope.launch {
            try {
                val att = fileManager.readAttachment(uri)
                _pendingAttachments.value = _pendingAttachments.value + att
                if (att.kind == AttachmentKind.ZIP && att.rawBytes != null) {
                    val imported = fileManager.importZipIntoFiles(att.rawBytes, att.displayName)
                    val projectId = saveProjectFiles(
                        projectName = imported.name,
                        description = "Imported ZIP (${imported.files.size} text/code files, ${imported.skippedBinaryCount} binary skipped)",
                        files = imported.files
                    )
                    emitToast(
                        if (settings.value.language == AppLanguage.BENGALI)
                            "ZIP প্রজেক্ট ইমপোর্ট হয়েছে (${imported.files.size}টি ফাইল)। Project ID #$projectId"
                        else "ZIP imported (${imported.files.size} files) into Workspace."
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Attachment load failed", e)
                emitToast(e.localizedMessage ?: "Failed to attach file.")
            }
        }
    }

    fun removeAttachment(id: String) {
        _pendingAttachments.value = _pendingAttachments.value.filterNot { it.id == id }
    }

    fun cancelActiveTask() {
        activeJob?.cancel()
        activeJob = null
        val tid = currentTaskIdForCancel
        _isRunningTask.value = false
        _busyAgentsMap.value = emptyMap()
        _streamingText.value = ""
        _streamingAgentName.value = ""
        _pendingPlan.value = null
        if (tid != null) {
            viewModelScope.launch {
                db.taskDao().getTaskById(tid)?.let { task ->
                    db.taskDao().updateTask(
                        task.copy(status = "CANCELLED", completedAt = System.currentTimeMillis())
                    )
                }
            }
        }
        emitToast(
            if (settings.value.language == AppLanguage.BENGALI) "কাজটি বাতিল করা হয়েছে।"
            else "Task cancelled."
        )
    }

    fun dismissPendingPlan() {
        val plan = _pendingPlan.value ?: return
        _pendingPlan.value = null
        viewModelScope.launch {
            db.taskDao().getTaskById(plan.taskId)?.let { t ->
                db.taskDao().updateTask(t.copy(status = "CANCELLED", completedAt = System.currentTimeMillis()))
            }
        }
    }

    fun approvePendingPlan() {
        val plan = _pendingPlan.value ?: return
        _pendingPlan.value = null
        val sid = _activeSessionId.value ?: return
        activeJob = viewModelScope.launch {
            executePipeline(
                taskId = plan.taskId,
                sessionId = sid,
                prompt = plan.prompt,
                mode = plan.mode,
                selectedAgentIds = plan.selectedAgentIds,
                planSummary = plan.planSummary,
                attachments = plan.attachments
            )
        }
    }

    fun submitPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        val currentSettings = settings.value
        val lang = currentSettings.language

        if (!NetworkUtils.isOnline(getApplication())) {
            emitToast(
                if (lang == AppLanguage.BENGALI)
                    "ইন্টারনেট সংযোগ নেই। সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                else "No internet connection. Please reconnect and try again."
            )
            viewModelScope.launch {
                val sid = ensureActiveSessionId()
                db.chatDao().insertMessage(
                    ChatMessageEntity(
                        sessionId = sid,
                        sender = "assistant",
                        agentId = 1,
                        agentName = "Master AI",
                        text = if (lang == AppLanguage.BENGALI)
                            "ইন্টারনেট সংযোগ পাওয়া যায়নি। AI উত্তর আনতে অনলাইন থাকুন।"
                        else "You appear to be offline. Connect to the internet to run AI assistants.",
                        attachmentSummary = "",
                        localImagePath = null,
                        isError = true,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
            return
        }

        if (_isRunningTask.value) {
            emitToast(
                if (lang == AppLanguage.BENGALI) "একটি কাজ চলছে। আগে শেষ হোক বা বাতিল করুন।"
                else "A task is already running. Wait or cancel it first."
            )
            return
        }

        val attached = _pendingAttachments.value
        _pendingAttachments.value = emptyList()

        activeJob = viewModelScope.launch {
            val todayUsed = db.usageDao().getTokensForDayOnce(todayKey())
            if (todayUsed >= currentSettings.dailyTokenLimit) {
                emitToast(
                    if (lang == AppLanguage.BENGALI)
                        "দৈনিক টোকেন সীমা (${currentSettings.dailyTokenLimit}) পূর্ণ হয়েছে। Settings থেকে সীমা বাড়ান।"
                    else "Daily token limit (${currentSettings.dailyTokenLimit}) reached. Adjust it in Settings."
                )
                return@launch
            }

            val sid = ensureActiveSessionId()
            val attachLabel = attached.joinToString(", ") { it.displayName }

            // Save user message
            db.chatDao().insertMessage(
                ChatMessageEntity(
                    sessionId = sid,
                    sender = "user",
                    agentId = null,
                    agentName = "You",
                    text = prompt,
                    attachmentSummary = attachLabel,
                    localImagePath = null,
                    isError = false,
                    timestamp = System.currentTimeMillis()
                )
            )
            db.chatDao().updateSessionTitle(
                sessionId = sid,
                title = prompt.take(36),
                updatedAt = System.currentTimeMillis()
            )

            val mode = _executionMode.value
            val allAgents = agents.value
            val enabledAgents = allAgents.filter { it.enabled }

            if (enabledAgents.isEmpty()) {
                emitErrorToChat(
                    sid,
                    if (lang == AppLanguage.BENGALI)
                        "সব AI সহকারী বন্ধ আছে। অন্তত একটি AI চালু করুন।"
                    else "All AI assistants are disabled. Enable at least one agent."
                )
                return@launch
            }

            if (mode == ExecutionMode.MANUAL) {
                val chosen = allAgents.find { it.id == _selectedAgentId.value }
                if (chosen == null || !chosen.enabled) {
                    emitErrorToChat(
                        sid,
                        if (lang == AppLanguage.BENGALI)
                            "নির্বাচিত AI বন্ধ আছে। অন্য AI বা Auto Mode বেছে নিন।"
                        else "Selected agent is disabled. Pick another agent or switch to Auto Mode."
                    )
                    return@launch
                }
                val taskId = db.taskDao().insertTask(
                    TaskRecordEntity(
                        sessionId = sid,
                        prompt = prompt,
                        modeCode = mode.code,
                        status = "RUNNING",
                        selectedAgentsSummary = "${chosen.name} (#${chosen.id})",
                        planSummary = "Direct single-agent execution",
                        finalOutput = "",
                        errorMessage = null,
                        totalTokens = 0,
                        verificationNote = "Single agent mode",
                        createdAt = System.currentTimeMillis(),
                        completedAt = null
                    )
                )
                currentTaskIdForCancel = taskId
                executePipeline(
                    taskId = taskId,
                    sessionId = sid,
                    prompt = prompt,
                    mode = mode,
                    selectedAgentIds = listOf(chosen.id),
                    planSummary = "Direct reply by ${chosen.name}",
                    attachments = attached
                )
                return@launch
            }

            // AUTO or CODING mode: Route with Master AI (#1)
            _isRunningTask.value = true
            _busyAgentsMap.value = mapOf(1 to "Routing task", 2 to "Selecting specialists")
            _streamingAgentName.value = "Master AI"
            _streamingText.value = if (lang == AppLanguage.BENGALI) "পরিকল্পনা তৈরি করছি..." else "Building execution plan..."

            val routingIds: List<Int>
            val planSummary: String
            val taskType: String
            var routerTokens = 0

            if (mode == ExecutionMode.CODING) {
                val specIds = CodingPipeline.stages.map { it.agentId }
                routingIds = specIds.filter { id -> enabledAgents.any { it.id == id } }
                    .ifEmpty { listOf(enabledAgents.first().id) }
                taskType = "Coding Project"
                planSummary = if (lang == AppLanguage.BENGALI)
                    "কোডিং টিম (${routingIds.size}টি AI): পরিকল্পনা, কাঠামো, UI, কোড, স্ট্যাটিক ডিবাগ রিভিউ ও চূড়ান্ত যাচাই।"
                else "Coding team (${routingIds.size} agents): plan, architecture, UI, code, static debug review, and final inspection."
            } else if (!currentSettings.autoRouting) {
                routingIds = PromptBuilder.selectFallbackTeamIds(prompt, mode, enabledAgents, attached)
                taskType = "Rule Routed"
                planSummary = if (lang == AppLanguage.BENGALI)
                    "নির্বাচিত সহকারী: ${routingIds.mapNotNull { id -> enabledAgents.find { it.id == id }?.name }.joinToString(", ")}"
                else "Assigned: ${routingIds.mapNotNull { id -> enabledAgents.find { it.id == id }?.name }.joinToString(", ")}"
            } else {
                val pair = try {
                    aiRepository.generateRoutingPlan(
                        preferredModel = currentSettings.defaultModel,
                        fallbackModel = currentSettings.fallbackModel,
                        prompt = "$prompt ${if (attachLabel.isNotBlank()) "[Files: $attachLabel]" else ""}",
                        enabledAgentsCatalog = PromptBuilder.compactCatalogForRouting(enabledAgents),
                        languageDirective = PromptBuilder.languageDirective(lang)
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Structured routing failed; falling back to local heuristic router", e)
                    null
                }
                if (pair != null) {
                    val (planJson, tok) = pair
                    routerTokens = tok
                    recordTokens(1, currentSettings.defaultModel, tok)
                    val enabledSet = enabledAgents.map { it.id }.toSet()
                    routingIds = planJson.agentIds.filter { it in enabledSet }
                        .ifEmpty { PromptBuilder.selectFallbackTeamIds(prompt, mode, enabledAgents, attached) }
                    planSummary = planJson.planSummary
                    taskType = planJson.taskType
                } else {
                    routingIds = PromptBuilder.selectFallbackTeamIds(prompt, mode, enabledAgents, attached)
                    taskType = "Auto Routed"
                    planSummary = if (lang == AppLanguage.BENGALI)
                        "কাজটি উপযুক্ত ${routingIds.size}টি সহকারীর কাছে বণ্টন করা হচ্ছে।"
                    else "Routing to ${routingIds.size} suitable specialist agents."
                }
            }

            val selectedNames = routingIds.mapNotNull { id -> allAgents.find { it.id == id }?.name }
                .joinToString(" → ")

            val taskId = db.taskDao().insertTask(
                TaskRecordEntity(
                    sessionId = sid,
                    prompt = prompt,
                    modeCode = mode.code,
                    status = if (currentSettings.showPlanBeforeRun) "AWAITING_APPROVAL" else "RUNNING",
                    selectedAgentsSummary = selectedNames,
                    planSummary = planSummary,
                    finalOutput = "",
                    errorMessage = null,
                    totalTokens = routerTokens,
                    verificationNote = "",
                    createdAt = System.currentTimeMillis(),
                    completedAt = null
                )
            )
            currentTaskIdForCancel = taskId

            if (currentSettings.showPlanBeforeRun && routingIds.size > 1) {
                _isRunningTask.value = false
                _busyAgentsMap.value = emptyMap()
                _streamingText.value = ""
                _streamingAgentName.value = ""
                _pendingPlan.value = PendingExecutionPlan(
                    taskId = taskId,
                    prompt = prompt,
                    mode = mode,
                    taskType = taskType,
                    planSummary = planSummary,
                    selectedAgentIds = routingIds,
                    attachments = attached
                )
                return@launch
            }

            executePipeline(
                taskId = taskId,
                sessionId = sid,
                prompt = prompt,
                mode = mode,
                selectedAgentIds = routingIds,
                planSummary = planSummary,
                attachments = attached
            )
        }
    }

    private suspend fun executePipeline(
        taskId: Long,
        sessionId: Long,
        prompt: String,
        mode: ExecutionMode,
        selectedAgentIds: List<Int>,
        planSummary: String,
        attachments: List<PendingAttachment>
    ) {
        val currentSettings = settings.value
        val lang = currentSettings.language
        val agentsMap = agents.value.associateBy { it.id }
        val memFacts = if (currentSettings.memoryEnabled) {
            db.memoryDao().getRecentMemoriesOnce().map { MemoryFact(it.id, it.scope, it.content, it.createdAt) }
        } else emptyList()

        _isRunningTask.value = true
        var totalTokens = 0
        var lastUsefulOutput = ""
        val stageTranscript = StringBuilder()

        try {
            val baseTask = db.taskDao().getTaskById(taskId)
            if (baseTask != null) {
                db.taskDao().updateTask(baseTask.copy(status = "RUNNING"))
            }

            // Create step records upfront so Task Dashboard shows the full live pipeline
            val stepRecords = mutableListOf<Pair<AiAgentConfig, Long>>()
            selectedAgentIds.forEachIndexed { idx, agentId ->
                val agent = agentsMap[agentId] ?: return@forEachIndexed
                if (!agent.enabled) return@forEachIndexed
                val stageTitle = if (mode == ExecutionMode.CODING) {
                    CodingPipeline.stages.find { it.agentId == agentId }
                        ?.let { if (lang == AppLanguage.BENGALI) it.stageTitleBn else it.stageTitleEn }
                        ?: agent.name
                } else {
                    if (lang == AppLanguage.BENGALI) agent.roleBn else agent.roleEn
                }
                val stepId = db.taskDao().insertStep(
                    TaskStepEntity(
                        taskId = taskId,
                        orderIndex = idx,
                        agentId = agent.id,
                        agentName = agent.name,
                        stageTitle = stageTitle,
                        status = PipelineStepStatus.PENDING.name,
                        outputPreview = "",
                        fullOutput = "",
                        retryCount = 0,
                        durationMs = 0,
                        tokensUsed = 0
                    )
                )
                stepRecords.add(agent to stepId)
            }

            // Keep API cost controlled: cap multi-stage chain smoothly
            val primaryCodeOutput = StringBuilder()

            for ((idx, pair) in stepRecords.withIndex()) {
                val (agent, stepId) = pair
                _busyAgentsMap.value = mapOf(agent.id to prompt.take(40))
                _streamingAgentName.value = "${agent.name} (#${agent.id})"
                _streamingText.value = ""

                val startMs = System.currentTimeMillis()
                val stepEntityBase = TaskStepEntity(
                    id = stepId,
                    taskId = taskId,
                    orderIndex = idx,
                    agentId = agent.id,
                    agentName = agent.name,
                    stageTitle = if (lang == AppLanguage.BENGALI) agent.roleBn else agent.roleEn,
                    status = PipelineStepStatus.RUNNING.name,
                    outputPreview = "",
                    fullOutput = "",
                    retryCount = 0,
                    durationMs = 0,
                    tokensUsed = 0
                )
                db.taskDao().updateStep(stepEntityBase)

                val isLastStage = idx == stepRecords.lastIndex
                val stagePrompt = buildString {
                    append("USER REQUEST:\n").append(prompt).append("\n\n")
                    if (planSummary.isNotBlank()) {
                        append("PLAN:\n").append(planSummary).append("\n\n")
                    }
                    if (stageTranscript.isNotEmpty() && currentSettings.teamCoordination) {
                        append("PREVIOUS AGENT OUTPUTS:\n")
                        append(stageTranscript.toString().takeLast(12_000))
                        append("\n\n")
                    }
                    if (mode == ExecutionMode.CODING && agent.id in setOf(11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 35, 36, 39)) {
                        append(PromptBuilder.buildCodingPromptRules()).append("\n\n")
                    }
                    append(
                        if (isLastStage && stepRecords.size > 1) {
                            "Perform your final role cleanly and produce a unified, polished final answer for the user."
                        } else {
                            "Perform your specialized role (#${agent.id} ${agent.name}) concisely and accurately."
                        }
                    )
                }

                val sysPrompt = PromptBuilder.buildAgentSystemPrompt(agent, currentSettings, memFacts)
                val result = aiRepository.generateStreamingText(
                    preferredModel = agent.modelName.ifBlank { currentSettings.defaultModel },
                    fallbackModel = currentSettings.fallbackModel,
                    systemPrompt = sysPrompt,
                    userPrompt = stagePrompt,
                    attachments = if (idx == 0) attachments else emptyList(),
                    maxTimeoutSeconds = agent.maxTimeoutSeconds
                ) { partial ->
                    _streamingText.value = partial
                }

                val duration = System.currentTimeMillis() - startMs
                totalTokens += result.estimatedTokens
                recordTokens(agent.id, result.modelUsed, result.estimatedTokens)
                lastUsefulOutput = result.text

                if (mode == ExecutionMode.CODING && agent.id in setOf(11, 15, 18, 20, 35, 36, 39)) {
                    primaryCodeOutput.clear()
                    primaryCodeOutput.append(result.text)
                }

                stageTranscript.append("\n### ${agent.name} (#${agent.id})\n").append(result.text.take(4000)).append("\n")

                db.taskDao().updateStep(
                    stepEntityBase.copy(
                        status = PipelineStepStatus.DONE.name,
                        outputPreview = result.text.take(180).replace('\n', ' '),
                        fullOutput = result.text,
                        durationMs = duration,
                        tokensUsed = result.estimatedTokens
                    )
                )
            }

            // Verification & bounded Retry loop (only if enabled & non-single step)
            var verificationNote = if (mode == ExecutionMode.CODING) {
                if (lang == AppLanguage.BENGALI)
                    "স্ট্যাটিক রিভিউ সম্পন্ন (এই অ্যাপে Gradle/Emulator রানটাইম বিল্ড পরিবেশ নেই)।"
                else "Static review only (no on-device Gradle/Emulator test runner available)."
            } else ""

            if (currentSettings.autoErrorCorrection && stepRecords.size > 1 && lastUsefulOutput.isNotBlank()) {
                val maxRetry = currentSettings.maxRetries.coerceIn(0, 3)
                var retryAttempt = 0
                var passed = false

                val dbTask = db.taskDao().getTaskById(taskId)
                if (dbTask != null) db.taskDao().updateTask(dbTask.copy(status = "VERIFYING"))

                while (retryAttempt <= maxRetry && !passed) {
                    val (qa, qaTokens) = try {
                        aiRepository.generateQaReview(
                            preferredModel = currentSettings.fallbackModel,
                            fallbackModel = currentSettings.defaultModel,
                            userPrompt = prompt,
                            candidateOutput = lastUsefulOutput,
                            isCoding = mode == ExecutionMode.CODING,
                            languageDirective = PromptBuilder.languageDirective(lang)
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "QA review skipped due to error", e)
                        break
                    }
                    totalTokens += qaTokens
                    recordTokens(5, currentSettings.fallbackModel, qaTokens)

                    if (qa.passed || qa.criticalIssues.isEmpty()) {
                        passed = true
                        verificationNote = if (mode == ExecutionMode.CODING) {
                            "${qa.summary} (${if (lang == AppLanguage.BENGALI) "স্ট্যাটিক যাচাই — রানটাইম টেস্ট চালানো হয়নি" else "Static review — no runtime test executed"})"
                        } else qa.summary
                    } else if (retryAttempt < maxRetry) {
                        retryAttempt++
                        val fixer = agentsMap[26]?.takeIf { it.enabled } ?: agentsMap[1]?.takeIf { it.enabled } ?: break
                        val fixStepId = db.taskDao().insertStep(
                            TaskStepEntity(
                                taskId = taskId,
                                orderIndex = stepRecords.size + retryAttempt,
                                agentId = fixer.id,
                                agentName = fixer.name,
                                stageTitle = if (lang == AppLanguage.BENGALI) "সংশোধন প্রচেষ্টা #$retryAttempt" else "Correction Attempt #$retryAttempt",
                                status = PipelineStepStatus.RETRYING.name,
                                outputPreview = qa.criticalIssues.firstOrNull().orEmpty(),
                                fullOutput = "",
                                retryCount = retryAttempt,
                                durationMs = 0,
                                tokensUsed = 0
                            )
                        )
                        _busyAgentsMap.value = mapOf(fixer.id to "Fixing issues (#$retryAttempt)")
                        _streamingAgentName.value = "${fixer.name} (Fix #$retryAttempt)"
                        val fixPrompt = """
                            Fix ONLY the verified issues below without dropping working parts or existing files:
                            ISSUES:
                            ${qa.criticalIssues.joinToString("\n") { "- $it" }}

                            ORIGINAL REQUEST:
                            $prompt

                            PREVIOUS OUTPUT:
                            ${lastUsefulOutput.take(14_000)}
                            ${if (mode == ExecutionMode.CODING) "\n" + PromptBuilder.buildCodingPromptRules() else ""}
                        """.trimIndent()

                        val fixStart = System.currentTimeMillis()
                        val fixedRes = aiRepository.generateStreamingText(
                            preferredModel = currentSettings.defaultModel,
                            fallbackModel = currentSettings.fallbackModel,
                            systemPrompt = PromptBuilder.buildAgentSystemPrompt(fixer, currentSettings, memFacts),
                            userPrompt = fixPrompt,
                            onChunk = { _streamingText.value = it }
                        )
                        totalTokens += fixedRes.estimatedTokens
                        recordTokens(fixer.id, fixedRes.modelUsed, fixedRes.estimatedTokens)
                        lastUsefulOutput = fixedRes.text
                        if (mode == ExecutionMode.CODING) {
                            primaryCodeOutput.clear()
                            primaryCodeOutput.append(fixedRes.text)
                        }
                        db.taskDao().updateStep(
                            TaskStepEntity(
                                id = fixStepId,
                                taskId = taskId,
                                orderIndex = stepRecords.size + retryAttempt,
                                agentId = fixer.id,
                                agentName = fixer.name,
                                stageTitle = if (lang == AppLanguage.BENGALI) "সংশোধন সম্পন্ন #$retryAttempt" else "Corrected #$retryAttempt",
                                status = PipelineStepStatus.VERIFIED.name,
                                outputPreview = fixedRes.text.take(180).replace('\n', ' '),
                                fullOutput = fixedRes.text,
                                retryCount = retryAttempt,
                                durationMs = System.currentTimeMillis() - fixStart,
                                tokensUsed = fixedRes.estimatedTokens
                            )
                        )
                    } else {
                        verificationNote = "Unresolved static items: ${qa.criticalIssues.joinToString("; ")}"
                        break
                    }
                }
            }

            // If coding output contains // FILE: blocks, save them into Project Workspace with backup!
            val extractedFiles = CodeOutputParser.extractFiles(
                if (primaryCodeOutput.isNotEmpty()) primaryCodeOutput.toString() else lastUsefulOutput
            )
            var savedProjectHint = ""
            if (extractedFiles.isNotEmpty()) {
                val projName = prompt.take(28).replace(Regex("[^a-zA-Z0-9\\s_-]"), "").trim()
                    .ifEmpty { "AI Project" }
                val projectId = saveProjectFiles(
                    projectName = projName,
                    description = "Generated by AI Master 100 (${extractedFiles.size} files)",
                    files = extractedFiles.map { it.relativePath to it.content }
                )
                savedProjectHint = if (lang == AppLanguage.BENGALI) {
                    "\n\n---\n✅ **${extractedFiles.size}টি প্রজেক্ট ফাইল** Workspace-এ সংরক্ষিত হয়েছে (Project #$projectId)। Tasks ট্যাব থেকে ফাইল দেখুন, এডিট করুন বা ZIP এক্সপোর্ট করুন।"
                } else {
                    "\n\n---\n✅ Saved **${extractedFiles.size} project files** to Workspace (Project #$projectId). Open the Tasks tab to inspect, edit, revert backups, or export as ZIP."
                }
            }

            val finalMessage = if (verificationNote.isNotBlank() && mode == ExecutionMode.CODING) {
                "$lastUsefulOutput\n\n> **Verification:** $verificationNote$savedProjectHint"
            } else {
                "$lastUsefulOutput$savedProjectHint"
            }

            val primaryAgent = stepRecords.lastOrNull()?.first
            db.chatDao().insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    sender = "assistant",
                    agentId = primaryAgent?.id ?: 1,
                    agentName = if (stepRecords.size > 1) "Master AI (${stepRecords.size} agents)" else (primaryAgent?.name ?: "Master AI"),
                    text = finalMessage,
                    attachmentSummary = "",
                    localImagePath = null,
                    isError = false,
                    timestamp = System.currentTimeMillis()
                )
            )
            db.chatDao().updateSessionMeta(
                sessionId = sessionId,
                modeCode = mode.code,
                pinnedAgentId = if (mode == ExecutionMode.MANUAL) selectedAgentIds.firstOrNull() else null,
                updatedAt = System.currentTimeMillis()
            )
            db.taskDao().getTaskById(taskId)?.let { t ->
                db.taskDao().updateTask(
                    t.copy(
                        status = "COMPLETED",
                        finalOutput = finalMessage,
                        totalTokens = totalTokens,
                        verificationNote = verificationNote,
                        completedAt = System.currentTimeMillis()
                    )
                )
            }

            if (currentSettings.voiceAutoSpeak) {
                _ttsSpeakEvent.tryEmit(finalMessage.take(600))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Pipeline timed out", e)
            val msg = if (lang == AppLanguage.BENGALI)
                "সময়সীমা শেষ হয়েছে (Timeout)। অনুগ্রহ করে আবার চেষ্টা করুন।"
            else "Generation timed out. Please try again."
            failTask(taskId, sessionId, msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Pipeline failed", e)
            val msg = e.localizedMessage ?: "AI request failed."
            failTask(taskId, sessionId, msg)
        } finally {
            _isRunningTask.value = false
            _busyAgentsMap.value = emptyMap()
            _streamingText.value = ""
            _streamingAgentName.value = ""
            currentTaskIdForCancel = null
        }
    }

    private suspend fun failTask(taskId: Long, sessionId: Long, message: String) {
        db.taskDao().getTaskById(taskId)?.let { t ->
            db.taskDao().updateTask(
                t.copy(status = "FAILED", errorMessage = message, completedAt = System.currentTimeMillis())
            )
        }
        emitErrorToChat(sessionId, message)
    }

    private suspend fun emitErrorToChat(sessionId: Long, message: String) {
        db.chatDao().insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                sender = "assistant",
                agentId = 1,
                agentName = "Master AI",
                text = message,
                attachmentSummary = "",
                localImagePath = null,
                isError = true,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    private suspend fun ensureActiveSessionId(): Long {
        _activeSessionId.value?.let { return it }
        val newId = db.chatDao().insertSession(
            ChatSessionEntity(
                title = "New Chat",
                modeCode = _executionMode.value.code,
                pinnedAgentId = null,
                updatedAt = System.currentTimeMillis()
            )
        )
        _activeSessionId.value = newId
        return newId
    }

    private suspend fun recordTokens(agentId: Int, modelName: String, tokens: Int) {
        db.usageDao().recordUsage(
            TokenUsageEntity(
                dayKey = todayKey(),
                agentId = agentId,
                modelName = modelName,
                tokensEstimated = tokens,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    // ---- Image Studio (Nano Banana 2.1) ----
    fun generateImage(prompt: String, inputBitmap: Bitmap?, aspectRatio: String) {
        if (prompt.isBlank()) return
        if (!NetworkUtils.isOnline(getApplication())) {
            _imageStudioState.value = ImageStudioState.Error(
                if (settings.value.language == AppLanguage.BENGALI) "ইন্টারনেট সংযোগ নেই।"
                else "No internet connection."
            )
            return
        }
        viewModelScope.launch {
            _imageStudioState.value = ImageStudioState.Loading
            try {
                val bmp = aiRepository.generateOrEditImage(
                    prompt = prompt,
                    inputBitmap = inputBitmap,
                    aspectRatio = aspectRatio,
                    modelName = settings.value.imageModel
                )
                val savedPath = fileManager.saveGeneratedImageInternally(bmp)
                recordTokens(46, settings.value.imageModel, 1200)
                _imageStudioState.value = ImageStudioState.Success(bmp, prompt, savedPath)
                val sid = ensureActiveSessionId()
                db.chatDao().insertMessage(
                    ChatMessageEntity(
                        sessionId = sid,
                        sender = "assistant",
                        agentId = 46,
                        agentName = "Image Creator (#46)",
                        text = prompt,
                        attachmentSummary = "Generated Image ($aspectRatio)",
                        localImagePath = savedPath,
                        isError = false,
                        timestamp = System.currentTimeMillis()
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageStudioState.value = ImageStudioState.Error(
                    e.localizedMessage ?: "Image generation failed."
                )
            }
        }
    }

    fun saveGeneratedImageToUri(uri: Uri, bitmap: Bitmap) {
        viewModelScope.launch {
            try {
                fileManager.saveBitmapToUri(uri, bitmap)
                emitToast(
                    if (settings.value.language == AppLanguage.BENGALI) "ছবি সংরক্ষিত হয়েছে!"
                    else "Image saved successfully!"
                )
            } catch (e: Exception) {
                emitToast(e.localizedMessage ?: "Failed to save image.")
            }
        }
    }

    // ---- Voice Mode (SpeechRecognizer -> Voice Assistant #76 -> TTS) ----
    fun runVoiceQuery(spokenText: String) {
        val text = spokenText.trim()
        if (text.isEmpty()) return
        if (!NetworkUtils.isOnline(getApplication())) {
            _voiceReplyState.value = if (settings.value.language == AppLanguage.BENGALI)
                "ইন্টারনেট সংযোগ নেই।" else "No internet connection."
            return
        }
        viewModelScope.launch {
            _voiceLoading.value = true
            _voiceReplyState.value = null
            try {
                val voiceAgent = agents.value.find { it.id == 76 } ?: agents.value.first()
                val res = aiRepository.generateStreamingText(
                    preferredModel = voiceAgent.modelName,
                    fallbackModel = settings.value.fallbackModel,
                    systemPrompt = PromptBuilder.buildAgentSystemPrompt(voiceAgent, settings.value, emptyList()),
                    userPrompt = text,
                    onChunk = { _voiceReplyState.value = it }
                )
                recordTokens(76, res.modelUsed, res.estimatedTokens)
                _voiceReplyState.value = res.text
                _ttsSpeakEvent.tryEmit(res.text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice query failed", e)
                _voiceReplyState.value = e.localizedMessage ?: "Voice query failed."
            } finally {
                _voiceLoading.value = false
            }
        }
    }

    // ---- Project Workspace & ZIP ----
    private suspend fun saveProjectFiles(
        projectName: String,
        description: String,
        files: List<Pair<String, String>>
    ): Long {
        val now = System.currentTimeMillis()
        val projectId = db.projectDao().insertProject(
            ProjectEntity(name = projectName, description = description, createdAt = now, updatedAt = now)
        )
        files.forEach { (path, content) ->
            val existing = db.projectDao().findFile(projectId, path)
            db.projectDao().upsertFile(
                ProjectFileEntity(
                    id = existing?.id ?: 0,
                    projectId = projectId,
                    relativePath = path,
                    content = content,
                    backupContent = existing?.content,
                    language = detectLanguageFromPath(path),
                    updatedAt = now
                )
            )
        }
        return projectId
    }

    fun updateProjectFile(file: com.example.data.model.ProjectFileEntry, newContent: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            db.projectDao().upsertFile(
                ProjectFileEntity(
                    id = file.id,
                    projectId = file.projectId,
                    relativePath = file.relativePath,
                    content = newContent,
                    backupContent = file.content, // Always back up previous version before edit!
                    language = file.language,
                    updatedAt = now
                )
            )
            db.projectDao().touchProject(file.projectId, now)
            emitToast(
                if (settings.value.language == AppLanguage.BENGALI) "ফাইল সংরক্ষিত হয়েছে (আগের সংস্করণ ব্যাকআপে আছে)।"
                else "File saved (previous version kept in backup)."
            )
        }
    }

    fun revertProjectFile(file: com.example.data.model.ProjectFileEntry) {
        val backup = file.backupContent ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            db.projectDao().upsertFile(
                ProjectFileEntity(
                    id = file.id,
                    projectId = file.projectId,
                    relativePath = file.relativePath,
                    content = backup,
                    backupContent = file.content,
                    language = file.language,
                    updatedAt = now
                )
            )
            db.projectDao().touchProject(file.projectId, now)
            emitToast(
                if (settings.value.language == AppLanguage.BENGALI) "আগের সংস্করণ পুনরুদ্ধার হয়েছে।"
                else "Reverted to backup version."
            )
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            db.projectDao().deleteProject(projectId)
            if (_openProjectId.value == projectId) _openProjectId.value = null
            emitToast(
                if (settings.value.language == AppLanguage.BENGALI) "প্রজেক্ট মুছে ফেলা হয়েছে।"
                else "Project deleted."
            )
        }
    }

    fun exportProjectZip(uri: Uri, projectId: Long) {
        viewModelScope.launch {
            try {
                val files = db.projectDao().getFilesOnce(projectId).map {
                    com.example.data.model.ProjectFileEntry(
                        it.id, it.projectId, it.relativePath, it.content, it.backupContent, it.language, it.updatedAt
                    )
                }
                if (files.isEmpty()) {
                    emitToast("No files to export.")
                    return@launch
                }
                fileManager.exportProjectZip(uri, files)
                emitToast(
                    if (settings.value.language == AppLanguage.BENGALI)
                        "প্রজেক্ট ZIP এক্সপোর্ট সম্পন্ন (${files.size}টি ফাইল)।"
                    else "Exported project ZIP (${files.size} files)."
                )
            } catch (e: Exception) {
                emitToast(e.localizedMessage ?: "ZIP export failed.")
            }
        }
    }

    // ---- Centralized Settings & Agents ----
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsStore.updateSettings(transform)
        }
    }

    fun updateAgent(agent: AiAgentConfig) {
        viewModelScope.launch {
            db.agentDao().updateAgent(agent.toEntity())
            emitToast(
                if (settings.value.language == AppLanguage.BENGALI)
                    "${agent.name} সেটিংস সংরক্ষিত হয়েছে।"
                else "${agent.name} settings saved."
            )
        }
    }

    fun toggleAgentEnabled(agentId: Int, enabled: Boolean) {
        viewModelScope.launch {
            db.agentDao().setEnabled(agentId, enabled)
        }
    }

    fun setAllAgentsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            db.agentDao().setAllEnabled(enabled)
        }
    }

    fun applyGlobalModelToAgents(modelId: String) {
        viewModelScope.launch {
            settingsStore.updateSettings { it.copy(defaultModel = modelId) }
            db.agentDao().applyGlobalTextModel(modelId)
            emitToast(
                if (settings.value.language == AppLanguage.BENGALI) "সব টেক্সট AI-এ মডেল প্রয়োগ হয়েছে।"
                else "Applied model to all text agents."
            )
        }
    }

    // ---- Memory Management (isolated from projects & settings!) ----
    fun addMemory(content: String, scope: String = "preference") {
        if (content.isBlank()) return
        viewModelScope.launch {
            db.memoryDao().insertMemory(
                MemoryFactEntity(scope = scope, content = content.trim(), createdAt = System.currentTimeMillis())
            )
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            db.memoryDao().deleteMemory(id)
        }
    }

    fun clearAiMemoryOnly() {
        viewModelScope.launch {
            db.memoryDao().clearAllMemories()
            emitToast(
                if (settings.value.language == AppLanguage.BENGALI)
                    "AI মেমোরি পরিষ্কার হয়েছে (প্রজেক্ট ফাইল ও সেটিংস অক্ষত আছে)।"
                else "AI memory cleared (projects and settings preserved)."
            )
        }
    }

    fun clearTaskHistory() {
        viewModelScope.launch {
            db.taskDao().clearAllTasks()
        }
    }

    fun clearUsageStats() {
        viewModelScope.launch {
            db.usageDao().clearUsage()
        }
    }

    // ---- Backup & Restore JSON ----
    fun exportBackupJson(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = BackupSerializer.toJson(
                    settings = settings.value,
                    agents = agents.value,
                    memories = memories.value,
                    includeMemory = settings.value.backupIncludeMemory
                )
                fileManager.writeTextToUri(uri, json)
                emitToast(
                    if (settings.value.language == AppLanguage.BENGALI) "ব্যাকআপ JSON সংরক্ষিত হয়েছে!"
                    else "Backup JSON exported!"
                )
            } catch (e: Exception) {
                emitToast(e.localizedMessage ?: "Backup export failed.")
            }
        }
    }

    fun importBackupJson(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = fileManager.readTextFromUri(uri)
                val restored = BackupSerializer.fromJson(text)
                settingsStore.updateSettings { restored.settings }
                if (restored.agents.isNotEmpty()) {
                    db.agentDao().insertAll(restored.agents.map { it.toEntity() })
                }
                if (restored.memories.isNotEmpty()) {
                    restored.memories.forEach { m ->
                        db.memoryDao().insertMemory(
                            MemoryFactEntity(scope = m.scope, content = m.content, createdAt = m.createdAt)
                        )
                    }
                }
                emitToast(
                    if (settings.value.language == AppLanguage.BENGALI) "ব্যাকআপ পুনরুদ্ধার সম্পন্ন!"
                    else "Backup restored successfully!"
                )
            } catch (e: Exception) {
                emitToast(e.localizedMessage ?: "Invalid backup JSON file.")
            }
        }
    }

    private fun emitToast(msg: String) {
        _toastMessage.tryEmit(msg)
    }
}
