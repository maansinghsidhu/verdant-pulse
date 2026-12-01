package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.platform.AppTier

enum class ProFeature(val title: String, val summary: String) {
    PROPAGATION_STUDIO(
        title = "Propagation & Growth Studio",
        summary = "Dated cutting milestones, rooting velocity & side-by-side comparison slider.",
    ),
    FERTILIZER_REPOT_PLANNER(
        title = "NPK & Repotting Planner",
        summary = "Seasonal NPK feeding dilution schedules with automatic winter dormancy pause.",
    ),
    MICROCLIMATE_MATRIX(
        title = "Multi-Room Microclimate Matrix",
        summary = "Cross-check room lux & humidity readings to detect misplaced plants automatically.",
    ),
    PLANT_SITTER_CARE_SHEET(
        title = "Plant-Sitter PDF & Card Studio",
        summary = "Generate printable PDF/PNG care sheets & botanical cards with pet-safety flags.",
    ),
}

object EntitlementFeatureGate {
    fun isUnlocked(feature: ProFeature, tier: AppTier): Boolean = when (feature) {
        ProFeature.PROPAGATION_STUDIO,
        ProFeature.FERTILIZER_REPOT_PLANNER,
        ProFeature.MICROCLIMATE_MATRIX,
        ProFeature.PLANT_SITTER_CARE_SHEET,
        -> tier == AppTier.PRO
    }

    fun availableFeatures(tier: AppTier): List<ProFeature> = ProFeature.entries.filter { isUnlocked(it, tier) }
}
