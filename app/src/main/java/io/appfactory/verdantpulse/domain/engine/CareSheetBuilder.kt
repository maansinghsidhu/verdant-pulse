package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.OwnedPlant

data class CareSheetLabels(
    val defaultTitle: String = "VerdantPulse Plant-Sitter Guide",
    val generatedDayFormat: (Long) -> String = { day -> "Generated Day $day" },
    val datesLabel: String = "Dates",
    val ownerNoteLabel: String = "Owner Note",
    val warningFormat: (Int) -> String = { count ->
        "WARNING: $count toxic species flagged below — keep out of pet reach."
    },
    val waterLabel: String = "Water",
    val mistLabel: String = "Mist",
    val noteLabel: String = "Note",
    val petSafe: String = "Pet-safe",
    val petCaution: String = "Keep away from pets",
    val waterEveryFormat: (Int) -> String = { days -> "Every $days days" },
    val waterNowFormat: (Int) -> String = { days -> "Water immediately (every ${days}d)" },
    val waterTomorrowFormat: (Int) -> String = { days -> "Water tomorrow (every ${days}d)" },
    val waterInDaysFormat: (Long, Int) -> String = { due, days -> "In $due days (every ${days}d)" },
    val mistTodayFormat: (Int) -> String = { days -> "Mist today, then every ${days}d" },
    val mistEveryFormat: (Int) -> String = { days -> "Every $days days" },
)

data class CareSheetRequest(
    val sitterTitle: String,
    val dateRangeLabel: String,
    val ownerNote: String,
    val plants: List<OwnedPlant>,
    val cadenceByPlantId: Map<String, WateringCadencePlan>,
    val todayEpochDay: Long,
    val labels: CareSheetLabels = CareSheetLabels(),
)

data class SitterPlantInstruction(
    val plantId: String,
    val nickname: String,
    val botanicalName: String,
    val roomName: String,
    val waterInstruction: String,
    val soilCheckRule: String,
    val mistInstruction: String?,
    val petSafetyBadge: String,
    val specialNotes: String,
)

data class PlantSitterCareSheet(
    val title: String,
    val dateRangeLabel: String,
    val ownerNote: String,
    val roomsInOrder: List<String>,
    val instructionsByRoom: Map<String, List<SitterPlantInstruction>>,
    val petCautionCount: Int,
    val datesLabel: String = "Dates",
    val ownerNoteLabel: String = "Owner Note",
    val warningBanner: String? = null,
    val waterLabel: String = "Water",
    val mistLabel: String = "Mist",
    val noteLabel: String = "Note",
) {
    fun toMarkdown(): String = buildString {
        appendLine("# $title")
        appendLine("**$datesLabel**: $dateRangeLabel")
        if (ownerNote.isNotBlank()) {
            appendLine("**$ownerNoteLabel**: $ownerNote")
        }
        appendLine()
        if (petCautionCount > 0 && !warningBanner.isNullOrBlank()) {
            appendLine(warningBanner)
            appendLine()
        }
        roomsInOrder.forEach { room ->
            appendLine("## $room")
            instructionsByRoom[room].orEmpty().forEach { item ->
                appendLine("- **${item.nickname}** (*${item.botanicalName}*) · ${item.petSafetyBadge}")
                appendLine("  - $waterLabel: ${item.waterInstruction} (${item.soilCheckRule})")
                item.mistInstruction?.let { appendLine("  - $mistLabel: $it") }
                if (item.specialNotes.isNotBlank()) {
                    appendLine("  - $noteLabel: ${item.specialNotes}")
                }
            }
            appendLine()
        }
    }.trimEnd()
}

object CareSheetBuilder {
    fun build(request: CareSheetRequest): PlantSitterCareSheet {
        val labels = request.labels
        val instructions =
            request.plants
                .sortedWith(compareBy<OwnedPlant> { it.roomName }.thenBy { it.nickname })
                .map { plant ->
                    toInstruction(plant, request.cadenceByPlantId[plant.id], labels)
                }

        val grouped = instructions.groupBy { it.roomName }
        val cautionCount = request.plants.count { !it.petSafe }
        return PlantSitterCareSheet(
            title = request.sitterTitle.ifBlank { labels.defaultTitle },
            dateRangeLabel = request.dateRangeLabel.ifBlank { labels.generatedDayFormat(request.todayEpochDay) },
            ownerNote = request.ownerNote.trim(),
            roomsInOrder = grouped.keys.sorted(),
            instructionsByRoom = grouped,
            petCautionCount = cautionCount,
            datesLabel = labels.datesLabel,
            ownerNoteLabel = labels.ownerNoteLabel,
            warningBanner = if (cautionCount > 0) labels.warningFormat(cautionCount) else null,
            waterLabel = labels.waterLabel,
            mistLabel = labels.mistLabel,
            noteLabel = labels.noteLabel,
        )
    }

    private fun toInstruction(
        plant: OwnedPlant,
        plan: WateringCadencePlan?,
        labels: CareSheetLabels,
    ): SitterPlantInstruction {
        val waterText =
            when {
                plan == null -> labels.waterEveryFormat(plant.baseWateringDays)
                plan.daysUntilDue <= 0L -> labels.waterNowFormat(plan.effectiveIntervalDays)
                plan.daysUntilDue == 1L -> labels.waterTomorrowFormat(plan.effectiveIntervalDays)
                else -> labels.waterInDaysFormat(plan.daysUntilDue, plan.effectiveIntervalDays)
            }
        val mistText =
            if (plant.mistingEnabled) {
                if (plan?.mistingDueToday == true) {
                    labels.mistTodayFormat(plant.mistingIntervalDays)
                } else {
                    labels.mistEveryFormat(plant.mistingIntervalDays)
                }
            } else {
                null
            }
        return SitterPlantInstruction(
            plantId = plant.id,
            nickname = plant.nickname,
            botanicalName = plant.botanicalName,
            roomName = plant.roomName,
            waterInstruction = waterText,
            soilCheckRule = plant.soilDrynessRule,
            mistInstruction = mistText,
            petSafetyBadge = if (plant.petSafe) labels.petSafe else labels.petCaution,
            specialNotes = plant.customNotes,
        )
    }
}
