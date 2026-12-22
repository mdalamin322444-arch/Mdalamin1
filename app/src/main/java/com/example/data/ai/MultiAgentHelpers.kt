package com.example.data.ai

import com.example.data.model.AiAgentConfig
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.ExecutionMode
import com.example.data.model.MemoryFact
import com.example.data.model.PendingAttachment
import com.example.data.model.PipelineStepStatus
import com.example.data.model.TaskStep

data class ParsedCodeFile(
    val relativePath: String,
    val content: String
)

object CodeOutputParser {
    private val fileBlockRegex = Regex(
        """(?m)^(?://|#|<!--)?\s*FILE:\s*([^\n\r*`]+?)\s*(?:-->)?\s*\r?\n```[a-zA-Z0-9_+-]*\r?\n([\s\S]*?)```"""
    )

    fun extractFiles(markdown: String): List<ParsedCodeFile> {
        val out = mutableListOf<ParsedCodeFile>()
        fileBlockRegex.findAll(markdown).forEach { match ->
            val rawPath = match.groupValues[1].trim().replace('\\', '/').trimStart('/')
            val body = match.groupValues[2].trimEnd()
            if (rawPath.isNotBlank() && !rawPath.contains("..") && body.isNotBlank()) {
                out.add(ParsedCodeFile(rawPath, body))
            }
        }
        return out.distinctBy { it.relativePath }
    }
}

object PromptBuilder {
    fun languageDirective(language: AppLanguage): String = when (language) {
        AppLanguage.BENGALI ->
            "LANGUAGE RULE: Reply strictly in natural, fluent Bangla (বাংলা). Keep source code, file paths, library names, and essential technical keywords in English."
        AppLanguage.ENGLISH ->
            "LANGUAGE RULE: Reply strictly in clear, concise English."
    }

    fun buildAgentSystemPrompt(
        agent: AiAgentConfig,
        settings: AppSettings,
        memories: List<MemoryFact>
    ): String {
        val memoryBlock = if (settings.memoryEnabled && memories.isNotEmpty()) {
            "\n\nSaved User Preferences & Context (use only if relevant):\n" +
                memories.take(10).joinToString("\n") { "- [${it.scope}] ${it.content}" }
        } else ""

        return """
            ${agent.systemPrompt}
            App Name: ${settings.appName}
            ${languageDirective(settings.language)}
            HONESTY RULE: Never claim you compiled an APK, ran an emulator, or executed unit tests inside this app. Clearly label code checks as static reviews.
            $memoryBlock
        """.trimIndent()
    }

    fun buildCodingPromptRules(): String = """
        PROJECT FILE FORMAT:
        Output complete, runnable files using this exact marker before each fenced code block:
        // FILE: relative/path/FileName.ext
        ```kotlin
        ...full file code...
        ```
        Never drop existing working files or replace real logic with TODO placeholders.
    """.trimIndent()

    fun selectFallbackTeamIds(
        prompt: String,
        mode: ExecutionMode,
        enabledAgents: List<AiAgentConfig>,
        attachments: List<PendingAttachment>
    ): List<Int> {
        val enabledIds = enabledAgents.map { it.id }.toSet()
        fun keep(ids: List<Int>): List<Int> = ids.filter { it in enabledIds }.ifEmpty {
            listOfNotNull(enabledAgents.firstOrNull()?.id)
        }

        val lower = prompt.lowercase()
        if (mode == ExecutionMode.CODING || listOf("app", "code", "kotlin", "flutter", "python", "website", "calculator", "ক্যালকুলেটর", "কোড", "অ্যাপ").any { it in lower }) {
            return keep(listOf(3, 34, 37, 15, 25, 27, 100))
        }
        if (attachments.any { it.kind.name == "ZIP" }) {
            return keep(listOf(97, 34, 25, 27, 100))
        }
        if (attachments.any { it.kind.name == "PDF" }) {
            return keep(listOf(73, 65, 5))
        }
        if (attachments.any { it.kind.name == "IMAGE" }) {
            return keep(listOf(55, 5))
        }
        if (attachments.any { it.kind.name == "CSV" }) {
            return keep(listOf(75, 95, 5))
        }
        if (listOf("translate", "অনুবাদ").any { it in lower }) {
            return keep(listOf(59, 60))
        }
        if (listOf("math", "গণিত", "solve", "সমাধান").any { it in lower }) {
            return keep(listOf(66, 5))
        }
        if (listOf("business", "ব্যবসা", "marketing", "মার্কেটিং").any { it in lower }) {
            return keep(listOf(86, 87, 5))
        }
        return keep(listOf(1, 5))
    }

    fun compactCatalogForRouting(enabledAgents: List<AiAgentConfig>): String =
        enabledAgents.joinToString("\n") { a ->
            "#${a.id} ${a.name} [${a.category.id}]: ${a.roleEn} (types: ${a.taskTypes})"
        }
}

data class CodingStageSpec(
    val agentId: Int,
    val stageTitleEn: String,
    val stageTitleBn: String
)

object CodingPipeline {
    val stages = listOf(
        CodingStageSpec(3, "Plan", "পরিকল্পনা"),
        CodingStageSpec(34, "Architecture", "কাঠামো"),
        CodingStageSpec(37, "UI Design", "UI ডিজাইন"),
        CodingStageSpec(15, "Code Generation", "কোড তৈরি"),
        CodingStageSpec(35, "Integration", "ফাইল একত্রকরণ"),
        CodingStageSpec(25, "Static Debug Review", "ভুল শনাক্তকরণ"),
        CodingStageSpec(28, "Test Plan (Static)", "টেস্ট পরিকল্পনা"),
        CodingStageSpec(100, "Final Inspection", "চূড়ান্ত যাচাই")
    )

    fun initialSteps(taskId: Long, agentsById: Map<Int, AiAgentConfig>, language: AppLanguage): List<TaskStep> {
        var idx = 0
        return stages.mapNotNull { spec ->
            val agent = agentsById[spec.agentId] ?: return@mapNotNull null
            if (!agent.enabled) return@mapNotNull null
            TaskStep(
                taskId = taskId,
                orderIndex = idx++,
                agentId = agent.id,
                agentName = agent.name,
                stageTitle = if (language == AppLanguage.BENGALI) spec.stageTitleBn else spec.stageTitleEn,
                status = PipelineStepStatus.PENDING
            )
        }
    }
}
