package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.service

import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.entity.TempControlHistoryRecordEntity
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlDevice
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.repository.TempControlHistoryRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
@Transactional(readOnly = true)
class TempControlHistoryService(
    private val repository: TempControlHistoryRecordRepository
) {
    @Transactional
    fun save(
        timestamp: Instant,
        temperatureSetpoint: Float,
        temperature: Float,
        activeDevice: TempControlDevice?,
        controlSignalPercent: Float
    ): TempControlHistoryRecordEntity {
        require(controlSignalPercent in CONTROL_SIGNAL_PERCENT_RANGE) {
            "controlSignalPercent must be between 0 and 100, but was $controlSignalPercent"
        }
        return repository.save(
            TempControlHistoryRecordEntity(
                timestamp = timestamp,
                temperatureSetpoint = temperatureSetpoint,
                temperature = temperature,
                activeDevice = activeDevice,
                controlSignalPercent = controlSignalPercent,
            )
        )
    }

    fun findLatest(): TempControlHistoryRecordEntity? = repository.findLatest()

    fun findAfterAndBeforeTimestamps(after: Instant, before: Instant): List<TempControlHistoryRecordEntity> =
        repository.findAfterAndBeforeTimestamps(after = after, before = before)

    companion object {
        val CONTROL_SIGNAL_PERCENT_RANGE = 0f..100f
    }
}
