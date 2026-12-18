package com.example.ui.util

import com.example.data.model.ScanRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportFormatter {

    fun formatPlainTextReport(scan: ScanRecord): String {
        val dateText = scan.createdAt?.toDate()?.let {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(it)
        } ?: SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())

        val sb = StringBuilder()
        sb.appendLine("====================================================")
        sb.appendLine("MASSEILLAN MONEY SCANNER - BANKNOTE INSPECTION REPORT")
        sb.appendLine("====================================================")
        sb.appendLine("Report ID      : ${scan.id.ifBlank { "LOCAL-PREVIEW" }}")
        sb.appendLine("Timestamp      : $dateText")
        sb.appendLine("AI Engine      : ${scan.modelUsed}")
        sb.appendLine("Images Checked : Front=${scan.hasFrontImage}, Back=${scan.hasBackImage}")
        sb.appendLine()
        sb.appendLine("--- CURRENCY IDENTIFICATION ---")
        sb.appendLine("Currency       : ${scan.currencyName} (${scan.currencyCode})")
        sb.appendLine("Country/Region : ${scan.country}")
        sb.appendLine("Denomination   : ${scan.denomination}")
        sb.appendLine("Series Info    : ${scan.seriesInfo}")
        sb.appendLine()
        sb.appendLine("--- ASSESSMENT OUTCOME ---")
        sb.appendLine("Outcome        : ${scan.outcome}")
        sb.appendLine("Confidence     : ${scan.confidencePercent}%")
        sb.appendLine("Summary        : ${scan.summary}")
        sb.appendLine("Image Quality  : ${scan.imageQualityNote}")
        sb.appendLine()
        sb.appendLine("--- VISIBLE FINDINGS ---")
        if (scan.findings.isEmpty()) {
            sb.appendLine("No itemized findings recorded.")
        } else {
            scan.findings.forEachIndexed { idx, f ->
                sb.appendLine("${idx + 1}. [${f.confidence}] ${f.feature} (${f.category})")
                sb.appendLine("   ${f.observation}")
            }
        }
        sb.appendLine()
        sb.appendLine("--- SUSPICIOUS INCONSISTENCIES ---")
        if (scan.inconsistencies.isEmpty()) {
            sb.appendLine("None detected in visible image analysis.")
        } else {
            scan.inconsistencies.forEachIndexed { idx, item ->
                sb.appendLine("${idx + 1}. $item")
            }
        }
        sb.appendLine()
        sb.appendLine("--- RECOMMENDED PHYSICAL / MANUAL CHECKS ---")
        if (scan.manualChecks.isEmpty()) {
            sb.appendLine("Consult issuing central bank security guidelines.")
        } else {
            scan.manualChecks.forEachIndexed { idx, check ->
                sb.appendLine("${idx + 1}. $check")
            }
        }
        sb.appendLine()
        sb.appendLine("--- LIMITATIONS & DISCLAIMER ---")
        sb.appendLine(scan.limitationsNote)
        sb.appendLine("====================================================")
        return sb.toString()
    }
}
