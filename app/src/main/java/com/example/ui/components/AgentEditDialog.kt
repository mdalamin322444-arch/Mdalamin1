package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AiAgentConfig
import com.example.data.model.AppLanguage
import com.example.data.model.SupportedModel

private val selectableIcons = listOf(
    "hub", "code", "android", "image", "edit", "calculate", "mic", "business_center",
    "shield", "psychology", "route", "bug_report", "build", "palette", "folder_zip", "smart_toy"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgentEditDialog(
    agent: AiAgentConfig,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (AiAgentConfig) -> Unit
) {
    val isBn = language == AppLanguage.BENGALI
    var name by remember { mutableStateOf(agent.name) }
    var iconKey by remember { mutableStateOf(agent.iconKey) }
    var roleEn by remember { mutableStateOf(agent.roleEn) }
    var roleBn by remember { mutableStateOf(agent.roleBn) }
    var systemPrompt by remember { mutableStateOf(agent.systemPrompt) }
    var modelName by remember { mutableStateOf(agent.modelName) }
    var enabled by remember { mutableStateOf(agent.enabled) }
    var priority by remember { mutableFloatStateOf(agent.priority.toFloat()) }
    var taskTypes by remember { mutableStateOf(agent.taskTypes) }
    var collaborators by remember { mutableStateOf(agent.collaborators) }
    var maxTimeout by remember { mutableIntStateOf(agent.maxTimeoutSeconds) }
    var maxRetries by remember { mutableIntStateOf(agent.maxRetries) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(categoryAccent(agent.category).copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = agentIconVector(iconKey),
                                contentDescription = name,
                                tint = categoryAccent(agent.category),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "#${agent.id} ${agent.name}",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = agent.category.label(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        modifier = Modifier.testTag("agent_edit_enabled_switch")
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isBn) "AI-এর নাম" else "Agent Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("agent_edit_name_input")
                )

                Text(
                    text = if (isBn) "আইকন নির্বাচন করুন" else "Icon",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectableIcons.forEach { key ->
                        val selected = key == iconKey
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { iconKey = key }
                        ) {
                            Icon(
                                imageVector = agentIconVector(key),
                                contentDescription = key,
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = roleBn,
                    onValueChange = { roleBn = it },
                    label = { Text(if (isBn) "কাজের বিবরণ (বাংলা)" else "Role Description (Bangla)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = roleEn,
                    onValueChange = { roleEn = it },
                    label = { Text(if (isBn) "কাজের বিবরণ (English)" else "Role Description (English)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    label = { Text(if (isBn) "System Prompt / নির্দেশনা" else "System Prompt / Instructions") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("agent_edit_prompt_input")
                )

                Text(
                    text = if (isBn) "AI Model" else "AI Model",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupportedModel.entries.forEach { m ->
                        FilterChip(
                            selected = modelName == m.id,
                            onClick = { modelName = m.id },
                            label = { Text(m.label) }
                        )
                    }
                }

                Column {
                    Text(
                        text = if (isBn) "অগ্রাধিকার (Priority): ${priority.toInt()}/10"
                        else "Priority: ${priority.toInt()}/10",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = priority,
                        onValueChange = { priority = it },
                        valueRange = 1f..10f,
                        steps = 8
                    )
                }

                OutlinedTextField(
                    value = taskTypes,
                    onValueChange = { taskTypes = it },
                    label = { Text(if (isBn) "কোন ধরনের কাজ গ্রহণ করবে (comma-separated)" else "Accepted Task Types") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = collaborators,
                    onValueChange = { collaborators = it },
                    label = { Text(if (isBn) "সহযোগী AI ID সমূহ (যেমন 1,5,25)" else "Collaborator Agent IDs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "সর্বোচ্চ সময়: ${maxTimeout}s" else "Max Timeout: ${maxTimeout}s",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = maxTimeout.toFloat(),
                            onValueChange = { maxTimeout = it.toInt() },
                            valueRange = 20f..60f
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "সংশোধন সীমা: $maxRetries" else "Max Retries: $maxRetries",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = maxRetries.toFloat(),
                            onValueChange = { maxRetries = it.toInt() },
                            valueRange = 0f..5f,
                            steps = 4
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isBn) "বাতিল" else "Cancel")
                    }
                    Button(
                        onClick = {
                            onSave(
                                agent.copy(
                                    name = name.trim().ifEmpty { agent.name },
                                    iconKey = iconKey,
                                    roleEn = roleEn.trim(),
                                    roleBn = roleBn.trim(),
                                    systemPrompt = systemPrompt.trim(),
                                    modelName = modelName,
                                    enabled = enabled,
                                    priority = priority.toInt().coerceIn(1, 10),
                                    taskTypes = taskTypes.trim(),
                                    collaborators = collaborators.trim(),
                                    maxTimeoutSeconds = maxTimeout.coerceIn(20, 60),
                                    maxRetries = maxRetries.coerceIn(0, 5)
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("agent_edit_save_button")
                    ) {
                        Text(if (isBn) "সংরক্ষণ" else "Save")
                    }
                }
            }
        }
    }
}
