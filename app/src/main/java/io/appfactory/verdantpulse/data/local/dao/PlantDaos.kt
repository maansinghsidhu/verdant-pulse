package io.appfactory.verdantpulse.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import io.appfactory.verdantpulse.data.local.entity.OwnedPlantEntity
import io.appfactory.verdantpulse.data.local.entity.PlantSpeciesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlantSpeciesDao {
    @Query("SELECT * FROM plant_species ORDER BY commonName ASC")
    fun observeAll(): Flow<List<PlantSpeciesEntity>>

    @Query("SELECT * FROM plant_species ORDER BY commonName ASC")
    suspend fun getAllSnapshot(): List<PlantSpeciesEntity>

    @Query("SELECT * FROM plant_species WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PlantSpeciesEntity?

    @Query("SELECT COUNT(*) FROM plant_species")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertAll(species: List<PlantSpeciesEntity>)
}

@Dao
interface OwnedPlantDao {
    @Query("SELECT * FROM owned_plants ORDER BY createdAtEpochMillis ASC")
    fun observeAll(): Flow<List<OwnedPlantEntity>>

    @Query("SELECT * FROM owned_plants ORDER BY createdAtEpochMillis ASC")
    suspend fun getAllSnapshot(): List<OwnedPlantEntity>

    @Query("SELECT * FROM owned_plants WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OwnedPlantEntity?

    @Query("SELECT COUNT(*) FROM owned_plants")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(plant: OwnedPlantEntity)

    @Upsert
    suspend fun upsertAll(plants: List<OwnedPlantEntity>)

    @Query("DELETE FROM owned_plants WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM owned_plants")
    suspend fun deleteAll()
}
