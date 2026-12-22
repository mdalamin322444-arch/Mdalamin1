package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiAgentConfig
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.ExecutionMode
import com.example.data.model.PendingAttachment
import com.example.data.model.PendingExecutionPlan
import com.example.data.model.ProjectWorkspace
import com.example.ui.components.RichMessageBody
import com.example.ui.components.StatusPill
import com.example.ui.components.agentIconVector
import com.example.ui.components.categoryAccent
import com.example.ui.theme.EmeraldSuccess
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    agents: List<AiAgentConfig>,
    executionMode: ExecutionMode,
    selectedAgentId: Int,
    sessions: List<ChatSession>,
    activeSessionId: Long?,
    messages: List<ChatMessage>,
    projects: List<ProjectWorkspace>,
    pendingAttachments: List<PendingAttachment>,
    isRunningTask: Boolean,
    streamingAgentName: String,
    streamingText: String,
    pendingPlan: PendingExecutionPlan?,
    onSelectMode: (ExecutionMode) -> Unit,
    onPickManualAgent: () -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onSendPrompt: (String) -> Unit,
    onCancelTask: () -> Unit,
    onApprovePlan: () -> Unit,
    onDismissPlan: () -> Unit,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onOpenVoice: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onOpenProject: (Long) -> Unit,
    onOpenTasksTab: () -> Unit,
    onCopyFeedback: () -> Unit
) {
    val isBn = settings.language == AppLanguage.BENGALI
    var inputText by rememberSaveable { mutableStateOf("") }
    var showHistoryMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val enabledCount = remember(agents) { agents.count { it.enabled } }
    val busyCount = remember(agents) { agents.count { it.isBusy } }
    val selectedAgent = remember(agents, selectedAgentId) { agents.find { it.id == selectedAgentId } }

    LaunchedEffect(messages.size, streamingText.length) {
        if (messages.isNotEmpty() || streamingText.isNotEmpty()) {
            val target = messages.size + (if (streamingText.isNotEmpty()) 1 else 0)
            if (target > 0) {
                runCatching { listState.animateScrollToItem(target) }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Image(
                    painter = painterResource(id = R.drawable.img_master_avatar_1797904119917),
                    contentDescription = settings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = settings.appName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            label = if (isBn) "$enabledCount/100 চালু" else "$enabledCount/100 Active",
                            color = EmeraldSuccess
                        )
                        if (busyCount > 0) {
                            StatusPill(
                                label = if (isBn) "$busyCount কাজ করছে" else "$busyCount Running",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(
                        onClick = { showHistoryMenu = true },
                        modifier = Modifier.testTag("chat_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = if (isBn) "চ্যাট ইতিহাস" else "Chat History"
                        )
                    }
                    DropdownMenu(
                        expanded = showHistoryMenu,
                        onDismissRequest = { showHistoryMenu = false }
                    ) {
                        if (sessions.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text(if (isBn) "কোনো পুরোনো চ্যাট নেই" else "No chat history") },
                                onClick = { showHistoryMenu = false }
                            )
                        } else {
                            sessions.take(12).forEach { s ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.widthIn(min = 200.dp, max = 260.dp)
                                        ) {
                                            Text(
                                                text = s.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (s.id == activeSessionId) FontWeight.Bold else FontWeight.Normal,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    onDeleteSession(s.id)
                                                    showHistoryMenu = false
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete chat",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        onSelectSession(s.id)
                                        showHistoryMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (isBn) "নতুন চ্যাট" else "New Chat"
                    )
                }
            }
        }

        // Execution Mode Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExecutionMode.entries.forEach { mode ->
                val icon = when (mode) {
                    ExecutionMode.AUTO -> Icons.Rounded.AutoAwesome
                    ExecutionMode.MANUAL -> Icons.Rounded.SmartToy
                    ExecutionMode.CODING -> Icons.Rounded.Code
                    ExecutionMode.IMAGE -> Icons.Rounded.Image
                    ExecutionMode.VOICE -> Icons.Rounded.Mic
                }
                FilterChip(
                    selected = executionMode == mode,
                    onClick = { onSelectMode(mode) },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(mode.label(settings.language)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("mode_chip_${mode.code}")
                )
            }
        }

        // Manual Agent Indicator Bar
        AnimatedVisibility(visible = executionMode == ExecutionMode.MANUAL && selectedAgent != null) {
            if (selectedAgent != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onPickManualAgent() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = agentIconVector(selectedAgent.iconKey),
                            contentDescription = null,
                            tint = categoryAccent(selectedAgent.category),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "#${selectedAgent.id} ${selectedAgent.name}",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (isBn) "পরিবর্তন" else "Change",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Chat Feed + Hero Welcome + Live Progress
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Welcome hero when chat is empty
            if (messages.isEmpty()) {
                item(key = "hero_banner") {
                    HeroWelcomeCard(
                        appName = settings.appName,
                        isBn = isBn,
                        enabledCount = enabledCount,
                        onQuickPrompt = { prompt ->
                            onSelectMode(if (prompt.contains("ক্যালকুলেটর") || prompt.contains("calculator", true)) ExecutionMode.CODING else ExecutionMode.AUTO)
                            onSendPrompt(prompt)
                        },
                        onOpenAgents = onPickManualAgent
                    )
                }

                if (projects.isNotEmpty()) {
                    item(key = "recent_projects") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "সাম্প্রতিক প্রজেক্ট" else "Recent Projects",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                TextButton(onClick = onOpenTasksTab) {
                                    Text(if (isBn) "সব দেখুন" else "View all")
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(projects.take(6), key = { it.id }) { proj ->
                                    Card(
                                        onClick = { onOpenProject(proj.id) },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        modifier = Modifier.width(190.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.FolderZip,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = proj.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = if (isBn) "${proj.fileCount}টি ফাইল" else "${proj.fileCount} files",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Chat messages
            items(messages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    agents = agents,
                    onCopyFeedback = onCopyFeedback
                )
            }

            // Live Streaming Card
            if (isRunningTask) {
                item(key = "streaming_card") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = streamingAgentName.ifBlank { "Master AI" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                TextButton(
                                    onClick = onCancelTask,
                                    modifier = Modifier.testTag("cancel_running_task_button")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "বাতিল" else "Cancel")
                                }
                            }
                            if (streamingText.isNotBlank()) {
                                RichMessageBody(text = streamingText, onCopied = onCopyFeedback)
                            }
                        }
                    }
                }
            }

            // Pending Execution Plan Confirmation
            if (pendingPlan != null) {
                item(key = "plan_approval") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) "কাজের পরিকল্পনা অনুমোদন করুন" else "Approve Execution Plan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = pendingPlan.planSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                pendingPlan.selectedAgentIds.forEach { id ->
                                    val ag = agents.find { it.id == id }
                                    if (ag != null) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                        ) {
                                            Text(
                                                text = "#${ag.id} ${ag.name}",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = onDismissPlan,
                                    modifier = Modifier.weight(1f).testTag("plan_cancel_button")
                                ) {
                                    Text(if (isBn) "বাতিল" else "Cancel")
                                }
                                Button(
                                    onClick = onApprovePlan,
                                    modifier = Modifier.weight(1f).testTag("plan_approve_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "শুরু করুন" else "Run Team")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Attachment Chips Row
        AnimatedVisibility(visible = pendingAttachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pendingAttachments.forEach { att ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                        ) {
                            Text(
                                text = att.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 160.dp)
                            )
                            IconButton(
                                onClick = { onRemoveAttachment(att.id) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove attachment",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = when (executionMode) {
                                ExecutionMode.CODING -> if (isBn) "কি অ্যাপ বা কোড তৈরি করতে চান? (যেমন: Android ক্যালকুলেটর)" else "Describe the app or code to build..."
                                ExecutionMode.MANUAL -> if (isBn) "${selectedAgent?.name ?: "AI"}-কে নির্দেশ লিখুন..." else "Message ${selectedAgent?.name ?: "agent"}..."
                                else -> if (isBn) "যেকোনো কাজ লিখুন — Master AI সঠিক টিম নির্বাচন করবে..." else "Ask anything — Master AI will route your team..."
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_prompt_input")
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPickImage,
                            modifier = Modifier.testTag("attach_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = if (isBn) "ছবি যোগ করুন" else "Attach Image",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onPickFile,
                            modifier = Modifier.testTag("attach_file_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = if (isBn) "ফাইল/ZIP/PDF আপলোড" else "Upload File/ZIP/PDF",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = onOpenVoice,
                            modifier = Modifier.testTag("open_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = if (isBn) "ভয়েস সহকারী" else "Voice Assistant",
                                tint = EmeraldSuccess
                            )
                        }
                    }

                    if (isRunningTask) {
                        Button(
                            onClick = onCancelTask,
                            modifier = Modifier.testTag("stop_task_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "থামান" else "Stop")
                        }
                    } else {
                        Button(
                            onClick = {
                                val text = inputText.trim()
                                if (text.isNotEmpty()) {
                                    inputText = ""
                                    onSendPrompt(text)
                                }
                            },
                            enabled = inputText.isNotBlank(),
                            modifier = Modifier.testTag("send_prompt_button")
                        ) {
                            Text(if (isBn) "পাঠান" else "Send")
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroWelcomeCard(
    appName: String,
    isBn: Boolean,
    enabledCount: Int,
    onQuickPrompt: (String) -> Unit,
    onOpenAgents: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_orchestrator_1797904120600),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xE80A0E17),
                            Color(0xB80F172A),
                            Color(0x55131B31)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatusPill(
                label = if (isBn) "Master AI • $enabledCount টি সহকারী প্রস্তুত" else "Master AI • $enabledCount Specialists Ready",
                color = Color(0xFF22D3EE)
            )
            Text(
                text = if (isBn) "একটি নির্দেশ দিন, সঠিক AI টিম কাজ করবে" else "One brief, your specialized AI team",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isBn)
                    "$appName স্বয়ংক্রিয়ভাবে আপনার কাজ পরিকল্পনা, বণ্টন, যাচাই ও একত্র করে।"
                else "$appName plans, routes, reviews, and merges multi-agent results automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickStarterChip(
                    label = if (isBn) "Android ক্যালকুলেটর তৈরি" else "Build Android Calculator",
                    onClick = {
                        onQuickPrompt(
                            if (isBn) "একটি আধুনিক Android ক্যালকুলেটর অ্যাপ তৈরি করো (Jetpack Compose ও Kotlin দিয়ে)"
                            else "Build a modern Android Calculator app using Kotlin and Jetpack Compose"
                        )
                    }
                )
                QuickStarterChip(
                    label = if (isBn) "ব্যবসায়িক পরিকল্পনা" else "Business Plan",
                    onClick = {
                        onQuickPrompt(
                            if (isBn) "একটি ছোট অনলাইন ই-কমার্স ব্যবসার ৩০ দিনের পরিকল্পনা দাও"
                            else "Create a lean 30-day launch plan for a small e-commerce business"
                        )
                    }
                )
                QuickStarterChip(
                    label = if (isBn) "১০০টি AI দেখুন" else "Browse 100 Agents",
                    onClick = onOpenAgents
                )
            }
        }
    }
}

@Composable
private fun QuickStarterChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color(0x33FFFFFF),
        modifier = Modifier.border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(50))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    agents: List<AiAgentConfig>,
    onCopyFeedback: () -> Unit
) {
    val isUser = message.sender == "user"
    val agent = remember(message.agentId, agents) { agents.find { it.id == message.agentId } }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(
                    when {
                        message.isError -> MaterialTheme.colorScheme.errorContainer
                        isUser -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                )
                .border(
                    width = 1.dp,
                    color = when {
                        message.isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        isUser -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isUser) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = agentIconVector(agent?.iconKey ?: "hub"),
                        contentDescription = null,
                        tint = if (message.isError) MaterialTheme.colorScheme.error
                        else if (agent != null) categoryAccent(agent.category)
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = message.agentName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (message.isError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (message.attachmentSummary.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "📎 ${message.attachmentSummary}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            message.localImagePath?.let { path ->
                val bmp = remember(path) {
                    runCatching {
                        val f = File(path)
                        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                    }.getOrNull()
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = message.text,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }

            if (isUser) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            } else {
                RichMessageBody(text = message.text, onCopied = onCopyFeedback)
            }
        }
    }
}
