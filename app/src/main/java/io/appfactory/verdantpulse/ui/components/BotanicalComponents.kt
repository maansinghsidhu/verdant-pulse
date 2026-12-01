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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.domain.model.CareUrgency
import io.appfactory.verdantpulse.domain.model.GrowthMilestoneEntry
import kotlinx.coroutines.delay

@Composable
fun HerbariumCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun WaterRippleButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                pulsing = true
                onClick()
            },
            modifier = modifier,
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
                    "Overdue ${-daysUntilDue}d",
                )
            CareUrgency.DUE_TODAY ->
                Triple(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    "Due Today",
                )
            CareUrgency.UPCOMING ->
                Triple(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    "In ${daysUntilDue}d",
                )
            CareUrgency.PAUSED_DORMANT ->
                Triple(
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                    "Dormancy Pause",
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
    var split by remember { mutableFloatStateOf(0.52f) }
    val leftBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val rightBg = MaterialTheme.colorScheme.primaryContainer
    val stemColor = MaterialTheme.colorScheme.primary
    val rootColor = MaterialTheme.colorScheme.secondary
    val dividerColor = MaterialTheme.colorScheme.onSurface

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Start: ${baseline.rootLengthMm} mm · ${baseline.stage.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Latest: ${latest.rootLengthMm} mm · ${latest.stage.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Canvas(
            modifier =
            Modifier
                .fillMaxWidth()
                .height(132.dp),
        ) {
            val splitX = size.width * split
            clipRect(right = splitX) {
                drawRect(leftBg)
                drawBotanicalCutting(baseline.rootLengthMm, baseline.leafCount, stemColor, rootColor)
            }
            clipRect(left = splitX) {
                drawRect(rightBg)
                drawBotanicalCutting(latest.rootLengthMm, latest.leafCount, stemColor, rootColor)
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
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBotanicalCutting(
    rootLengthMm: Int,
    leafCount: Int,
    stemColor: Color,
    rootColor: Color,
) {
    val cx = size.width / 2f
    val waterLineY = size.height * 0.46f
    // Stem
    drawLine(
        color = stemColor,
        start = Offset(cx, size.height * 0.18f),
        end = Offset(cx, waterLineY + 12f),
        strokeWidth = 5.dp.toPx(),
        cap = StrokeCap.Round,
    )
    // Leaves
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
    // Roots scaled by mm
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
