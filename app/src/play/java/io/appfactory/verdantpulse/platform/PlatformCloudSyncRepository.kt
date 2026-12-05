package io.appfactory.verdantpulse.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.verdantpulse.data.prefs.UserPreferences
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.data.repository.BackupRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.playCloudSyncStore: DataStore<Preferences> by preferencesDataStore(
    name = "play_cloud_sync",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Isolated Cloud Sync repository for VerdantPulse.
 * Connects exclusively to Named Firestore Database `verdant-pulse` (`BuildConfig.FIRESTORE_DATABASE_ID`)
 * and respects `firestore.rules` allowlists (`updatedAtMs`, `payloadJson`, `itemCount`).
 */
class PlatformCloudSyncRepository(
    context: Context,
    private val backupRepository: BackupRepository,
    private val preferencesRepository: UserPreferencesRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : CloudSyncRepository {
    private val appContext = context.applicationContext
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()
    override val isCloudSyncSupported: Boolean = true

    init {
        scope.launch { restoreSyncMetadata() }
    }

    private fun namedFirestore(): FirebaseFirestore =
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), PlayFirebaseEnv.configuredFirestoreDbId())

    private suspend fun restoreSyncMetadata() {
        try {
            val prefs =
                appContext.playCloudSyncStore.data
                    .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                    .first()
            val lastMs = prefs[SyncKeys.LAST_SYNCED_MS]
            val count = prefs[SyncKeys.SYNCED_COUNT] ?: 0
            if (lastMs != null && lastMs > 0L) {
                _syncState.value =
                    CloudSyncState(
                        status = CloudSyncStatus.SYNCED,
                        lastSyncedAtMs = lastMs,
                        syncedPlantCount = count,
                    )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            _syncState.value = CloudSyncState()
        }
    }

    override suspend fun syncNow(uid: String, isPreviewSession: Boolean): Result<CloudSyncState> =
        withContext(Dispatchers.IO) {
            if (uid.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Sign in to sync your conservatory."))
            }
            _syncState.value = _syncState.value.copy(status = CloudSyncStatus.SYNCING, message = null)
            if (isPreviewSession || !PlayFirebaseEnv.isFirebaseReady(appContext)) {
                runPreviewSync()
            } else {
                runFirestoreSync(uid)
            }
        }

    private suspend fun runPreviewSync(): Result<CloudSyncState> {
        val (_, plantCount) = backupRepository.exportBackupWithCount()
        val nowMs = System.currentTimeMillis()
        persistSyncMetadata(nowMs, plantCount)
        val state =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = nowMs,
                syncedPlantCount = plantCount,
                message = "Synced $plantCount plants (Preview)",
            )
        _syncState.value = state
        return Result.success(state)
    }

    private suspend fun runFirestoreSync(uid: String): Result<CloudSyncState> = try {
        val db = namedFirestore()
        val userDoc = db.collection("users").document(uid)
        val backupDoc = userDoc.collection("backups").document(BACKUP_DOC_ID)
        val prefDoc = userDoc.collection("preferences").document(PREFS_DOC_ID)

        val remoteBackup = backupDoc.get().await()
        val remoteJson = remoteBackup.getString("payloadJson")
        val remoteUpdated = remoteBackup.getLong("updatedAtMs") ?: 0L
        val localLastSync = _syncState.value.lastSyncedAtMs ?: 0L
        val mergedRemote =
            if (!remoteJson.isNullOrBlank() && remoteUpdated > localLastSync) {
                backupRepository.restoreBackupJson(remoteJson, replaceExisting = false).isSuccess
            } else {
                false
            }

        val (jsonPayload, plantCount) = backupRepository.exportBackupWithCount()
        require(jsonPayload.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) {
            "Conservatory backup exceeds the 512 KB cloud limit. Export JSON locally instead."
        }

        val nowMs = System.currentTimeMillis()
        val backupMap =
            mapOf(
                "updatedAtMs" to nowMs,
                "payloadJson" to jsonPayload,
                "itemCount" to plantCount.coerceIn(0, MAX_ITEM_COUNT),
            )
        backupDoc.set(backupMap).await()

        val prefsSnapshot = preferencesRepository.preferences.first()
        prefDoc.set(buildPreferencesMap(prefsSnapshot, nowMs)).await()
        persistSyncMetadata(nowMs, plantCount)

        val msg =
            if (mergedRemote) {
                "Synced $plantCount plants (cloud backup merged)"
            } else {
                "Synced $plantCount plants to cloud"
            }
        val state =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = nowMs,
                syncedPlantCount = plantCount,
                message = msg,
            )
        _syncState.value = state
        Result.success(state)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        val friendly = PlayFirebaseEnv.mapFriendlyError(e)
        _syncState.value = _syncState.value.copy(status = CloudSyncStatus.ERROR, message = friendly)
        Result.failure(IllegalStateException(friendly, e))
    }

    override suspend fun deleteUserCloudData(uid: String, isPreviewSession: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (uid.isBlank() || isPreviewSession || !PlayFirebaseEnv.isFirebaseReady(appContext)) {
                Result.success(Unit)
            } else {
                try {
                    val userDoc = namedFirestore().collection("users").document(uid)
                    deleteCollectionDocs(userDoc.collection("backups"))
                    deleteCollectionDocs(userDoc.collection("preferences"))
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Result.failure(IllegalStateException(PlayFirebaseEnv.mapFriendlyError(e), e))
                }
            }
        }

    private suspend fun deleteCollectionDocs(collection: com.google.firebase.firestore.CollectionReference) {
        val snapshot = collection.get().await()
        snapshot.documents.forEach { doc -> doc.reference.delete().await() }
    }

    override suspend fun clearLocalSyncMetadata() {
        runCatching { appContext.playCloudSyncStore.edit { it.clear() } }
        preferencesRepository.setLastCloudSyncEpochMillis(null)
        _syncState.value = CloudSyncState()
    }

    private suspend fun persistSyncMetadata(nowMs: Long, count: Int) {
        appContext.playCloudSyncStore.edit { prefs ->
            prefs[SyncKeys.LAST_SYNCED_MS] = nowMs
            prefs[SyncKeys.SYNCED_COUNT] = count
        }
        preferencesRepository.setLastCloudSyncEpochMillis(nowMs)
    }

    private fun buildPreferencesMap(prefs: UserPreferences, nowMs: Long): Map<String, Any> = buildMap {
        put("updatedAtMs", nowMs)
        put("themeMode", prefs.themeMode.name)
        put("dynamicColorEnabled", prefs.dynamicColorEnabled)
        put("southernHemisphere", prefs.southernHemisphere)
        put("preferredLightUnit", prefs.preferredLightUnit.name)
        put("hapticsEnabled", prefs.hapticsEnabled)
        put("luxCalibrationFactor", prefs.luxCalibrationFactor.toDouble())
        prefs.seasonOverride?.let { put("seasonOverride", it.name) }
    }

    private object SyncKeys {
        val LAST_SYNCED_MS = longPreferencesKey("last_synced_ms")
        val SYNCED_COUNT = intPreferencesKey("synced_count")
    }

    private companion object {
        const val BACKUP_DOC_ID = "latest"
        const val PREFS_DOC_ID = "app"
        const val MAX_BACKUP_BYTES = 524_288
        const val MAX_ITEM_COUNT = 100_000
    }
}
