package com.example.ai

import android.util.Log
import com.example.domain.model.LutCategory
import com.example.domain.model.LutItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlin.random.Random

private const val TAG = "LutStudioAiRepo"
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

data class AiLutRecommendation(
    val reply: String,
    val recommendedLutIds: List<String>,
    val searchQuery: String?,
    val suggestedCategory: LutCategory?
)

/**
 * Gemini-powered LUT assistant via Firebase AI Logic (zero API key).
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic transient failover
 * to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 */
class LutStudioAiRepository {

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(
                description = "Beautifully formatted, warm, concise response in the user's language. Structure: 1 crisp opening sentence, then bullet lines '- **LUT Name** — short reason & recommended intensity %' for each picked LUT, then 1 optional short 'Tip: ...' line with practical color grading advice. Never include raw LUT IDs or markdown # headers."
            ),
            "recommendedLutIds" to Schema.array(
                items = Schema.string(description = "Exact id of a matching LUT from the provided catalog"),
                description = "3 to 5 strictly relevant LUT ids matching the user's exact request (mood, scene, lighting, or category). Empty list only for pure chit-chat or theory questions that don't ask for LUT recommendations."
            ),
            "searchQuery" to Schema.string(
                description = "Optional short keyword (1-2 words) to filter the Explore tab (e.g. cinematic, portrait, malam, golden, pastel, bw, kopi, wedding).",
                nullable = true
            ),
            "suggestedCategory" to Schema.string(
                description = "Best matching LutCategory enum name, or empty string if mixed/not applicable.",
                nullable = true
            )
        ),
        optionalProperties = listOf("searchQuery", "suggestedCategory")
    )

    private val systemPrompt = content {
        text(
            """
            You are LutStudio AI, a talented and friendly colorist assistant inside the LutStudio app.
            Your goal is to accurately match the user's request to the BEST LUTs from the FULL catalog provided in each message — never defaulting blindly to the same generic presets.

            Strict matching rules:
            1. ALWAYS match the user's exact intent, scene, lighting, and color mood:
               - cinematic / film / bioskop / drama -> CINEMATIC, TEAL_ORANGE, or MOODY
               - portrait / wajah / kulit / beauty / selfie -> PORTRAIT (or soft PASTEL)
               - malam / night / neon / kota malam / konser -> NIGHT_NEON (or NOIR / MOODY)
               - makanan / kopi / kafe / kuliner / food / dessert -> FOOD
               - hitam putih / bw / black and white / monokrom / noir -> BLACK_WHITE
               - wedding / nikah / resepsi / gaun / romantis -> WEDDING
               - vintage / retro / analog / jadul / film -> FILM_VINTAGE
               - pastel / aesthetic / korea / lembut / peach -> PASTEL
               - travel / liburan / pantai / laut / gunung / roadtrip -> TRAVEL
               - alam / hutan / daun / hijau / autumn -> NATURE
               - urban / street / gedung / arsitektur / kota -> URBAN
               - log / rec709 / flat / s-log / c-log -> LOG_TO_REC709
            2. Respect variety: LUTs marked [PREVIOUSLY_SUGGESTED] were already recommended earlier in this chat. When the user asks for something new, different ("lainnya", "yang beda", "rekomendasi lain"), or asks a similar query again, STRONGLY prefer FRESH matching LUTs that are NOT marked [PREVIOUSLY_SUGGESTED].
            3. ONLY use exact LUT IDs present in the catalog list. NEVER invent IDs or names.
            4. Respond in the exact language of the user (natural, conversational Indonesian if they write Indonesian; English if English).

            Response formatting rules (inside the `reply` field):
            - Line 1: 1 warm, punchy sentence summarizing the mood match (no fluff like "Tentu saja! Berikut adalah...").
            - Blank line, then compact bullet points (one per recommended LUT) using exact format:
              - **Nama LUT** — alasan singkat kenapa cocok (intensitas ideal %).
            - Blank line, then 1 short actionable line starting with `Tip:` (e.g. exposure, skin tone, highlight roll-off, or lighting advice).
            - Never print internal LUT IDs (like `biru_tengah_malam` or `id=...`) or markdown `#` headings in `reply`.
            - Allowed `suggestedCategory` enum names: ${LutCategory.entries.joinToString(", ") { it.name }}.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        temperature = 0.75f
        responseMimeType = "application/json"
        responseSchema = this@LutStudioAiRepository.responseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun askForRecommendations(
        userMessage: String,
        catalog: List<LutItem>,
        history: List<Content>,
        previouslyRecommendedIds: Set<String>,
        isIndonesian: Boolean,
        onStreamProgress: () -> Unit = {}
    ): Result<AiLutRecommendation> {
        val visibleCatalog = catalog.filter { !it.isHidden }.take(120)

        // Group by category and shuffle order per call to eliminate position bias toward the first items
        val rng = Random(System.nanoTime())
        val groupedByCategory = visibleCatalog
            .groupBy { it.category }
            .entries
            .shuffled(rng)

        val catalogSummary = if (visibleCatalog.isEmpty()) {
            "CATALOG IS EMPTY."
        } else {
            groupedByCategory.joinToString("\n\n") { (category, items) ->
                val header = "### ${category.name} (${category.label(isIndonesian)})"
                val lines = items.shuffled(rng).joinToString("\n") { lut ->
                    val tags = lut.tags.take(6).joinToString(", ")
                    val prevFlag = if (lut.id in previouslyRecommendedIds) " [PREVIOUSLY_SUGGESTED]" else ""
                    "- id=${lut.id}$prevFlag | name=\"${lut.name}\" | profile=${lut.inputProfile.name} | rec=${lut.recommendedIntensity}% | tags=[$tags] | desc=\"${lut.description.take(100)}\""
                }
                "$header\n$lines"
            }
        }

        val previouslyUsedNames = visibleCatalog
            .filter { it.id in previouslyRecommendedIds }
            .map { it.name }

        val promptText = buildString {
            appendLine("FULL LutStudio Catalog (${visibleCatalog.size} LUTs, grouped by category):")
            appendLine(catalogSummary)
            appendLine()
            if (previouslyUsedNames.isNotEmpty()) {
                appendLine("Already recommended earlier in this chat (avoid repeating unless specifically requested): ${previouslyUsedNames.joinToString(", ")}")
            }
            appendLine("User language: ${if (isIndonesian) "Indonesian" else "English"}")
            appendLine("User request: $userMessage")
        }

        return try {
            val rawJson = runWithFallback { model ->
                val chat = model.startChat(history = history)
                val buffer = StringBuilder()
                chat.sendMessageStream(promptText).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStreamProgress()
                    }
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                return Result.failure(
                    IllegalStateException(
                        if (isIndonesian) "LutStudio AI tidak mengembalikan respons. Coba lagi."
                        else "LutStudio AI returned an empty response. Please try again."
                    )
                )
            }

            val parsed = parseRecommendationJson(rawJson, visibleCatalog)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI recommendation timed out after fallback", e)
            Result.failure(
                IllegalStateException(
                    if (isIndonesian) "Permintaan ke LutStudio AI melebihi batas waktu. Periksa koneksi lalu coba lagi."
                    else "Request to LutStudio AI timed out. Please check your connection and try again."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI recommendation failed", e)
            Result.failure(e)
        }
    }

    private fun parseRecommendationJson(
        rawJson: String,
        catalog: List<LutItem>
    ): AiLutRecommendation {
        val json = JSONObject(rawJson)
        val reply = json.optString("reply").trim()

        val idLookup = catalog.associateBy { it.id.lowercase() }
        val nameLookup = catalog.associateBy { it.name.trim().lowercase() }

        val idsArray = json.optJSONArray("recommendedLutIds")
        val resolvedIds = buildList {
            if (idsArray != null) {
                for (i in 0 until idsArray.length()) {
                    val token = idsArray.optString(i).trim()
                    if (token.isEmpty()) continue
                    val matched = idLookup[token.lowercase()]
                        ?: nameLookup[token.lowercase()]
                    if (matched != null && matched.id !in this) {
                        add(matched.id)
                    }
                }
            }
        }.take(5)

        val searchQuery = json.optString("searchQuery")
            .takeIf { it.isNotBlank() && it.lowercase() != "null" }
            ?.trim()

        val catName = json.optString("suggestedCategory")
            .takeIf { it.isNotBlank() && it.lowercase() != "null" }
            ?.trim()
        val suggestedCategory = catName?.let { name ->
            LutCategory.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        }

        return AiLutRecommendation(
            reply = reply,
            recommendedLutIds = resolvedIds,
            searchQuery = searchQuery,
            suggestedCategory = suggestedCategory
        )
    }
}
