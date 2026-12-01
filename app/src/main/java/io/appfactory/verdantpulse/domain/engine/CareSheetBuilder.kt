package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.OwnedPlant

data class CareSheetRequest(
    val sitterTitle: String,
    val dateRangeLabel: String,
    val ownerNote: String,
    val plants: List<OwnedPlant>,
    val cadenceByPlantId: Map<String, WateringCadencePlan>,
    val todayEpochDay: Long,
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
) {
    fun toMarkdown(): String = buildString {
        appendLine("# $title")
        appendLine("**Dates**: $dateRangeLabel")
        if (ownerNote.isNotBlank()) {
            appendLine("**Owner Note**: $ownerNote")
        }
        appendLine()
        if (petCautionCount > 0) {
            appendLine("WARNING: $petCautionCount toxic species flagged below — keep out of pet reach.")
            appendLine()
        }
        roomsInOrder.forEach { room ->
            appendLine("## $room")
            instructionsByRoom[room].orEmpty().forEach { item ->
                appendLine("- **${item.nickname}** (*${item.botanicalName}*) · ${item.petSafetyBadge}")
                appendLine("  - Water: ${item.waterInstruction} (${item.soilCheckRule})")
                item.mistInstruction?.let { appendLine("  - Mist: $it") }
                if (item.specialNotes.isNotBlank()) {
                    appendLine("  - Note: ${item.specialNotes}")
                }
            }
            appendLine()
        }
    }.trimEnd()
}

object CareSheetBuilder {
    fun build(request: CareSheetRequest): PlantSitterCareSheet {
        val instructions =
            request.plants
                .sortedWith(compareBy<OwnedPlant> { it.roomName }.thenBy { it.nickname })
                .map { plant ->
                    toInstruction(plant, request.cadenceByPlantId[plant.id])
                }

        val grouped = instructions.groupBy { it.roomName }
        return PlantSitterCareSheet(
            title = request.sitterTitle.ifBlank { "VerdantPulse Plant-Sitter Guide" },
            dateRangeLabel = request.dateRangeLabel.ifBlank { "Generated Day ${request.todayEpochDay}" },
            ownerNote = request.ownerNote.trim(),
            roomsInOrder = grouped.keys.sorted(),
            instructionsByRoom = grouped,
            petCautionCount = request.plants.count { !it.petSafe },
        )
    }

    private fun toInstruction(plant: OwnedPlant, plan: WateringCadencePlan?): SitterPlantInstruction {
        val waterText =
            when {
                plan == null -> "Every ${plant.baseWateringDays} days"
                plan.daysUntilDue <= 0L -> "Water immediately (every ${plan.effectiveIntervalDays}d)"
                plan.daysUntilDue == 1L -> "Water tomorrow (every ${plan.effectiveIntervalDays}d)"
                else -> "In ${plan.daysUntilDue} days (every ${plan.effectiveIntervalDays}d)"
            }
        val mistText =
            if (plant.mistingEnabled) {
                if (plan?.mistingDueToday == true) {
                    "Mist today, then every ${plant.mistingIntervalDays}d"
                } else {
                    "Every ${plant.mistingIntervalDays} days"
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
            petSafetyBadge = if (plant.petSafe) "Pet-safe" else "Keep away from pets",
            specialNotes = plant.customNotes,
        )
    }
}
