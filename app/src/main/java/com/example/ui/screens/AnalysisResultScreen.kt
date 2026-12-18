package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ConfidenceLevel
import com.example.data.model.CurrencyReference
import com.example.data.model.ScanOutcome
import com.example.data.model.ScanRecord
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AuthenticEmerald
import com.example.ui.theme.AuthenticEmeraldContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InconclusiveAmber
import com.example.ui.theme.InconclusiveAmberContainer
import com.example.ui.theme.MistText
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyCardElevated
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuspiciousCrimson
import com.example.ui.theme.SuspiciousCrimsonContainer
import com.example.ui.util.ReportFormatter

@Composable
fun AnalysisResultScreen(
    scan: ScanRecord?,
    matchedCurrency: CurrencyReference?,
    onBack: () -> Unit,
    onOpenOfficialGuide: (CurrencyReference) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    if (scan == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No inspection report selected.", color = MutedSlateText)
        }
        return
    }

    val reportText = ReportFormatter.formatPlainTextReport(scan)
    val saveReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(reportText.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Inspection report saved.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to save report: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val outcome = scan.outcomeEnum()
    val (outcomeLabel, accentColor, containerColor, outcomeIcon) = when (outcome) {
        ScanOutcome.LIKELY_AUTHENTIC -> Quad(strings.outcomeLikelyAuthentic, AuthenticEmerald, AuthenticEmeraldContainer, Icons.Filled.CheckCircle)
        ScanOutcome.SUSPICIOUS -> Quad(strings.outcomeSuspicious, SuspiciousCrimson, SuspiciousCrimsonContainer, Icons.Filled.Error)
        ScanOutcome.INCONCLUSIVE -> Quad(strings.outcomeInconclusive, InconclusiveAmber, InconclusiveAmberContainer, Icons.AutoMirrored.Filled.HelpOutline)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("result_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Forensic Analysis Report",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite
                    )
                }
            }

            // Outcome Banner Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = containerColor),
                    border = BorderStroke(1.5.dp, accentColor)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = outcomeIcon,
                                    contentDescription = outcomeLabel,
                                    tint = accentColor,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = outcomeLabel,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${scan.confidencePercent}%",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (scan.confidencePercent.coerceIn(0L, 100L) / 100f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accentColor,
                            trackColor = NavyVoid.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${strings.confidenceLabel}: ${scan.confidencePercent}% • Engine: ${scan.modelUsed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistText
                        )
                    }
                }
            }

            // Currency Identification Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${scan.denomination} • ${scan.currencyCode}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite
                                )
                                Text(
                                    text = "${scan.currencyName} (${scan.country})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ElectricCyan
                                )
                            }
                            if (matchedCurrency != null) {
                                OutlinedButton(
                                    onClick = { onOpenOfficialGuide(matchedCurrency) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("result_open_guide_button"),
                                    border = BorderStroke(1.dp, ElectricCyan)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Security,
                                        contentDescription = strings.viewGuide,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.viewGuide, color = ElectricCyan)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Series: ${scan.seriesInfo}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlateText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = scan.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistText
                        )
                        if (scan.imageQualityNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Image Quality: ${scan.imageQualityNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlateText
                            )
                        }
                    }
                }
            }

            // Camera vs Physical Limitation Notice
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = NavyCardElevated,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Physical verification warning",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.photoVsPhysicalNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite
                            )
                            if (scan.limitationsNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = scan.limitationsNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistText
                                )
                            }
                        }
                    }
                }
            }

            // Inconsistencies Section
            item {
                Text(
                    text = strings.inconsistenciesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }
            if (scan.inconsistencies.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Text(
                            text = "No suspicious visual anomalies detected in the submitted image(s).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistText,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(scan.inconsistencies) { anomaly ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = SuspiciousCrimsonContainer,
                        border = BorderStroke(1.dp, SuspiciousCrimson.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Anomaly",
                                tint = SuspiciousCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = anomaly,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite
                            )
                        }
                    }
                }
            }

            // Visible Image Findings
            item {
                Text(
                    text = strings.visibleFindingsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }
            items(scan.findings) { finding ->
                val confColor = when (finding.confidenceLevel()) {
                    ConfidenceLevel.HIGH -> AuthenticEmerald
                    ConfidenceLevel.MEDIUM -> ElectricCyan
                    ConfidenceLevel.LOW -> InconclusiveAmber
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = NavyCard,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = finding.feature,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = confColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = finding.confidence,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = confColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = finding.observation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MistText
                        )
                    }
                }
            }

            // Manual Checks
            if (scan.manualChecks.isNotEmpty()) {
                item {
                    Text(
                        text = strings.manualChecksTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                }
                items(scan.manualChecks) { check ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(ElectricCyan)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = check,
                                style = MaterialTheme.typography.bodySmall,
                                color = MistText
                            )
                        }
                    }
                }
            }

            // Download & Share Buttons
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            val fileName = "masseillan_${scan.currencyCode}_${System.currentTimeMillis()}.txt"
                            saveReportLauncher.launch(fileName)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("result_save_report_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = NavyVoid
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = strings.downloadReport,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.downloadReport, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Masseillan Banknote Inspection (${scan.currencyCode})")
                                putExtra(Intent.EXTRA_TEXT, reportText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, strings.shareReport))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("result_share_report_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricBlue),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = strings.shareReport,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.shareReport)
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
