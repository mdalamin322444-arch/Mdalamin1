package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.IntegrationInstructions
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Panorama
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentCategory
import com.example.data.model.PipelineStepStatus
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily

fun agentIconVector(iconKey: String): ImageVector = when (iconKey) {
    "hub" -> Icons.Rounded.Hub
    "route" -> Icons.Rounded.Route
    "checklist" -> Icons.Rounded.Checklist
    "groups" -> Icons.Rounded.Groups
    "verified" -> Icons.Rounded.Verified
    "psychology" -> Icons.Rounded.Psychology
    "memory" -> Icons.Rounded.Memory
    "translate" -> Icons.Rounded.Translate
    "monitoring" -> Icons.Rounded.Insights
    "merge" -> Icons.Rounded.Merge
    "code", "javascript" -> Icons.Rounded.Code
    "smartphone" -> Icons.Rounded.Smartphone
    "web" -> Icons.Rounded.Web
    "dns" -> Icons.Rounded.Dns
    "storage" -> Icons.Rounded.Storage
    "api" -> Icons.Rounded.Api
    "bug_report" -> Icons.Rounded.BugReport
    "build" -> Icons.Rounded.Build
    "fact_check" -> Icons.Rounded.FactCheck
    "science" -> Icons.Rounded.Science
    "check_circle" -> Icons.Rounded.CheckCircle
    "speed" -> Icons.Rounded.Speed
    "auto_fix_high" -> Icons.Rounded.AutoFixHigh
    "description" -> Icons.Rounded.Description
    "architecture" -> Icons.Rounded.Architecture
    "integration_instructions" -> Icons.Rounded.IntegrationInstructions
    "android" -> Icons.Rounded.Android
    "palette" -> Icons.Rounded.Palette
    "touch_app" -> Icons.Rounded.TouchApp
    "layers" -> Icons.Rounded.Layers
    "developer_mode" -> Icons.Rounded.DeveloperMode
    "inventory" -> Icons.Rounded.Inventory2
    "cloud" -> Icons.Rounded.Cloud
    "notifications" -> Icons.Rounded.Notifications
    "phonelink_setup" -> Icons.Rounded.PhonelinkSetup
    "image" -> Icons.Rounded.Image
    "photo_filter" -> Icons.Rounded.PhotoFilter
    "auto_awesome" -> Icons.Rounded.AutoAwesome
    "layers_clear" -> Icons.Rounded.LayersClear
    "wallpaper" -> Icons.Rounded.Wallpaper
    "diamond" -> Icons.Rounded.Diamond
    "article" -> Icons.AutoMirrored.Rounded.Article
    "ondemand_video" -> Icons.Rounded.OndemandVideo
    "panorama" -> Icons.Rounded.Panorama
    "image_search" -> Icons.Rounded.ImageSearch
    "edit" -> Icons.Rounded.Edit
    "edit_note" -> Icons.Rounded.EditNote
    "text_fields" -> Icons.Rounded.TextFields
    "spellcheck" -> Icons.Rounded.Spellcheck
    "auto_stories" -> Icons.Rounded.AutoStories
    "tag" -> Icons.Rounded.Tag
    "email" -> Icons.Rounded.Email
    "movie_edit" -> Icons.Rounded.Movie
    "summarize" -> Icons.Rounded.Summarize
    "calculate" -> Icons.Rounded.Calculate
    "biotech" -> Icons.Rounded.Biotech
    "school" -> Icons.Rounded.School
    "search" -> Icons.Rounded.Search
    "quiz" -> Icons.Rounded.Quiz
    "event_note" -> Icons.Rounded.EventNote
    "picture_as_pdf" -> Icons.Rounded.PictureAsPdf
    "analytics" -> Icons.Rounded.Analytics
    "mic" -> Icons.Rounded.Mic
    "record_voice_over" -> Icons.Rounded.RecordVoiceOver
    "volume_up" -> Icons.Rounded.VolumeUp
    "graphic_eq" -> Icons.Rounded.GraphicEq
    "noise_control_off" -> Icons.Rounded.NoiseControlOff
    "video_settings" -> Icons.Rounded.VideoSettings
    "videocam" -> Icons.Rounded.Videocam
    "subtitles" -> Icons.Rounded.Subtitles
    "video_library" -> Icons.Rounded.VideoLibrary
    "business_center" -> Icons.Rounded.BusinessCenter
    "campaign" -> Icons.Rounded.Campaign
    "shopping_bag" -> Icons.Rounded.ShoppingBag
    "share" -> Icons.Rounded.Share
    "support_agent" -> Icons.Rounded.SupportAgent
    "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
    "account_balance_wallet" -> Icons.Rounded.AccountBalanceWallet
    "badge" -> Icons.Rounded.Badge
    "schedule" -> Icons.Rounded.Schedule
    "table_chart" -> Icons.Rounded.TableChart
    "folder" -> Icons.Rounded.Folder
    "folder_zip" -> Icons.Rounded.FolderZip
    "lightbulb" -> Icons.Rounded.Lightbulb
    "account_tree" -> Icons.Rounded.AccountTree
    "shield" -> Icons.Rounded.Shield
    else -> Icons.Rounded.SmartToy
}

@Composable
fun categoryAccent(category: AgentCategory): Color = when (category) {
    AgentCategory.CORE -> MaterialTheme.colorScheme.primary
    AgentCategory.CODING -> Color(0xFF38BDF8)
    AgentCategory.ANDROID -> EmeraldSuccess
    AgentCategory.IMAGE_DESIGN -> Color(0xFFF472B6)
    AgentCategory.WRITING -> Color(0xFFA78BFA)
    AgentCategory.STUDY -> AmberWarning
    AgentCategory.VOICE_MEDIA -> Color(0xFFFB923C)
    AgentCategory.BUSINESS -> Color(0xFF2DD4BF)
    AgentCategory.SPECIAL -> MaterialTheme.colorScheme.secondary
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun stepStatusColor(status: PipelineStepStatus): Color = when (status) {
    PipelineStepStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
    PipelineStepStatus.RUNNING -> MaterialTheme.colorScheme.primary
    PipelineStepStatus.RETRYING -> AmberWarning
    PipelineStepStatus.DONE -> EmeraldSuccess
    PipelineStepStatus.VERIFIED -> Color(0xFF2DD4BF)
    PipelineStepStatus.ERROR -> MaterialTheme.colorScheme.error
    PipelineStepStatus.CANCELLED -> MaterialTheme.colorScheme.outline
}

/**
 * Renders rich assistant text with fenced code blocks styled using JetBrains Mono and copy buttons.
 */
@Composable
fun RichMessageBody(
    text: String,
    modifier: Modifier = Modifier,
    onCopied: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val parts = rememberCodeSegments(text)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parts.forEach { seg ->
            if (seg.isCode) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = seg.label.ifBlank { "code" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(seg.content))
                                    onCopied()
                                },
                                modifier = Modifier.testTag("copy_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy code",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = seg.content,
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }
            } else if (seg.content.isNotBlank()) {
                Text(
                    text = seg.content.trim(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private data class MessageSegment(val isCode: Boolean, val label: String, val content: String)

private fun rememberCodeSegments(raw: String): List<MessageSegment> {
    val segments = mutableListOf<MessageSegment>()
    val regex = Regex("""```([a-zA-Z0-9_+-]*)\r?\n([\s\S]*?)```""")
    var lastEnd = 0
    regex.findAll(raw).forEach { m ->
        if (m.range.first > lastEnd) {
            segments.add(MessageSegment(false, "", raw.substring(lastEnd, m.range.first)))
        }
        segments.add(MessageSegment(true, m.groupValues[1], m.groupValues[2].trimEnd()))
        lastEnd = m.range.last + 1
    }
    if (lastEnd < raw.length) {
        segments.add(MessageSegment(false, "", raw.substring(lastEnd)))
    }
    return if (segments.isEmpty()) listOf(MessageSegment(false, "", raw)) else segments
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
