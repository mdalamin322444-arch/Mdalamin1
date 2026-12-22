package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.computeSimpleDiff
import com.example.data.model.AppLanguage
import com.example.data.model.ProjectFileEntry
import com.example.data.model.ProjectWorkspace
import com.example.data.model.TaskRecord
import com.example.ui.components.RichMessageBody
import com.example.ui.components.StatusPill
import com.example.ui.components.stepStatusColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily

@Composable
fun TasksScreen(
    tasks: List<TaskRecord>,
    projects: List<ProjectWorkspace>,
    openProjectId: Long?,
    openProjectFiles: List<ProjectFileEntry>,
    language: AppLanguage,
    onCancelTask: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenProject: (Long?) -> Unit,
    onImportZip: () -> Unit,
    onExportProjectZip: (Long) -> Unit,
    onSaveProjectFile: (ProjectFileEntry, String) -> Unit,
    onRevertProjectFile: (ProjectFileEntry) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onCopyFeedback: () -> Unit
) {
    val isBn = language == AppLanguage.BENGALI
    var showProjectsTab by remember { mutableStateOf(openProjectId != null) }

    if (openProjectId != null) {
        val project = projects.find { it.id == openProjectId }
        BackHandler { onOpenProject(null) }
        ProjectWorkspaceDetailScreen(
            project = project,
            files = openProjectFiles,
            isBn = isBn,
            onBack = { onOpenProject(null) },
            onExportZip = { onExportProjectZip(openProjectId) },
            onSaveFile = onSaveProjectFile,
            onRevertFile = onRevertProjectFile,
            onDeleteProject = { onDeleteProject(openProjectId) },
            onCopyFeedback = onCopyFeedback
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBn) "টাস্ক ড্যাশবোর্ড" else "Task Dashboard",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (!showProjectsTab && tasks.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_tasks_button")
                    ) {
                        Text(if (isBn) "ইতিহাস মুছুন" else "Clear")
                    }
                } else if (showProjectsTab) {
                    OutlinedButton(
                        onClick = onImportZip,
                        modifier = Modifier.testTag("import_zip_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isBn) "ZIP ইমপোর্ট" else "Import ZIP")
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showProjectsTab,
                    onClick = { showProjectsTab = false },
                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (isBn) "টাস্ক পাইপলাইন (${tasks.size})" else "Tasks (${tasks.size})") },
                    modifier = Modifier.testTag("tab_tasks_pipeline")
                )
                FilterChip(
                    selected = showProjectsTab,
                    onClick = { showProjectsTab = true },
                    leadingIcon = { Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (isBn) "প্রজেক্ট ফাইল (${projects.size})" else "Projects (${projects.size})") },
                    modifier = Modifier.testTag("tab_projects_workspace")
                )
            }
        }

        if (!showProjectsTab) {
            if (tasks.isEmpty()) {
                EmptyDashboardCard(
                    icon = Icons.Rounded.History,
                    title = if (isBn) "এখনও কোনো কাজ চালানো হয়নি" else "No tasks yet",
                    subtitle = if (isBn)
                        "Home স্ক্রিন থেকে যেকোনো নির্দেশ দিন—এখানে প্রতিটি AI-এর অগ্রগতি, যাচাই ও ফলাফল লাইভ দেখাবে।"
                    else "Send any request from Home to monitor live agent steps, retries, and verification here."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(tasks, key = { it.id }) { task ->
                        TaskPipelineCard(
                            task = task,
                            isBn = isBn,
                            onCancelTask = onCancelTask,
                            onCopyFeedback = onCopyFeedback
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        } else {
            if (projects.isEmpty()) {
                EmptyDashboardCard(
                    icon = Icons.Rounded.FolderZip,
                    title = if (isBn) "কোনো প্রজেক্ট ওয়ার্কস্পেস নেই" else "No project workspaces yet",
                    subtitle = if (isBn)
                        "Coding Mode দিয়ে অ্যাপ তৈরি করুন অথবা উপরের বাটন থেকে একটি ZIP প্রজেক্ট আপলোড করুন।"
                    else "Generate a project in Coding Mode or import an existing ZIP archive above."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(projects, key = { it.id }) { proj ->
                        Card(
                            onClick = { onOpenProject(proj.id) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                .testTag("project_card_${proj.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Archive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(proj.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = proj.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        StatusPill(
                                            label = if (isBn) "${proj.fileCount}টি ফাইল" else "${proj.fileCount} files",
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onExportProjectZip(proj.id) },
                                    modifier = Modifier.testTag("export_zip_button_${proj.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = if (isBn) "ZIP এক্সপোর্ট" else "Export ZIP"
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun TaskPipelineCard(
    task: TaskRecord,
    isBn: Boolean,
    onCancelTask: () -> Unit,
    onCopyFeedback: () -> Unit
) {
    var expanded by remember { mutableStateOf(task.status in setOf("RUNNING", "VERIFYING", "FAILED")) }
    val statusColor = when (task.status) {
        "COMPLETED" -> EmeraldSuccess
        "RUNNING", "VERIFYING" -> MaterialTheme.colorScheme.primary
        "FAILED" -> MaterialTheme.colorScheme.error
        "AWAITING_APPROVAL" -> AmberWarning
        else -> MaterialTheme.colorScheme.outline
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(label = task.status, color = statusColor)
                        Text(
                            text = task.mode.label(if (isBn) AppLanguage.BENGALI else AppLanguage.ENGLISH),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (task.totalTokens > 0) {
                            Text(
                                text = "~${task.totalTokens} tok",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = task.prompt,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = if (expanded) 4 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = task.selectedAgentsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }

            if (task.status == "RUNNING" || task.status == "VERIFYING") {
                OutlinedButton(onClick = onCancelTask) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "কাজ বাতিল করুন" else "Cancel Task")
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (task.verificationNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(task.verificationNote, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    if (!task.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = task.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    task.steps.forEach { step ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${step.orderIndex + 1}. #${step.agentId} ${step.agentName}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    StatusPill(
                                        label = if (step.retryCount > 0) "${step.status.name} #${step.retryCount}" else step.status.name,
                                        color = stepStatusColor(step.status)
                                    )
                                }
                                Text(
                                    text = step.stageTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (step.outputPreview.isNotBlank()) {
                                    Text(
                                        text = step.outputPreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (task.finalOutput.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isBn) "চূড়ান্ত ফলাফল:" else "Final Output:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        RichMessageBody(text = task.finalOutput.take(2500), onCopied = onCopyFeedback)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectWorkspaceDetailScreen(
    project: ProjectWorkspace?,
    files: List<ProjectFileEntry>,
    isBn: Boolean,
    onBack: () -> Unit,
    onExportZip: () -> Unit,
    onSaveFile: (ProjectFileEntry, String) -> Unit,
    onRevertFile: (ProjectFileEntry) -> Unit,
    onDeleteProject: () -> Unit,
    onCopyFeedback: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedFileId by remember(files) { mutableStateOf(files.firstOrNull()?.id) }
    val activeFile = files.find { it.id == selectedFileId } ?: files.firstOrNull()
    var editMode by remember(activeFile?.id) { mutableStateOf(false) }
    var showDiff by remember(activeFile?.id) { mutableStateOf(false) }
    var editorText by remember(activeFile?.id, activeFile?.content) { mutableStateOf(activeFile?.content.orEmpty()) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("workspace_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text(
                        text = project?.name ?: "Project Workspace",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isBn) "${files.size}টি ফাইল সংরক্ষিত" else "${files.size} files stored",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row {
                IconButton(onClick = onExportZip, modifier = Modifier.testTag("workspace_export_zip_button")) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export ZIP")
                }
                IconButton(onClick = onDeleteProject, modifier = Modifier.testTag("workspace_delete_button")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        // File Tabs Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            files.forEach { file ->
                val shortName = file.relativePath.substringAfterLast('/')
                FilterChip(
                    selected = activeFile?.id == file.id,
                    onClick = {
                        selectedFileId = file.id
                        editMode = false
                        showDiff = false
                    },
                    leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text(shortName) }
                )
            }
        }

        if (activeFile != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeFile.relativePath,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(activeFile.content))
                            onCopyFeedback()
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                        }
                        if (activeFile.backupContent != null) {
                            IconButton(onClick = { showDiff = !showDiff; editMode = false }) {
                                Icon(Icons.Rounded.Difference, contentDescription = "Diff", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onRevertFile(activeFile) }) {
                                Icon(Icons.Rounded.Restore, contentDescription = "Revert", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { editMode = !editMode; showDiff = false }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                item {
                    when {
                        editMode -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = editorText,
                                    onValueChange = { editorText = it },
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    minLines = 14,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        onSaveFile(activeFile, editorText)
                                        editMode = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBn) "সংরক্ষণ করুন (আগের ভার্সন ব্যাকআপে থাকবে)" else "Save (Backs up previous version)")
                                }
                            }
                        }
                        showDiff && activeFile.backupContent != null -> {
                            val diff = remember(activeFile.backupContent, activeFile.content) {
                                computeSimpleDiff(activeFile.backupContent, activeFile.content)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(12.dp)
                                ) {
                                    diff.forEach { line ->
                                        val bg = when (line.prefix) {
                                            '+' -> Color(0x2210B981)
                                            '-' -> Color(0x22FB7185)
                                            else -> Color.Transparent
                                        }
                                        val fg = when (line.prefix) {
                                            '+' -> EmeraldSuccess
                                            '-' -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                        Text(
                                            text = "${line.prefix} ${line.text}",
                                            fontFamily = MonoFontFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = fg,
                                            modifier = Modifier.background(bg).padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            ) {
                                Text(
                                    text = activeFile.content,
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDashboardCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(28.dp).fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
