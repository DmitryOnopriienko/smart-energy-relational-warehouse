package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto

import io.swagger.v3.oas.annotations.media.Schema
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlParameter

@Schema(description = "Statistics of a parameter's values over the matched records")
data class TempControlStatisticsDto(
    @Schema(description = "Measured parameter")
    val parameter: TempControlParameter,
    @Schema(description = "Unit of the parameter and of the values below", example = "°C")
    val unit: String,
    @Schema(description = "Lowest of the matched values", example = "15")
    val lowest: Double,
    @Schema(description = "Highest of the matched values", example = "27")
    val highest: Double,
    @Schema(description = "Arithmetic mean of the matched values", example = "21.06")
    val average: Double,
    @Schema(description = "Number of matched records", example = "96")
    val recordCount: Long
)
