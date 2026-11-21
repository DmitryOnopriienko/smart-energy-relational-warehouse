package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto

import io.swagger.v3.oas.annotations.media.Schema
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlParameter

@Schema(description = "Average value of a parameter over the matched records")
data class TempControlAverageValueDto(
    @Schema(description = "Measured parameter")
    val parameter: TempControlParameter,
    @Schema(description = "Unit of the parameter and of the average", example = "°C")
    val unit: String,
    @Schema(description = "Arithmetic mean of the matched values", example = "21.4")
    val average: Double,
    @Schema(description = "Number of records the average was computed from", example = "96")
    val recordCount: Long
)
