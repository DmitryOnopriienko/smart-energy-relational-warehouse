package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Result of saving a temperature control history record")
data class SaveTempControlHistoryRecordResponse(
    @Schema(description = "Saved record")
    val record: TempControlHistoryRecordDto
)
