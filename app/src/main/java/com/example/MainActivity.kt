package com.example

import android.graphics.Bitmap
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.configureAppCheck
import com.example.data.model.AiAgentConfig
import com.example.data.model.AppLanguage
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.AgentEditDialog
import com.example.ui.screens.AgentsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageStudioSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.VoiceAssistantSheet
import com.example.ui.theme.AiMasterTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            AiMasterTheme(
                themeMode = settings.themeMode,
                isBengali = settings.language == AppLanguage.BENGALI
            ) {
                AiMasterRootApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AiMasterRootApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val agents by viewModel.agents.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val executionMode by viewModel.executionMode.collectAsStateWithLifecycle()
    val selectedAgentId by viewModel.selectedAgentId.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val openProjectId by viewModel.openProjectId.collectAsStateWithLifecycle()
    val openProjectFiles by viewModel.openProjectFiles.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val isRunningTask by viewModel.isRunningTask.collectAsStateWithLifecycle()
    val streamingAgentName by viewModel.streamingAgentName.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val pendingPlan by viewModel.pendingPlan.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val usageSummary by viewModel.usageSummary.collectAsStateWithLifecycle()
    val showImageSheet by viewModel.showImageSheet.collectAsStateWithLifecycle()
    val imageStudioState by viewModel.imageStudioState.collectAsStateWithLifecycle()
    val showVoiceSheet by viewModel.showVoiceSheet.collectAsStateWithLifecycle()
    val voiceLoading by viewModel.voiceLoading.collectAsStateWithLifecycle()
    val voiceReplyState by viewModel.voiceReplyState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var editingAgent by remember { mutableStateOf<AiAgentConfig?>(null) }
    var pendingExportProjectId by remember { mutableStateOf<Long?>(null) }
    var pendingSaveBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val isBn = settings.language == AppLanguage.BENGALI

    // Real Android Text-to-Speech engine
    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsRef.value?.language = if (isBn) Locale("bn", "BD") else Locale.US
            }
        }
        ttsRef.value = tts
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.ttsSpeakEvent.collect { text ->
            val engine = ttsRef.value
            if (engine != null) {
                engine.language = if (settings.language == AppLanguage.BENGALI) Locale("bn", "BD") else Locale.US
                engine.setSpeechRate(settings.voiceSpeechRate)
                engine.speak(text.take(800), TextToSpeech.QUEUE_FLUSH, null, "ai_master_reply")
            }
        }
    }

    // Zero-permission Photo Picker for images
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.addAttachment(uri)
    }

    // Zero-permission SAF Document Picker for PDF, ZIP, TXT, CSV, Code files
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.addAttachment(uri)
    }

    // SAF ZIP Export launcher
    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val pid = pendingExportProjectId
        if (uri != null && pid != null) {
            viewModel.exportProjectZip(uri, pid)
        }
        pendingExportProjectId = null
    }

    // SAF Image PNG Save launcher
    val saveImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bmp = pendingSaveBitmap
        if (uri != null && bmp != null) {
            viewModel.saveGeneratedImageToUri(uri, bmp)
        }
        pendingSaveBitmap = null
    }

    // SAF Backup JSON Export & Restore launchers
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupJson(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackupJson(uri)
    }

    // Navigate back to Home tab when on a secondary tab
    if (activeTab != AppTab.HOME && openProjectId == null) {
        BackHandler { viewModel.selectTab(AppTab.HOME) }
    }

    val onCopyFeedback: () -> Unit = {
        // Quick unobtrusive confirmation
        ttsRef.value?.let { }
    }

    val navItems = listOf(
        Triple(AppTab.HOME, if (isBn) "হোম" else "Home", Pair(Icons.Filled.Home, Icons.Outlined.Home)),
        Triple(AppTab.AGENTS, if (isBn) "১০০ AI" else "Agents", Pair(Icons.Filled.Groups, Icons.Outlined.Groups)),
        Triple(AppTab.TASKS, if (isBn) "টাস্ক" else "Tasks", Pair(Icons.Filled.TaskAlt, Icons.Outlined.TaskAlt)),
        Triple(AppTab.SETTINGS, if (isBn) "সেটিংস" else "Settings", Pair(Icons.Filled.Settings, Icons.Outlined.Settings))
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        when (activeTab) {
                            AppTab.HOME -> HomeScreen(
                                settings = settings,
                                agents = agents,
                                executionMode = executionMode,
                                selectedAgentId = selectedAgentId,
                                sessions = sessions,
                                activeSessionId = activeSessionId,
                                messages = messages,
                                projects = projects,
                                pendingAttachments = pendingAttachments,
                                isRunningTask = isRunningTask,
                                streamingAgentName = streamingAgentName,
                                streamingText = streamingText,
                                pendingPlan = pendingPlan,
                                onSelectMode = viewModel::selectMode,
                                onPickManualAgent = { viewModel.selectTab(AppTab.AGENTS) },
                                onNewChat = viewModel::createNewChat,
                                onSelectSession = viewModel::selectSession,
                                onDeleteSession = viewModel::deleteSession,
                                onSendPrompt = viewModel::submitPrompt,
                                onCancelTask = viewModel::cancelActiveTask,
                                onApprovePlan = viewModel::approvePendingPlan,
                                onDismissPlan = viewModel::dismissPendingPlan,
                                onPickImage = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onPickFile = {
                                    filePickerLauncher.launch(arrayOf("*/*"))
                                },
                                onOpenVoice = { viewModel.openVoiceSheet(true) },
                                onRemoveAttachment = viewModel::removeAttachment,
                                onOpenProject = { pid ->
                                    viewModel.openProject(pid)
                                    viewModel.selectTab(AppTab.TASKS)
                                },
                                onOpenTasksTab = { viewModel.selectTab(AppTab.TASKS) },
                                onCopyFeedback = onCopyFeedback
                            )

                            AppTab.AGENTS -> AgentsScreen(
                                agents = agents,
                                language = settings.language,
                                onToggleEnabled = viewModel::toggleAgentEnabled,
                                onChatWithAgent = viewModel::startChatWithAgent,
                                onEditAgent = { editingAgent = it }
                            )

                            AppTab.TASKS -> TasksScreen(
                                tasks = tasks,
                                projects = projects,
                                openProjectId = openProjectId,
                                openProjectFiles = openProjectFiles,
                                language = settings.language,
                                onCancelTask = viewModel::cancelActiveTask,
                                onClearHistory = viewModel::clearTaskHistory,
                                onOpenProject = viewModel::openProject,
                                onImportZip = { filePickerLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                                onExportProjectZip = { pid ->
                                    pendingExportProjectId = pid
                                    val name = projects.find { it.id == pid }?.name?.replace(" ", "_") ?: "project"
                                    exportZipLauncher.launch("${name}.zip")
                                },
                                onSaveProjectFile = viewModel::updateProjectFile,
                                onRevertProjectFile = viewModel::revertProjectFile,
                                onDeleteProject = viewModel::deleteProject,
                                onCopyFeedback = onCopyFeedback
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                agents = agents,
                                memories = memories,
                                usageSummary = usageSummary,
                                onUpdateSettings = viewModel::updateSettings,
                                onOpenAgentsTab = { viewModel.selectTab(AppTab.AGENTS) },
                                onSetAllAgentsEnabled = viewModel::setAllAgentsEnabled,
                                onApplyGlobalModel = viewModel::applyGlobalModelToAgents,
                                onAddMemory = { viewModel.addMemory(it) },
                                onDeleteMemory = viewModel::deleteMemory,
                                onClearMemoryOnly = viewModel::clearAiMemoryOnly,
                                onClearUsage = viewModel::clearUsageStats,
                                onExportBackup = {
                                    exportBackupLauncher.launch("ai_master_100_backup.json")
                                },
                                onImportBackup = {
                                    importBackupLauncher.launch(arrayOf("application/json", "text/*"))
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Per-Agent Customization Dialog
    editingAgent?.let { agent ->
        AgentEditDialog(
            agent = agent,
            language = settings.language,
            onDismiss = { editingAgent = null },
            onSave = { updated ->
                viewModel.updateAgent(updated)
                editingAgent = null
            }
        )
    }

    // Image Studio Bottom Sheet (Nano Banana 2.1)
    if (showImageSheet) {
        ImageStudioSheet(
            language = settings.language,
            defaultAspectRatio = settings.imageAspectRatio,
            state = imageStudioState,
            onDismiss = { viewModel.openImageSheet(false) },
            onGenerate = viewModel::generateImage,
            onSaveImage = { bmp ->
                pendingSaveBitmap = bmp
                saveImageLauncher.launch("ai_master_image_${System.currentTimeMillis()}.png")
            }
        )
    }

    // Voice Assistant Bottom Sheet (SpeechRecognizer + TTS)
    if (showVoiceSheet) {
        VoiceAssistantSheet(
            language = settings.language,
            isLoading = voiceLoading,
            replyText = voiceReplyState,
            onDismiss = { viewModel.openVoiceSheet(false) },
            onSubmitTranscript = viewModel::runVoiceQuery
        )
    }
}
