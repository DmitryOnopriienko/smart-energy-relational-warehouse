package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Device that performs temperature control: HEAT_PUMP is a heat pump, AIR_CONDITIONER is an air conditioner.")
enum class TempControlDevice {
    HEAT_PUMP,
    AIR_CONDITIONER
}
