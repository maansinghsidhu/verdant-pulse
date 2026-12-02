package io.appfactory.verdantpulse.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

object VerdantRoutes {
    const val AUTH = "auth"
    const val SUBSCRIPTION = "subscription"
}

enum class VerdantTab(val route: String, val label: String, val tag: String, val icon: ImageVector) {
    CARE("care", "Care", "nav_care", Icons.Outlined.Spa),
    LUX("lux", "Lux", "nav_lux", Icons.Outlined.WbSunny),
    SPECIES("species", "Species", "nav_species", Icons.AutoMirrored.Outlined.MenuBook),
    STUDIO("studio", "Studio", "nav_studio", Icons.Outlined.AutoAwesome),
    SETTINGS("settings", "Settings", "nav_settings", Icons.Outlined.Settings),
}
