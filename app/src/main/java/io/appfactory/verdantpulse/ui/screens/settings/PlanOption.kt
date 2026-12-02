package io.appfactory.verdantpulse.ui.screens.settings

enum class PlanOption(
    val title: String,
    val price: String,
    val subtitle: String,
    val badge: String?,
) {
    MONTHLY("Monthly", "$2.99 / mo", "Flexible month-to-month access", null),
    YEARLY("Yearly", "$19.99 / yr", "Best value for year-round growers", "Save 44%"),
    LIFETIME("Lifetime", "$39.99 once", "Pay once, keep Pro tools forever", "One-time"),
}
