package io.appfactory.verdantpulse.domain.model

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
}

@Serializable
enum class PotMaterial(val multiplier: Double, val label: String) {
    TERRACOTTA(0.78, "Terracotta Clay"),
    CERAMIC_GLAZED(1.00, "Glazed Ceramic"),
    PLASTIC(1.12, "Recycled Plastic"),
    NURSERY_POT(1.05, "Nursery Pot"),
    SELF_WATERING(1.35, "Self-Watering"),
    GLASS_VESSEL(1.25, "Glass / Semi-Hydro"),
}

@Serializable
enum class PotSize(val multiplier: Double, val label: String, val inchesLabel: String, val nextSizeLabel: String?) {
    TINY(0.75, "Tiny", "2–3 in", "Small (4–5 in)"),
    SMALL(0.88, "Small", "4–5 in", "Medium (6–8 in)"),
    MEDIUM(1.00, "Medium", "6–8 in", "Large (9–12 in)"),
    LARGE(1.18, "Large", "9–12 in", "XL (>12 in)"),
    XL(1.32, "XL", ">12 in", null),
}

@Serializable
enum class SubstrateType(val multiplier: Double, val label: String) {
    CHUNKY_AROID(0.82, "Chunky Aroid Bark Mix"),
    CACTUS_GRITTY(0.85, "Gritty Cactus & Pumice"),
    ALL_PURPOSE_PEAT(1.00, "All-Purpose Potting Mix"),
    MOISTURE_RETENTIVE(1.18, "Peat & Coir Retentive"),
    SPHAGNUM_MOSS(0.90, "Long-Fiber Sphagnum"),
    SEMI_HYDRO_LECA(1.30, "LECA Semi-Hydro"),
}

@Serializable
enum class Season(val wateringMultiplier: Double, val isDormantPeriod: Boolean, val label: String) {
    SPRING(0.90, false, "Spring"),
    SUMMER(0.80, false, "Summer"),
    AUTUMN(1.15, false, "Autumn"),
    WINTER(1.45, true, "Winter"),
}

@Serializable
enum class WindowDirection(val typicalMinFc: Float, val typicalMaxFc: Float, val label: String) {
    NORTH(35f, 140f, "North Window"),
    EAST(150f, 450f, "East Window"),
    SOUTH(400f, 1400f, "South Window"),
    WEST(300f, 1100f, "West Window"),
    INTERIOR(15f, 80f, "Interior / Shelf"),
    GROW_LIGHT(250f, 900f, "Full-Spectrum Grow Light"),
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
}

@Serializable
enum class PropagationMedium(val label: String) {
    WATER("Filtered Water"),
    SPHAGNUM_MOSS("Damp Sphagnum Moss"),
    PERLITE("Chunky Perlite"),
    LECA("LECA Pebbles"),
    AROID_SOIL("Airy Aroid Mix"),
}

@Serializable
enum class PropagationStage(val progressFraction: Float, val label: String) {
    CUTTING_TAKEN(0.15f, "Cutting Taken"),
    CALLUSING(0.30f, "Callusing"),
    ROOT_NUBS(0.50f, "Root Nubs"),
    SECONDARY_ROOTS(0.75f, "Secondary Roots"),
    READY_TO_POT(0.92f, "Ready to Pot"),
    POTTED_UP(1.00f, "Potted Up"),
}

@Serializable
enum class RepotHealthStatus(val label: String) {
    HEALTHY("Roots Balanced"),
    CHECK_ROOTS("Check Roots Soon"),
    REPOT_DUE("Repot Due"),
}

@Serializable
enum class MicroclimateStatus(val label: String) {
    OPTIMAL("Optimal Match"),
    BORDERLINE("Borderline"),
    MISMATCH_TOO_DARK("Too Dark"),
    MISMATCH_TOO_BRIGHT("Too Bright"),
    MISMATCH_LOW_HUMIDITY("Low Humidity"),
}
