package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ScanOutcome(val raw: String) {
    LIKELY_AUTHENTIC("LIKELY_AUTHENTIC"),
    SUSPICIOUS("SUSPICIOUS"),
    INCONCLUSIVE("INCONCLUSIVE");

    companion object {
        fun fromRaw(value: String?): ScanOutcome =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: INCONCLUSIVE
    }
}

enum class ConfidenceLevel(val raw: String) {
    HIGH("HIGH"),
    MEDIUM("MEDIUM"),
    LOW("LOW");

    companion object {
        fun fromRaw(value: String?): ConfidenceLevel =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

enum class FindingCategory(val raw: String) {
    VISUAL_PRINT("VISUAL_PRINT"),
    SECURITY_FEATURE_VISIBLE("SECURITY_FEATURE_VISIBLE"),
    ALIGNMENT_PROPORTION("ALIGNMENT_PROPORTION"),
    SERIAL_NUMBER("SERIAL_NUMBER"),
    CONDITION_WEAR("CONDITION_WEAR");

    companion object {
        fun fromRaw(value: String?): FindingCategory =
            entries.firstOrNull { it.raw.equals(value, ignoreCase = true) } ?: VISUAL_PRINT
    }
}

enum class AppLanguage(val code: String, val nativeLabel: String) {
    ENGLISH("en", "English"),
    FRENCH("fr", "Français"),
    HAITIAN_CREOLE("ht", "Kreyòl Ayisyen");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

@Keep
@IgnoreExtraProperties
data class ScanFinding(
    val feature: String = "",
    val observation: String = "",
    val confidence: String = ConfidenceLevel.MEDIUM.raw,
    val category: String = FindingCategory.VISUAL_PRINT.raw
) {
    fun confidenceLevel(): ConfidenceLevel = ConfidenceLevel.fromRaw(confidence)
    fun categoryType(): FindingCategory = FindingCategory.fromRaw(category)

    fun toMap(): Map<String, Any> = mapOf(
        "feature" to feature,
        "observation" to observation,
        "confidence" to confidence,
        "category" to category
    )
}

@Keep
@IgnoreExtraProperties
data class ScanRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currencyCode: String = "UNKNOWN",
    val currencyName: String = "",
    val country: String = "",
    val denomination: String = "",
    val seriesInfo: String = "",
    val outcome: String = ScanOutcome.INCONCLUSIVE.raw,
    val confidencePercent: Long = 0L,
    val summary: String = "",
    val limitationsNote: String = "",
    val imageQualityNote: String = "",
    val findings: List<ScanFinding> = emptyList(),
    val inconsistencies: List<String> = emptyList(),
    val manualChecks: List<String> = emptyList(),
    val hasFrontImage: Boolean = false,
    val hasBackImage: Boolean = false,
    val modelUsed: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun outcomeEnum(): ScanOutcome = ScanOutcome.fromRaw(outcome)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredLanguage: String = AppLanguage.ENGLISH.code,
    val saveHistoryEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CurrencyReference(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val country: String = "",
    val issuingAuthority: String = "",
    val officialGuideUrl: String = "",
    val denominations: List<String> = emptyList(),
    val seriesNotes: String = "",
    val visibleFeatures: List<String> = emptyList(),
    val physicalTestsRequired: List<String> = emptyList(),
    val region: String = "",
    val active: Boolean = true,
    val createdBy: String = "system",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
