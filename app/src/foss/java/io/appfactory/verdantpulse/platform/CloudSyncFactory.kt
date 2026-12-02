package io.appfactory.verdantpulse.platform

import android.content.Context
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.data.repository.BackupRepository

object CloudSyncFactory {
    fun create(
        context: Context,
        backupRepository: BackupRepository,
        preferencesRepository: UserPreferencesRepository,
    ): CloudSyncRepository {
        checkNotNull(context.applicationContext)
        checkNotNull(backupRepository)
        checkNotNull(preferencesRepository)
        return PlatformCloudSyncRepository()
    }
}
