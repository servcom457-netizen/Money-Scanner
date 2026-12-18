package com.example

import com.example.data.catalog.VerifiedCurrencyCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.ConfidenceLevel
import com.example.data.model.ScanFinding
import com.example.data.model.ScanOutcome
import com.example.data.model.ScanRecord
import com.example.ui.i18n.stringsFor
import com.example.ui.util.ReportFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportAndCatalogUnitTest {

    @Test
    fun catalogContainsRequiredMajorAndCaribbeanCurrencies() {
        val codes = VerifiedCurrencyCatalog.defaultCurrencies.map { it.code }
        assertTrue(codes.contains("HTG"))
        assertTrue(codes.contains("USD"))
        assertTrue(codes.contains("EUR"))
        assertTrue(codes.contains("CAD"))
        assertTrue(codes.contains("GBP"))
        VerifiedCurrencyCatalog.defaultCurrencies.forEach { currency ->
            assertTrue(currency.visibleFeatures.isNotEmpty())
            assertTrue(currency.physicalTestsRequired.isNotEmpty())
            assertFalse(currency.issuingAuthority.isBlank())
        }
    }

    @Test
    fun enumParsingFallsBackSafely() {
        assertEquals(ScanOutcome.LIKELY_AUTHENTIC, ScanOutcome.fromRaw("LIKELY_AUTHENTIC"))
        assertEquals(ScanOutcome.SUSPICIOUS, ScanOutcome.fromRaw("suspicious"))
        assertEquals(ScanOutcome.INCONCLUSIVE, ScanOutcome.fromRaw("UNKNOWN_VALUE"))
        assertEquals(ConfidenceLevel.MEDIUM, ConfidenceLevel.fromRaw(null))
    }

    @Test
    fun reportFormatterIncludesLimitationsAndFindings() {
        val record = ScanRecord(
            id = "scan_100",
            userId = "user_1",
            currencyCode = "HTG",
            currencyName = "Haitian Gourde",
            country = "Haiti",
            denomination = "1000 Gourdes",
            outcome = ScanOutcome.INCONCLUSIVE.raw,
            confidencePercent = 55L,
            summary = "Front side only; back side not provided.",
            limitationsNote = "Photo inspection cannot verify UV, infrared, magnetic ink, or tactile intaglio.",
            findings = listOf(
                ScanFinding(
                    feature = "Portrait Linework",
                    observation = "Consistent fine engraving visible.",
                    confidence = "MEDIUM",
                    category = "VISUAL_PRINT"
                )
            ),
            manualChecks = listOf("Verify BRH watermark against light.")
        )

        val report = ReportFormatter.formatPlainTextReport(record)
        assertTrue(report.contains("MASSEILLAN MONEY SCANNER"))
        assertTrue(report.contains("HTG"))
        assertTrue(report.contains("INCONCLUSIVE"))
        assertTrue(report.contains("UV, infrared, magnetic ink"))
        assertTrue(report.contains("Portrait Linework"))
    }

    @Test
    fun multilingualStringsSupportEnglishFrenchAndHaitianCreole() {
        val en = stringsFor(AppLanguage.ENGLISH)
        val fr = stringsFor(AppLanguage.FRENCH)
        val ht = stringsFor(AppLanguage.HAITIAN_CREOLE)
        assertEquals("Scan Banknote", en.startScan)
        assertEquals("Scanner un Billet", fr.startScan)
        assertEquals("Eskane Biyè", ht.startScan)
    }
}
