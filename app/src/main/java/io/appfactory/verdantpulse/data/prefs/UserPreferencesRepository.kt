package io.appfactory.verdantpulse.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.verdantpulse.domain.model.Season
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore by preferencesDataStore(name = "verdant_user_prefs")

data class UserPreferences(
    val dynamicColorEnabled: Boolean = false,
    val southernHemisphere: Boolean = false,
    val seasonOverride: Season? = null,
    val luxCalibrationFactor: Float = 1.0f,
    val starterSeeded: Boolean = false,
    val speciesCatalogVersion: Int = 0,
    val lastSelectedRoomId: String? = null,
)

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.userPreferencesDataStore)

    private object Keys {
        val dynamicColor = booleanPreferencesKey("dynamic_color_enabled")
        val southernHemisphere = booleanPreferencesKey("southern_hemisphere")
        val seasonOverride = stringPreferencesKey("season_override")
        val luxCalibration = floatPreferencesKey("lux_calibration_factor")
        val starterSeeded = booleanPreferencesKey("starter_seeded")
        val speciesVersion = intPreferencesKey("species_catalog_version")
        val lastRoomId = stringPreferencesKey("last_selected_room_id")
    }

    val preferences: Flow<UserPreferences> =
        dataStore.data.map { prefs ->
            val overrideName = prefs[Keys.seasonOverride]
            val parsedSeason =
                overrideName?.let { raw -> runCatching { Season.valueOf(raw) }.getOrNull() }
            UserPreferences(
                dynamicColorEnabled = prefs[Keys.dynamicColor] ?: false,
                southernHemisphere = prefs[Keys.southernHemisphere] ?: false,
                seasonOverride = parsedSeason,
                luxCalibrationFactor = (prefs[Keys.luxCalibration] ?: 1.0f).coerceIn(0.5f, 2.0f),
                starterSeeded = prefs[Keys.starterSeeded] ?: false,
                speciesCatalogVersion = prefs[Keys.speciesVersion] ?: 0,
                lastSelectedRoomId = prefs[Keys.lastRoomId],
            )
        }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.dynamicColor] = enabled }
    }

    suspend fun setSouthernHemisphere(enabled: Boolean) {
        dataStore.edit { it[Keys.southernHemisphere] = enabled }
    }

    suspend fun setSeasonOverride(season: Season?) {
        dataStore.edit { prefs ->
            if (season == null) {
                prefs.remove(Keys.seasonOverride)
            } else {
                prefs[Keys.seasonOverride] = season.name
            }
        }
    }

    suspend fun setLuxCalibrationFactor(factor: Float) {
        dataStore.edit { it[Keys.luxCalibration] = factor.coerceIn(0.5f, 2.0f) }
    }

    suspend fun markStarterSeeded(seeded: Boolean = true) {
        dataStore.edit { it[Keys.starterSeeded] = seeded }
    }

    suspend fun setSpeciesCatalogVersion(version: Int) {
        dataStore.edit { it[Keys.speciesVersion] = version }
    }

    suspend fun setLastSelectedRoomId(roomId: String?) {
        dataStore.edit { prefs ->
            if (roomId == null) {
                prefs.remove(Keys.lastRoomId)
            } else {
                prefs[Keys.lastRoomId] = roomId
            }
        }
    }
}
