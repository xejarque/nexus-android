/*
 * Copyright (c) 2026 Jentastic contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package org.meshtastic.core.model

/** A reading of a repeater that is worth plotting over time. */
enum class RepeaterMetric {
    BATTERY_VOLTS,
    NOISE_FLOOR,
    LAST_RSSI,
    LAST_SNR,
    TX_QUEUE,
    TEMPERATURE,
    HUMIDITY,
}

/** The readings of one answer of a repeater, taken at [time] (phone time, epoch millis). */
data class RepeaterSample(val time: Long, val values: Map<RepeaterMetric, Float>)

/** Stores samples as one line each: time;METRIC=value;… */
object RepeaterHistory {
    /** Samples kept per repeater; the oldest go first. */
    const val MAX_SAMPLES = 200

    fun encode(samples: List<RepeaterSample>): String = samples.joinToString("\n") { sample ->
        (listOf(sample.time.toString()) + sample.values.map { "${it.key.name}=${it.value}" }).joinToString(";")
    }

    /** Reads what [encode] wrote; lines and values that cannot be read are skipped. */
    fun decode(text: String): List<RepeaterSample> = text.lines().mapNotNull { line ->
        val fields = line.split(";")
        val time = fields.first().toLongOrNull() ?: return@mapNotNull null
        val values =
            fields
                .drop(1)
                .mapNotNull { field ->
                    val metric = RepeaterMetric.entries.firstOrNull { it.name == field.substringBefore("=") }
                    val value = field.substringAfter("=").toFloatOrNull()
                    if (metric != null && value != null) metric to value else null
                }
                .toMap()
        RepeaterSample(time, values)
    }

    /** [history] with [sample] added, cut to [MAX_SAMPLES]. An empty sample adds nothing. */
    fun adding(history: List<RepeaterSample>, sample: RepeaterSample): List<RepeaterSample> =
        if (sample.values.isEmpty()) history else (history + sample).takeLast(MAX_SAMPLES)
}

private const val MILLIVOLTS_PER_VOLT = 1000f

fun MeshCoreRepeaterStatus.toSample(time: Long): RepeaterSample = RepeaterSample(
    time,
    mapOf(
        RepeaterMetric.BATTERY_VOLTS to batteryMillivolts / MILLIVOLTS_PER_VOLT,
        RepeaterMetric.NOISE_FLOOR to noiseFloor.toFloat(),
        RepeaterMetric.LAST_RSSI to lastRssi.toFloat(),
        RepeaterMetric.LAST_SNR to lastSnr,
        RepeaterMetric.TX_QUEUE to txQueueLength.toFloat(),
    ),
)

/** The first temperature and humidity of a telemetry answer, if it has any. */
fun MeshCoreTelemetry.toSample(time: Long): RepeaterSample = RepeaterSample(
    time,
    listOf(LppKind.TEMPERATURE to RepeaterMetric.TEMPERATURE, LppKind.HUMIDITY to RepeaterMetric.HUMIDITY)
        .mapNotNull { (kind, metric) ->
            readings.firstOrNull { it.kind == kind }?.let { metric to it.value.toFloat() }
        }
        .toMap(),
)
