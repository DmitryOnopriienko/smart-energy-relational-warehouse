package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.service

import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.entity.TempControlSensorRecordEntity
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlParameter
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model.TempControlAverageValue
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model.TempControlMeasurement
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model.TempControlStatistics
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.repository.TempControlSensorRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * Application logic of the temperature control module. Knows nothing about HTTP or DTOs:
 * "nothing found" is returned as `null` (or an empty list), and the controller decides how to report it.
 * Filtering and aggregation are delegated to the database, which uses its indexes and returns only the result.
 */
@Service
@Transactional(readOnly = true)
class TempControlService(
    private val repository: TempControlSensorRecordRepository
) {
    @Transactional
    fun save(
        sensorId: Int,
        parameter: TempControlParameter,
        value: Double,
        timestamp: Instant
    ): TempControlSensorRecordEntity = repository.save(
        TempControlSensorRecordEntity(
            sensorId = sensorId,
            parameter = parameter,
            value = value,
            timestamp = timestamp,
        )
    )

    /**
     * Passes the measurements in the range to [consumer] one by one, oldest first, streaming them from the database.
     */
    fun exportMeasurements(
        after: Instant,
        before: Instant,
        parameter: TempControlParameter?,
        sensorId: Int?,
        consumer: (TempControlMeasurement) -> Unit
    ) {
        repository.streamMeasurementsInRange(
            after = after,
            before = before,
            parameter = parameter,
            sensorId = sensorId,
        ).use { measurements -> measurements.forEach(consumer) }
    }

    fun findLatestBySensorId(sensorId: Int, parameter: TempControlParameter?): TempControlSensorRecordEntity? =
        repository.findLatestBySensorId(sensorId, parameter)

    fun findLatestOfEachSensor(parameter: TempControlParameter?): List<TempControlSensorRecordEntity> =
        repository.findLatestOfEachSensor(parameter?.name)

    fun findAfterAndBeforeTimestamps(
        after: Instant,
        before: Instant,
        parameter: TempControlParameter?,
        sensorId: Int?
    ): List<TempControlSensorRecordEntity> = repository.findAfterAndBeforeTimestamps(
        after = after,
        before = before,
        parameter = parameter,
        sensorId = sensorId,
    )

    fun findHighestValue(
        parameter: TempControlParameter,
        after: Instant,
        before: Instant,
        sensorId: Int?
    ): TempControlSensorRecordEntity? = repository.findHighestValueInRange(
        parameter = parameter,
        after = after,
        before = before,
        sensorId = sensorId,
    )

    fun findLowestValue(
        parameter: TempControlParameter,
        after: Instant,
        before: Instant,
        sensorId: Int?
    ): TempControlSensorRecordEntity? = repository.findLowestValueInRange(
        parameter = parameter,
        after = after,
        before = before,
        sensorId = sensorId,
    )

    fun findAverageValue(
        parameter: TempControlParameter,
        after: Instant,
        before: Instant,
        sensorId: Int?
    ): TempControlAverageValue? {
        val result = repository.findAverageValueInRange(
            parameter = parameter,
            after = after,
            before = before,
            sensorId = sensorId,
        )
        val average = result.average ?: return null
        return TempControlAverageValue(average = average, recordCount = result.recordCount)
    }

    fun findStatistics(
        parameter: TempControlParameter,
        after: Instant,
        before: Instant,
        sensorId: Int?
    ): TempControlStatistics? {
        val statistics = repository.findStatisticsInRange(
            parameter = parameter,
            after = after,
            before = before,
            sensorId = sensorId,
        )
        if (statistics.recordCount == 0L) return null
        return TempControlStatistics(
            lowest = checkNotNull(statistics.lowest),
            highest = checkNotNull(statistics.highest),
            average = checkNotNull(statistics.average),
            recordCount = statistics.recordCount
        )
    }
}
