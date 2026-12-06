package io.appfactory.verdantpulse.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.appfactory.verdantpulse.R

/**
 * Resolves starter conservatory names and common soil rules to localized string resources
 * when the stored value still matches the English starter text, preserving user-edited names.
 */
object BotanicalTextLocalizer {
    private val starterPlantNames =
        mapOf(
            "plant-monstera-1" to ("Conservatory Monstera" to R.string.starter_plant_monstera),
            "plant-calathea-2" to ("Velvet Orbifolia" to R.string.starter_plant_calathea),
            "plant-pothos-3" to ("Desk Neon Pothos" to R.string.starter_plant_pothos),
        )

    private val starterRoomNames =
        mapOf(
            "room-sunroom" to ("South Living Window" to R.string.starter_room_sunroom),
            "room-bath" to ("East Steam Bath" to R.string.starter_room_bath),
            "room-bedroom" to ("North Bedroom Shelf" to R.string.starter_room_bedroom),
            "room-studio" to ("Work Desk Grow Shelf" to R.string.starter_room_studio),
        )

    private val commonSoilRules =
        mapOf(
            "Top 2 inches dry" to R.string.soil_rule_top_2_dry,
            "Top 1 inch lightly moist (filtered water)" to R.string.soil_rule_top_1_moist_filtered,
            "Top 1.5 inches dry" to R.string.soil_rule_top_1_5_dry,
            "Top 1 inch lightly moist" to R.string.soil_rule_top_1_moist,
            "Completely dry" to R.string.soil_rule_completely_dry,
        )

    @Composable
    fun plantNickname(plantId: String, storedNickname: String): String {
        val entry = starterPlantNames[plantId]
        return if (entry != null && storedNickname == entry.first) {
            stringResource(entry.second)
        } else {
            storedNickname
        }
    }

    @Composable
    fun roomName(roomId: String, storedName: String): String {
        val entry = starterRoomNames[roomId]
        return if (entry != null && storedName == entry.first) {
            stringResource(entry.second)
        } else {
            storedName
        }
    }

    @Composable
    fun soilDrynessRule(storedRule: String): String {
        val res = commonSoilRules[storedRule]
        return if (res != null) stringResource(res) else storedRule
    }
}
