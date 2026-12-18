package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ai.BanknoteVisionAnalyzer
import com.example.data.catalog.VerifiedCurrencyCatalog
import com.example.data.model.AppLanguage
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.ScanRepository
import com.example.data.repository.UserRepository
import com.example.security.configureAppCheck
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AnalysisResultScreen
import com.example.ui.screens.AuthAndOnboardingScreen
import com.example.ui.screens.CurrencyExplorerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OfficialSecurityGuideScreen
import com.example.ui.screens.ScanBanknoteScreen
import com.example.ui.screens.ScanHistoryScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MasseillanScannerTheme
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val DASHBOARD = "dashboard"
    const val SCAN = "scan"
    const val RESULT = "result"
    const val CURRENCIES = "currencies"
    const val GUIDE = "guide"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
}

private data class NavTab(
    val route: String,
    val labelProvider: (com.example.ui.i18n.AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MasseillanScannerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = NavyVoid
                ) {
                    MasseillanAppRoot()
                }
            }
        }
    }
}

@Composable
fun MasseillanAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var preAuthLanguage by remember { mutableStateOf(AppLanguage.ENGLISH) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(preAuthLanguage)) {
            AuthAndOnboardingScreen(
                selectedLanguage = preAuthLanguage,
                onSelectLanguage = { preAuthLanguage = it },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedScannerShell(
                currentUserId = uid,
                displayName = user.displayName.orEmpty().ifBlank { "Inspector" },
                email = user.email.orEmpty(),
                initialLanguage = preAuthLanguage,
                onSignedOut = { currentUser = Firebase.auth.currentUser }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedScannerShell(
    currentUserId: String,
    displayName: String,
    email: String,
    initialLanguage: AppLanguage,
    onSignedOut: () -> Unit
) {
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    currentUserId = currentUserId,
                    userDisplayName = displayName,
                    userEmail = email,
                    userRepository = UserRepository(db),
                    scanRepository = ScanRepository(db),
                    currencyRepository = CurrencyRepository(db),
                    visionAnalyzer = BanknoteVisionAnalyzer()
                )
            }
        }
    )

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val scanHistoryState by viewModel.scanHistoryState.collectAsStateWithLifecycle()
    val currenciesState by viewModel.currenciesState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val localLanguageOverride by viewModel.localLanguageOverride.collectAsStateWithLifecycle()
    val frontBitmap by viewModel.frontBitmap.collectAsStateWithLifecycle()
    val backBitmap by viewModel.backBitmap.collectAsStateWithLifecycle()
    val selectedCurrencyHint by viewModel.selectedCurrencyHint.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val activeResultRecord by viewModel.activeResultRecord.collectAsStateWithLifecycle()
    val selectedGuideCurrency by viewModel.selectedGuideCurrency.collectAsStateWithLifecycle()
    val statusBannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    val profile = (userProfileState as? UiState.Success)?.data
    val activeLanguage = localLanguageOverride
        ?: profile?.let { AppLanguage.fromCode(it.preferredLanguage) }
        ?: initialLanguage
    val saveHistoryEnabled = profile?.saveHistoryEnabled ?: true

    val currencies = (currenciesState as? UiState.Success)?.data
        ?: VerifiedCurrencyCatalog.defaultCurrencies

    val strings = remember(activeLanguage) { stringsFor(activeLanguage) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBannerMessage) {
        val msg = statusBannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val tabs = remember {
        listOf(
            NavTab(Routes.DASHBOARD, { it.navDashboard }, Icons.Filled.Home, Icons.Outlined.Home),
            NavTab(Routes.SCAN, { it.navScan }, Icons.Filled.DocumentScanner, Icons.Outlined.DocumentScanner),
            NavTab(Routes.CURRENCIES, { it.navCurrencies }, Icons.Filled.Explore, Icons.Outlined.Explore),
            NavTab(Routes.HISTORY, { it.navHistory }, Icons.Filled.History, Icons.Outlined.History),
            NavTab(Routes.PROFILE, { it.navProfile }, Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = NavyVoid,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = NavySurface,
                            titleContentColor = PureWhite
                        )
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = NavySurface,
                            contentColor = PureWhite
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    modifier = Modifier.testTag("nav_${tab.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelProvider(strings)
                                        )
                                    },
                                    label = { Text(tab.labelProvider(strings)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NavyVoid,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = ElectricCyan,
                                        unselectedIconColor = MutedSlateText,
                                        unselectedTextColor = MutedSlateText
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = NavySurface,
                            contentColor = PureWhite
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    modifier = Modifier.testTag("rail_${tab.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelProvider(strings)
                                        )
                                    },
                                    label = { Text(tab.labelProvider(strings)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NavyVoid,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = ElectricCyan,
                                        unselectedIconColor = MutedSlateText,
                                        unselectedTextColor = MutedSlateText
                                    )
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.DASHBOARD,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.DASHBOARD) {
                            DashboardScreen(
                                displayName = profile?.displayName ?: displayName,
                                scanHistoryState = scanHistoryState,
                                currenciesState = currenciesState,
                                onNavigateToScan = { navigateTopLevel(Routes.SCAN) },
                                onNavigateToCurrencies = { navigateTopLevel(Routes.CURRENCIES) },
                                onNavigateToHistory = { navigateTopLevel(Routes.HISTORY) },
                                onOpenScanResult = { record ->
                                    viewModel.openScanResult(record)
                                    navController.navigate(Routes.RESULT)
                                },
                                onOpenCurrencyGuide = { currency ->
                                    viewModel.selectGuideCurrency(currency)
                                    navController.navigate(Routes.GUIDE)
                                }
                            )
                        }

                        composable(Routes.SCAN) {
                            ScanBanknoteScreen(
                                frontBitmap = frontBitmap,
                                backBitmap = backBitmap,
                                currencies = currencies,
                                selectedCurrencyHint = selectedCurrencyHint,
                                analysisState = analysisState,
                                language = activeLanguage,
                                saveHistoryEnabled = saveHistoryEnabled,
                                onFrontCaptured = viewModel::setFrontImage,
                                onBackCaptured = viewModel::setBackImage,
                                onSelectCurrencyHint = viewModel::selectCurrencyHint,
                                onAnalyzeClick = viewModel::analyzeCapturedBanknote,
                                onAnalysisSuccessNavigate = {
                                    navController.navigate(Routes.RESULT)
                                },
                                onResetAnalysisState = viewModel::resetAnalysisState
                            )
                        }

                        composable(Routes.RESULT) {
                            val matchedCurrency = activeResultRecord?.let { rec ->
                                currencies.firstOrNull { it.code.equals(rec.currencyCode, ignoreCase = true) }
                            }
                            AnalysisResultScreen(
                                scan = activeResultRecord,
                                matchedCurrency = matchedCurrency,
                                onBack = { navController.popBackStack() },
                                onOpenOfficialGuide = { currency ->
                                    viewModel.selectGuideCurrency(currency)
                                    navController.navigate(Routes.GUIDE)
                                }
                            )
                        }

                        composable(Routes.CURRENCIES) {
                            CurrencyExplorerScreen(
                                currencies = currencies,
                                onSelectCurrencyGuide = { currency ->
                                    viewModel.selectGuideCurrency(currency)
                                    navController.navigate(Routes.GUIDE)
                                }
                            )
                        }

                        composable(Routes.GUIDE) {
                            OfficialSecurityGuideScreen(
                                currency = selectedGuideCurrency,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.HISTORY) {
                            ScanHistoryScreen(
                                scanHistoryState = scanHistoryState,
                                onOpenResult = { record ->
                                    viewModel.openScanResult(record)
                                    navController.navigate(Routes.RESULT)
                                },
                                onDeleteScan = viewModel::deleteScan,
                                onClearAll = viewModel::clearHistory
                            )
                        }

                        composable(Routes.PROFILE) {
                            UserProfileScreen(
                                displayName = profile?.displayName ?: displayName,
                                email = profile?.email?.ifBlank { email } ?: email,
                                currentLanguage = activeLanguage,
                                saveHistoryEnabled = saveHistoryEnabled,
                                isAdmin = isAdmin,
                                onUpdatePreferences = viewModel::updatePreferences,
                                onOpenAdminDashboard = { navController.navigate(Routes.ADMIN) },
                                onSignedOut = onSignedOut
                            )
                        }

                        composable(Routes.ADMIN) {
                            val scansCount = (scanHistoryState as? UiState.Success)?.data?.size ?: 0
                            AdminDashboardScreen(
                                currencies = currencies,
                                totalScansCount = scansCount,
                                onSaveCurrency = viewModel::saveAdminCurrency,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
