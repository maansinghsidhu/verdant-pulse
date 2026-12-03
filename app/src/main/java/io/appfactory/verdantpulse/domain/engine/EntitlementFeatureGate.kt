package io.appfactory.verdantpulse.domain.engine

import androidx.annotation.StringRes
import io.appfactory.verdantpulse.R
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
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                PROPAGATION_STUDIO -> R.string.pro_feature_prop_title
                FERTILIZER_REPOT_PLANNER -> R.string.pro_feature_npk_title
                MICROCLIMATE_MATRIX -> R.string.pro_feature_matrix_title
                PLANT_SITTER_CARE_SHEET -> R.string.pro_feature_caresheet_title
            }

    @get:StringRes
    val summaryRes: Int
        get() =
            when (this) {
                PROPAGATION_STUDIO -> R.string.pro_feature_prop_summary
                FERTILIZER_REPOT_PLANNER -> R.string.pro_feature_npk_summary
                MICROCLIMATE_MATRIX -> R.string.pro_feature_matrix_summary
                PLANT_SITTER_CARE_SHEET -> R.string.pro_feature_caresheet_summary
            }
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
