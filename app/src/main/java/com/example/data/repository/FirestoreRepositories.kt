package com.example.data.repository

import android.util.Log
import com.example.data.catalog.VerifiedCurrencyCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyReference
import com.example.data.model.ScanFinding
import com.example.data.model.ScanRecord
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = Firebase.auth
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Inspector" }.take(100)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.take(200),
                    "preferredLanguage" to AppLanguage.ENGLISH.code,
                    "saveHistoryEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        preferredLanguage: AppLanguage,
        saveHistoryEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "preferredLanguage" to preferredLanguage.code,
                    "saveHistoryEnabled" to saveHistoryEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun isUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.email.equals("masseillanglobal@gmail.com", ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
}

class ScanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeScanHistory(userId: String): Flow<List<ScanRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/scans"
        emitAll(
            db.collection("users").document(uid).collection("scans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ScanRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveScanRecord(record: ScanRecord): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scans"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("scans").document()
            docPath = docRef.path

            val safeFindings = record.findings.take(25).map { finding ->
                ScanFinding(
                    feature = finding.feature.take(200),
                    observation = finding.observation.take(500),
                    confidence = finding.confidence,
                    category = finding.category
                ).toMap()
            }

            val payload = mapOf(
                "userId" to uid,
                "currencyCode" to record.currencyCode.ifBlank { "UNKNOWN" }.take(12),
                "currencyName" to record.currencyName.ifBlank { "Unknown Currency" }.take(120),
                "country" to record.country.ifBlank { "Unknown" }.take(120),
                "denomination" to record.denomination.ifBlank { "Unidentified" }.take(60),
                "seriesInfo" to record.seriesInfo.take(160),
                "outcome" to record.outcome,
                "confidencePercent" to record.confidencePercent.coerceIn(0L, 100L),
                "summary" to record.summary.ifBlank { "Visual analysis complete." }.take(2500),
                "limitationsNote" to record.limitationsNote.ifBlank { "Visual photo analysis only." }.take(1200),
                "imageQualityNote" to record.imageQualityNote.take(600),
                "findings" to safeFindings,
                "inconsistencies" to record.inconsistencies.take(20).map { it.take(400) },
                "manualChecks" to record.manualChecks.take(20).map { it.take(400) },
                "hasFrontImage" to record.hasFrontImage,
                "hasBackImage" to record.hasBackImage,
                "modelUsed" to record.modelUsed.ifBlank { "gemini-4-hydrogen" }.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteScanRecord(scanId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scans/$scanId"
        return try {
            val uid = requireUserId()
            require(scanId.isNotBlank()) { "Scan ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("scans").document(scanId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllScanHistory(): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scans"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("scans")
            val snapshots = colRef.get().await()
            if (!snapshots.isEmpty) {
                val batch = db.batch()
                snapshots.documents.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

class CurrencyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCurrencies(): Flow<List<CurrencyReference>> = flow {
        val uid = requireUserId()
        val path = "currencies"
        emitAll(
            db.collection("currencies")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    val cloudList = snapshot.toObjects(
                        CurrencyReference::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    // Merge cloud-expanded entries with authoritative bundled central bank defaults
                    val mergedByCode = LinkedHashMap<String, CurrencyReference>()
                    VerifiedCurrencyCatalog.defaultCurrencies.forEach { mergedByCode[it.code] = it }
                    cloudList.forEach { mergedByCode[it.code] = it }
                    mergedByCode.values.toList()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertCurrencyReference(currency: CurrencyReference): Result<Unit> {
        val safeCode = currency.code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        var docPath = "currencies/$safeCode"
        return try {
            val uid = requireUserId()
            require(safeCode.length in 2..10) { "Currency code must be 2-10 alphanumeric characters." }
            require(currency.name.isNotBlank()) { "Currency name is required." }
            require(currency.country.isNotBlank()) { "Country is required." }
            require(currency.issuingAuthority.isNotBlank()) { "Issuing authority is required." }
            require(currency.denominations.isNotEmpty()) { "At least one denomination is required." }
            require(currency.visibleFeatures.isNotEmpty()) { "At least one visible feature is required." }
            require(currency.physicalTestsRequired.isNotEmpty()) { "At least one physical test is required." }

            val docRef = db.collection("currencies").document(safeCode)
            docPath = docRef.path
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val payload = mapOf(
                    "code" to safeCode,
                    "name" to currency.name.trim().take(120),
                    "country" to currency.country.trim().take(120),
                    "issuingAuthority" to currency.issuingAuthority.trim().take(180),
                    "officialGuideUrl" to currency.officialGuideUrl.trim().take(300),
                    "denominations" to currency.denominations.take(25),
                    "seriesNotes" to currency.seriesNotes.trim().ifBlank { "Official central bank series." }.take(800),
                    "visibleFeatures" to currency.visibleFeatures.take(25),
                    "physicalTestsRequired" to currency.physicalTestsRequired.take(15),
                    "region" to currency.region.trim().ifBlank { "Global" }.take(80),
                    "active" to currency.active,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to currency.name.trim().take(120),
                        "country" to currency.country.trim().take(120),
                        "issuingAuthority" to currency.issuingAuthority.trim().take(180),
                        "officialGuideUrl" to currency.officialGuideUrl.trim().take(300),
                        "denominations" to currency.denominations.take(25),
                        "seriesNotes" to currency.seriesNotes.trim().ifBlank { "Official central bank series." }.take(800),
                        "visibleFeatures" to currency.visibleFeatures.take(25),
                        "physicalTestsRequired" to currency.physicalTestsRequired.take(15),
                        "region" to currency.region.trim().ifBlank { "Global" }.take(80),
                        "active" to currency.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
