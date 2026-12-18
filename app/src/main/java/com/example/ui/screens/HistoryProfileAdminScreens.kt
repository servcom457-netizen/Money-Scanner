package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyReference
import com.example.data.model.ScanOutcome
import com.example.data.model.ScanRecord
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MistText
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyCardElevated
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuspiciousCrimson
import com.example.ui.theme.SuspiciousCrimsonContainer
import com.example.ui.viewmodel.UiState

@Composable
fun ScanHistoryScreen(
    scanHistoryState: UiState<List<ScanRecord>>,
    onOpenResult: (ScanRecord) -> Unit,
    onDeleteScan: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val strings = LocalAppStrings.current
    var outcomeFilter by remember { mutableStateOf<ScanOutcome?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.historyTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite
                    )
                    if (scanHistoryState is UiState.Success && scanHistoryState.data.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("history_clear_all_button"),
                            border = BorderStroke(1.dp, SuspiciousCrimson.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SuspiciousCrimson)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = strings.clearHistory,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.clearHistory)
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = outcomeFilter == null,
                            onClick = { outcomeFilter = null },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = NavyVoid,
                                containerColor = NavyCard,
                                labelColor = MistText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = outcomeFilter == null,
                                borderColor = NavyBorder
                            )
                        )
                    }
                    items(ScanOutcome.entries) { outcome ->
                        FilterChip(
                            selected = outcomeFilter == outcome,
                            onClick = { outcomeFilter = outcome },
                            label = { Text(outcome.raw.replace('_', ' ')) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = NavyVoid,
                                containerColor = NavyCard,
                                labelColor = MistText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = outcomeFilter == outcome,
                                borderColor = NavyBorder
                            )
                        )
                    }
                }
            }

            when (scanHistoryState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ElectricCyan)
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SuspiciousCrimsonContainer,
                            border = BorderStroke(1.dp, SuspiciousCrimson)
                        ) {
                            Text(
                                text = scanHistoryState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val items = scanHistoryState.data.filter {
                        outcomeFilter == null || it.outcomeEnum() == outcomeFilter
                    }
                    if (items.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = NavyCard,
                                border = BorderStroke(1.dp, NavyBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.History,
                                        contentDescription = strings.noScansYet,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = strings.noScansYet,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = strings.noScansTip,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlateText
                                    )
                                }
                            }
                        }
                    } else {
                        items(items, key = { it.id }) { scan ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    ScanSummaryRowCard(
                                        scan = scan,
                                        onClick = { onOpenResult(scan) }
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteScan(scan.id) },
                                    modifier = Modifier.testTag("history_delete_${scan.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete scan",
                                        tint = MutedSlateText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = NavyCard,
            titleContentColor = PureWhite,
            textContentColor = MistText,
            title = { Text(strings.clearHistory) },
            text = { Text("Delete all saved banknote inspection reports from your cloud history? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAll()
                    }
                ) {
                    Text("Delete All", color = SuspiciousCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = ElectricCyan)
                }
            }
        )
    }
}

@Composable
fun UserProfileScreen(
    displayName: String,
    email: String,
    currentLanguage: AppLanguage,
    saveHistoryEnabled: Boolean,
    isAdmin: Boolean,
    onUpdatePreferences: (AppLanguage, Boolean) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignedOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = PureWhite
            )

            // Account Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElectricBlue.copy(alpha = 0.25f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "User profile",
                                tint = ElectricCyan,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = displayName.ifBlank { "Inspector" },
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(
                            text = email.ifBlank { "Authenticated via Google" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlateText
                        )
                    }
                }
            }

            // Language Selector Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = strings.languageLabel,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.languageLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = currentLanguage == lang,
                                onClick = { onUpdatePreferences(lang, saveHistoryEnabled) },
                                label = { Text(lang.nativeLabel) },
                                modifier = Modifier.testTag("profile_lang_${lang.code}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = NavyVoid,
                                    containerColor = NavyCardElevated,
                                    labelColor = MistText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = currentLanguage == lang,
                                    borderColor = NavyBorder
                                )
                            )
                        }
                    }
                }
            }

            // Privacy Controls Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard),
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Privacy setting",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.saveHistoryLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                text = "Images are never stored in Firestore; only analysis summaries are retained when enabled.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlateText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = saveHistoryEnabled,
                        onCheckedChange = { enabled ->
                            onUpdatePreferences(currentLanguage, enabled)
                        },
                        modifier = Modifier.testTag("profile_history_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NavyVoid,
                            checkedTrackColor = ElectricCyan
                        )
                    )
                }
            }

            if (isAdmin) {
                Button(
                    onClick = onOpenAdminDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_admin_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyCardElevated,
                        contentColor = ElectricCyan
                    ),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = strings.adminDashboard
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.adminDashboard, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = onSignedOut
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_sign_out_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SuspiciousCrimson.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SuspiciousCrimson)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = strings.signOut
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.signOut, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(
    currencies: List<CurrencyReference>,
    totalScansCount: Int,
    onSaveCurrency: (CurrencyReference, onSuccess: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var issuingAuthority by remember { mutableStateOf("") }
    var officialUrl by remember { mutableStateOf("https://") }
    var denominationsText by remember { mutableStateOf("") }
    var visibleFeaturesText by remember { mutableStateOf("") }
    var physicalTestsText by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("Global") }
    var formError by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = NavyCard,
        unfocusedContainerColor = NavyCard,
        focusedBorderColor = ElectricCyan,
        unfocusedBorderColor = NavyBorder,
        focusedTextColor = PureWhite,
        unfocusedTextColor = PureWhite
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.adminDashboard,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Active Currencies", style = MaterialTheme.typography.labelMedium, color = MutedSlateText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${currencies.size}", style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyCard),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Your Saved Scans", style = MaterialTheme.typography.labelMedium, color = MutedSlateText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("$totalScansCount", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    }
                }
            }

            Text(
                text = strings.addCurrencyTitle,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )

            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase().take(10) },
                label = { Text("ISO Code (e.g. JMD, MXN)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Currency Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )
            OutlinedTextField(
                value = country,
                onValueChange = { country = it },
                label = { Text("Issuing Country / Union") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )
            OutlinedTextField(
                value = issuingAuthority,
                onValueChange = { issuingAuthority = it },
                label = { Text("Central Bank / Issuing Authority") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )
            OutlinedTextField(
                value = region,
                onValueChange = { region = it },
                label = { Text("Region (e.g. Caribbean, Americas, Europe)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )
            OutlinedTextField(
                value = officialUrl,
                onValueChange = { officialUrl = it },
                label = { Text("Official Central Bank URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )
            OutlinedTextField(
                value = denominationsText,
                onValueChange = { denominationsText = it },
                label = { Text("Denominations (comma-separated, e.g. 50, 100, 500)") },
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )
            OutlinedTextField(
                value = visibleFeaturesText,
                onValueChange = { visibleFeaturesText = it },
                label = { Text("Verified Visible Features (one per line)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )
            OutlinedTextField(
                value = physicalTestsText,
                onValueChange = { physicalTestsText = it },
                label = { Text("Physical Tests Required (one per line)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                colors = textFieldColors
            )

            if (formError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuspiciousCrimsonContainer
                ) {
                    Text(
                        text = formError ?: "",
                        color = PureWhite,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val denoms = denominationsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val visible = visibleFeaturesText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val physical = physicalTestsText.lines().map { it.trim() }.filter { it.isNotEmpty() }

                    if (code.length < 2 || name.isBlank() || country.isBlank() || issuingAuthority.isBlank() || denoms.isEmpty() || visible.isEmpty() || physical.isEmpty()) {
                        formError = "Please complete code, name, country, central bank, denominations, visible features, and physical tests."
                        return@Button
                    }
                    formError = null
                    onSaveCurrency(
                        CurrencyReference(
                            code = code.trim(),
                            name = name.trim(),
                            country = country.trim(),
                            issuingAuthority = issuingAuthority.trim(),
                            officialGuideUrl = officialUrl.trim(),
                            denominations = denoms,
                            seriesNotes = "Added via Masseillan Administration Dashboard.",
                            visibleFeatures = visible,
                            physicalTestsRequired = physical,
                            region = region.trim().ifBlank { "Global" },
                            active = true
                        )
                    ) {
                        code = ""
                        name = ""
                        country = ""
                        issuingAuthority = ""
                        denominationsText = ""
                        visibleFeaturesText = ""
                        physicalTestsText = ""
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_currency_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = NavyVoid
                )
            ) {
                Text("Publish Verified Currency Reference", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
