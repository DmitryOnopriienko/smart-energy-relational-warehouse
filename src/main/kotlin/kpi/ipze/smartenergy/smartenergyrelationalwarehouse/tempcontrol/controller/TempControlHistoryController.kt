package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto.SaveTempControlHistoryRecordRequest
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto.SaveTempControlHistoryRecordResponse
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto.TempControlHistoryRecordDto
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.entity.TempControlHistoryRecordEntity
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.service.TempControlHistoryService
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

@RestController
@RequestMapping("/api/temp-control/control-history/records")
@Tag(
    name = "Temperature control history",
    description = "Actions of the temperature controller: setpoint, room temperature, active device and control signal"
)
class TempControlHistoryController(
    private val service: TempControlHistoryService
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Save a control history record", description = "Stores a single temperature control action.")
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "Record saved"),
        ApiResponse(
            responseCode = "400",
            description = "Malformed request body or control signal outside 0–100 %",
            content = [Content()]
        )
    )
    fun save(@RequestBody request: SaveTempControlHistoryRecordRequest): SaveTempControlHistoryRecordResponse {
        if (request.controlSignalPercent !in TempControlHistoryService.CONTROL_SIGNAL_PERCENT_RANGE) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "controlSignalPercent must be between 0 and 100")
        }
        val saved = service.save(
            timestamp = request.timestamp,
            temperatureSetpoint = request.temperatureSetpoint,
            temperature = request.temperature,
            activeDevice = request.activeDevice,
            controlSignalPercent = request.controlSignalPercent
        )
        return SaveTempControlHistoryRecordResponse(saved.toDto())
    }

    @GetMapping("/latest")
    @Operation(summary = "Get the latest control history record", description = "Returns the record with the most recent timestamp.")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Latest record found"),
        ApiResponse(responseCode = "404", description = "There are no records", content = [Content()])
    )
    fun findLatest(): TempControlHistoryRecordDto {
        val record = service.findLatest()
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found")
        return record.toDto()
    }

    @GetMapping
    @Operation(
        summary = "Get control history records in a time range",
        description = "Returns records whose timestamp is strictly between `after` and `before`, " +
            "ordered by timestamp, oldest first."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Records in the range (possibly empty)"),
        ApiResponse(responseCode = "400", description = "Missing or malformed parameters", content = [Content()])
    )
    fun findAfterAndBeforeTimestamps(
        @Parameter(description = "Exclusive lower bound, ISO-8601 date-time", example = "2026-05-27T00:00:00Z")
        @RequestParam("after") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) after: Instant,
        @Parameter(description = "Exclusive upper bound, ISO-8601 date-time", example = "2026-05-28T00:00:00Z")
        @RequestParam("before") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) before: Instant
    ): List<TempControlHistoryRecordDto> =
        service.findAfterAndBeforeTimestamps(after, before).map { it.toDto() }

    private fun TempControlHistoryRecordEntity.toDto(): TempControlHistoryRecordDto = TempControlHistoryRecordDto(
        id = requireNotNull(id) { "Saved record id is null" },
        timestamp = timestamp,
        temperatureSetpoint = temperatureSetpoint,
        temperature = temperature,
        activeDevice = activeDevice,
        controlSignalPercent = controlSignalPercent
    )
}
