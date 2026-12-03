package io.appfactory.verdantpulse.ui.screens.settings

import androidx.annotation.StringRes
import io.appfactory.verdantpulse.R

enum class PlanOption(val title: String, val price: String, val subtitle: String, val badge: String?) {
    MONTHLY("Monthly", "$2.99 / mo", "Flexible month-to-month access", null),
    YEARLY("Yearly", "$19.99 / yr", "Best value for year-round growers", "Save 44%"),
    LIFETIME("Lifetime", "$39.99 once", "Pay once, keep Pro tools forever", "One-time"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_title
                YEARLY -> R.string.plan_yearly_title
                LIFETIME -> R.string.plan_lifetime_title
            }

    @get:StringRes
    val priceRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_price
                YEARLY -> R.string.plan_yearly_price
                LIFETIME -> R.string.plan_lifetime_price
            }

    @get:StringRes
    val subtitleRes: Int
        get() =
            when (this) {
                MONTHLY -> R.string.plan_monthly_subtitle
                YEARLY -> R.string.plan_yearly_subtitle
                LIFETIME -> R.string.plan_lifetime_subtitle
            }

    @get:StringRes
    val badgeRes: Int?
        get() =
            when (this) {
                MONTHLY -> null
                YEARLY -> R.string.plan_yearly_badge
                LIFETIME -> R.string.plan_lifetime_badge
            }
}
