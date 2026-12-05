package io.appfactory.verdantpulse.platform.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.MainActivity
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.VerdantPulseApplication
import io.appfactory.verdantpulse.data.local.entity.toDomain
import io.appfactory.verdantpulse.domain.engine.EvapotranspirationCalculator
import io.appfactory.verdantpulse.domain.model.CareUrgency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private val PlantIdParamKey = ActionParameters.Key<String>("plant_id")

data class WidgetPlantRow(val id: String, val nickname: String, val statusText: String, val isUrgent: Boolean)

class WateringQueueWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val rows = loadQueueRows(context)
        provideContent {
            GlanceTheme {
                WateringQueueWidgetContent(rows = rows)
            }
        }
    }

    private suspend fun loadQueueRows(context: Context): List<WidgetPlantRow> = withContext(Dispatchers.IO) {
        val container = resolveContainer(context)
        val plants = container.database.ownedPlantDao().getAllSnapshot().map { it.toDomain() }
        val rooms = container.database.roomMicroclimateDao().getAllSnapshot().map { it.toDomain() }
        val today = LocalDate.now()
        val season = EvapotranspirationCalculator.seasonForDate(today)
        container.conservatoryRepository
            .buildCareQueue(plants, rooms, season, today.toEpochDay())
            .take(4)
            .map { item ->
                val status =
                    when (item.cadence.urgency) {
                        CareUrgency.OVERDUE ->
                            context.getString(R.string.widget_status_overdue, -item.cadence.daysUntilDue)
                        CareUrgency.DUE_TODAY -> context.getString(R.string.widget_status_due_today)
                        else -> context.getString(R.string.widget_status_upcoming, item.cadence.daysUntilDue)
                    }
                WidgetPlantRow(
                    id = item.plant.id,
                    nickname = item.plant.nickname,
                    statusText = status,
                    isUrgent = item.cadence.daysUntilDue <= 0L,
                )
            }
    }
}

@Composable
private fun WateringQueueWidgetContent(rows: List<WidgetPlantRow>) {
    val context = LocalContext.current
    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Text(
            text = context.getString(R.string.widget_header),
            style =
            TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        if (rows.isEmpty()) {
            Text(
                text = context.getString(R.string.widget_empty),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
            )
        } else {
            rows.forEach { row -> WidgetPlantItemRow(row = row) }
        }
    }
}

@Composable
private fun WidgetPlantItemRow(row: WidgetPlantRow) {
    val context = LocalContext.current
    Row(
        modifier =
        GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = row.nickname,
                style =
                TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
            Text(
                text = row.statusText,
                style =
                TextStyle(
                    color =
                    if (row.isUrgent) {
                        GlanceTheme.colors.secondary
                    } else {
                        GlanceTheme.colors.onSurfaceVariant
                    },
                    fontSize = 11.sp,
                ),
            )
        }
        Box(
            modifier =
            GlanceModifier
                .background(GlanceTheme.colors.primary)
                .height(48.dp)
                .padding(horizontal = 14.dp)
                .clickable(
                    actionRunCallback<MarkPlantWateredAction>(
                        actionParametersOf(PlantIdParamKey to row.id),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = context.getString(R.string.widget_action_water),
                style =
                TextStyle(
                    color = GlanceTheme.colors.onPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

class MarkPlantWateredAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val plantId = parameters[PlantIdParamKey] ?: return
        val container = resolveContainer(context)
        container.careActionRepository.markWatered(plantId, note = "Watered via Home Widget")
        WateringQueueWidget().update(context, glanceId)
    }
}

class WateringQueueWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WateringQueueWidget()
}

private fun resolveContainer(context: Context): AppContainer =
    (context.applicationContext as? VerdantPulseApplication)?.container ?: AppContainer(context.applicationContext)
