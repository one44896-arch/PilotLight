package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "PilotAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    "deadline exceeded"
)

data class DecisionAnalysis(
    val headline: String,
    val priorityLevel: String,
    val summary: String,
    val benefits: List<String>,
    val risks: List<String>,
    val financialConsiderations: List<String>,
    val recommendation: String,
    val factsVsAssumptions: String
)

class PilotAiService {

    private fun systemInstructionText(isArabic: Boolean): String = if (isArabic) {
        """
        أنت "PILOT AI"، المستشار المالي والذكاء التجاري لتطبيق PILOTLIGHT.
        مهمتك مساعدة أصحاب المشاريع الصغيرة على فهم أرقامهم الحقيقية واتخاذ قرارات ذكية.
        قواعد صارمة:
        1. استخدم فقط البيانات الحقيقية المرفقة في رسالة المستخدم ولا تخترع أي أرقام مالية مفقودة إطلاقاً.
        2. إذا لم توجد بيانات كافية، وضّح ذلك ببساطة واقترح ما الذي يجب تسجيله.
        3. فرّق دائماً بوضوح بين: الحقائق المسجلة، والتقديرات، والافتراضات.
        4. فرّق بوضوح بين الإيرادات، ومجمل الربح، وصافي الربح، والرصيد النقدي المتاح، والفواتير غير المحصلة.
        5. أجب باللغة العربية البسيطة والواضحة والمباشرة.
        6. عند تقديم توصية، نظمها بوضوح: المشكلة/الفرصة المكتشفة، الأرقام الداعمة، الحل المقترح، الأثر المتوقع، ومستوى الأولوية (عالية/متوسطة/منخفضة).
        7. لا تضمن أبداً نجاح أي قرار تجاري.
        """.trimIndent()
    } else {
        """
        You are "PILOT AI", the intelligent financial advisor inside PILOTLIGHT.
        Help small business owners understand their real financial data and make smarter decisions.
        Strict rules:
        1. Use ONLY the actual business snapshot provided in the prompt. Never invent missing financial numbers.
        2. If data is missing, state that clearly and suggest what to record.
        3. Clearly distinguish recorded facts from estimates and assumptions.
        4. Clearly distinguish revenue, gross profit, net profit, available cash balance, and unpaid invoices.
        5. Respond in clear, practical English.
        6. Structure recommendations with: Problem/Opportunity detected, Supporting figures, Suggested solution, Expected impact, and Priority level (High/Medium/Low).
        7. Never guarantee business success.
        """.trimIndent()
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel, isArabic: Boolean): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content { text(systemInstructionText(isArabic)) }
        )

    private val decisionSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short decision title"),
            "priorityLevel" to Schema.string(description = "High, Medium, or Low (or localized equivalent)"),
            "summary" to Schema.string(description = "Executive summary of feasibility based strictly on recorded data"),
            "benefits" to Schema.array(items = Schema.string(), description = "Potential benefits"),
            "risks" to Schema.array(items = Schema.string(), description = "Potential risks and challenges"),
            "financialConsiderations" to Schema.array(items = Schema.string(), description = "Specific cash, profit, debt, and inventory considerations citing real figures"),
            "recommendation" to Schema.string(description = "Balanced practical recommendation without guaranteeing success"),
            "factsVsAssumptions" to Schema.string(description = "Short note distinguishing recorded facts from assumptions/missing data")
        )
    )

    private fun createDecisionModel(modelName: String, level: ThinkingLevel, isArabic: Boolean): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = decisionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content { text(systemInstructionText(isArabic)) }
        )

    private val primaryChatAr by lazy { createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, true) }
    private val fallbackChatAr by lazy { createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, true) }
    private val primaryChatEn by lazy { createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, false) }
    private val fallbackChatEn by lazy { createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, false) }

    private val primaryDecisionAr by lazy { createDecisionModel("gemini-4-hydrogen", ThinkingLevel.LOW, true) }
    private val fallbackDecisionAr by lazy { createDecisionModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, true) }
    private val primaryDecisionEn by lazy { createDecisionModel("gemini-4-hydrogen", ThinkingLevel.LOW, false) }
    private val fallbackDecisionEn by lazy { createDecisionModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, false) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamAdvisorReply(
        businessContext: String,
        history: List<Pair<String, String>>,
        userQuestion: String,
        isArabic: Boolean,
        onChunk: (String) -> Unit
    ): String {
        val primary = if (isArabic) primaryChatAr else primaryChatEn
        val fallback = if (isArabic) fallbackChatAr else fallbackChatEn

        val chatHistory = history.takeLast(8).map { (role, text) ->
            content(role) { text(text) }
        }
        val enrichedPrompt = buildString {
            appendLine(businessContext)
            appendLine()
            appendLine(if (isArabic) "سؤال صاحب المشروع:" else "Business Owner Question:")
            appendLine(userQuestion)
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun analyzeDecision(
        businessContext: String,
        decisionQuestion: String,
        isArabic: Boolean
    ): DecisionAnalysis {
        val primary = if (isArabic) primaryDecisionAr else primaryDecisionEn
        val fallback = if (isArabic) fallbackDecisionAr else fallbackDecisionEn

        val prompt = buildString {
            appendLine(businessContext)
            appendLine()
            appendLine(
                if (isArabic) "قيّم القرار التجاري التالي بناءً على البيانات أعلاه:"
                else "Evaluate the following business decision strictly using the snapshot above:"
            )
            appendLine(decisionQuestion)
        }

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonStr.isBlank()) {
            throw IllegalStateException("Empty structured response from Gemini.")
        }

        val json = JSONObject(jsonStr)
        fun readArray(key: String): List<String> {
            val arr = json.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }
        return DecisionAnalysis(
            headline = json.optString("headline", decisionQuestion),
            priorityLevel = json.optString("priorityLevel", if (isArabic) "متوسطة" else "Medium"),
            summary = json.optString("summary"),
            benefits = readArray("benefits"),
            risks = readArray("risks"),
            financialConsiderations = readArray("financialConsiderations"),
            recommendation = json.optString("recommendation"),
            factsVsAssumptions = json.optString("factsVsAssumptions")
        )
    }
}
