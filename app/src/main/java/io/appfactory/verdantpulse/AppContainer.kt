package io.appfactory.verdantpulse

import android.content.Context
import androidx.room.withTransaction
import io.appfactory.verdantpulse.data.export.CareSheetExporter
import io.appfactory.verdantpulse.data.local.VerdantPulseDatabase
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.data.repository.BackupRepository
import io.appfactory.verdantpulse.data.repository.CareActionRepository
import io.appfactory.verdantpulse.data.repository.ConservatoryRepository
import io.appfactory.verdantpulse.data.repository.PropagationRepository
import io.appfactory.verdantpulse.data.repository.RoomRepository
import io.appfactory.verdantpulse.data.repository.SpeciesRepository
import io.appfactory.verdantpulse.data.sensor.AndroidLuxSensorSource
import io.appfactory.verdantpulse.domain.engine.LuxSensorSource
import io.appfactory.verdantpulse.platform.AccountAuthFactory
import io.appfactory.verdantpulse.platform.AccountAuthRepository
import io.appfactory.verdantpulse.platform.CloudSyncFactory
import io.appfactory.verdantpulse.platform.CloudSyncRepository
import io.appfactory.verdantpulse.platform.EntitlementFactory
import io.appfactory.verdantpulse.platform.EntitlementRepository
import io.appfactory.verdantpulse.platform.InAppReviewHelper
import io.appfactory.verdantpulse.platform.PlatformInAppReviewHelper

class AppContainer(
    context: Context,
    userPreferencesRepositoryOverride: UserPreferencesRepository? = null,
    entitlementRepositoryOverride: EntitlementRepository? = null,
    accountAuthRepositoryOverride: AccountAuthRepository? = null,
    cloudSyncRepositoryOverride: CloudSyncRepository? = null,
) {
    val appContext: Context = context.applicationContext

    val database: VerdantPulseDatabase by lazy { VerdantPulseDatabase.getInstance(appContext) }
    val userPreferencesRepository: UserPreferencesRepository by lazy {
        userPreferencesRepositoryOverride ?: UserPreferencesRepository(appContext)
    }
    val entitlementRepository: EntitlementRepository by lazy {
        entitlementRepositoryOverride ?: EntitlementFactory.create(appContext)
    }
    val accountAuthRepository: AccountAuthRepository by lazy {
        accountAuthRepositoryOverride ?: AccountAuthFactory.create(appContext)
    }
    val luxSensorSource: LuxSensorSource by lazy { AndroidLuxSensorSource(appContext) }

    val speciesRepository: SpeciesRepository by lazy {
        SpeciesRepository(
            context = appContext,
            speciesDao = database.plantSpeciesDao(),
            preferencesRepository = userPreferencesRepository,
        )
    }

    val roomRepository: RoomRepository by lazy {
        RoomRepository(roomDao = database.roomMicroclimateDao())
    }

    val conservatoryRepository: ConservatoryRepository by lazy {
        ConservatoryRepository(
            plantDao = database.ownedPlantDao(),
            roomDao = database.roomMicroclimateDao(),
            careLogDao = database.careLogDao(),
            preferencesRepository = userPreferencesRepository,
            runInTransaction = { block -> database.withTransaction { block() } },
        )
    }

    val careActionRepository: CareActionRepository by lazy {
        CareActionRepository(
            plantDao = database.ownedPlantDao(),
            careLogDao = database.careLogDao(),
            runInTransaction = { block -> database.withTransaction { block() } },
        )
    }

    val propagationRepository: PropagationRepository by lazy {
        PropagationRepository(
            projectDao = database.propagationProjectDao(),
            milestoneDao = database.growthMilestoneDao(),
            runInTransaction = { block -> database.withTransaction { block() } },
        )
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(
            database = database,
            preferencesRepository = userPreferencesRepository,
        )
    }

    val cloudSyncRepository: CloudSyncRepository by lazy {
        cloudSyncRepositoryOverride ?: CloudSyncFactory.create(
            context = appContext,
            backupRepository = backupRepository,
            preferencesRepository = userPreferencesRepository,
        )
    }

    val careSheetExporter: CareSheetExporter by lazy { CareSheetExporter(appContext) }

    val inAppReviewHelper: InAppReviewHelper by lazy { PlatformInAppReviewHelper() }

    suspend fun warmUpOfflineData() {
        speciesRepository.ensureBundledCatalogLoaded()
        conservatoryRepository.ensureStarterDataIfNeeded()
        propagationRepository.ensureStarterPropagationIfEmpty()
    }
}
