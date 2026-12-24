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
package org.meshtastic.feature.node.radiocommand

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import org.meshtastic.core.model.radiocommand.RadioCommandCategory
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.radio_cat_automation
import org.meshtastic.core.resources.radio_cat_channels
import org.meshtastic.core.resources.radio_cat_firewall
import org.meshtastic.core.resources.radio_cat_hardware
import org.meshtastic.core.resources.radio_cat_hops
import org.meshtastic.core.resources.radio_cat_identity
import org.meshtastic.core.resources.radio_cat_meshcore
import org.meshtastic.core.resources.radio_cat_messaging
import org.meshtastic.core.resources.radio_cat_observe
import org.meshtastic.core.resources.radio_cat_radio
import org.meshtastic.core.resources.radio_cat_security
import org.meshtastic.core.resources.radio_cat_system
import org.meshtastic.core.resources.radio_cat_telemetry
import org.meshtastic.core.resources.radio_cat_vault
import org.meshtastic.core.resources.radio_cat_watchlist
import org.meshtastic.core.resources.radio_cat_z_board
import org.meshtastic.core.resources.radio_cat_z_clock
import org.meshtastic.core.resources.radio_cat_z_gps
import org.meshtastic.core.resources.radio_cat_z_identity
import org.meshtastic.core.resources.radio_cat_z_meshcore
import org.meshtastic.core.resources.radio_cat_z_meshtastic
import org.meshtastic.core.resources.radio_cat_z_radio
import org.meshtastic.core.resources.radio_cat_z_system
import org.meshtastic.core.resources.radio_cat_z_wifi
import org.meshtastic.core.resources.radio_param_action
import org.meshtastic.core.resources.radio_param_advert
import org.meshtastic.core.resources.radio_param_alias
import org.meshtastic.core.resources.radio_param_any
import org.meshtastic.core.resources.radio_param_args
import org.meshtastic.core.resources.radio_param_bandwidth
import org.meshtastic.core.resources.radio_param_bitrate
import org.meshtastic.core.resources.radio_param_bt
import org.meshtastic.core.resources.radio_param_bucket
import org.meshtastic.core.resources.radio_param_bw
import org.meshtastic.core.resources.radio_param_bytes
import org.meshtastic.core.resources.radio_param_channel
import org.meshtastic.core.resources.radio_param_command
import org.meshtastic.core.resources.radio_param_commands
import org.meshtastic.core.resources.radio_param_confirm
import org.meshtastic.core.resources.radio_param_coords
import org.meshtastic.core.resources.radio_param_count
import org.meshtastic.core.resources.radio_param_cr
import org.meshtastic.core.resources.radio_param_data
import org.meshtastic.core.resources.radio_param_days
import org.meshtastic.core.resources.radio_param_dbm
import org.meshtastic.core.resources.radio_param_deviation
import org.meshtastic.core.resources.radio_param_edge
import org.meshtastic.core.resources.radio_param_epoch
import org.meshtastic.core.resources.radio_param_file
import org.meshtastic.core.resources.radio_param_filter
import org.meshtastic.core.resources.radio_param_flag
import org.meshtastic.core.resources.radio_param_frames
import org.meshtastic.core.resources.radio_param_freq
import org.meshtastic.core.resources.radio_param_full
import org.meshtastic.core.resources.radio_param_hash
import org.meshtastic.core.resources.radio_param_hex
import org.meshtastic.core.resources.radio_param_hops
import org.meshtastic.core.resources.radio_param_hours
import org.meshtastic.core.resources.radio_param_id
import org.meshtastic.core.resources.radio_param_key
import org.meshtastic.core.resources.radio_param_length
import org.meshtastic.core.resources.radio_param_level
import org.meshtastic.core.resources.radio_param_limit
import org.meshtastic.core.resources.radio_param_list
import org.meshtastic.core.resources.radio_param_long
import org.meshtastic.core.resources.radio_param_mask
import org.meshtastic.core.resources.radio_param_max
import org.meshtastic.core.resources.radio_param_melody
import org.meshtastic.core.resources.radio_param_message
import org.meshtastic.core.resources.radio_param_metres
import org.meshtastic.core.resources.radio_param_millivolts
import org.meshtastic.core.resources.radio_param_minutes
import org.meshtastic.core.resources.radio_param_mode
import org.meshtastic.core.resources.radio_param_name
import org.meshtastic.core.resources.radio_param_node
import org.meshtastic.core.resources.radio_param_offset
import org.meshtastic.core.resources.radio_param_page
import org.meshtastic.core.resources.radio_param_parent
import org.meshtastic.core.resources.radio_param_pattern
import org.meshtastic.core.resources.radio_param_pin
import org.meshtastic.core.resources.radio_param_policy
import org.meshtastic.core.resources.radio_param_port
import org.meshtastic.core.resources.radio_param_preamble
import org.meshtastic.core.resources.radio_param_prefix
import org.meshtastic.core.resources.radio_param_preset
import org.meshtastic.core.resources.radio_param_psk
import org.meshtastic.core.resources.radio_param_region
import org.meshtastic.core.resources.radio_param_relay
import org.meshtastic.core.resources.radio_param_role
import org.meshtastic.core.resources.radio_param_rule
import org.meshtastic.core.resources.radio_param_search
import org.meshtastic.core.resources.radio_param_seconds
import org.meshtastic.core.resources.radio_param_section
import org.meshtastic.core.resources.radio_param_series
import org.meshtastic.core.resources.radio_param_setting
import org.meshtastic.core.resources.radio_param_sf
import org.meshtastic.core.resources.radio_param_sfs
import org.meshtastic.core.resources.radio_param_short
import org.meshtastic.core.resources.radio_param_slot
import org.meshtastic.core.resources.radio_param_ssid
import org.meshtastic.core.resources.radio_param_start
import org.meshtastic.core.resources.radio_param_state
import org.meshtastic.core.resources.radio_param_subsystem
import org.meshtastic.core.resources.radio_param_tag
import org.meshtastic.core.resources.radio_param_target
import org.meshtastic.core.resources.radio_param_text
import org.meshtastic.core.resources.radio_param_time
import org.meshtastic.core.resources.radio_param_tokens
import org.meshtastic.core.resources.radio_param_top
import org.meshtastic.core.resources.radio_param_topic
import org.meshtastic.core.resources.radio_param_unscoped
import org.meshtastic.core.resources.radio_param_url
import org.meshtastic.core.resources.radio_param_value
import org.meshtastic.core.resources.radio_param_volts
import org.meshtastic.core.resources.radio_param_when
import org.meshtastic.core.resources.radio_param_word
import org.meshtastic.core.ui.icon.Antenna
import org.meshtastic.core.ui.icon.BarChart
import org.meshtastic.core.ui.icon.CalendarMonth
import org.meshtastic.core.ui.icon.Channel
import org.meshtastic.core.ui.icon.Conversations
import org.meshtastic.core.ui.icon.Device
import org.meshtastic.core.ui.icon.History
import org.meshtastic.core.ui.icon.HopCount
import org.meshtastic.core.ui.icon.Lock
import org.meshtastic.core.ui.icon.Memory
import org.meshtastic.core.ui.icon.MeshHub
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.icon.Message
import org.meshtastic.core.ui.icon.Nodes
import org.meshtastic.core.ui.icon.Person
import org.meshtastic.core.ui.icon.Satellites
import org.meshtastic.core.ui.icon.SecurityShield
import org.meshtastic.core.ui.icon.Settings
import org.meshtastic.core.ui.icon.Storage
import org.meshtastic.core.ui.icon.Temperature
import org.meshtastic.core.ui.icon.Visibility
import org.meshtastic.core.ui.icon.Wifi

internal val RADIO_COMMAND_TITLES: Map<String, StringResource> =
    RADIO_COMMAND_TITLES_1 + RADIO_COMMAND_TITLES_2 + RADIO_COMMAND_TITLES_3 + RADIO_COMMAND_TITLES_4

internal val RadioCommandCategory.titleRes: StringResource
    get() =
        when (this) {
            RadioCommandCategory.FIREWALL -> Res.string.radio_cat_firewall
            RadioCommandCategory.HOPS -> Res.string.radio_cat_hops
            RadioCommandCategory.SECURITY -> Res.string.radio_cat_security
            RadioCommandCategory.RADIO -> Res.string.radio_cat_radio
            RadioCommandCategory.IDENTITY -> Res.string.radio_cat_identity
            RadioCommandCategory.OBSERVE -> Res.string.radio_cat_observe
            RadioCommandCategory.TELEMETRY -> Res.string.radio_cat_telemetry
            RadioCommandCategory.WATCHLIST -> Res.string.radio_cat_watchlist
            RadioCommandCategory.VAULT -> Res.string.radio_cat_vault
            RadioCommandCategory.CHANNELS -> Res.string.radio_cat_channels
            RadioCommandCategory.HARDWARE -> Res.string.radio_cat_hardware
            RadioCommandCategory.MESSAGING -> Res.string.radio_cat_messaging
            RadioCommandCategory.AUTOMATION -> Res.string.radio_cat_automation
            RadioCommandCategory.SYSTEM -> Res.string.radio_cat_system
            RadioCommandCategory.MESHCORE -> Res.string.radio_cat_meshcore
            RadioCommandCategory.Z_SYSTEM -> Res.string.radio_cat_z_system
            RadioCommandCategory.Z_CLOCK -> Res.string.radio_cat_z_clock
            RadioCommandCategory.Z_RADIO -> Res.string.radio_cat_z_radio
            RadioCommandCategory.Z_IDENTITY -> Res.string.radio_cat_z_identity
            RadioCommandCategory.Z_MESHCORE -> Res.string.radio_cat_z_meshcore
            RadioCommandCategory.Z_MESHTASTIC -> Res.string.radio_cat_z_meshtastic
            RadioCommandCategory.Z_GPS -> Res.string.radio_cat_z_gps
            RadioCommandCategory.Z_BOARD -> Res.string.radio_cat_z_board
            RadioCommandCategory.Z_WIFI -> Res.string.radio_cat_z_wifi
        }

internal val RadioCommandCategory.icon: ImageVector
    @Composable
    get() =
        when (this) {
            RadioCommandCategory.FIREWALL -> MeshtasticIcons.SecurityShield
            RadioCommandCategory.HOPS -> MeshtasticIcons.HopCount
            RadioCommandCategory.SECURITY -> MeshtasticIcons.Lock
            RadioCommandCategory.RADIO -> MeshtasticIcons.Antenna
            RadioCommandCategory.IDENTITY -> MeshtasticIcons.Nodes
            RadioCommandCategory.OBSERVE -> MeshtasticIcons.BarChart
            RadioCommandCategory.TELEMETRY -> MeshtasticIcons.Temperature
            RadioCommandCategory.WATCHLIST -> MeshtasticIcons.Visibility
            RadioCommandCategory.VAULT -> MeshtasticIcons.Storage
            RadioCommandCategory.CHANNELS -> MeshtasticIcons.Channel
            RadioCommandCategory.HARDWARE -> MeshtasticIcons.Memory
            RadioCommandCategory.MESSAGING -> MeshtasticIcons.Message
            RadioCommandCategory.AUTOMATION -> MeshtasticIcons.History
            RadioCommandCategory.SYSTEM -> MeshtasticIcons.Settings
            RadioCommandCategory.MESHCORE -> MeshtasticIcons.MeshHub
            RadioCommandCategory.Z_SYSTEM -> MeshtasticIcons.Settings
            RadioCommandCategory.Z_CLOCK -> MeshtasticIcons.CalendarMonth
            RadioCommandCategory.Z_RADIO -> MeshtasticIcons.Antenna
            RadioCommandCategory.Z_IDENTITY -> MeshtasticIcons.Person
            RadioCommandCategory.Z_MESHCORE -> MeshtasticIcons.MeshHub
            RadioCommandCategory.Z_MESHTASTIC -> MeshtasticIcons.Conversations
            RadioCommandCategory.Z_GPS -> MeshtasticIcons.Satellites
            RadioCommandCategory.Z_BOARD -> MeshtasticIcons.Device
            RadioCommandCategory.Z_WIFI -> MeshtasticIcons.Wifi
        }

/** The label of each argument, by its key in the command catalog. */
internal val RADIO_PARAM_LABELS: Map<String, StringResource> =
    mapOf(
        "tag" to Res.string.radio_param_tag,
        "mask" to Res.string.radio_param_mask,
        "section" to Res.string.radio_param_section,
        "minutes" to Res.string.radio_param_minutes,
        "frames" to Res.string.radio_param_frames,
        "hash" to Res.string.radio_param_hash,
        "rule" to Res.string.radio_param_rule,
        "relay" to Res.string.radio_param_relay,
        "slot" to Res.string.radio_param_slot,
        "pattern" to Res.string.radio_param_pattern,
        "bucket" to Res.string.radio_param_bucket,
        "max" to Res.string.radio_param_max,
        "start" to Res.string.radio_param_start,
        "limit" to Res.string.radio_param_limit,
        "channel" to Res.string.radio_param_channel,
        "port" to Res.string.radio_param_port,
        "state" to Res.string.radio_param_state,
        "list" to Res.string.radio_param_list,
        "data" to Res.string.radio_param_data,
        "name" to Res.string.radio_param_name,
        "key" to Res.string.radio_param_key,
        "sf" to Res.string.radio_param_sf,
        "bw" to Res.string.radio_param_bw,
        "cr" to Res.string.radio_param_cr,
        "freq" to Res.string.radio_param_freq,
        "preset" to Res.string.radio_param_preset,
        "bitrate" to Res.string.radio_param_bitrate,
        "deviation" to Res.string.radio_param_deviation,
        "bandwidth" to Res.string.radio_param_bandwidth,
        "preamble" to Res.string.radio_param_preamble,
        "bt" to Res.string.radio_param_bt,
        "length" to Res.string.radio_param_length,
        "word" to Res.string.radio_param_word,
        "dbm" to Res.string.radio_param_dbm,
        "mode" to Res.string.radio_param_mode,
        "role" to Res.string.radio_param_role,
        "sfs" to Res.string.radio_param_sfs,
        "long" to Res.string.radio_param_long,
        "short" to Res.string.radio_param_short,
        "search" to Res.string.radio_param_search,
        "node" to Res.string.radio_param_node,
        "url" to Res.string.radio_param_url,
        "seconds" to Res.string.radio_param_seconds,
        "count" to Res.string.radio_param_count,
        "filter" to Res.string.radio_param_filter,
        "top" to Res.string.radio_param_top,
        "text" to Res.string.radio_param_text,
        "value" to Res.string.radio_param_value,
        "series" to Res.string.radio_param_series,
        "time" to Res.string.radio_param_time,
        "days" to Res.string.radio_param_days,
        "subsystem" to Res.string.radio_param_subsystem,
        "confirm" to Res.string.radio_param_confirm,
        "psk" to Res.string.radio_param_psk,
        "coords" to Res.string.radio_param_coords,
        "ssid" to Res.string.radio_param_ssid,
        "pin" to Res.string.radio_param_pin,
        "level" to Res.string.radio_param_level,
        "volts" to Res.string.radio_param_volts,
        "edge" to Res.string.radio_param_edge,
        "action" to Res.string.radio_param_action,
        "args" to Res.string.radio_param_args,
        "message" to Res.string.radio_param_message,
        "command" to Res.string.radio_param_command,
        "flag" to Res.string.radio_param_flag,
        "melody" to Res.string.radio_param_melody,
        "alias" to Res.string.radio_param_alias,
        "commands" to Res.string.radio_param_commands,
        "when" to Res.string.radio_param_when,
        "id" to Res.string.radio_param_id,
        "topic" to Res.string.radio_param_topic,
        "epoch" to Res.string.radio_param_epoch,
        "file" to Res.string.radio_param_file,
        "full" to Res.string.radio_param_full,
        "target" to Res.string.radio_param_target,
        "prefix" to Res.string.radio_param_prefix,
        "hours" to Res.string.radio_param_hours,
        "hex" to Res.string.radio_param_hex,
        "bytes" to Res.string.radio_param_bytes,
        "any" to Res.string.radio_param_any,
        "unscoped" to Res.string.radio_param_unscoped,
        "advert" to Res.string.radio_param_advert,
        "offset" to Res.string.radio_param_offset,
        "setting" to Res.string.radio_param_setting,
        "region" to Res.string.radio_param_region,
        "parent" to Res.string.radio_param_parent,
        "tokens" to Res.string.radio_param_tokens,
        "hops" to Res.string.radio_param_hops,
        "page" to Res.string.radio_param_page,
        "metres" to Res.string.radio_param_metres,
        "policy" to Res.string.radio_param_policy,
        "millivolts" to Res.string.radio_param_millivolts,
    )
