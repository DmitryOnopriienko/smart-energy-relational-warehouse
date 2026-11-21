package kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.csv

import kpi.ipze.smartenergy.smartenergyrelationalwarehouse.tempcontrol.model.TempControlMeasurement

/**
 * CSV representation of exported measurements (RFC 4180: comma-separated, CRLF line endings, UTF-8):
 * ```
 * sensorId,parameter,value,timestamp
 * 1,TEMPERATURE,21.5,2026-05-27T12:00:00Z
 * ```
 * The fields are integers, enum constant names, plain decimal numbers and ISO-8601 timestamps, which never contain
 * commas, quotes or line breaks, so none of them needs quoting.
 */
object TempControlCsv {
    const val MEDIA_TYPE = "text/csv"

    private const val LINE_SEPARATOR = "\r\n"
    private val HEADER = listOf("sensorId", "parameter", "value", "timestamp")

    /** Writes the header, then one line per measurement passed to the callback that [produce] receives. */
    fun write(output: Appendable, produce: (write: (TempControlMeasurement) -> Unit) -> Unit) {
        output.appendRecord(HEADER)
        produce { measurement ->
            output.appendRecord(
                listOf(
                    measurement.sensorId,
                    measurement.parameter.name,
                    measurement.value.toBigDecimal().toPlainString(),
                    measurement.timestamp
                )
            )
        }
    }

    private fun Appendable.appendRecord(fields: List<Any>) {
        append(fields.joinToString(",")).append(LINE_SEPARATOR)
    }
}
