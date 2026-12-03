package io.appfactory.verdantpulse.domain.model

import androidx.annotation.StringRes
import io.appfactory.verdantpulse.R
import kotlinx.serialization.Serializable

@Serializable
enum class LightZone(
    val label: String,
    val footCandleRangeLabel: String,
    val minFootCandles: Int,
    val maxFootCandles: Int,
) {
    LOW(
        label = "Low Light",
        footCandleRangeLabel = "15–74 fc",
        minFootCandles = 0,
        maxFootCandles = 74,
    ),
    MEDIUM(
        label = "Medium Indirect",
        footCandleRangeLabel = "75–249 fc",
        minFootCandles = 75,
        maxFootCandles = 249,
    ),
    BRIGHT_INDIRECT(
        label = "Bright Indirect",
        footCandleRangeLabel = "250–799 fc",
        minFootCandles = 250,
        maxFootCandles = 799,
    ),
    DIRECT(
        label = "Direct Sun",
        footCandleRangeLabel = "800+ fc",
        minFootCandles = 800,
        maxFootCandles = 10_000,
    ),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                LOW -> R.string.light_zone_low
                MEDIUM -> R.string.light_zone_medium
                BRIGHT_INDIRECT -> R.string.light_zone_bright_indirect
                DIRECT -> R.string.light_zone_direct
            }
}

@Serializable
enum class PotMaterial(val multiplier: Double, val label: String) {
    TERRACOTTA(0.78, "Terracotta Clay"),
    CERAMIC_GLAZED(1.00, "Glazed Ceramic"),
    PLASTIC(1.12, "Recycled Plastic"),
    NURSERY_POT(1.05, "Nursery Pot"),
    SELF_WATERING(1.35, "Self-Watering"),
    GLASS_VESSEL(1.25, "Glass / Semi-Hydro"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                TERRACOTTA -> R.string.pot_material_terracotta
                CERAMIC_GLAZED -> R.string.pot_material_ceramic_glazed
                PLASTIC -> R.string.pot_material_plastic
                NURSERY_POT -> R.string.pot_material_nursery_pot
                SELF_WATERING -> R.string.pot_material_self_watering
                GLASS_VESSEL -> R.string.pot_material_glass_vessel
            }
}

@Serializable
enum class PotSize(val multiplier: Double, val label: String, val inchesLabel: String, val nextSizeLabel: String?) {
    TINY(0.75, "Tiny", "2–3 in", "Small (4–5 in)"),
    SMALL(0.88, "Small", "4–5 in", "Medium (6–8 in)"),
    MEDIUM(1.00, "Medium", "6–8 in", "Large (9–12 in)"),
    LARGE(1.18, "Large", "9–12 in", "XL (>12 in)"),
    XL(1.32, "XL", ">12 in", null),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                TINY -> R.string.pot_size_tiny
                SMALL -> R.string.pot_size_small
                MEDIUM -> R.string.pot_size_medium
                LARGE -> R.string.pot_size_large
                XL -> R.string.pot_size_xl
            }
}

@Serializable
enum class SubstrateType(val multiplier: Double, val label: String) {
    CHUNKY_AROID(0.82, "Chunky Aroid Bark Mix"),
    CACTUS_GRITTY(0.85, "Gritty Cactus & Pumice"),
    ALL_PURPOSE_PEAT(1.00, "All-Purpose Potting Mix"),
    MOISTURE_RETENTIVE(1.18, "Peat & Coir Retentive"),
    SPHAGNUM_MOSS(0.90, "Long-Fiber Sphagnum"),
    SEMI_HYDRO_LECA(1.30, "LECA Semi-Hydro"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                CHUNKY_AROID -> R.string.substrate_chunky_aroid
                CACTUS_GRITTY -> R.string.substrate_cactus_gritty
                ALL_PURPOSE_PEAT -> R.string.substrate_all_purpose_peat
                MOISTURE_RETENTIVE -> R.string.substrate_moisture_retentive
                SPHAGNUM_MOSS -> R.string.substrate_sphagnum_moss
                SEMI_HYDRO_LECA -> R.string.substrate_semi_hydro_leca
            }
}

@Serializable
enum class Season(val wateringMultiplier: Double, val isDormantPeriod: Boolean, val label: String) {
    SPRING(0.90, false, "Spring"),
    SUMMER(0.80, false, "Summer"),
    AUTUMN(1.15, false, "Autumn"),
    WINTER(1.45, true, "Winter"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SPRING -> R.string.season_spring
                SUMMER -> R.string.season_summer
                AUTUMN -> R.string.season_autumn
                WINTER -> R.string.season_winter
            }
}

@Serializable
enum class WindowDirection(val typicalMinFc: Float, val typicalMaxFc: Float, val label: String) {
    NORTH(35f, 140f, "North Window"),
    EAST(150f, 450f, "East Window"),
    SOUTH(400f, 1400f, "South Window"),
    WEST(300f, 1100f, "West Window"),
    INTERIOR(15f, 80f, "Interior / Shelf"),
    GROW_LIGHT(250f, 900f, "Full-Spectrum Grow Light"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                NORTH -> R.string.window_north
                EAST -> R.string.window_east
                SOUTH -> R.string.window_south
                WEST -> R.string.window_west
                INTERIOR -> R.string.window_interior
                GROW_LIGHT -> R.string.window_grow_light
            }
}

@Serializable
enum class CareActionType(val label: String) {
    WATERED("Watered"),
    MISTED("Misted"),
    FERTILIZED("Fertilized"),
    REPOTTED("Repotted"),
    PRUNED("Pruned"),
    SNOOZED("Snoozed"),
    ROTATED("Rotated"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                WATERED -> R.string.care_action_watered
                MISTED -> R.string.care_action_misted
                FERTILIZED -> R.string.care_action_fertilized
                REPOTTED -> R.string.care_action_repotted
                PRUNED -> R.string.care_action_pruned
                SNOOZED -> R.string.care_action_snoozed
                ROTATED -> R.string.care_action_rotated
            }
}

@Serializable
enum class CareUrgency {
    OVERDUE,
    DUE_TODAY,
    UPCOMING,
    PAUSED_DORMANT,
}

@Serializable
enum class PlantLightFit(val label: String) {
    IDEAL("Ideal Fit"),
    ACCEPTABLE("Acceptable"),
    TOO_DARK("Too Dark"),
    TOO_BRIGHT("Too Bright"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                IDEAL -> R.string.light_fit_ideal
                ACCEPTABLE -> R.string.light_fit_acceptable
                TOO_DARK -> R.string.light_fit_too_dark
                TOO_BRIGHT -> R.string.light_fit_too_bright
            }
}

@Serializable
enum class PropagationMedium(val label: String) {
    WATER("Filtered Water"),
    SPHAGNUM_MOSS("Damp Sphagnum Moss"),
    PERLITE("Chunky Perlite"),
    LECA("LECA Pebbles"),
    AROID_SOIL("Airy Aroid Mix"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                WATER -> R.string.prop_medium_water
                SPHAGNUM_MOSS -> R.string.prop_medium_sphagnum
                PERLITE -> R.string.prop_medium_perlite
                LECA -> R.string.prop_medium_leca
                AROID_SOIL -> R.string.prop_medium_aroid_soil
            }
}

@Serializable
enum class PropagationStage(val progressFraction: Float, val label: String) {
    CUTTING_TAKEN(0.15f, "Cutting Taken"),
    CALLUSING(0.30f, "Callusing"),
    ROOT_NUBS(0.50f, "Root Nubs"),
    SECONDARY_ROOTS(0.75f, "Secondary Roots"),
    READY_TO_POT(0.92f, "Ready to Pot"),
    POTTED_UP(1.00f, "Potted Up"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                CUTTING_TAKEN -> R.string.prop_stage_cutting_taken
                CALLUSING -> R.string.prop_stage_callusing
                ROOT_NUBS -> R.string.prop_stage_root_nubs
                SECONDARY_ROOTS -> R.string.prop_stage_secondary_roots
                READY_TO_POT -> R.string.prop_stage_ready_to_pot
                POTTED_UP -> R.string.prop_stage_potted_up
            }
}

@Serializable
enum class RepotHealthStatus(val label: String) {
    HEALTHY("Roots Balanced"),
    CHECK_ROOTS("Check Roots Soon"),
    REPOT_DUE("Repot Due"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                HEALTHY -> R.string.repot_status_healthy
                CHECK_ROOTS -> R.string.repot_status_check_roots
                REPOT_DUE -> R.string.repot_status_due
            }
}

@Serializable
enum class MicroclimateStatus(val label: String) {
    OPTIMAL("Optimal Match"),
    BORDERLINE("Borderline"),
    MISMATCH_TOO_DARK("Too Dark"),
    MISMATCH_TOO_BRIGHT("Too Bright"),
    MISMATCH_LOW_HUMIDITY("Low Humidity"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                OPTIMAL -> R.string.microclimate_optimal
                BORDERLINE -> R.string.microclimate_borderline
                MISMATCH_TOO_DARK -> R.string.microclimate_too_dark
                MISMATCH_TOO_BRIGHT -> R.string.microclimate_too_bright
                MISMATCH_LOW_HUMIDITY -> R.string.microclimate_low_humidity
            }
}
