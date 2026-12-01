package io.appfactory.verdantpulse.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val HerbariumLightColors =
    lightColorScheme(
        primary = ChlorophyllSage,
        onPrimary = Color.White,
        primaryContainer = ChlorophyllContainer,
        onPrimaryContainer = OnChlorophyllContainer,
        secondary = TerracottaClay,
        onSecondary = Color.White,
        secondaryContainer = TerracottaContainer,
        onSecondaryContainer = OnTerracottaContainer,
        tertiary = SunbeamOchre,
        onTertiary = Color.White,
        tertiaryContainer = SunbeamContainer,
        onTertiaryContainer = OnSunbeamContainer,
        background = LinenBackground,
        onBackground = InkMoss,
        surface = LinenBackground,
        onSurface = InkMoss,
        surfaceVariant = LinenSurfaceContainer,
        onSurfaceVariant = InkMossVariant,
        surfaceContainerLowest = Color(0xFFFDFBF6),
        surfaceContainerLow = LinenSurfaceLow,
        surfaceContainer = LinenSurfaceContainer,
        surfaceContainerHigh = LinenSurfaceHigh,
        surfaceContainerHighest = Color(0xFFDCD2BC),
        outline = PressedPaperOutline,
        outlineVariant = PressedPaperHairline,
        error = RustError,
        onError = Color.White,
        errorContainer = RustErrorContainer,
        onErrorContainer = Color(0xFF410E0B),
    )

private val GreenhouseDarkColors =
    darkColorScheme(
        primary = LuminousLeaf,
        onPrimary = OnLuminousLeaf,
        primaryContainer = DeepLeafContainer,
        onPrimaryContainer = OnDeepLeafContainer,
        secondary = WarmTerracotta,
        onSecondary = OnWarmTerracotta,
        secondaryContainer = DeepTerracottaContainer,
        onSecondaryContainer = OnDeepTerracottaContainer,
        tertiary = GoldenPollen,
        onTertiary = OnGoldenPollen,
        tertiaryContainer = DeepPollenContainer,
        onTertiaryContainer = OnDeepPollenContainer,
        background = GreenhouseBackground,
        onBackground = WarmHerbariumCream,
        surface = GreenhouseBackground,
        onSurface = WarmHerbariumCream,
        surfaceVariant = GreenhouseSurfaceContainer,
        onSurfaceVariant = MutedSageText,
        surfaceContainerLowest = Color(0xFF0A120E),
        surfaceContainerLow = GreenhouseSurfaceLow,
        surfaceContainer = GreenhouseSurfaceContainer,
        surfaceContainerHigh = GreenhouseSurfaceHigh,
        surfaceContainerHighest = Color(0xFF293E33),
        outline = MossOutline,
        outlineVariant = MossHairline,
        error = DarkRustError,
        onError = Color(0xFF410E0B),
        errorContainer = DarkRustErrorContainer,
        onErrorContainer = Color(0xFFFFDAD6),
    )

val VerdantShapes =
    Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )

@Composable
fun VerdantPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> GreenhouseDarkColors
            else -> HerbariumLightColors
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VerdantTypography,
        shapes = VerdantShapes,
        content = content,
    )
}

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) = VerdantPulseTheme(
    darkTheme = darkTheme,
    dynamicColor = dynamicColor,
    content = content,
)
