package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.BanknoteVisionAnalyzer
import com.example.data.catalog.VerifiedCurrencyCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyReference
import com.example.data.model.ScanRecord
import com.example.data.model.UserProfile
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.ScanRepository
import com.example.data.repository.UserRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ScanAnalysisState {
    data object Idle : ScanAnalysisState
    data object Analyzing : ScanAnalysisState
    data class Success(val record: ScanRecord) : ScanAnalysisState
    data class Error(val message: String) : ScanAnalysisState
}

class MainViewModel(
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    private val userRepository: UserRepository,
    private val scanRepository: ScanRepository,
    private val currencyRepository: CurrencyRepository,
    private val visionAnalyzer: BanknoteVisionAnalyzer
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        userRepository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Failed observing user profile", root)
                emit(UiState.Error(root.message ?: "Failed to load user profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val scanHistoryState: StateFlow<UiState<List<ScanRecord>>> =
        scanRepository.observeScanHistory(currentUserId)
            .map<List<ScanRecord>, UiState<List<ScanRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Failed observing scan history", root)
                emit(UiState.Error(root.message ?: "Failed to load scan history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val currenciesState: StateFlow<UiState<List<CurrencyReference>>> =
        currencyRepository.observeCurrencies()
            .map<List<CurrencyReference>, UiState<List<CurrencyReference>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Falling back to verified offline central bank catalog", firestoreError ?: error)
                emit(UiState.Success(VerifiedCurrencyCatalog.defaultCurrencies))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(VerifiedCurrencyCatalog.defaultCurrencies)
            )

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _localLanguageOverride = MutableStateFlow<AppLanguage?>(null)
    val localLanguageOverride: StateFlow<AppLanguage?> = _localLanguageOverride.asStateFlow()

    private val _frontBitmap = MutableStateFlow<Bitmap?>(null)
    val frontBitmap: StateFlow<Bitmap?> = _frontBitmap.asStateFlow()

    private val _backBitmap = MutableStateFlow<Bitmap?>(null)
    val backBitmap: StateFlow<Bitmap?> = _backBitmap.asStateFlow()

    private val _selectedCurrencyHint = MutableStateFlow<CurrencyReference?>(null)
    val selectedCurrencyHint: StateFlow<CurrencyReference?> = _selectedCurrencyHint.asStateFlow()

    private val _analysisState = MutableStateFlow<ScanAnalysisState>(ScanAnalysisState.Idle)
    val analysisState: StateFlow<ScanAnalysisState> = _analysisState.asStateFlow()

    private val _activeResultRecord = MutableStateFlow<ScanRecord?>(null)
    val activeResultRecord: StateFlow<ScanRecord?> = _activeResultRecord.asStateFlow()

    private val _selectedGuideCurrency = MutableStateFlow<CurrencyReference>(
        VerifiedCurrencyCatalog.defaultCurrencies.first()
    )
    val selectedGuideCurrency: StateFlow<CurrencyReference> = _selectedGuideCurrency.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            userRepository.ensureUserProfile(userDisplayName, userEmail)
            _isAdmin.value = userRepository.isUserAdmin()
        }
    }

    fun setFrontImage(bitmap: Bitmap?) {
        if (bitmap != null && (bitmap.width < 120 || bitmap.height < 120)) {
            _statusBannerMessage.value = "Front image resolution is too low (${bitmap.width}x${bitmap.height}). Please capture a clearer photo."
            return
        }
        _frontBitmap.value = bitmap
    }

    fun setBackImage(bitmap: Bitmap?) {
        if (bitmap != null && (bitmap.width < 120 || bitmap.height < 120)) {
            _statusBannerMessage.value = "Back image resolution is too low (${bitmap.width}x${bitmap.height}). Please capture a clearer photo."
            return
        }
        _backBitmap.value = bitmap
    }

    fun selectCurrencyHint(currency: CurrencyReference?) {
        _selectedCurrencyHint.value = currency
    }

    fun selectGuideCurrency(currency: CurrencyReference) {
        _selectedGuideCurrency.value = currency
    }

    fun openScanResult(record: ScanRecord) {
        _activeResultRecord.value = record
    }

    fun clearStatusBanner() {
        _statusBannerMessage.value = null
    }

    fun resetAnalysisState() {
        _analysisState.value = ScanAnalysisState.Idle
    }

    fun analyzeCapturedBanknote(language: AppLanguage, saveToHistory: Boolean) {
        val front = _frontBitmap.value
        val back = _backBitmap.value
        if (front == null && back == null) {
            _analysisState.value = ScanAnalysisState.Error("Please capture or upload at least one side of the banknote.")
            return
        }

        val catalog = (currenciesState.value as? UiState.Success)?.data
            ?: VerifiedCurrencyCatalog.defaultCurrencies

        viewModelScope.launch {
            _analysisState.value = ScanAnalysisState.Analyzing
            try {
                val result = visionAnalyzer.analyzeBanknote(
                    frontBitmap = front,
                    backBitmap = back,
                    selectedCurrencyHint = _selectedCurrencyHint.value,
                    referenceCatalog = catalog,
                    language = language
                )

                var record = ScanRecord(
                    userId = currentUserId,
                    currencyCode = result.currencyCode,
                    currencyName = result.currencyName,
                    country = result.country,
                    denomination = result.denomination,
                    seriesInfo = result.seriesInfo,
                    outcome = result.outcome.raw,
                    confidencePercent = result.confidencePercent.toLong(),
                    summary = result.summary,
                    limitationsNote = result.limitationsNote,
                    imageQualityNote = result.imageQualityNote,
                    findings = result.findings,
                    inconsistencies = result.inconsistencies,
                    manualChecks = result.manualChecks,
                    hasFrontImage = front != null,
                    hasBackImage = back != null,
                    modelUsed = result.modelUsed
                )

                if (saveToHistory) {
                    val saveResult = scanRepository.saveScanRecord(record)
                    saveResult.onSuccess { docId ->
                        record = record.copy(id = docId)
                    }.onFailure { err ->
                        Log.w(TAG, "Analysis succeeded but saving history failed", err)
                        _statusBannerMessage.value = "Analysis completed, but cloud history save failed: ${err.localizedMessage}"
                    }
                }

                _activeResultRecord.value = record
                _analysisState.value = ScanAnalysisState.Success(record)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Banknote analysis timed out after failover", e)
                _analysisState.value = ScanAnalysisState.Error("Analysis timed out. Check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Banknote Vision analysis failed", e)
                _analysisState.value = ScanAnalysisState.Error(
                    e.localizedMessage ?: "Banknote inspection failed. Please try again."
                )
            }
        }
    }

    fun updatePreferences(language: AppLanguage, saveHistory: Boolean) {
        _localLanguageOverride.value = language
        viewModelScope.launch {
            val result = userRepository.updatePreferences(language, saveHistory)
            result.onFailure { err ->
                _statusBannerMessage.value = "Failed to save preference: ${err.localizedMessage}"
            }
        }
    }

    fun deleteScan(scanId: String) {
        viewModelScope.launch {
            val result = scanRepository.deleteScanRecord(scanId)
            result.onFailure { err ->
                _statusBannerMessage.value = "Could not delete scan: ${err.localizedMessage}"
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            val result = scanRepository.clearAllScanHistory()
            result.onSuccess {
                _statusBannerMessage.value = "Scan history cleared."
            }.onFailure { err ->
                _statusBannerMessage.value = "Failed to clear history: ${err.localizedMessage}"
            }
        }
    }

    fun saveAdminCurrency(currency: CurrencyReference, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = currencyRepository.upsertCurrencyReference(currency)
            result.onSuccess {
                _statusBannerMessage.value = "${currency.code} reference saved to central catalog."
                onSuccess()
            }.onFailure { err ->
                _statusBannerMessage.value = "Admin save failed: ${err.localizedMessage}"
            }
        }
    }
}
