package io.appfactory.verdantpulse.platform

import android.content.Context
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.data.repository.BackupRepository

object CloudSyncFactory {
    fun create(
        context: Context,
        backupRepository: BackupRepository,
        preferencesRepository: UserPreferencesRepository,
    ): CloudSyncRepository = PlatformCloudSyncRepository(
        context = context.applicationContext,
        backupRepository = backupRepository,
        preferencesRepository = preferencesRepository,
    )
}
