package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model

data class TempControlStatistics(
    val lowest: Double,
    val highest: Double,
    val average: Double,
    val recordCount: Long
)
