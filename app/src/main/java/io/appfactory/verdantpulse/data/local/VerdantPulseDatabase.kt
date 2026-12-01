package io.appfactory.verdantpulse.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.appfactory.verdantpulse.data.local.dao.CareLogDao
import io.appfactory.verdantpulse.data.local.dao.GrowthMilestoneDao
import io.appfactory.verdantpulse.data.local.dao.OwnedPlantDao
import io.appfactory.verdantpulse.data.local.dao.PlantSpeciesDao
import io.appfactory.verdantpulse.data.local.dao.PropagationProjectDao
import io.appfactory.verdantpulse.data.local.dao.RoomMicroclimateDao
import io.appfactory.verdantpulse.data.local.entity.CareLogEntity
import io.appfactory.verdantpulse.data.local.entity.GrowthMilestoneEntity
import io.appfactory.verdantpulse.data.local.entity.OwnedPlantEntity
import io.appfactory.verdantpulse.data.local.entity.PlantSpeciesEntity
import io.appfactory.verdantpulse.data.local.entity.PropagationProjectEntity
import io.appfactory.verdantpulse.data.local.entity.RoomMicroclimateEntity

@Database(
    entities = [
        PlantSpeciesEntity::class,
        OwnedPlantEntity::class,
        RoomMicroclimateEntity::class,
        CareLogEntity::class,
        PropagationProjectEntity::class,
        GrowthMilestoneEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(PlantEnumConverters::class, ConservatoryEnumConverters::class)
abstract class VerdantPulseDatabase : RoomDatabase() {
    abstract fun plantSpeciesDao(): PlantSpeciesDao

    abstract fun ownedPlantDao(): OwnedPlantDao

    abstract fun roomMicroclimateDao(): RoomMicroclimateDao

    abstract fun careLogDao(): CareLogDao

    abstract fun propagationProjectDao(): PropagationProjectDao

    abstract fun growthMilestoneDao(): GrowthMilestoneDao

    companion object {
        @Volatile
        private var instance: VerdantPulseDatabase? = null

        fun getInstance(context: Context): VerdantPulseDatabase = instance ?: synchronized(this) {
            instance ?: Room
                .databaseBuilder(
                    context.applicationContext,
                    VerdantPulseDatabase::class.java,
                    "verdant_pulse.db",
                ).build()
                .also { instance = it }
        }

        fun createInMemory(context: Context): VerdantPulseDatabase = Room
            .inMemoryDatabaseBuilder(
                context.applicationContext,
                VerdantPulseDatabase::class.java,
            ).allowMainThreadQueries()
            .build()
    }
}
