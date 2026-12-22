package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiAgentConfig
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.MemoryFact
import com.example.data.model.SupportedModel
import com.example.data.model.ThemeMode
import com.example.data.model.UsageSummary
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    agents: List<AiAgentConfig>,
    memories: List<MemoryFact>,
    usageSummary: UsageSummary,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenAgentsTab: () -> Unit,
    onSetAllAgentsEnabled: (Boolean) -> Unit,
    onApplyGlobalModel: (String) -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearMemoryOnly: () -> Unit,
    onClearUsage: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val isBn = settings.language == AppLanguage.BENGALI
    var appNameDraft by remember(settings.appName) { mutableStateOf(settings.appName) }
    var newMemoryText by remember { mutableStateOf("") }
    val enabledCount = remember(agents) { agents.count { it.enabled } }

    val textModels = remember {
        listOf(SupportedModel.HYDROGEN, SupportedModel.FLASH_LITE, SupportedModel.FLASH)
    }
    val aspectRatios = remember { listOf("1:1", "16:9", "9:16", "4:3", "3:4") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isBn) "কেন্দ্রীয় Settings Menu" else "Central Settings Menu",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isBn)
                        "১০০টি AI সহকারী, মডেল, কোডিং, ভাষা, মেমোরি ও ব্যাকআপ সবকিছু এক জায়গায়।"
                    else "Configure all 100 agents, routing, coding checks, models, memory, and backups here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. App Identity, Language & Theme
        item {
            SettingsCard(
                icon = Icons.Rounded.Palette,
                title = if (isBn) "অ্যাপের নাম, ভাষা ও থিম" else "App Name, Language & Theme"
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = appNameDraft,
                        onValueChange = { appNameDraft = it },
                        label = { Text(if (isBn) "অ্যাপের নাম" else "App Display Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_app_name_input")
                    )
                    Button(
                        onClick = { onUpdateSettings { it.copy(appName = appNameDraft.trim().ifEmpty { "AI Master 100" }) } },
                        modifier = Modifier.testTag("settings_save_app_name_button")
                    ) {
                        Text(if (isBn) "সেভ" else "Save")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (isBn) "ভাষা (Language)" else "Language", style = MaterialTheme.typography.labelLarge)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onUpdateSettings { it.copy(language = lang) } },
                            label = { Text(lang.label) },
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        )
                    }
                }

                Text(if (isBn) "থিম (Theme Settings)" else "Theme Settings", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            ThemeMode.DARK -> if (isBn) "Dark Mode" else "Dark"
                            ThemeMode.LIGHT -> if (isBn) "Light Mode" else "Light"
                            ThemeMode.SYSTEM -> if (isBn) "System" else "System"
                        }
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            label = { Text(label) },
                            modifier = Modifier.testTag("theme_chip_${mode.code}")
                        )
                    }
                }
            }
        }

        // 2. All AI Assistants Manager
        item {
            SettingsCard(
                icon = Icons.Rounded.Groups,
                title = if (isBn) "সব AI সহকারী ($enabledCount/${agents.size} চালু)" else "All AI Assistants ($enabledCount/${agents.size} Active)"
            ) {
                Text(
                    text = if (isBn)
                        "কোনো AI বন্ধ করলে Master AI সেই AI-এর কাছে নতুন কাজ পাঠাবে না।"
                    else "Master AI never routes new tasks to disabled assistants.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenAgentsTab, modifier = Modifier.testTag("settings_open_agents_button")) {
                        Text(if (isBn) "১০০টি AI ও রোল এডিট করুন" else "Manage 100 Agents")
                    }
                    OutlinedButton(onClick = { onSetAllAgentsEnabled(true) }) {
                        Text(if (isBn) "সব চালু" else "Enable All")
                    }
                    OutlinedButton(onClick = { onSetAllAgentsEnabled(false) }) {
                        Text(if (isBn) "সব বন্ধ" else "Disable All")
                    }
                }
            }
        }

        // 3. Master AI, Routing & Team Coordination
        item {
            SettingsCard(
                icon = Icons.Rounded.AutoAwesome,
                title = if (isBn) "Master AI ও স্বয়ংক্রিয় কাজ বণ্টন" else "Master AI & Routing"
            ) {
                ToggleRow(
                    title = if (isBn) "Automatic Task Routing" else "Automatic Task Routing",
                    subtitle = if (isBn) "Master AI কাজ বুঝে সঠিক টিম নির্বাচন করবে।" else "Let Master AI pick minimal needed specialists.",
                    checked = settings.autoRouting,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoRouting = v) } }
                )
                ToggleRow(
                    title = if (isBn) "Team Coordination" else "Team Coordination",
                    subtitle = if (isBn) "একাধিক AI একে অপরের ফলাফল ব্যবহার করবে।" else "Pass previous agent outputs to downstream specialists.",
                    checked = settings.teamCoordination,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(teamCoordination = v) } }
                )
                ToggleRow(
                    title = if (isBn) "কাজের আগে পরিকল্পনা দেখান" else "Show Plan Before Run",
                    subtitle = if (isBn) "একাধিক AI চালানোর আগে অনুমোদন নেবে।" else "Ask confirmation before executing multi-agent plans.",
                    checked = settings.showPlanBeforeRun,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showPlanBeforeRun = v) } }
                )
            }
        }

        // 4. Coding, Testing & Auto Correction
        item {
            SettingsCard(
                icon = Icons.Rounded.Code,
                title = if (isBn) "কোডিং, যাচাই ও সংশোধন" else "Coding, Verification & Retries"
            ) {
                ToggleRow(
                    title = if (isBn) "Automatic Error Correction" else "Automatic Error Correction",
                    subtitle = if (isBn) "ভুল ধরা পড়লে Code Fixer সংশোধনের চেষ্টা করবে।" else "Route confirmed QA defects back to Code Fixer.",
                    checked = settings.autoErrorCorrection,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoErrorCorrection = v) } }
                )
                ToggleRow(
                    title = if (isBn) "Strict Code Review" else "Strict Code Review",
                    subtitle = if (isBn) "চূড়ান্ত উত্তরের আগে স্ট্যাটিক কোড রিভিউ চালাবে।" else "Run static review stage before finalizing coding tasks.",
                    checked = settings.codingStrictReview,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(codingStrictReview = v) } }
                )
                Column {
                    Text(
                        text = if (isBn) "সর্বোচ্চ সংশোধন প্রচেষ্টা (Max Retries): ${settings.maxRetries}"
                        else "Maximum Retry Attempts: ${settings.maxRetries}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = settings.maxRetries.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(maxRetries = v.toInt()) } },
                        valueRange = 0f..5f,
                        steps = 4,
                        modifier = Modifier.testTag("settings_max_retries_slider")
                    )
                }
                Text(
                    text = if (isBn)
                        "নোট: এই Android অ্যাপের মধ্যে সরাসরি Gradle/APK কম্পাইলার চলে না, তাই কোড যাচাই স্ট্যাটিক রিভিউ হিসেবে দেখানো হয়।"
                    else "Note: On-device Gradle/APK compilation is unavailable, so checks are honestly labeled as static reviews.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 5. AI Model & API Configuration
        item {
            SettingsCard(
                icon = Icons.Rounded.CloudDone,
                title = if (isBn) "AI Model ও API Configuration" else "AI Models & Provider"
            ) {
                StatusPill(label = "Firebase AI Logic • Active (No API Key in APK)", color = EmeraldSuccess)
                Text(
                    text = if (isBn)
                        "নিরাপত্তার জন্য এই অ্যাপ কোনো API Key কোডে রাখে না; সব Gemini কল Firebase AI Logic + App Check দিয়ে নিরাপদে চলে।"
                    else "For security, zero API keys are embedded in code. All Gemini calls use Firebase AI Logic with App Check.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(if (isBn) "প্রধান মডেল (Default Model)" else "Primary Default Model", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    textModels.forEach { m ->
                        FilterChip(
                            selected = settings.defaultModel == m.id,
                            onClick = { onUpdateSettings { it.copy(defaultModel = m.id) } },
                            label = { Text(m.label) }
                        )
                    }
                }
                Text(if (isBn) "ফলব্যাক মডেল (Failover Model)" else "Automatic Fallback Model", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    textModels.forEach { m ->
                        FilterChip(
                            selected = settings.fallbackModel == m.id,
                            onClick = { onUpdateSettings { it.copy(fallbackModel = m.id) } },
                            label = { Text(m.label) }
                        )
                    }
                }
                OutlinedButton(onClick = { onApplyGlobalModel(settings.defaultModel) }) {
                    Text(if (isBn) "সব টেক্সট AI-এ এই মডেল প্রয়োগ করুন" else "Apply to All Text Agents")
                }
            }
        }

        // 6. Image, Voice & Video Settings
        item {
            SettingsCard(
                icon = Icons.Rounded.Image,
                title = if (isBn) "ছবি, ভয়েস ও ভিডিও সেটিংস" else "Image, Voice & Video"
            ) {
                Text(
                    text = if (isBn) "ডিফল্ট ইমেজ মডেল: ${SupportedModel.fromId(settings.imageModel).label}"
                    else "Image Model: ${SupportedModel.fromId(settings.imageModel).label}",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    aspectRatios.forEach { ar ->
                        FilterChip(
                            selected = settings.imageAspectRatio == ar,
                            onClick = { onUpdateSettings { it.copy(imageAspectRatio = ar) } },
                            label = { Text(ar) }
                        )
                    }
                }
                ToggleRow(
                    title = if (isBn) "উত্তর স্বয়ংক্রিয়ভাবে পড়ে শোনান (TTS)" else "Auto-speak Replies (TTS)",
                    subtitle = if (isBn) "Android Text-to-Speech দিয়ে উত্তর শোনাবে।" else "Use Android TTS to read completed replies aloud.",
                    checked = settings.voiceAutoSpeak,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(voiceAutoSpeak = v) } }
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isBn) "কণ্ঠের গতি: ${"%.1f".format(settings.voiceSpeechRate)}x"
                        else "Speech Rate: ${"%.1f".format(settings.voiceSpeechRate)}x",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Slider(
                    value = settings.voiceSpeechRate,
                    onValueChange = { v -> onUpdateSettings { it.copy(voiceSpeechRate = v) } },
                    valueRange = 0.6f..1.8f
                )
            }
        }

        // 7. Memory System
        item {
            SettingsCard(
                icon = Icons.Rounded.Memory,
                title = if (isBn) "Memory Settings (${memories.size}টি তথ্য)" else "Memory Settings (${memories.size} facts)"
            ) {
                ToggleRow(
                    title = if (isBn) "AI Memory চালু রাখুন" else "Enable AI Memory",
                    subtitle = if (isBn) "প্রজেক্ট ফাইল ও মেমোরি আলাদাভাবে সংরক্ষিত থাকে।" else "Stored separately from project files and app settings.",
                    checked = settings.memoryEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(memoryEnabled = v) } }
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newMemoryText,
                        onValueChange = { newMemoryText = it },
                        label = { Text(if (isBn) "নতুন পছন্দ বা প্রসঙ্গ যোগ করুন" else "Add preference or fact") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newMemoryText.isNotBlank()) {
                                onAddMemory(newMemoryText)
                                newMemoryText = ""
                            }
                        }
                    ) {
                        Text(if (isBn) "যোগ" else "Add")
                    }
                }
                memories.take(6).forEach { m ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(m.content, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteMemory(m.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onClearMemoryOnly,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("clear_memory_only_button")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBn) "শুধু AI Memory পরিষ্কার করুন" else "Clear AI Memory Only")
                }
            }
        }

        // 8. Usage & Daily Token Limit
        item {
            val fraction = (usageSummary.tokensToday.toFloat() / settings.dailyTokenLimit.coerceAtLeast(1)).coerceIn(0f, 1f)
            SettingsCard(
                icon = Icons.Rounded.Speed,
                title = if (isBn) "ব্যবহার ও টোকেন সীমা (Usage Tracking)" else "Usage & Daily Token Limit"
            ) {
                Text(
                    text = if (isBn)
                        "আজকে ব্যবহৃত: ~${usageSummary.tokensToday} / ${settings.dailyTokenLimit} টোকেন (${usageSummary.callsToday}টি কল)"
                    else "Today: ~${usageSummary.tokensToday} / ${settings.dailyTokenLimit} tokens (${usageSummary.callsToday} calls)",
                    style = MaterialTheme.typography.labelLarge
                )
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
                Text(
                    text = if (isBn)
                        "মোট ব্যবহৃত: ~${usageSummary.tokensAllTime} টোকেন (আনুমানিক)"
                    else "All-time total: ~${usageSummary.tokensAllTime} tokens (estimated)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.dailyTokenLimit.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(dailyTokenLimit = (v.toInt() / 10000) * 10000) } },
                    valueRange = 20000f..1000000f
                )
                TextButton(onClick = onClearUsage) {
                    Text(if (isBn) "ব্যবহার পরিসংখ্যান রিসেট করুন" else "Reset Usage Stats")
                }
            }
        }

        // 9. Backup & Restore
        item {
            SettingsCard(
                icon = Icons.Rounded.Backup,
                title = if (isBn) "Backup ও Restore" else "Backup & Restore"
            ) {
                ToggleRow(
                    title = if (isBn) "ব্যাকআপে Memory অন্তর্ভুক্ত করুন" else "Include Memory in Backup",
                    subtitle = if (isBn) "সব Settings ও ১০০টি AI কনফিগারেশন JSON হিসেবে সেভ হবে।" else "Exports all settings and 100 agent configs as JSON.",
                    checked = settings.backupIncludeMemory,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(backupIncludeMemory = v) } }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f).testTag("export_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isBn) "ব্যাকআপ সেভ" else "Export JSON")
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier.weight(1f).testTag("import_backup_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isBn) "রিস্টোর" else "Restore")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
