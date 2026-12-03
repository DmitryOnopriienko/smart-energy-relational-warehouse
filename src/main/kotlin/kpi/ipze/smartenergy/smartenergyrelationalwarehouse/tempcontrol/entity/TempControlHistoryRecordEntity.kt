package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlDevice
import java.time.Instant

@Entity
@Table(name = "temp_control_history_record")
class TempControlHistoryRecordEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "timestamp", nullable = false)
    var timestamp: Instant = Instant.EPOCH,

    @Column(name = "temperature_setpoint", nullable = false)
    var temperatureSetpoint: Float = 0f,

    @Column(name = "temperature", nullable = false)
    var temperature: Float = 0f,

    /** `null` when no device is active. */
    @Enumerated(EnumType.STRING)
    @Column(name = "active_device", length = 30)
    var activeDevice: TempControlDevice? = null,

    @Column(name = "control_signal_percent", nullable = false)
    var controlSignalPercent: Float = 0f
)
