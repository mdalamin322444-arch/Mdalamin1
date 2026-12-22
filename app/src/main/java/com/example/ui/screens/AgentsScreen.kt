package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentCategory
import com.example.data.model.AiAgentConfig
import com.example.data.model.AppLanguage
import com.example.data.model.SupportedModel
import com.example.ui.components.StatusPill
import com.example.ui.components.agentIconVector
import com.example.ui.components.categoryAccent
import com.example.ui.theme.EmeraldSuccess

@Composable
fun AgentsScreen(
    agents: List<AiAgentConfig>,
    language: AppLanguage,
    onToggleEnabled: (Int, Boolean) -> Unit,
    onChatWithAgent: (Int) -> Unit,
    onEditAgent: (AiAgentConfig) -> Unit
) {
    val isBn = language == AppLanguage.BENGALI
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AgentCategory?>(null) }

    val filtered = remember(agents, query, selectedCategory) {
        val q = query.trim().lowercase()
        agents.filter { a ->
            val catOk = selectedCategory == null || a.category == selectedCategory
            val qOk = q.isEmpty() ||
                a.name.lowercase().contains(q) ||
                a.roleEn.lowercase().contains(q) ||
                a.roleBn.lowercase().contains(q) ||
                "#${a.id}".contains(q) ||
                a.taskTypes.lowercase().contains(q)
            catOk && qOk
        }
    }

    val enabledCount = remember(agents) { agents.count { it.enabled } }
    val busyCount = remember(agents) { agents.count { it.isBusy } }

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
                    text = if (isBn) "১০০টি AI সহকারী" else "100 AI Assistants",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        label = "$enabledCount/${agents.size}",
                        color = EmeraldSuccess
                    )
                    if (busyCount > 0) {
                        StatusPill(
                            label = if (isBn) "$busyCount সক্রিয়" else "$busyCount Busy",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = {
                    Text(
                        if (isBn) "নাম, কাজ বা #ID দিয়ে খুঁজুন..."
                        else "Search by name, role, or #ID..."
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("agents_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(if (isBn) "সব (${agents.size})" else "All (${agents.size})") }
                )
                AgentCategory.entries.forEach { cat ->
                    val count = remember(agents, cat) { agents.count { it.category == cat } }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("${cat.label(language)} ($count)") }
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.id }) { agent ->
                val accent = categoryAccent(agent.category)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (agent.enabled) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (agent.isBusy) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .testTag("agent_card_${agent.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.15f))
                            ) {
                                Icon(
                                    imageVector = agentIconVector(agent.iconKey),
                                    contentDescription = agent.name,
                                    tint = if (agent.enabled) accent else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${agent.id} ${agent.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = agent.role(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = agent.enabled,
                                onCheckedChange = { onToggleEnabled(agent.id, it) },
                                modifier = Modifier.testTag("agent_toggle_${agent.id}")
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                StatusPill(
                                    label = when {
                                        !agent.enabled -> if (isBn) "বন্ধ" else "Off"
                                        agent.isBusy -> if (isBn) "কাজ করছে" else "Working"
                                        else -> if (isBn) "চালু" else "Active"
                                    },
                                    color = when {
                                        !agent.enabled -> MaterialTheme.colorScheme.outline
                                        agent.isBusy -> MaterialTheme.colorScheme.primary
                                        else -> EmeraldSuccess
                                    }
                                )
                                Text(
                                    text = SupportedModel.fromId(agent.modelName).label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { onChatWithAgent(agent.id) },
                                    enabled = agent.enabled,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("agent_chat_button_${agent.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (isBn) "চ্যাট" else "Chat", style = MaterialTheme.typography.labelMedium)
                                }
                                IconButton(
                                    onClick = { onEditAgent(agent) },
                                    modifier = Modifier.testTag("agent_settings_button_${agent.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = if (isBn) "সেটিংস" else "Settings"
                                    )
                                }
                            }
                        }

                        if (agent.isBusy && agent.currentTask.isNotBlank()) {
                            Text(
                                text = "→ ${agent.currentTask}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
