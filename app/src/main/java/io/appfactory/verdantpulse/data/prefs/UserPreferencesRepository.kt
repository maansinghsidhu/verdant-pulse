package io.appfactory.verdantpulse.data.prefs

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.domain.model.Season
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPreferencesDataStore by preferencesDataStore(
    name = "verdant_user_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                LIGHT -> R.string.theme_light
                DARK -> R.string.theme_dark
            }
}

enum class LightUnit(val label: String, val shortLabel: String) {
    FOOT_CANDLES("Foot-Candles (fc)", "fc"),
    LUX("Lux (lx)", "lx"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                FOOT_CANDLES -> R.string.light_unit_fc
                LUX -> R.string.light_unit_lux
            }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val southernHemisphere: Boolean = false,
    val seasonOverride: Season? = null,
    val luxCalibrationFactor: Float = 1.0f,
    val preferredLightUnit: LightUnit = LightUnit.FOOT_CANDLES,
    val hapticsEnabled: Boolean = true,
    val starterSeeded: Boolean = false,
    val speciesCatalogVersion: Int = 0,
    val lastSelectedRoomId: String? = null,
    val lastCloudSyncEpochMillis: Long? = null,
)

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.userPreferencesDataStore)

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val dynamicColor = booleanPreferencesKey("dynamic_color_enabled")
        val southernHemisphere = booleanPreferencesKey("southern_hemisphere")
        val seasonOverride = stringPreferencesKey("season_override")
        val luxCalibration = floatPreferencesKey("lux_calibration_factor")
        val preferredLightUnit = stringPreferencesKey("preferred_light_unit")
        val hapticsEnabled = booleanPreferencesKey("haptics_enabled")
        val starterSeeded = booleanPreferencesKey("starter_seeded")
        val speciesVersion = intPreferencesKey("species_catalog_version")
        val lastRoomId = stringPreferencesKey("last_selected_room_id")
        val lastCloudSyncMs = longPreferencesKey("last_cloud_sync_ms")
    }

    val preferences: Flow<UserPreferences> =
        dataStore.data
            .catch { err -> if (err is IOException) emit(emptyPreferences()) else throw err }
            .map { prefs ->
                val overrideName = prefs[Keys.seasonOverride]
                val parsedSeason =
                    overrideName?.let { raw -> runCatching { Season.valueOf(raw) }.getOrNull() }
                val parsedTheme =
                    prefs[Keys.themeMode]?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
                        ?: ThemeMode.SYSTEM
                val parsedUnit =
                    prefs[Keys.preferredLightUnit]?.let { raw -> runCatching { LightUnit.valueOf(raw) }.getOrNull() }
                        ?: LightUnit.FOOT_CANDLES
                UserPreferences(
                    themeMode = parsedTheme,
                    dynamicColorEnabled = prefs[Keys.dynamicColor] ?: false,
                    southernHemisphere = prefs[Keys.southernHemisphere] ?: false,
                    seasonOverride = parsedSeason,
                    luxCalibrationFactor = sanitizeCalibration(prefs[Keys.luxCalibration] ?: 1.0f),
                    preferredLightUnit = parsedUnit,
                    hapticsEnabled = prefs[Keys.hapticsEnabled] ?: true,
                    starterSeeded = prefs[Keys.starterSeeded] ?: false,
                    speciesCatalogVersion = prefs[Keys.speciesVersion] ?: 0,
                    lastSelectedRoomId = prefs[Keys.lastRoomId],
                    lastCloudSyncEpochMillis = prefs[Keys.lastCloudSyncMs],
                )
            }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.themeMode] = mode.name }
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
        dataStore.edit { it[Keys.luxCalibration] = sanitizeCalibration(factor) }
    }

    suspend fun setPreferredLightUnit(unit: LightUnit) {
        dataStore.edit { it[Keys.preferredLightUnit] = unit.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.hapticsEnabled] = enabled }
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

    suspend fun setLastCloudSyncEpochMillis(epochMillis: Long?) {
        dataStore.edit { prefs ->
            if (epochMillis == null) {
                prefs.remove(Keys.lastCloudSyncMs)
            } else {
                prefs[Keys.lastCloudSyncMs] = epochMillis
            }
        }
    }

    private fun sanitizeCalibration(value: Float): Float = if (value.isFinite()) value.coerceIn(0.5f, 2.0f) else 1.0f
}
