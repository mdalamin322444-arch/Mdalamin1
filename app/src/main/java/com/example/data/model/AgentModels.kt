package com.example.data.model

enum class AgentCategory(
    val id: String,
    val titleEn: String,
    val titleBn: String
) {
    CORE("core", "Core & Management", "প্রধান AI ও পরিচালনা"),
    CODING("coding", "Coding & Software", "কোডিং ও সফটওয়্যার"),
    ANDROID("android", "Android Dev", "Android ডেভেলপমেন্ট"),
    IMAGE_DESIGN("image_design", "Image & Design", "ছবি ও ডিজাইন"),
    WRITING("writing", "Writing & Language", "লেখালেখি ও ভাষা"),
    STUDY("study", "Study & Research", "পড়াশোনা ও গবেষণা"),
    VOICE_MEDIA("voice_media", "Voice, Audio & Video", "ভয়েস, অডিও ও ভিডিও"),
    BUSINESS("business", "Business & Daily", "ব্যবসা ও দৈনন্দিন"),
    SPECIAL("special", "Special Assistants", "বিশেষ সহকারী");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BENGALI) titleBn else titleEn
}

enum class AppLanguage(val code: String, val label: String) {
    BENGALI("bn", "বাংলা"),
    ENGLISH("en", "English")
}

enum class ThemeMode(val code: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system")
}

enum class ExecutionMode(val code: String, val titleEn: String, val titleBn: String) {
    AUTO("auto", "Auto AI", "অটো AI"),
    MANUAL("manual", "Manual", "ম্যানুয়াল"),
    CODING("coding", "Coding", "কোডিং"),
    IMAGE("image", "Image", "ছবি"),
    VOICE("voice", "Voice", "ভয়েস");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BENGALI) titleBn else titleEn
}

enum class SupportedModel(val id: String, val label: String, val badge: String) {
    HYDROGEN("gemini-4-hydrogen", "Gemini 4 Hydrogen", "Default • Fast & Smart"),
    FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Ultra Fast • Fallback"),
    FLASH("gemini-3.8-flash", "Gemini 3.8 Flash", "Balanced General"),
    IMAGE_NANO("gemini-nano-banana-2.1", "Nano Banana 2.1", "Image Gen & Edit");

    companion object {
        fun fromId(id: String): SupportedModel = entries.find { it.id == id } ?: HYDROGEN
    }
}

data class AiAgentConfig(
    val id: Int,
    val name: String,
    val iconKey: String,
    val category: AgentCategory,
    val roleEn: String,
    val roleBn: String,
    val systemPrompt: String,
    val modelName: String = SupportedModel.HYDROGEN.id,
    val enabled: Boolean = true,
    val priority: Int = 5, // 1 (lowest) .. 10 (highest)
    val taskTypes: String = "",
    val collaborators: String = "",
    val maxTimeoutSeconds: Int = 60,
    val maxRetries: Int = 2,
    val isBusy: Boolean = false,
    val currentTask: String = ""
) {
    fun role(lang: AppLanguage): String = if (lang == AppLanguage.BENGALI) roleBn else roleEn
}

data class AppSettings(
    val appName: String = "AI Master 100",
    val language: AppLanguage = AppLanguage.BENGALI,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultModel: String = SupportedModel.HYDROGEN.id,
    val fallbackModel: String = SupportedModel.FLASH_LITE.id,
    val imageModel: String = SupportedModel.IMAGE_NANO.id,
    val imageAspectRatio: String = "1:1",
    val autoRouting: Boolean = true,
    val teamCoordination: Boolean = true,
    val autoErrorCorrection: Boolean = true,
    val codingStrictReview: Boolean = true,
    val showPlanBeforeRun: Boolean = true,
    val maxRetries: Int = 2,
    val memoryEnabled: Boolean = true,
    val voiceAutoSpeak: Boolean = false,
    val voiceSpeechRate: Float = 1.0f,
    val dailyTokenLimit: Int = 150000,
    val activeProviderLabel: String = "Firebase AI Logic (Gemini)",
    val backupIncludeMemory: Boolean = true
)
