package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AttachmentKind
import com.example.data.model.PendingAttachment
import com.example.data.model.SupportedModel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiTextResult(
    val text: String,
    val modelUsed: String,
    val estimatedTokens: Int
)

data class RoutingPlanJson(
    val taskType: String,
    val planSummary: String,
    val agentIds: List<Int>,
    val isCodingTask: Boolean
)

data class QaReviewJson(
    val passed: Boolean,
    val summary: String,
    val criticalIssues: List<String>
)

interface AiRepository {
    suspend fun generateStreamingText(
        preferredModel: String,
        fallbackModel: String,
        systemPrompt: String,
        userPrompt: String,
        attachments: List<PendingAttachment> = emptyList(),
        maxTimeoutSeconds: Int = 60,
        onChunk: (String) -> Unit
    ): AiTextResult

    suspend fun generateRoutingPlan(
        preferredModel: String,
        fallbackModel: String,
        prompt: String,
        enabledAgentsCatalog: String,
        languageDirective: String
    ): Pair<RoutingPlanJson, Int>

    suspend fun generateQaReview(
        preferredModel: String,
        fallbackModel: String,
        userPrompt: String,
        candidateOutput: String,
        isCoding: Boolean,
        languageDirective: String
    ): Pair<QaReviewJson, Int>

    suspend fun generateOrEditImage(
        prompt: String,
        inputBitmap: Bitmap?,
        aspectRatio: String,
        modelName: String
    ): Bitmap
}

class FirebaseAiRepository : AiRepository {

    private fun safeThinkingLevelFor(modelName: String): ThinkingLevel = when (modelName) {
        SupportedModel.FLASH_LITE.id -> ThinkingLevel.MINIMAL
        SupportedModel.HYDROGEN.id, SupportedModel.FLASH.id -> ThinkingLevel.LOW
        else -> ThinkingLevel.LOW
    }

    private fun createTextModel(
        modelName: String,
        systemPrompt: String,
        schema: Schema? = null,
        maxTokens: Int? = null
    ): GenerativeModel {
        val level = safeThinkingLevelFor(modelName)
        val config = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            if (schema != null) {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens ?: 4096
            } else if (maxTokens != null) {
                maxOutputTokens = maxTokens
            }
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config,
            systemInstruction = content { text(systemPrompt) }
        )
    }

    private val routingSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "taskType" to Schema.string(description = "Short task category label"),
                "planSummary" to Schema.string(description = "Concise execution plan for the user"),
                "agentIds" to Schema.array(
                    items = Schema.integer(description = "Numeric ID (1..100) of an enabled specialist agent"),
                    description = "Minimal ordered list of 1 to 6 enabled agent IDs needed for this task"
                ),
                "isCodingTask" to Schema.boolean(description = "True if the task asks to build, fix, refactor, or review software code")
            )
        )
    }

    private val qaSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "passed" to Schema.boolean(description = "True if output meets quality and correctness standards without critical defects"),
                "summary" to Schema.string(description = "Concise quality review summary"),
                "criticalIssues" to Schema.array(
                    items = Schema.string(),
                    description = "List of confirmed critical bugs or missing requirements; empty if passed"
                )
            )
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryName: String,
        fallbackName: String,
        primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary, primaryName) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($primaryName) timed out; failing over to $fallbackName", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model ($primaryName) hit transient error; failing over to $fallbackName", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback, fallbackName) }
    }

    private fun buildMultimodalPrompt(userPrompt: String, attachments: List<PendingAttachment>) = content {
        text(userPrompt)
        attachments.forEach { att ->
            when (att.kind) {
                AttachmentKind.IMAGE -> {
                    att.bitmap?.let { bmp ->
                        text("\n[Attached Image: ${att.displayName}]")
                        image(bmp)
                    }
                }
                AttachmentKind.PDF -> {
                    att.rawBytes?.let { bytes ->
                        text("\n[Attached PDF Document: ${att.displayName}]")
                        inlineData(bytes, "application/pdf")
                    }
                }
                AttachmentKind.ZIP -> {
                    text("\n[Attached ZIP Project: ${att.displayName} (${att.zipEntries.size} files)]\nFile Tree:\n${att.textContent.orEmpty()}")
                }
                AttachmentKind.CSV, AttachmentKind.CODE, AttachmentKind.TEXT -> {
                    text("\n[Attached File: ${att.displayName}]\n```\n${att.textContent.orEmpty()}\n```")
                }
            }
        }
    }

    override suspend fun generateStreamingText(
        preferredModel: String,
        fallbackModel: String,
        systemPrompt: String,
        userPrompt: String,
        attachments: List<PendingAttachment>,
        maxTimeoutSeconds: Int,
        onChunk: (String) -> Unit
    ): AiTextResult {
        val safePrimary = if (preferredModel == SupportedModel.IMAGE_NANO.id) {
            SupportedModel.HYDROGEN.id
        } else preferredModel
        val safeFallback = if (fallbackModel == safePrimary) {
            SupportedModel.FLASH_LITE.id
        } else fallbackModel

        val primary = createTextModel(safePrimary, systemPrompt)
        val fallback = createTextModel(safeFallback, systemPrompt)
        val payload = buildMultimodalPrompt(userPrompt, attachments)
        val totalMs = maxTimeoutSeconds.coerceIn(20, 60) * 1000L
        val firstMs = (totalMs * 0.45).toLong().coerceAtLeast(18_000L)
        val secondMs = (totalMs - firstMs).coerceAtLeast(20_000L)

        return runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryName = safePrimary,
            fallbackName = safeFallback,
            primaryTimeoutMs = firstMs,
            fallbackTimeoutMs = secondMs
        ) { model, usedName ->
            val buffer = StringBuilder()
            var reportedTokens = 0
            model.generateContentStream(payload).collect { chunk ->
                val meta = chunk.usageMetadata
                if (meta != null && meta.totalTokenCount > 0) {
                    reportedTokens = meta.totalTokenCount
                }
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            val resultText = buffer.toString()
            if (resultText.isBlank()) {
                throw IllegalStateException("Model returned an empty response.")
            }
            val estTokens = if (reportedTokens > 0) {
                reportedTokens
            } else {
                estimateTokens(systemPrompt + userPrompt + resultText)
            }
            AiTextResult(text = resultText, modelUsed = usedName, estimatedTokens = estTokens)
        }
    }

    override suspend fun generateRoutingPlan(
        preferredModel: String,
        fallbackModel: String,
        prompt: String,
        enabledAgentsCatalog: String,
        languageDirective: String
    ): Pair<RoutingPlanJson, Int> {
        val sysPrompt = """
            You are Master AI (#1) & Task Router (#2).
            Select ONLY the minimal required enabled specialist agents from the catalog below.
            Never select disabled agents or IDs not in the catalog.
            Respond strictly matching the JSON schema.
            $languageDirective
        """.trimIndent()

        val userMsg = """
            Enabled Agents Catalog:
            $enabledAgentsCatalog

            User Request:
            $prompt

            Choose 1 to 5 agent IDs in execution order and write a short, helpful planSummary.
        """.trimIndent()

        val safePrimary = if (preferredModel == SupportedModel.IMAGE_NANO.id) SupportedModel.HYDROGEN.id else preferredModel
        val primary = createTextModel(safePrimary, sysPrompt, schema = routingSchema, maxTokens = 4096)
        val fallback = createTextModel(fallbackModel, sysPrompt, schema = routingSchema, maxTokens = 4096)

        val rawJson = runWithFallback(primary, fallback, safePrimary, fallbackModel) { model, _ ->
            val buf = StringBuilder()
            model.generateContentStream(userMsg).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        val json = JSONObject(rawJson)
        val idsArray = json.optJSONArray("agentIds")
        val ids = mutableListOf<Int>()
        if (idsArray != null) {
            for (i in 0 until idsArray.length()) {
                ids.add(idsArray.optInt(i, 1))
            }
        }
        val plan = RoutingPlanJson(
            taskType = json.optString("taskType", "General"),
            planSummary = json.optString("planSummary", "Coordinate specialist agents to fulfill your request."),
            agentIds = ids.distinct().ifEmpty { listOf(1) },
            isCodingTask = json.optBoolean("isCodingTask", false)
        )
        return plan to estimateTokens(sysPrompt + userMsg + rawJson)
    }

    override suspend fun generateQaReview(
        preferredModel: String,
        fallbackModel: String,
        userPrompt: String,
        candidateOutput: String,
        isCoding: Boolean,
        languageDirective: String
    ): Pair<QaReviewJson, Int> {
        val sysPrompt = """
            You are Quality Checker (#5) and Code Reviewer (#27).
            Audit the candidate output strictly against the user request.
            Do NOT claim runtime tests were executed—this is a static review only.
            Set passed=false ONLY if there is a confirmed critical defect, syntax error, broken requirement, or missing requested component.
            $languageDirective
        """.trimIndent()

        val userMsg = """
            Mode: ${if (isCoding) "Coding Project" else "General Multi-Agent"}
            Original Request:
            $userPrompt

            Candidate Output:
            ${candidateOutput.take(18_000)}
        """.trimIndent()

        val safePrimary = if (preferredModel == SupportedModel.IMAGE_NANO.id) SupportedModel.HYDROGEN.id else preferredModel
        val primary = createTextModel(safePrimary, sysPrompt, schema = qaSchema, maxTokens = 4096)
        val fallback = createTextModel(fallbackModel, sysPrompt, schema = qaSchema, maxTokens = 4096)

        val rawJson = runWithFallback(primary, fallback, safePrimary, fallbackModel) { model, _ ->
            val buf = StringBuilder()
            model.generateContentStream(userMsg).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        val json = JSONObject(rawJson)
        val issuesArr = json.optJSONArray("criticalIssues")
        val issues = mutableListOf<String>()
        if (issuesArr != null) {
            for (i in 0 until issuesArr.length()) {
                val item = issuesArr.optString(i)
                if (item.isNotBlank()) issues.add(item)
            }
        }
        val review = QaReviewJson(
            passed = json.optBoolean("passed", true),
            summary = json.optString("summary", "Static review completed."),
            criticalIssues = issues
        )
        return review to estimateTokens(sysPrompt + userMsg + rawJson)
    }

    override suspend fun generateOrEditImage(
        prompt: String,
        inputBitmap: Bitmap?,
        aspectRatio: String,
        modelName: String
    ): Bitmap {
        val ratioEnum = when (aspectRatio) {
            "16:9" -> AspectRatio.LANDSCAPE_16x9
            "9:16" -> AspectRatio.PORTRAIT_9x16
            "4:3" -> AspectRatio.LANDSCAPE_4x3
            "3:4" -> AspectRatio.PORTRAIT_3x4
            else -> AspectRatio.SQUARE_1x1
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(ratioEnum)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val targetModel = if (modelName.startsWith("gemini-nano") || modelName.contains("image")) {
            modelName
        } else SupportedModel.IMAGE_NANO.id

        val model = Firebase.ai.generativeModel(
            modelName = targetModel,
            generationConfig = config
        )

        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (inputBitmap != null) {
                model.generateContent(
                    content {
                        image(inputBitmap)
                        text(prompt)
                    }
                )
            } else {
                model.generateContent(prompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: throw IllegalStateException("No image was returned by the model.")
        }
    }

    private fun estimateTokens(text: String): Int = (text.length / 4).coerceAtLeast(1)
}
