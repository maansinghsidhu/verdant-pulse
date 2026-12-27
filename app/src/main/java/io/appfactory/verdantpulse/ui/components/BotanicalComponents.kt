package io.appfactory.verdantpulse.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.domain.model.CareUrgency
import io.appfactory.verdantpulse.domain.model.GrowthMilestoneEntry
import kotlinx.coroutines.delay

@Composable
fun HerbariumCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

/**
 * Bespoke Botanical Herbarium & Terracotta Greenhouse Canvas emblem for Auth and Plan screens.
 */
@Composable
fun HerbariumConservatoryCrest(modifier: Modifier = Modifier) {
    val archFill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val archStroke = MaterialTheme.colorScheme.outlineVariant
    val sunColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)
    val potColor = MaterialTheme.colorScheme.secondary
    val potRimColor = MaterialTheme.colorScheme.secondaryContainer
    val leafPrimary = MaterialTheme.colorScheme.primary
    val leafHighlight = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.45f)

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(148.dp),
    ) {
        val cx = size.width / 2f
        val archWidth = 148.dp.toPx()
        val archHeight = 132.dp.toPx()
        val archLeft = cx - archWidth / 2f
        val archTop = (size.height - archHeight) / 2f

        // Conservatory arch window backdrop
        val archPath =
            Path().apply {
                moveTo(archLeft, archTop + archHeight)
                lineTo(archLeft, archTop + archWidth / 2f)
                arcTo(
                    rect = androidx.compose.ui.geometry.Rect(
                        left = archLeft,
                        top = archTop,
                        right = archLeft + archWidth,
                        bottom = archTop + archWidth,
                    ),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                lineTo(archLeft + archWidth, archTop + archHeight)
                close()
            }
        drawPath(archPath, color = archFill)
        drawPath(archPath, color = archStroke, style = Stroke(width = 1.5.dp.toPx()))

        // Sunbeam disc inside arch
        drawCircle(
            color = sunColor,
            radius = 16.dp.toPx(),
            center = Offset(cx + 30.dp.toPx(), archTop + 38.dp.toPx()),
        )

        // Botanical stems & foliage
        val soilY = archTop + archHeight - 36.dp.toPx()
        drawCrestFoliage(
            cx = cx,
            soilY = soilY,
            leafPrimary = leafPrimary,
            leafHighlight = leafHighlight,
        )

        // Kiln-fired terracotta pot
        val potTopW = 54.dp.toPx()
        val potBotW = 38.dp.toPx()
        val potH = 30.dp.toPx()
        val potPath =
            Path().apply {
                moveTo(cx - potTopW / 2f, soilY)
                lineTo(cx + potTopW / 2f, soilY)
                lineTo(cx + potBotW / 2f, soilY + potH)
                lineTo(cx - potBotW / 2f, soilY + potH)
                close()
            }
        drawPath(potPath, color = potColor)
        drawRoundRect(
            color = potRimColor,
            topLeft = Offset(cx - potTopW / 2f - 4.dp.toPx(), soilY - 6.dp.toPx()),
            size = Size(potTopW + 8.dp.toPx(), 9.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
    }
}

private fun DrawScope.drawCrestFoliage(cx: Float, soilY: Float, leafPrimary: Color, leafHighlight: Color) {
    // Center tall stem & crown leaf
    drawLine(
        color = leafPrimary,
        start = Offset(cx, soilY - 4.dp.toPx()),
        end = Offset(cx, soilY - 64.dp.toPx()),
        strokeWidth = 3.5.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawOval(
        color = leafPrimary,
        topLeft = Offset(cx - 12.dp.toPx(), soilY - 82.dp.toPx()),
        size = Size(24.dp.toPx(), 32.dp.toPx()),
    )
    // Left arching leaf
    drawLine(
        color = leafPrimary,
        start = Offset(cx, soilY - 16.dp.toPx()),
        end = Offset(cx - 32.dp.toPx(), soilY - 48.dp.toPx()),
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawOval(
        color = leafPrimary,
        topLeft = Offset(cx - 46.dp.toPx(), soilY - 62.dp.toPx()),
        size = Size(28.dp.toPx(), 20.dp.toPx()),
    )
    // Right arching leaf
    drawLine(
        color = leafPrimary,
        start = Offset(cx, soilY - 22.dp.toPx()),
        end = Offset(cx + 30.dp.toPx(), soilY - 52.dp.toPx()),
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawOval(
        color = leafPrimary,
        topLeft = Offset(cx + 16.dp.toPx(), soilY - 66.dp.toPx()),
        size = Size(28.dp.toPx(), 20.dp.toPx()),
    )
    // Subtle central midrib vein
    drawLine(
        color = leafHighlight,
        start = Offset(cx, soilY - 54.dp.toPx()),
        end = Offset(cx, soilY - 78.dp.toPx()),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
    )
}

@Composable
fun WaterRippleButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    var pulsing by remember { mutableStateOf(false) }
    val rippleProgress by animateFloatAsState(
        targetValue = if (pulsing) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "water_ripple",
    )
    LaunchedEffect(pulsing) {
        if (pulsing) {
            delay(450)
            pulsing = false
        }
    }

    val rippleColor = MaterialTheme.colorScheme.primary
    Box(contentAlignment = Alignment.Center) {
        if (rippleProgress > 0.01f) {
            Canvas(modifier = Modifier.size(64.dp)) {
                drawCircle(
                    color = rippleColor.copy(alpha = (1f - rippleProgress) * 0.4f),
                    radius = size.minDimension * 0.35f + size.minDimension * 0.45f * rippleProgress,
                )
            }
        }
        Button(
            onClick = {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                pulsing = true
                onClick()
            },
            modifier = modifier.heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(
                imageVector = Icons.Outlined.WaterDrop,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

@Composable
fun UrgencyPill(urgency: CareUrgency, daysUntilDue: Long, modifier: Modifier = Modifier) {
    val (bg, fg, text) =
        when (urgency) {
            CareUrgency.OVERDUE ->
                Triple(
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                    stringResource(R.string.urgency_overdue_format, -daysUntilDue),
                )
            CareUrgency.DUE_TODAY ->
                Triple(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    stringResource(R.string.urgency_due_today),
                )
            CareUrgency.UPCOMING ->
                Triple(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    stringResource(R.string.urgency_upcoming_format, daysUntilDue),
                )
            CareUrgency.PAUSED_DORMANT ->
                Triple(
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                    stringResource(R.string.urgency_dormancy),
                )
        }
    Surface(
        modifier = modifier,
        color = bg,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun PropagationComparisonPlate(
    baseline: GrowthMilestoneEntry,
    latest: GrowthMilestoneEntry,
    modifier: Modifier = Modifier,
) {
    var split by rememberSaveable { mutableFloatStateOf(0.52f) }
    val sliderCd = stringResource(R.string.prop_cd_comparison_slider)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val leftBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val rightBg = MaterialTheme.colorScheme.primaryContainer
    val stemColor = MaterialTheme.colorScheme.primary
    val rootColor = MaterialTheme.colorScheme.secondary
    val dividerColor = MaterialTheme.colorScheme.onSurface

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PropagationComparisonHeader(baseline = baseline, latest = latest)

        Canvas(
            modifier =
            Modifier
                .fillMaxWidth()
                .height(132.dp),
        ) {
            val splitX = if (isRtl) size.width * (1f - split) else size.width * split
            if (isRtl) {
                clipRect(left = splitX) {
                    drawRect(leftBg)
                    drawBotanicalCutting(baseline.rootLengthMm, baseline.leafCount, stemColor, rootColor)
                }
                clipRect(right = splitX) {
                    drawRect(rightBg)
                    drawBotanicalCutting(latest.rootLengthMm, latest.leafCount, stemColor, rootColor)
                }
            } else {
                clipRect(right = splitX) {
                    drawRect(leftBg)
                    drawBotanicalCutting(baseline.rootLengthMm, baseline.leafCount, stemColor, rootColor)
                }
                clipRect(left = splitX) {
                    drawRect(rightBg)
                    drawBotanicalCutting(latest.rootLengthMm, latest.leafCount, stemColor, rootColor)
                }
            }
            drawLine(
                color = dividerColor,
                start = Offset(splitX, 0f),
                end = Offset(splitX, size.height),
                strokeWidth = 3.dp.toPx(),
            )
        }

        Slider(
            value = split,
            onValueChange = { split = it },
            valueRange = 0.1f..0.9f,
            modifier =
            Modifier
                .semantics { contentDescription = sliderCd }
                .testTag("slider_prop_compare"),
        )
    }
}

@Composable
private fun PropagationComparisonHeader(baseline: GrowthMilestoneEntry, latest: GrowthMilestoneEntry) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text =
            stringResource(
                R.string.prop_compare_start_format,
                baseline.rootLengthMm,
                stringResource(baseline.stage.labelRes),
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text =
            stringResource(
                R.string.prop_compare_latest_format,
                latest.rootLengthMm,
                stringResource(latest.stage.labelRes),
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun DrawScope.drawBotanicalCutting(rootLengthMm: Int, leafCount: Int, stemColor: Color, rootColor: Color) {
    val cx = size.width / 2f
    val waterLineY = size.height * 0.46f
    drawLine(
        color = stemColor,
        start = Offset(cx, size.height * 0.18f),
        end = Offset(cx, waterLineY + 12f),
        strokeWidth = 5.dp.toPx(),
        cap = StrokeCap.Round,
    )
    val leaves = leafCount.coerceIn(1, 4)
    for (i in 0 until leaves) {
        val dir = if (i % 2 == 0) -1f else 1f
        val y = size.height * (0.24f + i * 0.06f)
        drawLine(
            color = stemColor,
            start = Offset(cx, y),
            end = Offset(cx + dir * 28.dp.toPx(), y - 14.dp.toPx()),
            strokeWidth = 8.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
    val rootPx = (rootLengthMm.coerceIn(2, 80) / 80f) * (size.height * 0.44f)
    val branches = (rootLengthMm / 12).coerceIn(1, 5)
    for (b in 0 until branches) {
        val spread = (b - (branches - 1) / 2f) * 14.dp.toPx()
        drawLine(
            color = rootColor,
            start = Offset(cx, waterLineY + 10f),
            end = Offset(cx + spread, waterLineY + 10f + rootPx),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
