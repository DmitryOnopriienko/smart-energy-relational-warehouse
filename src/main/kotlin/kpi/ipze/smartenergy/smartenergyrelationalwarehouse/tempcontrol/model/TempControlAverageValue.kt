package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model

/** Average of a parameter's values over [recordCount] matched records (at least one). */
data class TempControlAverageValue(
    val average: Double,
    val recordCount: Long
)
