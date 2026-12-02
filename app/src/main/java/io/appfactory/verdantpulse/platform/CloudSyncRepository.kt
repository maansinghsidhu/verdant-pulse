package io.appfactory.verdantpulse.platform

import kotlinx.coroutines.flow.StateFlow

enum class CloudSyncStatus {
    IDLE,
    SYNCING,
    SYNCED,
    ERROR,
}

data class CloudSyncState(
    val status: CloudSyncStatus = CloudSyncStatus.IDLE,
    val lastSyncedAtMs: Long? = null,
    val syncedPlantCount: Int = 0,
    val message: String? = null,
)

/**
 * Isolated Cloud Sync abstraction.
 * `foss`: strictly offline no-op (Local JSON backup/export only).
 * `play`: isolated to VerdantPulse's Named Firestore Database (`verdant-pulse`).
 */
interface CloudSyncRepository {
    val syncState: StateFlow<CloudSyncState>
    val isCloudSyncSupported: Boolean

    suspend fun syncNow(uid: String, isPreviewSession: Boolean): Result<CloudSyncState>

    suspend fun deleteUserCloudData(uid: String, isPreviewSession: Boolean): Result<Unit>

    suspend fun clearLocalSyncMetadata()
}
