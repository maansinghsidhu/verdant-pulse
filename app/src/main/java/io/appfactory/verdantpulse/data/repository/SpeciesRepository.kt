package io.appfactory.verdantpulse.data.repository

import android.content.Context
import io.appfactory.verdantpulse.data.local.dao.PlantSpeciesDao
import io.appfactory.verdantpulse.data.local.entity.toDomain
import io.appfactory.verdantpulse.data.local.entity.toEntity
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class SpeciesRepository(
    private val speciesDao: PlantSpeciesDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val catalogJsonProvider: suspend () -> String,
) {
    constructor(
        context: Context,
        speciesDao: PlantSpeciesDao,
        preferencesRepository: UserPreferencesRepository,
    ) : this(
        speciesDao = speciesDao,
        preferencesRepository = preferencesRepository,
        catalogJsonProvider = {
            withContext(Dispatchers.IO) {
                context.applicationContext.assets.open(CATALOG_ASSET_NAME).bufferedReader().use { it.readText() }
            }
        },
    )

    private val json = Json { ignoreUnknownKeys = true }

    val allSpecies: Flow<List<PlantSpecies>> =
        speciesDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun ensureBundledCatalogLoaded() {
        withContext(Dispatchers.IO) {
            val prefs = preferencesRepository.preferences.first()
            val count = speciesDao.count()
            if (count >= MIN_EXPECTED_SPECIES && prefs.speciesCatalogVersion >= CATALOG_VERSION) {
                return@withContext
            }
            val rawJson = catalogJsonProvider()
            val parsed = json.decodeFromString<List<PlantSpecies>>(rawJson)
            speciesDao.upsertAll(parsed.map { it.toEntity() })
            preferencesRepository.setSpeciesCatalogVersion(CATALOG_VERSION)
        }
    }

    suspend fun getSpeciesById(id: String): PlantSpecies? = withContext(Dispatchers.IO) {
        speciesDao.getById(id)?.toDomain()
    }

    fun filterSpecies(
        species: List<PlantSpecies>,
        query: String,
        lightZoneFilter: LightZone?,
        petSafeOnly: Boolean,
        difficultyFilter: String?,
    ): List<PlantSpecies> {
        val trimmed = query.trim().lowercase()
        return species.filter { sp ->
            val matchesQuery =
                trimmed.isEmpty() ||
                    sp.commonName.lowercase().contains(trimmed) ||
                    sp.botanicalName.lowercase().contains(trimmed) ||
                    sp.family.lowercase().contains(trimmed)
            val matchesLight =
                lightZoneFilter == null ||
                    sp.idealLightZone == lightZoneFilter ||
                    lightZoneFilter in sp.acceptedLightZones
            val matchesPet = !petSafeOnly || sp.petSafe
            val matchesDiff = difficultyFilter == null || sp.difficulty.equals(difficultyFilter, ignoreCase = true)
            matchesQuery && matchesLight && matchesPet && matchesDiff
        }
    }

    companion object {
        const val CATALOG_ASSET_NAME = "species_catalog.json"
        const val CATALOG_VERSION = 1
        private const val MIN_EXPECTED_SPECIES = 120
    }
}
