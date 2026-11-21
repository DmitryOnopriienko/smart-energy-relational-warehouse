package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model

import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlParameter
import java.time.Instant

/** A single measurement of a sensor; [sensorId], [parameter] and [timestamp] identify it. */
data class TempControlMeasurement(
    val sensorId: Int,
    val parameter: TempControlParameter,
    val value: Double,
    val timestamp: Instant
)
