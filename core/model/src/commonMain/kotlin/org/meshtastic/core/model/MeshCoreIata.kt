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

import org.meshtastic.core.common.util.latLongToMeter

/** An airport whose three-letter code names an observer region. */
private data class Airport(val code: String, val latitude: Double, val longitude: Double)

/** Catalunya first, then the rest of Spain and Perpignan for the French side of the border. */
private val AIRPORTS =
    listOf(
        Airport("BCN", 41.297, 2.083),
        Airport("GRO", 41.901, 2.761),
        Airport("REU", 41.147, 1.167),
        Airport("ILD", 41.728, 0.535),
        Airport("PGF", 42.740, 2.871),
        Airport("CDT", 40.214, 0.073),
        Airport("VLC", 39.489, -0.482),
        Airport("ALC", 38.282, -0.558),
        Airport("RMU", 37.803, -1.125),
        Airport("PMI", 39.552, 2.739),
        Airport("MAH", 39.863, 4.219),
        Airport("IBZ", 38.873, 1.373),
        Airport("ZAZ", 41.666, -1.042),
        Airport("HSK", 42.076, -0.317),
        Airport("PNA", 42.770, -1.646),
        Airport("EAS", 43.357, -1.791),
        Airport("BIO", 43.301, -2.911),
        Airport("VIT", 42.883, -2.724),
        Airport("RJL", 42.461, -2.322),
        Airport("SDR", 43.427, -3.820),
        Airport("OVD", 43.564, -6.035),
        Airport("LCG", 43.302, -8.377),
        Airport("SCQ", 42.896, -8.415),
        Airport("VGO", 42.232, -8.627),
        Airport("LEN", 42.589, -5.656),
        Airport("RGS", 42.358, -3.621),
        Airport("VLL", 41.706, -4.852),
        Airport("SLM", 40.952, -5.502),
        Airport("MAD", 40.472, -3.561),
        Airport("ABC", 38.949, -1.864),
        Airport("BJZ", 38.891, -6.821),
        Airport("ODB", 37.842, -4.849),
        Airport("SVQ", 37.418, -5.893),
        Airport("XRY", 36.745, -6.060),
        Airport("AGP", 36.675, -4.499),
        Airport("GRX", 37.189, -3.777),
        Airport("LEI", 36.844, -2.370),
        Airport("JCU", 35.892, -5.306),
        Airport("MLN", 35.280, -2.956),
        Airport("LPA", 27.932, -15.387),
        Airport("TFN", 28.483, -16.342),
        Airport("TFS", 28.045, -16.572),
        Airport("ACE", 28.946, -13.605),
        Airport("FUE", 28.453, -13.864),
        Airport("SPC", 28.626, -17.756),
        Airport("VDE", 27.815, -17.887),
        Airport("GMZ", 28.030, -17.215),
    )

/** Farther than this from every airport in the list, a code would name the wrong region. */
private const val MAX_DISTANCE_METERS = 300_000.0

/** The code of the nearest airport, or null without a position or far from all of them. */
fun nearestIata(latitude: Double, longitude: Double): String? {
    // Radios without a fix report 0, 0.
    if (latitude == 0.0 && longitude == 0.0) return null
    return AIRPORTS.map { it.code to latLongToMeter(latitude, longitude, it.latitude, it.longitude) }
        .minByOrNull { it.second }
        ?.takeIf { it.second <= MAX_DISTANCE_METERS }
        ?.first
}
