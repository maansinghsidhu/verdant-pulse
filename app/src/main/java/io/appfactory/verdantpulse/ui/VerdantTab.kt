package io.appfactory.verdantpulse.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.verdantpulse.R

object VerdantRoutes {
    const val AUTH = "auth"
    const val SUBSCRIPTION = "subscription"
}

enum class VerdantTab(
    val route: String,
    val label: String,
    @StringRes val labelRes: Int,
    val tag: String,
    val icon: ImageVector,
) {
    CARE("care", "Care", R.string.nav_care, "nav_care", Icons.Outlined.Spa),
    LUX("lux", "Lux", R.string.nav_lux, "nav_lux", Icons.Outlined.WbSunny),
    SPECIES("species", "Species", R.string.nav_species, "nav_species", Icons.AutoMirrored.Outlined.MenuBook),
    STUDIO("studio", "Studio", R.string.nav_studio, "nav_studio", Icons.Outlined.AutoAwesome),
    SETTINGS("settings", "Settings", R.string.nav_settings, "nav_settings", Icons.Outlined.Settings),
}
