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
package org.meshtastic.feature.node.jencore.admin

import org.meshtastic.core.model.MeshCoreTelemetry
import org.meshtastic.core.model.RepeaterSample
import org.meshtastic.core.model.toSample

/** The readings this session got that [before] did not have yet: a new status or a new telemetry answer. */
internal fun RepeaterSession.newSamples(before: RepeaterSession?): List<RepeaterSample> {
    val statusSample = status?.takeIf { statusAt != before?.statusAt }?.toSample(statusAt ?: 0L)
    val telemetry = guest[GuestQuery.TELEMETRY]
    val telemetrySample =
        telemetry
            ?.takeIf { it.at != null && it.at != before?.guest?.get(GuestQuery.TELEMETRY)?.at }
            ?.let { answer -> answer.data?.let { MeshCoreTelemetry.read(it).toSample(answer.at ?: 0L) } }
    return listOfNotNull(statusSample, telemetrySample)
}
