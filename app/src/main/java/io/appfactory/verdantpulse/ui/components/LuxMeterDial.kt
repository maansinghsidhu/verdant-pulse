package io.appfactory.verdantpulse.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.prefs.LightUnit
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.ui.theme.ZoneBrightColor
import io.appfactory.verdantpulse.ui.theme.ZoneBrightDarkText
import io.appfactory.verdantpulse.ui.theme.ZoneBrightLightText
import io.appfactory.verdantpulse.ui.theme.ZoneDirectColor
import io.appfactory.verdantpulse.ui.theme.ZoneDirectDarkText
import io.appfactory.verdantpulse.ui.theme.ZoneDirectLightText
import io.appfactory.verdantpulse.ui.theme.ZoneLowColor
import io.appfactory.verdantpulse.ui.theme.ZoneLowDarkText
import io.appfactory.verdantpulse.ui.theme.ZoneLowLightText
import io.appfactory.verdantpulse.ui.theme.ZoneMediumColor
import io.appfactory.verdantpulse.ui.theme.ZoneMediumDarkText
import io.appfactory.verdantpulse.ui.theme.ZoneMediumLightText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LuxMeterDial(
    footCandles: Float,
    lux: Float,
    zone: LightZone,
    isSimulated: Boolean,
    modifier: Modifier = Modifier,
    preferredUnit: LightUnit = LightUnit.FOOT_CANDLES,
) {
    val safeFc = if (footCandles.isFinite() && footCandles >= 0f) footCandles else 0f
    val safeLux = if (lux.isFinite() && lux >= 0f) lux else 0f
    val normalized =
        if (safeFc <= 0f) {
            0f
        } else {
            (ln((safeFc + 1f).toDouble()) / ln(1600.0)).toFloat().coerceIn(0f, 1f)
        }

    val animatedProgress by animateFloatAsState(
        targetValue = normalized,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "lux_needle",
    )

    val trackBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val needleColor = MaterialTheme.colorScheme.secondary
    val hubColor = MaterialTheme.colorScheme.onSurface
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val zoneColor = zoneAccentColor(zone, isDark = isDark)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(modifier = Modifier.size(250.dp)) {
            drawLuxDialArcs(trackBg = trackBg)
            drawLuxNeedle(
                progress = animatedProgress,
                needleColor = needleColor,
                hubColor = hubColor,
                zoneColor = zoneColor,
            )
        }

        LuxDialCenterReadout(
            footCandles = safeFc,
            lux = safeLux,
            zone = zone,
            zoneColor = zoneColor,
            isSimulated = isSimulated,
            preferredUnit = preferredUnit,
        )
    }
}

private fun DrawScope.drawLuxDialArcs(trackBg: Color) {
    val stroke = 20.dp.toPx()
    val inset = stroke / 2f + 12.dp.toPx()
    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
    val topLeft = Offset(inset, inset)
    val startAngle = 150f
    val totalSweep = 240f

    drawArc(
        color = trackBg,
        startAngle = startAngle,
        sweepAngle = totalSweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round),
    )

    val segments =
        listOf(
            ZoneLowColor to 0.25f,
            ZoneMediumColor to 0.27f,
            ZoneBrightColor to 0.28f,
            ZoneDirectColor to 0.20f,
        )
    var cursorAngle = startAngle
    segments.forEach { (segColor, fraction) ->
        val segSweep = totalSweep * fraction
        drawArc(
            color = segColor.copy(alpha = 0.85f),
            startAngle = cursorAngle,
            sweepAngle = segSweep - 3f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke * 0.72f, cap = StrokeCap.Round),
        )
        cursorAngle += segSweep
    }
}

private fun DrawScope.drawLuxNeedle(progress: Float, needleColor: Color, hubColor: Color, zoneColor: Color) {
    val stroke = 20.dp.toPx()
    val inset = stroke / 2f + 12.dp.toPx()
    val arcWidth = size.width - inset * 2f
    val needleAngleDeg = 150f + 240f * progress
    val needleRad = needleAngleDeg * (PI / 180.0)
    val center = Offset(size.width / 2f, size.height / 2f)
    val outerRadius = arcWidth / 2f - 6.dp.toPx()
    val tip =
        Offset(
            x = center.x + (outerRadius * cos(needleRad)).toFloat(),
            y = center.y + (outerRadius * sin(needleRad)).toFloat(),
        )
    drawLine(
        color = needleColor,
        start = center,
        end = tip,
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(color = hubColor, radius = 8.dp.toPx(), center = center)
    drawCircle(color = zoneColor, radius = 4.dp.toPx(), center = center)
}

@Composable
private fun LuxDialCenterReadout(
    footCandles: Float,
    lux: Float,
    zone: LightZone,
    zoneColor: Color,
    isSimulated: Boolean,
    preferredUnit: LightUnit,
) {
    val safeFcInt = if (footCandles.isFinite() && footCandles >= 0f) footCandles.roundToInt() else 0
    val safeLuxInt = if (lux.isFinite() && lux >= 0f) lux.roundToInt() else 0
    val primaryText =
        if (preferredUnit == LightUnit.LUX) {
            stringResource(R.string.lux_dial_lx_format, safeLuxInt)
        } else {
            stringResource(R.string.lux_dial_fc_format, safeFcInt)
        }
    val secondaryText =
        if (preferredUnit == LightUnit.LUX) {
            stringResource(R.string.lux_dial_fc_format, safeFcInt)
        } else {
            stringResource(R.string.lux_dial_lux_format, safeLuxInt)
        }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 136.dp, start = 16.dp, end = 16.dp),
    ) {
        Text(
            text = primaryText,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("lux_fc_readout"),
        )
        Text(
            text = secondaryText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            color = zoneColor.copy(alpha = 0.18f),
            shape = MaterialTheme.shapes.small,
        ) {
            val zoneLabel = stringResource(zone.labelRes)
            Text(
                text =
                if (isSimulated) {
                    stringResource(R.string.lux_dial_zone_sim_format, zoneLabel)
                } else {
                    zoneLabel
                },
                style = MaterialTheme.typography.labelLarge,
                color = zoneColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier =
                Modifier
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("lux_zone_badge"),
            )
        }
    }
}

fun zoneAccentColor(zone: LightZone, isDark: Boolean = false): Color = when (zone) {
    LightZone.LOW -> if (isDark) ZoneLowDarkText else ZoneLowLightText
    LightZone.MEDIUM -> if (isDark) ZoneMediumDarkText else ZoneMediumLightText
    LightZone.BRIGHT_INDIRECT -> if (isDark) ZoneBrightDarkText else ZoneBrightLightText
    LightZone.DIRECT -> if (isDark) ZoneDirectDarkText else ZoneDirectLightText
}
