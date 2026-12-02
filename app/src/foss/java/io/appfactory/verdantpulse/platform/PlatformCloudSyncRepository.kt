package io.appfactory.verdantpulse.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-network FOSS stub: FOSS edition uses Local JSON Backup/Export instead of cloud sync.
 */
class PlatformCloudSyncRepository : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()
    override val isCloudSyncSupported: Boolean = false

    override suspend fun syncNow(uid: String, isPreviewSession: Boolean): Result<CloudSyncState> =
        Result.failure(IllegalStateException("Cloud sync is not included in the offline FOSS edition."))

    override suspend fun deleteUserCloudData(uid: String, isPreviewSession: Boolean): Result<Unit> =
        Result.success(Unit)

    override suspend fun clearLocalSyncMetadata() {
        _syncState.value = CloudSyncState()
    }
}
