package io.appfactory.verdantpulse.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import io.appfactory.verdantpulse.data.local.entity.CareLogEntity
import io.appfactory.verdantpulse.data.local.entity.GrowthMilestoneEntity
import io.appfactory.verdantpulse.data.local.entity.PropagationProjectEntity
import io.appfactory.verdantpulse.data.local.entity.RoomMicroclimateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoomMicroclimateDao {
    @Query("SELECT * FROM room_microclimates ORDER BY name ASC")
    fun observeAll(): Flow<List<RoomMicroclimateEntity>>

    @Query("SELECT * FROM room_microclimates ORDER BY name ASC")
    suspend fun getAllSnapshot(): List<RoomMicroclimateEntity>

    @Query("SELECT * FROM room_microclimates WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RoomMicroclimateEntity?

    @Query("SELECT COUNT(*) FROM room_microclimates")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(room: RoomMicroclimateEntity)

    @Upsert
    suspend fun upsertAll(rooms: List<RoomMicroclimateEntity>)

    @Query("DELETE FROM room_microclimates WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM room_microclimates")
    suspend fun deleteAll()
}

@Dao
interface CareLogDao {
    @Query("SELECT * FROM care_logs ORDER BY timestampEpochMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs WHERE plantId = :plantId ORDER BY timestampEpochMillis DESC")
    fun observeForPlant(plantId: String): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs ORDER BY timestampEpochMillis DESC")
    suspend fun getAllSnapshot(): List<CareLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CareLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<CareLogEntity>)

    @Query("DELETE FROM care_logs WHERE plantId = :plantId")
    suspend fun deleteForPlant(plantId: String)

    @Query("DELETE FROM care_logs")
    suspend fun deleteAll()
}

@Dao
interface PropagationProjectDao {
    @Query("SELECT * FROM propagation_projects ORDER BY startedEpochDay DESC")
    fun observeAll(): Flow<List<PropagationProjectEntity>>

    @Query("SELECT * FROM propagation_projects ORDER BY startedEpochDay DESC")
    suspend fun getAllSnapshot(): List<PropagationProjectEntity>

    @Upsert
    suspend fun upsert(project: PropagationProjectEntity)

    @Upsert
    suspend fun upsertAll(projects: List<PropagationProjectEntity>)

    @Query("DELETE FROM propagation_projects WHERE id = :projectId")
    suspend fun deleteById(projectId: String)

    @Query("DELETE FROM propagation_projects")
    suspend fun deleteAll()
}

@Dao
interface GrowthMilestoneDao {
    @Query("SELECT * FROM growth_milestones WHERE projectId = :projectId ORDER BY recordedEpochDay ASC")
    fun observeForProject(projectId: String): Flow<List<GrowthMilestoneEntity>>

    @Query("SELECT * FROM growth_milestones ORDER BY recordedEpochDay ASC")
    fun observeAll(): Flow<List<GrowthMilestoneEntity>>

    @Query("SELECT * FROM growth_milestones ORDER BY recordedEpochDay ASC")
    suspend fun getAllSnapshot(): List<GrowthMilestoneEntity>

    @Upsert
    suspend fun upsert(milestone: GrowthMilestoneEntity)

    @Upsert
    suspend fun upsertAll(milestones: List<GrowthMilestoneEntity>)

    @Query("DELETE FROM growth_milestones WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)

    @Query("DELETE FROM growth_milestones")
    suspend fun deleteAll()
}
