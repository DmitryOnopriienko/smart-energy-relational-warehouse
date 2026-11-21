package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model

/** Statistics of a parameter's values over [recordCount] matched records (at least one). */
data class TempControlStatistics(
    val lowest: Double,
    val highest: Double,
    val average: Double,
    val recordCount: Long
)
