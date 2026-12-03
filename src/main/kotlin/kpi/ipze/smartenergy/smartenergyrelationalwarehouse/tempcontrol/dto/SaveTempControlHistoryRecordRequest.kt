package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto

import io.swagger.v3.oas.annotations.media.Schema
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlDevice
import java.time.Instant

@Schema(description = "Temperature control action performed by the controller")
data class SaveTempControlHistoryRecordRequest(
    @Schema(description = "Moment of control, ISO-8601 date-time", example = "2026-05-27T12:00:00Z")
    val timestamp: Instant,
    @Schema(description = "Target temperature, °C", example = "22")
    val temperatureSetpoint: Float,
    @Schema(description = "Current room temperature, °C", example = "20.5")
    val temperature: Float,
    @Schema(description = "Active device; null if no device is active", nullable = true)
    val activeDevice: TempControlDevice?,
    @Schema(description = "Control signal power, % (0–100)", example = "35", minimum = "0", maximum = "100")
    val controlSignalPercent: Float
)
