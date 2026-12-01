package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.PlantSpecies
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SpeciesCatalogAssetTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun resolveCatalogFile(): File {
        val direct = File("src/main/assets/species_catalog.json")
        if (direct.exists()) return direct
        val fromRoot = File("app/src/main/assets/species_catalog.json")
        if (fromRoot.exists()) return fromRoot
        error("Could not locate species_catalog.json from ${File(".").absolutePath}")
    }

    @Test
    fun bundledCatalog_hasAtLeast125UniqueValidHouseplantSpecies() {
        val raw = resolveCatalogFile().readText()
        val speciesList = json.decodeFromString<List<PlantSpecies>>(raw)

        assertTrue("Expected >= 125 species, found ${speciesList.size}", speciesList.size >= 125)
        val uniqueIds = speciesList.map { it.id }.toSet()
        assertEquals("Duplicate species IDs detected", speciesList.size, uniqueIds.size)

        assertTrue(speciesList.any { it.petSafe })
        assertTrue(speciesList.any { !it.petSafe })
        assertTrue(speciesList.any { it.dormancySensitive })
        speciesList.forEach { sp ->
            assertTrue("Invalid min/max FC on ${sp.id}", sp.minFootCandles in 1..sp.idealFootCandles)
            assertTrue("Invalid ideal/max FC on ${sp.id}", sp.idealFootCandles <= sp.maxFootCandles)
            assertTrue("Invalid watering days on ${sp.id}", sp.baseWateringDays in 2..45)
            assertTrue("Blank care notes on ${sp.id}", sp.careNotes.isNotBlank())
        }
    }
}
