package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.csv

import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.enums.TempControlParameter.TEMPERATURE
import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model.TempControlMeasurement
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

class TempControlCsvTest {

    private fun write(measurements: List<TempControlMeasurement>): String {
        val csv = StringBuilder()
        TempControlCsv.write(csv) { write -> measurements.forEach(write) }
        return csv.toString()
    }

    @Test
    fun `writes the header and one line per measurement`() {
        val csv = write(
            listOf(
                TempControlMeasurement(1, TEMPERATURE, 21.5, Instant.parse("2026-05-27T12:00:00Z")),
                TempControlMeasurement(2, TEMPERATURE, -3.0, Instant.parse("2026-05-27T12:00:00.123Z"))
            )
        )
        assertEquals(
            "sensorId,parameter,value,timestamp\r\n" +
                "1,TEMPERATURE,21.5,2026-05-27T12:00:00Z\r\n" +
                "2,TEMPERATURE,-3.0,2026-05-27T12:00:00.123Z\r\n",
            csv
        )
    }

    @Test
    fun `writes small and large values without scientific notation`() {
        val csv = write(
            listOf(
                TempControlMeasurement(1, TEMPERATURE, 0.0001, Instant.parse("2026-05-27T12:00:00Z")),
                TempControlMeasurement(1, TEMPERATURE, 12345678.9, Instant.parse("2026-05-27T12:00:00Z"))
            )
        )
        assertEquals(listOf("0.00010", "12345678.9"), csv.lines().drop(1).filter { it.isNotEmpty() }.map { it.split(",")[2] })
    }

    @Test
    fun `writes only the header when there are no measurements`() {
        assertEquals("sensorId,parameter,value,timestamp\r\n", write(emptyList()))
    }
}
