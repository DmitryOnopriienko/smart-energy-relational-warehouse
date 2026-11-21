package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletResponse
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.csv.TempControlCsv
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto.SaveTempControlSensorRecordRequest
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto.SaveTempControlSensorRecordResponse
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto.TempControlAverageValueDto
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto.TempControlSensorRecordDto
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.dto.TempControlStatisticsDto
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.entity.TempControlSensorRecordEntity
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlParameter
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model.TempControlAverageValue
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model.TempControlStatistics
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.service.TempControlService
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

@RestController
@RequestMapping("/api/temp-control/records")
@Tag(name = "Temperature control", description = "Records reported by temperature control sensors")
class TempControlController(
    private val service: TempControlService
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Save a sensor record", description = "Stores a single measurement reported by a sensor.")
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "Record saved"),
        ApiResponse(responseCode = "400", description = "Malformed request body", content = [Content()])
    )
    fun save(@RequestBody request: SaveTempControlSensorRecordRequest): SaveTempControlSensorRecordResponse {
        val saved = service.save(
            sensorId = request.sensorId,
            parameter = request.parameter,
            value = request.value,
            timestamp = request.timestamp
        )
        return SaveTempControlSensorRecordResponse(saved.toDto())
    }

    @GetMapping("/latest")
    @Operation(
        summary = "Get the latest record of a sensor",
        description = "Returns the record with the most recent timestamp for the given sensor, " +
            "optionally only among records of the given parameter."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Latest record found"),
        ApiResponse(responseCode = "400", description = "Missing or malformed parameters", content = [Content()]),
        ApiResponse(responseCode = "404", description = "The sensor has no matching records", content = [Content()])
    )
    fun findLatestBySensorId(
        @Parameter(description = "Sensor identifier", example = "1")
        @RequestParam sensorId: Int,
        @Parameter(description = "Measured parameter; if omitted, records of any parameter are considered")
        @RequestParam(required = false) parameter: TempControlParameter?
    ): TempControlSensorRecordDto {
        val record = service.findLatestBySensorId(sensorId, parameter)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found")
        return record.toDto()
    }

    @GetMapping("/latest/all")
    @Operation(
        summary = "Get the latest record of every sensor",
        description = "Returns one record per sensor: the one with the most recent timestamp, optionally only among " +
            "records of the given parameter. Records are ordered by sensor identifier."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Latest records (empty if there are no matching records)"),
        ApiResponse(responseCode = "400", description = "Malformed parameters", content = [Content()])
    )
    fun findLatestOfEachSensor(
        @Parameter(description = "Measured parameter; if omitted, records of any parameter are considered")
        @RequestParam(required = false) parameter: TempControlParameter?
    ): List<TempControlSensorRecordDto> =
        service.findLatestOfEachSensor(parameter).map { it.toDto() }

    @GetMapping
    @Operation(
        summary = "Get records in a time range",
        description = "Returns records whose timestamp is strictly between `after` and `before`, optionally only of " +
            "the given parameter and/or sensor. Records are ordered by timestamp, oldest first."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Records in the range (possibly empty)"),
        ApiResponse(responseCode = "400", description = "Missing or malformed parameters", content = [Content()])
    )
    fun findAfterAndBeforeTimestamps(
        @Parameter(description = "Exclusive lower bound, ISO-8601 date-time", example = "2026-05-27T00:00:00Z")
        @RequestParam("after") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) after: Instant,
        @Parameter(description = "Exclusive upper bound, ISO-8601 date-time", example = "2026-05-28T00:00:00Z")
        @RequestParam("before") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) before: Instant,
        @Parameter(description = "Measured parameter; if omitted, records of all parameters are returned")
        @RequestParam(required = false) parameter: TempControlParameter?,
        @Parameter(description = "Sensor identifier; if omitted, records of all sensors are returned", example = "1")
        @RequestParam(required = false) sensorId: Int?
    ): List<TempControlSensorRecordDto> =
        service.findAfterAndBeforeTimestamps(after, before, parameter, sensorId).map { it.toDto() }

    @GetMapping("/export", produces = [TempControlCsv.MEDIA_TYPE])
    @Operation(
        summary = "Export records in a time range to a CSV file",
        description = "Downloads records whose timestamp is strictly between `after` and `before`, optionally only of " +
            "the given parameter and/or sensor, as a UTF-8 CSV file in the import format " +
            "(`sensorId,parameter,value,timestamp`), oldest first. Records are streamed from the database, so the " +
            "export size does not affect memory use."
    )
    @ApiResponses(
        ApiResponse(
            responseCode = "200",
            description = "CSV file (only the header if no records match)",
            content = [Content(mediaType = TempControlCsv.MEDIA_TYPE, schema = Schema(type = "string"))]
        ),
        ApiResponse(responseCode = "400", description = "Missing or malformed parameters", content = [Content()])
    )
    fun exportCsv(
        @Parameter(description = "Exclusive lower bound, ISO-8601 date-time", example = "2026-05-27T00:00:00Z")
        @RequestParam("after") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) after: Instant,
        @Parameter(description = "Exclusive upper bound, ISO-8601 date-time", example = "2026-05-28T00:00:00Z")
        @RequestParam("before") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) before: Instant,
        @Parameter(description = "Measured parameter; if omitted, records of all parameters are exported")
        @RequestParam(required = false) parameter: TempControlParameter?,
        @Parameter(description = "Sensor identifier; if omitted, records of all sensors are exported", example = "1")
        @RequestParam(required = false) sensorId: Int?,
        response: HttpServletResponse
    ) {
        response.contentType = TempControlCsv.MEDIA_TYPE
        response.characterEncoding = Charsets.UTF_8.name()
        response.setHeader(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(EXPORT_FILE_NAME).build().toString()
        )
        TempControlCsv.write(response.writer) { write ->
            service.exportMeasurements(after, before, parameter, sensorId, write)
        }
    }

    @GetMapping("/highest")
    @Operation(
        summary = "Get the record with the highest value in a time range",
        description = "Returns the record with the highest value of the given parameter among records whose timestamp " +
            "is strictly between `after` and `before`, across all sensors or of a single sensor. " +
            "If several records share the highest value, the earliest one is returned."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Record with the highest value found"),
        ApiResponse(responseCode = "400", description = "Missing or malformed parameters", content = [Content()]),
        ApiResponse(responseCode = "404", description = "No records match the filters", content = [Content()])
    )
    fun findHighestValue(
        @Parameter(description = "Measured parameter")
        @RequestParam parameter: TempControlParameter,
        @Parameter(description = "Exclusive lower bound, ISO-8601 date-time", example = "2026-05-27T00:00:00Z")
        @RequestParam("after") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) after: Instant,
        @Parameter(description = "Exclusive upper bound, ISO-8601 date-time", example = "2026-05-28T00:00:00Z")
        @RequestParam("before") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) before: Instant,
        @Parameter(description = "Sensor identifier; if omitted, records of all sensors are considered", example = "1")
        @RequestParam(required = false) sensorId: Int?
    ): TempControlSensorRecordDto {
        val record = service.findHighestValue(parameter, after, before, sensorId)
            ?: throw noMatchingRecords()
        return record.toDto()
    }

    @GetMapping("/lowest")
    @Operation(
        summary = "Get the record with the lowest value in a time range",
        description = "Returns the record with the lowest value of the given parameter among records whose timestamp " +
            "is strictly between `after` and `before`, across all sensors or of a single sensor. " +
            "If several records share the lowest value, the earliest one is returned."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Record with the lowest value found"),
        ApiResponse(responseCode = "400", description = "Missing or malformed parameters", content = [Content()]),
        ApiResponse(responseCode = "404", description = "No records match the filters", content = [Content()])
    )
    fun findLowestValue(
        @Parameter(description = "Measured parameter")
        @RequestParam parameter: TempControlParameter,
        @Parameter(description = "Exclusive lower bound, ISO-8601 date-time", example = "2026-05-27T00:00:00Z")
        @RequestParam("after") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) after: Instant,
        @Parameter(description = "Exclusive upper bound, ISO-8601 date-time", example = "2026-05-28T00:00:00Z")
        @RequestParam("before") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) before: Instant,
        @Parameter(description = "Sensor identifier; if omitted, records of all sensors are considered", example = "1")
        @RequestParam(required = false) sensorId: Int?
    ): TempControlSensorRecordDto {
        val record = service.findLowestValue(parameter, after, before, sensorId)
            ?: throw noMatchingRecords()
        return record.toDto()
    }

    @GetMapping("/average")
    @Operation(
        summary = "Get the average value of a parameter in a time range",
        description = "Returns the arithmetic mean of the given parameter's values among records whose timestamp is " +
            "strictly between `after` and `before`, across all sensors or of a single sensor."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Average computed"),
        ApiResponse(responseCode = "400", description = "Missing or malformed parameters", content = [Content()]),
        ApiResponse(responseCode = "404", description = "No records match the filters", content = [Content()])
    )
    fun findAverageValue(
        @Parameter(description = "Measured parameter")
        @RequestParam parameter: TempControlParameter,
        @Parameter(description = "Exclusive lower bound, ISO-8601 date-time", example = "2026-05-27T00:00:00Z")
        @RequestParam("after") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) after: Instant,
        @Parameter(description = "Exclusive upper bound, ISO-8601 date-time", example = "2026-05-28T00:00:00Z")
        @RequestParam("before") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) before: Instant,
        @Parameter(description = "Sensor identifier; if omitted, records of all sensors are considered", example = "1")
        @RequestParam(required = false) sensorId: Int?
    ): TempControlAverageValueDto {
        val average = service.findAverageValue(parameter, after, before, sensorId)
            ?: throw noMatchingRecords()
        return average.toDto(parameter)
    }

    @GetMapping("/statistics")
    @Operation(
        summary = "Get statistics of a parameter in a time range",
        description = "Returns the lowest, highest and average value of the given parameter and the number of records " +
            "whose timestamp is strictly between `after` and `before`, across all sensors or of a single sensor."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Statistics computed"),
        ApiResponse(responseCode = "400", description = "Missing or malformed parameters", content = [Content()]),
        ApiResponse(responseCode = "404", description = "No records match the filters", content = [Content()])
    )
    fun findStatistics(
        @Parameter(description = "Measured parameter")
        @RequestParam parameter: TempControlParameter,
        @Parameter(description = "Exclusive lower bound, ISO-8601 date-time", example = "2026-05-27T00:00:00Z")
        @RequestParam("after") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) after: Instant,
        @Parameter(description = "Exclusive upper bound, ISO-8601 date-time", example = "2026-05-28T00:00:00Z")
        @RequestParam("before") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) before: Instant,
        @Parameter(description = "Sensor identifier; if omitted, records of all sensors are considered", example = "1")
        @RequestParam(required = false) sensorId: Int?
    ): TempControlStatisticsDto {
        val statistics = service.findStatistics(parameter, after, before, sensorId)
            ?: throw noMatchingRecords()
        return statistics.toDto(parameter)
    }

    private fun noMatchingRecords() = ResponseStatusException(HttpStatus.NOT_FOUND, "No records match the filters")

    private fun TempControlSensorRecordEntity.toDto(): TempControlSensorRecordDto = TempControlSensorRecordDto(
        id = requireNotNull(id) { "Saved record id is null" },
        sensorId = sensorId,
        parameter = parameter,
        value = value,
        timestamp = timestamp
    )

    private fun TempControlAverageValue.toDto(parameter: TempControlParameter) = TempControlAverageValueDto(
        parameter = parameter,
        unit = parameter.unit,
        average = average,
        recordCount = recordCount
    )

    private fun TempControlStatistics.toDto(parameter: TempControlParameter) = TempControlStatisticsDto(
        parameter = parameter,
        unit = parameter.unit,
        lowest = lowest,
        highest = highest,
        average = average,
        recordCount = recordCount
    )

    private companion object {
        const val EXPORT_FILE_NAME = "temp-control-records.csv"
    }
}
