package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AppLanguage
import com.example.data.model.ConfidenceLevel
import com.example.data.model.CurrencyReference
import com.example.data.model.FindingCategory
import com.example.data.model.ScanFinding
import com.example.data.model.ScanOutcome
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
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "BanknoteVisionAnalyzer"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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
    "deadline exceeded",
)

data class VisionAnalysisResult(
    val currencyCode: String,
    val currencyName: String,
    val country: String,
    val denomination: String,
    val seriesInfo: String,
    val outcome: ScanOutcome,
    val confidencePercent: Int,
    val summary: String,
    val limitationsNote: String,
    val imageQualityNote: String,
    val findings: List<ScanFinding>,
    val inconsistencies: List<String>,
    val manualChecks: List<String>,
    val modelUsed: String
)

class BanknoteVisionAnalyzer {

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "currencyCode" to Schema.string(description = "ISO 4217 currency code such as HTG, USD, EUR, CAD, GBP, or UNKNOWN if unidentifiable."),
            "currencyName" to Schema.string(description = "Full currency name (e.g., Haitian Gourde, US Dollar) or Unknown Currency."),
            "country" to Schema.string(description = "Issuing country or monetary union (e.g., Haiti, United States, Eurozone) or Unknown."),
            "denomination" to Schema.string(description = "Face value string with symbol or unit (e.g., 1000 Gourdes, $100, €50) or Unidentified."),
            "seriesInfo" to Schema.string(description = "Visible series, year, or substrate note if clearly legible; otherwise 'Not clearly legible from image'."),
            "outcome" to Schema.enumeration(
                values = listOf("LIKELY_AUTHENTIC", "SUSPICIOUS", "INCONCLUSIVE"),
                description = "Strict classification: LIKELY_AUTHENTIC only when visual design, proportions, and visible print/security elements match official designs; SUSPICIOUS if visual anomalies, print defects, or specimen/prop markings appear; INCONCLUSIVE if lighting, blur, cropping, or single-side visibility prevents confident inspection."
            ),
            "confidencePercent" to Schema.integer(description = "Integer 0 to 100 reflecting confidence in the visual inspection outcome."),
            "summary" to Schema.string(description = "Clear explanation of what was observed across the provided banknote image(s)."),
            "limitationsNote" to Schema.string(description = "Explicit statement distinguishing visible photo inspection from physical UV, IR, magnetic ink, and tactile verification."),
            "imageQualityNote" to Schema.string(description = "Assessment of focus, lighting glare, framing, and whether both front and back sides were visible."),
            "findings" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "feature" to Schema.string(description = "Specific visual feature inspected."),
                        "observation" to Schema.string(description = "Detailed visual observation strictly from the provided image(s)."),
                        "confidence" to Schema.enumeration(
                            values = listOf("HIGH", "MEDIUM", "LOW"),
                            description = "Confidence level for this specific finding."
                        ),
                        "category" to Schema.enumeration(
                            values = listOf(
                                "VISUAL_PRINT",
                                "SECURITY_FEATURE_VISIBLE",
                                "ALIGNMENT_PROPORTION",
                                "SERIAL_NUMBER",
                                "CONDITION_WEAR"
                            ),
                            description = "Inspection category."
                        )
                    )
                ),
                description = "Itemized list of 3 to 8 concrete visual findings."
            ),
            "inconsistencies" to Schema.array(
                items = Schema.string(),
                description = "List of suspicious visual inconsistencies or anomalies detected (empty array if none detected)."
            ),
            "manualChecks" to Schema.array(
                items = Schema.string(),
                description = "Country-specific manual physical checks the user should perform in person."
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are the forensic banknote visual analysis engine for MASSEILLAN MONEY SCANNER.
            Your duty is objective, verifiable visual inspection of banknote photographs.

            STRICT ANTI-HALLUCINATION & SECURITY RULES:
            1. NEVER invent central bank security features, series years, or specifications. Only cite features that are verified official central bank features or directly visible in the provided photograph(s).
            2. NEVER claim guaranteed authenticity from a photograph. A smartphone photo CANNOT verify ultraviolet (UV) fluorescence, infrared (IR) inks, magnetic ink properties, micro-substrate composition, or tactile intaglio relief.
            3. Always include an explicit `limitationsNote` clearly stating that photographic analysis inspects visible design only and does not replace physical UV, IR, magnetic, and tactile checks.
            4. Carefully inspect BOTH front and back images if provided. If only one side is provided, or if the image is blurry, poorly lit, obstructed, cropped, or not a banknote, you MUST return `INCONCLUSIVE` (unless clear counterfeit/prop/novelty markings such as "FOR MOTION PICTURE PURPOSES" or "SPECIMEN" are visibly printed, in which case return `SUSPICIOUS`).
            5. Look specifically for:
               - "PROP", "COPY", "SPECIMEN", "PLAY MONEY", "REPLICA", or "MOTION PICTURE" text.
               - Blurred or pixelated guilloche lines, flat color reproduction where metallic/color-shifting foils belong, misaligned borders or see-through registers, distorted portraits, or duplicated/uneven serial number typography.
               - Missing or simulated security threads/windows when clearly visible in sharp resolution.
            6. Explain every finding honestly with its confidence level (HIGH, MEDIUM, or LOW). Do not guess illegible text; state that it is illegible.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        temperature = 0.2f
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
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

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
    }

    suspend fun analyzeBanknote(
        frontBitmap: Bitmap?,
        backBitmap: Bitmap?,
        selectedCurrencyHint: CurrencyReference?,
        referenceCatalog: List<CurrencyReference>,
        language: AppLanguage
    ): VisionAnalysisResult {
        require(frontBitmap != null || backBitmap != null) {
            "At least one banknote image (front or back) is required."
        }

        val scaledFront = frontBitmap?.let { downscaleForUpload(it) }
        val scaledBack = backBitmap?.let { downscaleForUpload(it) }

        val languageInstruction = when (language) {
            AppLanguage.ENGLISH -> "Write all natural-language text fields in clear professional English."
            AppLanguage.FRENCH -> "Write all natural-language text fields (summary, limitationsNote, imageQualityNote, feature, observation, inconsistencies, manualChecks) in clear professional French. Keep enum values (outcome, confidence, category) in exact English uppercase enum tokens."
            AppLanguage.HAITIAN_CREOLE -> "Write all natural-language text fields (summary, limitationsNote, imageQualityNote, feature, observation, inconsistencies, manualChecks) in clear natural Haitian Creole (Kreyòl Ayisyen). Keep enum values (outcome, confidence, category) in exact English uppercase enum tokens."
        }

        val referenceContext = buildReferenceContext(selectedCurrencyHint, referenceCatalog)

        val requestContent = content {
            text(
                """
                Analyze the provided banknote photograph(s) for currency identification and visible counterfeit indicators.
                Images provided: Front=${scaledFront != null}, Back=${scaledBack != null}.
                $languageInstruction

                $referenceContext
                """.trimIndent()
            )
            if (scaledFront != null) {
                text("FRONT (OBVERSE) IMAGE:")
                image(scaledFront)
            }
            if (scaledBack != null) {
                text("BACK (REVERSE) IMAGE:")
                image(scaledBack)
            }
            text("Return the structured JSON inspection report.")
        }

        val (rawJson, usedModel) = runWithFallback { model, modelId ->
            val buffer = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString() to modelId
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini Vision returned an empty response.")
        }

        return parseStructuredJson(rawJson, usedModel)
    }

    private fun buildReferenceContext(
        hint: CurrencyReference?,
        catalog: List<CurrencyReference>
    ): String {
        val sb = StringBuilder("VERIFIED CENTRAL BANK REFERENCE DATA:\n")
        if (hint != null) {
            sb.append("User-selected currency hint: ${hint.code} (${hint.name}, ${hint.country}, ${hint.issuingAuthority}).\n")
            sb.append("Visible features for ${hint.code}: ${hint.visibleFeatures.joinToString("; ")}.\n")
            sb.append("Physical tests required for ${hint.code}: ${hint.physicalTestsRequired.joinToString("; ")}.\n")
        } else {
            sb.append("No currency hint selected; auto-identify from image(s).\n")
            catalog.take(8).forEach { ref ->
                sb.append("- ${ref.code} (${ref.name}, ${ref.country}, ${ref.issuingAuthority}): Denominations ${ref.denominations.joinToString(",")}. Visible: ${ref.visibleFeatures.take(3).joinToString("; ")}.\n")
            }
        }
        return sb.toString()
    }

    private fun parseStructuredJson(rawJson: String, modelUsed: String): VisionAnalysisResult {
        val json = JSONObject(rawJson)

        val findingsArray = json.optJSONArray("findings")
        val findings = buildList {
            if (findingsArray != null) {
                for (i in 0 until findingsArray.length()) {
                    val obj = findingsArray.optJSONObject(i) ?: continue
                    val feature = obj.optString("feature").trim()
                    val observation = obj.optString("observation").trim()
                    if (feature.isNotEmpty() || observation.isNotEmpty()) {
                        add(
                            ScanFinding(
                                feature = feature.ifEmpty { "Visual Feature" },
                                observation = observation.ifEmpty { "Observed in image." },
                                confidence = ConfidenceLevel.fromRaw(obj.optString("confidence")).raw,
                                category = FindingCategory.fromRaw(obj.optString("category")).raw
                            )
                        )
                    }
                }
            }
        }

        val inconsistenciesArray = json.optJSONArray("inconsistencies")
        val inconsistencies = buildList {
            if (inconsistenciesArray != null) {
                for (i in 0 until inconsistenciesArray.length()) {
                    val item = inconsistenciesArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }

        val manualChecksArray = json.optJSONArray("manualChecks")
        val manualChecks = buildList {
            if (manualChecksArray != null) {
                for (i in 0 until manualChecksArray.length()) {
                    val item = manualChecksArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }

        val outcome = ScanOutcome.fromRaw(json.optString("outcome"))
        val confidence = json.optInt("confidencePercent", 50).coerceIn(0, 100)

        return VisionAnalysisResult(
            currencyCode = json.optString("currencyCode", "UNKNOWN").ifBlank { "UNKNOWN" }.uppercase(),
            currencyName = json.optString("currencyName", "Unknown Currency").ifBlank { "Unknown Currency" },
            country = json.optString("country", "Unknown").ifBlank { "Unknown" },
            denomination = json.optString("denomination", "Unidentified").ifBlank { "Unidentified" },
            seriesInfo = json.optString("seriesInfo", "Not clearly legible from image").ifBlank { "Not clearly legible from image" },
            outcome = outcome,
            confidencePercent = confidence,
            summary = json.optString("summary", "Visual inspection completed.").ifBlank { "Visual inspection completed." },
            limitationsNote = json.optString(
                "limitationsNote",
                "Photographic inspection assesses visible design only and cannot verify UV, infrared, magnetic ink, or tactile intaglio properties."
            ).ifBlank {
                "Photographic inspection assesses visible design only and cannot verify UV, infrared, magnetic ink, or tactile intaglio properties."
            },
            imageQualityNote = json.optString("imageQualityNote", "Standard camera image analyzed."),
            findings = findings,
            inconsistencies = inconsistencies,
            manualChecks = manualChecks,
            modelUsed = modelUsed
        )
    }

    private fun downscaleForUpload(bitmap: Bitmap, maxDimension: Int = 1440): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
