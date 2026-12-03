package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.repository

import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.entity.TempControlHistoryRecordEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

/** Time range bounds (`after`, `before`) are exclusive. */
interface TempControlHistoryRecordRepository : JpaRepository<TempControlHistoryRecordEntity, Long> {
    @Query(
        """
        SELECT r
        FROM TempControlHistoryRecordEntity r
        ORDER BY r.timestamp DESC, r.id DESC
        LIMIT 1
        """
    )
    fun findLatest(): TempControlHistoryRecordEntity?

    @Query(
        """
        SELECT r
        FROM TempControlHistoryRecordEntity r
        WHERE r.timestamp > :after AND r.timestamp < :before
        ORDER BY r.timestamp, r.id
        """
    )
    fun findAfterAndBeforeTimestamps(
        @Param("after") after: Instant,
        @Param("before") before: Instant
    ): List<TempControlHistoryRecordEntity>
}
