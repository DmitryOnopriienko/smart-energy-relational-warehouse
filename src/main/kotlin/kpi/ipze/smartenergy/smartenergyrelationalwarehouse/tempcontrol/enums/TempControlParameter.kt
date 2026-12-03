package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums

import io.swagger.v3.oas.annotations.media.Schema

@Schema(
    description = "Parameter measured by a temperature control sensor. " +
        "TEMPERATURE is in °C, HUMIDITY is relative humidity in %, CO2_CONCENTRATION is in ppm."
)
enum class TempControlParameter(val unit: String) {
    TEMPERATURE("°C"),
    HUMIDITY("%"),
    CO2_CONCENTRATION("ppm")
}
