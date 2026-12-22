package com.example.data.ai

import com.example.data.model.AgentCategory
import com.example.data.model.AiAgentConfig
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.MemoryFact
import com.example.data.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

data class RestoredBackup(
    val settings: AppSettings,
    val agents: List<AiAgentConfig>,
    val memories: List<MemoryFact>
)

object BackupSerializer {

    fun toJson(
        settings: AppSettings,
        agents: List<AiAgentConfig>,
        memories: List<MemoryFact>,
        includeMemory: Boolean
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val s = JSONObject().apply {
            put("appName", settings.appName)
            put("language", settings.language.code)
            put("themeMode", settings.themeMode.code)
            put("defaultModel", settings.defaultModel)
            put("fallbackModel", settings.fallbackModel)
            put("imageModel", settings.imageModel)
            put("imageAspectRatio", settings.imageAspectRatio)
            put("autoRouting", settings.autoRouting)
            put("teamCoordination", settings.teamCoordination)
            put("autoErrorCorrection", settings.autoErrorCorrection)
            put("codingStrictReview", settings.codingStrictReview)
            put("showPlanBeforeRun", settings.showPlanBeforeRun)
            put("maxRetries", settings.maxRetries)
            put("memoryEnabled", settings.memoryEnabled)
            put("voiceAutoSpeak", settings.voiceAutoSpeak)
            put("voiceSpeechRate", settings.voiceSpeechRate.toDouble())
            put("dailyTokenLimit", settings.dailyTokenLimit)
            put("backupIncludeMemory", settings.backupIncludeMemory)
        }
        root.put("settings", s)

        val agentsArr = JSONArray()
        agents.forEach { a ->
            agentsArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("iconKey", a.iconKey)
                    put("categoryId", a.category.id)
                    put("roleEn", a.roleEn)
                    put("roleBn", a.roleBn)
                    put("systemPrompt", a.systemPrompt)
                    put("modelName", a.modelName)
                    put("enabled", a.enabled)
                    put("priority", a.priority)
                    put("taskTypes", a.taskTypes)
                    put("collaborators", a.collaborators)
                    put("maxTimeoutSeconds", a.maxTimeoutSeconds)
                    put("maxRetries", a.maxRetries)
                }
            )
        }
        root.put("agents", agentsArr)

        val memArr = JSONArray()
        if (includeMemory) {
            memories.forEach { m ->
                memArr.put(
                    JSONObject().apply {
                        put("scope", m.scope)
                        put("content", m.content)
                        put("createdAt", m.createdAt)
                    }
                )
            }
        }
        root.put("memories", memArr)

        return root.toString(2)
    }

    fun fromJson(jsonText: String): RestoredBackup {
        val root = JSONObject(jsonText)
        val s = root.getJSONObject("settings")
        val settings = AppSettings(
            appName = s.optString("appName", "AI Master 100"),
            language = AppLanguage.entries.find { it.code == s.optString("language") } ?: AppLanguage.BENGALI,
            themeMode = ThemeMode.entries.find { it.code == s.optString("themeMode") } ?: ThemeMode.DARK,
            defaultModel = s.optString("defaultModel", "gemini-4-hydrogen"),
            fallbackModel = s.optString("fallbackModel", "gemini-3.5-flash-lite"),
            imageModel = s.optString("imageModel", "gemini-nano-banana-2.1"),
            imageAspectRatio = s.optString("imageAspectRatio", "1:1"),
            autoRouting = s.optBoolean("autoRouting", true),
            teamCoordination = s.optBoolean("teamCoordination", true),
            autoErrorCorrection = s.optBoolean("autoErrorCorrection", true),
            codingStrictReview = s.optBoolean("codingStrictReview", true),
            showPlanBeforeRun = s.optBoolean("showPlanBeforeRun", true),
            maxRetries = s.optInt("maxRetries", 2).coerceIn(0, 5),
            memoryEnabled = s.optBoolean("memoryEnabled", true),
            voiceAutoSpeak = s.optBoolean("voiceAutoSpeak", false),
            voiceSpeechRate = s.optDouble("voiceSpeechRate", 1.0).toFloat().coerceIn(0.6f, 1.8f),
            dailyTokenLimit = s.optInt("dailyTokenLimit", 150000).coerceIn(10000, 2000000),
            backupIncludeMemory = s.optBoolean("backupIncludeMemory", true)
        )

        val agents = mutableListOf<AiAgentConfig>()
        val agentsArr = root.optJSONArray("agents")
        if (agentsArr != null) {
            for (i in 0 until agentsArr.length()) {
                val obj = agentsArr.getJSONObject(i)
                agents.add(
                    AiAgentConfig(
                        id = obj.getInt("id"),
                        name = obj.getString("name"),
                        iconKey = obj.optString("iconKey", "smart_toy"),
                        category = AgentCategory.entries.find { it.id == obj.optString("categoryId") } ?: AgentCategory.SPECIAL,
                        roleEn = obj.optString("roleEn", ""),
                        roleBn = obj.optString("roleBn", ""),
                        systemPrompt = obj.optString("systemPrompt", ""),
                        modelName = obj.optString("modelName", "gemini-4-hydrogen"),
                        enabled = obj.optBoolean("enabled", true),
                        priority = obj.optInt("priority", 5).coerceIn(1, 10),
                        taskTypes = obj.optString("taskTypes", ""),
                        collaborators = obj.optString("collaborators", ""),
                        maxTimeoutSeconds = obj.optInt("maxTimeoutSeconds", 60).coerceIn(15, 60),
                        maxRetries = obj.optInt("maxRetries", 2).coerceIn(0, 5)
                    )
                )
            }
        }

        val memories = mutableListOf<MemoryFact>()
        val memArr = root.optJSONArray("memories")
        if (memArr != null) {
            for (i in 0 until memArr.length()) {
                val obj = memArr.getJSONObject(i)
                memories.add(
                    MemoryFact(
                        scope = obj.optString("scope", "general"),
                        content = obj.getString("content"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        return RestoredBackup(settings, agents, memories)
    }
}
