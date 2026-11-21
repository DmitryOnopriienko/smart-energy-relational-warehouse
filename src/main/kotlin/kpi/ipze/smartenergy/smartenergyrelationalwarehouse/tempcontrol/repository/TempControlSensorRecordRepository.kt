package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.repository

import jakarta.persistence.QueryHint
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.entity.TempControlSensorRecordEntity
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlParameter
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model.TempControlMeasurement
import org.hibernate.jpa.HibernateHints
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.jpa.repository.QueryHints
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.stream.Stream

/**
 * Nullable query parameters are optional filters: `null` means "do not filter by this column".
 * Time range bounds (`after`, `before`) are exclusive.
 */
interface TempControlSensorRecordRepository : JpaRepository<TempControlSensorRecordEntity, Long> {
    /**
     * Streams measurements in the range, oldest first. Must be consumed inside a transaction and closed afterwards.
     * Rows are fetched from PostgreSQL in portions of the fetch size and mapped to unmanaged objects, so memory use
     * does not depend on the number of exported records.
     */
    @QueryHints(QueryHint(name = HibernateHints.HINT_FETCH_SIZE, value = "1000"))
    @Query(
        """
        SELECT NEW kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model.TempControlMeasurement(
            r.sensorId, r.parameter, r.value, r.timestamp
        )
        FROM TempControlSensorRecordEntity r
        WHERE r.timestamp > :after AND r.timestamp < :before
          AND (:parameter IS NULL OR r.parameter = :parameter)
          AND (:sensorId IS NULL OR r.sensorId = :sensorId)
        ORDER BY r.timestamp, r.id
        """
    )
    fun streamMeasurementsInRange(
        @Param("after") after: Instant,
        @Param("before") before: Instant,
        @Param("parameter") parameter: TempControlParameter?,
        @Param("sensorId") sensorId: Int?
    ): Stream<TempControlMeasurement>

    @Query(
        """
        SELECT r
        FROM TempControlSensorRecordEntity r
        WHERE r.sensorId = :sensorId
          AND (:parameter IS NULL OR r.parameter = :parameter)
        ORDER BY r.timestamp DESC, r.id DESC
        LIMIT 1
        """
    )
    fun findLatestBySensorId(
        @Param("sensorId") sensorId: Int,
        @Param("parameter") parameter: TempControlParameter?
    ): TempControlSensorRecordEntity?

    fun findTopBySensorIdOrderByTimestampDesc(sensorId: Int): TempControlSensorRecordEntity?

    /**
     * Latest record of every sensor, ordered by sensor ID; ties on timestamp are resolved in favour of the newest record.
     * [parameter] is the enum constant name, as the native query compares the stored string.
     */
    @Query(
        value = """
        SELECT DISTINCT ON (sensor_id) *
        FROM temp_control_sensor_record
        WHERE :parameter IS NULL OR parameter = :parameter
        ORDER BY sensor_id, timestamp DESC, id DESC
        """,
        nativeQuery = true
    )
    fun findLatestOfEachSensor(@Param("parameter") parameter: String?): List<TempControlSensorRecordEntity>

    @Query(
        """
        SELECT r
        FROM TempControlSensorRecordEntity r
        WHERE r.timestamp > :after AND r.timestamp < :before
          AND (:parameter IS NULL OR r.parameter = :parameter)
          AND (:sensorId IS NULL OR r.sensorId = :sensorId)
        ORDER BY r.timestamp, r.id
        """
    )
    fun findAfterAndBeforeTimestamps(
        @Param("after") after: Instant,
        @Param("before") before: Instant,
        @Param("parameter") parameter: TempControlParameter?,
        @Param("sensorId") sensorId: Int?
    ): List<TempControlSensorRecordEntity>

    /** Record with the highest value; ties are resolved in favour of the earliest record. */
    @Query(
        """
        SELECT r
        FROM TempControlSensorRecordEntity r
        WHERE r.parameter = :parameter
          AND r.timestamp > :after AND r.timestamp < :before
          AND (:sensorId IS NULL OR r.sensorId = :sensorId)
        ORDER BY r.value DESC, r.timestamp, r.id
        LIMIT 1
        """
    )
    fun findHighestValueInRange(
        @Param("parameter") parameter: TempControlParameter,
        @Param("after") after: Instant,
        @Param("before") before: Instant,
        @Param("sensorId") sensorId: Int?
    ): TempControlSensorRecordEntity?

    /** Record with the lowest value; ties are resolved in favour of the earliest record. */
    @Query(
        """
        SELECT r
        FROM TempControlSensorRecordEntity r
        WHERE r.parameter = :parameter
          AND r.timestamp > :after AND r.timestamp < :before
          AND (:sensorId IS NULL OR r.sensorId = :sensorId)
        ORDER BY r.value, r.timestamp, r.id
        LIMIT 1
        """
    )
    fun findLowestValueInRange(
        @Param("parameter") parameter: TempControlParameter,
        @Param("after") after: Instant,
        @Param("before") before: Instant,
        @Param("sensorId") sensorId: Int?
    ): TempControlSensorRecordEntity?

    @Query(
        """
        SELECT AVG(r.value) AS average, COUNT(r) AS recordCount
        FROM TempControlSensorRecordEntity r
        WHERE r.parameter = :parameter
          AND r.timestamp > :after AND r.timestamp < :before
          AND (:sensorId IS NULL OR r.sensorId = :sensorId)
        """
    )
    fun findAverageValueInRange(
        @Param("parameter") parameter: TempControlParameter,
        @Param("after") after: Instant,
        @Param("before") before: Instant,
        @Param("sensorId") sensorId: Int?
    ): AverageValueProjection

    @Query(
        """
        SELECT MIN(r.value) AS lowest, MAX(r.value) AS highest, AVG(r.value) AS average, COUNT(r) AS recordCount
        FROM TempControlSensorRecordEntity r
        WHERE r.parameter = :parameter
          AND r.timestamp > :after AND r.timestamp < :before
          AND (:sensorId IS NULL OR r.sensorId = :sensorId)
        """
    )
    fun findStatisticsInRange(
        @Param("parameter") parameter: TempControlParameter,
        @Param("after") after: Instant,
        @Param("before") before: Instant,
        @Param("sensorId") sensorId: Int?
    ): ValueStatisticsProjection
}

/** Aggregate over the matched records; [average] is `null` when [recordCount] is 0. */
interface AverageValueProjection {
    val average: Double?
    val recordCount: Long
}

/** Aggregates over the matched records; the values are `null` when [recordCount] is 0. */
interface ValueStatisticsProjection {
    val lowest: Double?
    val highest: Double?
    val average: Double?
    val recordCount: Long
}
