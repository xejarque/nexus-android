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

import org.jetbrains.compose.resources.StringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.radio_cmd_zc_adc
import org.meshtastic.core.resources.radio_cmd_zc_adc_full
import org.meshtastic.core.resources.radio_cmd_zc_adc_get
import org.meshtastic.core.resources.radio_cmd_zc_adc_target
import org.meshtastic.core.resources.radio_cmd_zc_advert
import org.meshtastic.core.resources.radio_cmd_zc_advert_loc
import org.meshtastic.core.resources.radio_cmd_zc_advert_zero
import org.meshtastic.core.resources.radio_cmd_zc_af
import org.meshtastic.core.resources.radio_cmd_zc_agc
import org.meshtastic.core.resources.radio_cmd_zc_autoshutdown
import org.meshtastic.core.resources.radio_cmd_zc_batteryalert
import org.meshtastic.core.resources.radio_cmd_zc_ble_name
import org.meshtastic.core.resources.radio_cmd_zc_board
import org.meshtastic.core.resources.radio_cmd_zc_bootloader
import org.meshtastic.core.resources.radio_cmd_zc_buzzer
import org.meshtastic.core.resources.radio_cmd_zc_cad_auto
import org.meshtastic.core.resources.radio_cmd_zc_cad_busycap
import org.meshtastic.core.resources.radio_cmd_zc_cad_ceiling
import org.meshtastic.core.resources.radio_cmd_zc_cad_get
import org.meshtastic.core.resources.radio_cmd_zc_cad_offset
import org.meshtastic.core.resources.radio_cmd_zc_cad_reset
import org.meshtastic.core.resources.radio_cmd_zc_cad_stats
import org.meshtastic.core.resources.radio_cmd_zc_clear_stats
import org.meshtastic.core.resources.radio_cmd_zc_clkreboot
import org.meshtastic.core.resources.radio_cmd_zc_clock
import org.meshtastic.core.resources.radio_cmd_zc_dc_restarts
import org.meshtastic.core.resources.radio_cmd_zc_dfu
import org.meshtastic.core.resources.radio_cmd_zc_direct_txdelay
import org.meshtastic.core.resources.radio_cmd_zc_display_rotate
import org.meshtastic.core.resources.radio_cmd_zc_dutycycle
import org.meshtastic.core.resources.radio_cmd_zc_erase
import org.meshtastic.core.resources.radio_cmd_zc_extra_sf
import org.meshtastic.core.resources.radio_cmd_zc_femgain
import org.meshtastic.core.resources.radio_cmd_zc_freq
import org.meshtastic.core.resources.radio_cmd_zc_freqerr
import org.meshtastic.core.resources.radio_cmd_zc_gps
import org.meshtastic.core.resources.radio_cmd_zc_gps_advert
import org.meshtastic.core.resources.radio_cmd_zc_gps_diag
import org.meshtastic.core.resources.radio_cmd_zc_gps_diag_set
import org.meshtastic.core.resources.radio_cmd_zc_gps_duty
import org.meshtastic.core.resources.radio_cmd_zc_gps_fence
import org.meshtastic.core.resources.radio_cmd_zc_gps_firstfix
import org.meshtastic.core.resources.radio_cmd_zc_gps_fix
import org.meshtastic.core.resources.radio_cmd_zc_gps_get
import org.meshtastic.core.resources.radio_cmd_zc_gps_guard
import org.meshtastic.core.resources.radio_cmd_zc_gps_off
import org.meshtastic.core.resources.radio_cmd_zc_gps_on
import org.meshtastic.core.resources.radio_cmd_zc_gps_once
import org.meshtastic.core.resources.radio_cmd_zc_gps_period
import org.meshtastic.core.resources.radio_cmd_zc_gps_ref
import org.meshtastic.core.resources.radio_cmd_zc_gps_setloc
import org.meshtastic.core.resources.radio_cmd_zc_gps_standby
import org.meshtastic.core.resources.radio_cmd_zc_gps_stats
import org.meshtastic.core.resources.radio_cmd_zc_gps_sync
import org.meshtastic.core.resources.radio_cmd_zc_help
import org.meshtastic.core.resources.radio_cmd_zc_info
import org.meshtastic.core.resources.radio_cmd_zc_input_rotate
import org.meshtastic.core.resources.radio_cmd_zc_lat
import org.meshtastic.core.resources.radio_cmd_zc_lbt_cadsym
import org.meshtastic.core.resources.radio_cmd_zc_lbt_stats
import org.meshtastic.core.resources.radio_cmd_zc_leds
import org.meshtastic.core.resources.radio_cmd_zc_leds_bright
import org.meshtastic.core.resources.radio_cmd_zc_leds_hb
import org.meshtastic.core.resources.radio_cmd_zc_leds_radio
import org.meshtastic.core.resources.radio_cmd_zc_lon
import org.meshtastic.core.resources.radio_cmd_zc_mc_neighbors
import org.meshtastic.core.resources.radio_cmd_zc_mc_ping
import org.meshtastic.core.resources.radio_cmd_zc_mc_ping_enabled
import org.meshtastic.core.resources.radio_cmd_zc_mc_ping_on
import org.meshtastic.core.resources.radio_cmd_zc_mc_ping_trigger
import org.meshtastic.core.resources.radio_cmd_zc_mem
import org.meshtastic.core.resources.radio_cmd_zc_meshtimesync
import org.meshtastic.core.resources.radio_cmd_zc_meshtimesync_get
import org.meshtastic.core.resources.radio_cmd_zc_mt_channel
import org.meshtastic.core.resources.radio_cmd_zc_mt_channel_add
import org.meshtastic.core.resources.radio_cmd_zc_mt_channel_remove
import org.meshtastic.core.resources.radio_cmd_zc_mt_enable
import org.meshtastic.core.resources.radio_cmd_zc_mt_hops
import org.meshtastic.core.resources.radio_cmd_zc_mt_neighbors
import org.meshtastic.core.resources.radio_cmd_zc_mt_nodeinfo
import org.meshtastic.core.resources.radio_cmd_zc_mt_nodeinfo_interval
import org.meshtastic.core.resources.radio_cmd_zc_mt_opaque
import org.meshtastic.core.resources.radio_cmd_zc_mt_ping
import org.meshtastic.core.resources.radio_cmd_zc_mt_ping_on
import org.meshtastic.core.resources.radio_cmd_zc_mt_ping_status
import org.meshtastic.core.resources.radio_cmd_zc_mt_ping_trigger
import org.meshtastic.core.resources.radio_cmd_zc_mt_relay
import org.meshtastic.core.resources.radio_cmd_zc_mt_role
import org.meshtastic.core.resources.radio_cmd_zc_mt_stats
import org.meshtastic.core.resources.radio_cmd_zc_mt_trace
import org.meshtastic.core.resources.radio_cmd_zc_mt_zerohop
import org.meshtastic.core.resources.radio_cmd_zc_mt_zerohop_add
import org.meshtastic.core.resources.radio_cmd_zc_mt_zerohop_clear
import org.meshtastic.core.resources.radio_cmd_zc_mt_zerohop_remove
import org.meshtastic.core.resources.radio_cmd_zc_multi_acks
import org.meshtastic.core.resources.radio_cmd_zc_name
import org.meshtastic.core.resources.radio_cmd_zc_ota
import org.meshtastic.core.resources.radio_cmd_zc_ota_stop
import org.meshtastic.core.resources.radio_cmd_zc_path_hash
import org.meshtastic.core.resources.radio_cmd_zc_ping_direct
import org.meshtastic.core.resources.radio_cmd_zc_ping_remote
import org.meshtastic.core.resources.radio_cmd_zc_ping_rssi
import org.meshtastic.core.resources.radio_cmd_zc_ping_snr
import org.meshtastic.core.resources.radio_cmd_zc_pm
import org.meshtastic.core.resources.radio_cmd_zc_power
import org.meshtastic.core.resources.radio_cmd_zc_poweroff
import org.meshtastic.core.resources.radio_cmd_zc_powersaving
import org.meshtastic.core.resources.radio_cmd_zc_probe
import org.meshtastic.core.resources.radio_cmd_zc_prv_key
import org.meshtastic.core.resources.radio_cmd_zc_prv_key_set
import org.meshtastic.core.resources.radio_cmd_zc_public_key
import org.meshtastic.core.resources.radio_cmd_zc_pwr_boot
import org.meshtastic.core.resources.radio_cmd_zc_pwr_bootmv
import org.meshtastic.core.resources.radio_cmd_zc_pwr_source
import org.meshtastic.core.resources.radio_cmd_zc_pwr_support
import org.meshtastic.core.resources.radio_cmd_zc_radio
import org.meshtastic.core.resources.radio_cmd_zc_reboot
import org.meshtastic.core.resources.radio_cmd_zc_repeat
import org.meshtastic.core.resources.radio_cmd_zc_role
import org.meshtastic.core.resources.radio_cmd_zc_rxdelay
import org.meshtastic.core.resources.radio_cmd_zc_rxduty
import org.meshtastic.core.resources.radio_cmd_zc_rxgain
import org.meshtastic.core.resources.radio_cmd_zc_sensor_get
import org.meshtastic.core.resources.radio_cmd_zc_sensor_list
import org.meshtastic.core.resources.radio_cmd_zc_sensor_set
import org.meshtastic.core.resources.radio_cmd_zc_shutdown
import org.meshtastic.core.resources.radio_cmd_zc_stats
import org.meshtastic.core.resources.radio_cmd_zc_stats_core
import org.meshtastic.core.resources.radio_cmd_zc_stats_packets
import org.meshtastic.core.resources.radio_cmd_zc_stats_radio
import org.meshtastic.core.resources.radio_cmd_zc_time
import org.meshtastic.core.resources.radio_cmd_zc_tx
import org.meshtastic.core.resources.radio_cmd_zc_tx_stalls
import org.meshtastic.core.resources.radio_cmd_zc_txdelay
import org.meshtastic.core.resources.radio_cmd_zc_txdelay_get
import org.meshtastic.core.resources.radio_cmd_zc_tz
import org.meshtastic.core.resources.radio_cmd_zc_vcontact
import org.meshtastic.core.resources.radio_cmd_zc_ver
import org.meshtastic.core.resources.radio_cmd_zc_wakes
import org.meshtastic.core.resources.radio_cmd_zc_wifi_clear
import org.meshtastic.core.resources.radio_cmd_zc_wifi_enabled
import org.meshtastic.core.resources.radio_cmd_zc_wifi_ip
import org.meshtastic.core.resources.radio_cmd_zc_wifi_pwd
import org.meshtastic.core.resources.radio_cmd_zc_wifi_pwd_get
import org.meshtastic.core.resources.radio_cmd_zc_wifi_ssid
import org.meshtastic.core.resources.radio_cmd_zc_wifi_status

internal val RADIO_COMMAND_TITLES_4: Map<String, StringResource> =
    mapOf(
        "zc_ver" to Res.string.radio_cmd_zc_ver,
        "zc_board" to Res.string.radio_cmd_zc_board,
        "zc_role" to Res.string.radio_cmd_zc_role,
        "zc_help" to Res.string.radio_cmd_zc_help,
        "zc_info" to Res.string.radio_cmd_zc_info,
        "zc_stats" to Res.string.radio_cmd_zc_stats,
        "zc_tx_stalls" to Res.string.radio_cmd_zc_tx_stalls,
        "zc_stats_core" to Res.string.radio_cmd_zc_stats_core,
        "zc_stats_radio" to Res.string.radio_cmd_zc_stats_radio,
        "zc_stats_packets" to Res.string.radio_cmd_zc_stats_packets,
        "zc_clear_stats" to Res.string.radio_cmd_zc_clear_stats,
        "zc_dc_restarts" to Res.string.radio_cmd_zc_dc_restarts,
        "zc_bootloader" to Res.string.radio_cmd_zc_bootloader,
        "zc_reboot" to Res.string.radio_cmd_zc_reboot,
        "zc_poweroff" to Res.string.radio_cmd_zc_poweroff,
        "zc_shutdown" to Res.string.radio_cmd_zc_shutdown,
        "zc_dfu" to Res.string.radio_cmd_zc_dfu,
        "zc_ota" to Res.string.radio_cmd_zc_ota,
        "zc_ota_stop" to Res.string.radio_cmd_zc_ota_stop,
        "zc_erase" to Res.string.radio_cmd_zc_erase,
        "zc_clock" to Res.string.radio_cmd_zc_clock,
        "zc_time" to Res.string.radio_cmd_zc_time,
        "zc_clkreboot" to Res.string.radio_cmd_zc_clkreboot,
        "zc_advert" to Res.string.radio_cmd_zc_advert,
        "zc_advert_zero" to Res.string.radio_cmd_zc_advert_zero,
        "zc_meshtimesync_get" to Res.string.radio_cmd_zc_meshtimesync_get,
        "zc_meshtimesync" to Res.string.radio_cmd_zc_meshtimesync,
        "zc_tz" to Res.string.radio_cmd_zc_tz,
        "zc_radio" to Res.string.radio_cmd_zc_radio,
        "zc_freq" to Res.string.radio_cmd_zc_freq,
        "zc_tx" to Res.string.radio_cmd_zc_tx,
        "zc_dutycycle" to Res.string.radio_cmd_zc_dutycycle,
        "zc_af" to Res.string.radio_cmd_zc_af,
        "zc_txdelay_get" to Res.string.radio_cmd_zc_txdelay_get,
        "zc_txdelay" to Res.string.radio_cmd_zc_txdelay,
        "zc_rxdelay" to Res.string.radio_cmd_zc_rxdelay,
        "zc_direct_txdelay" to Res.string.radio_cmd_zc_direct_txdelay,
        "zc_freqerr" to Res.string.radio_cmd_zc_freqerr,
        "zc_cad_get" to Res.string.radio_cmd_zc_cad_get,
        "zc_cad_auto" to Res.string.radio_cmd_zc_cad_auto,
        "zc_cad_offset" to Res.string.radio_cmd_zc_cad_offset,
        "zc_cad_ceiling" to Res.string.radio_cmd_zc_cad_ceiling,
        "zc_cad_busycap" to Res.string.radio_cmd_zc_cad_busycap,
        "zc_cad_reset" to Res.string.radio_cmd_zc_cad_reset,
        "zc_cad_stats" to Res.string.radio_cmd_zc_cad_stats,
        "zc_lbt_stats" to Res.string.radio_cmd_zc_lbt_stats,
        "zc_lbt_cadsym" to Res.string.radio_cmd_zc_lbt_cadsym,
        "zc_probe" to Res.string.radio_cmd_zc_probe,
        "zc_rxgain" to Res.string.radio_cmd_zc_rxgain,
        "zc_femgain" to Res.string.radio_cmd_zc_femgain,
        "zc_rxduty" to Res.string.radio_cmd_zc_rxduty,
        "zc_extra_sf" to Res.string.radio_cmd_zc_extra_sf,
        "zc_agc" to Res.string.radio_cmd_zc_agc,
        "zc_name" to Res.string.radio_cmd_zc_name,
        "zc_lat" to Res.string.radio_cmd_zc_lat,
        "zc_lon" to Res.string.radio_cmd_zc_lon,
        "zc_public_key" to Res.string.radio_cmd_zc_public_key,
        "zc_prv_key" to Res.string.radio_cmd_zc_prv_key,
        "zc_prv_key_set" to Res.string.radio_cmd_zc_prv_key_set,
        "zc_advert_loc" to Res.string.radio_cmd_zc_advert_loc,
        "zc_ble_name" to Res.string.radio_cmd_zc_ble_name,
        "zc_repeat" to Res.string.radio_cmd_zc_repeat,
        "zc_path_hash" to Res.string.radio_cmd_zc_path_hash,
        "zc_multi_acks" to Res.string.radio_cmd_zc_multi_acks,
        "zc_mc_neighbors" to Res.string.radio_cmd_zc_mc_neighbors,
        "zc_mc_ping_enabled" to Res.string.radio_cmd_zc_mc_ping_enabled,
        "zc_mc_ping_on" to Res.string.radio_cmd_zc_mc_ping_on,
        "zc_mc_ping_trigger" to Res.string.radio_cmd_zc_mc_ping_trigger,
        "zc_mc_ping" to Res.string.radio_cmd_zc_mc_ping,
        "zc_ping_snr" to Res.string.radio_cmd_zc_ping_snr,
        "zc_ping_rssi" to Res.string.radio_cmd_zc_ping_rssi,
        "zc_ping_direct" to Res.string.radio_cmd_zc_ping_direct,
        "zc_ping_remote" to Res.string.radio_cmd_zc_ping_remote,
        "zc_mt_enable" to Res.string.radio_cmd_zc_mt_enable,
        "zc_mt_role" to Res.string.radio_cmd_zc_mt_role,
        "zc_mt_relay" to Res.string.radio_cmd_zc_mt_relay,
        "zc_mt_opaque" to Res.string.radio_cmd_zc_mt_opaque,
        "zc_mt_hops" to Res.string.radio_cmd_zc_mt_hops,
        "zc_mt_zerohop" to Res.string.radio_cmd_zc_mt_zerohop,
        "zc_mt_zerohop_add" to Res.string.radio_cmd_zc_mt_zerohop_add,
        "zc_mt_zerohop_remove" to Res.string.radio_cmd_zc_mt_zerohop_remove,
        "zc_mt_zerohop_clear" to Res.string.radio_cmd_zc_mt_zerohop_clear,
        "zc_mt_nodeinfo" to Res.string.radio_cmd_zc_mt_nodeinfo,
        "zc_mt_nodeinfo_interval" to Res.string.radio_cmd_zc_mt_nodeinfo_interval,
        "zc_mt_channel" to Res.string.radio_cmd_zc_mt_channel,
        "zc_mt_channel_add" to Res.string.radio_cmd_zc_mt_channel_add,
        "zc_mt_channel_remove" to Res.string.radio_cmd_zc_mt_channel_remove,
        "zc_mt_stats" to Res.string.radio_cmd_zc_mt_stats,
        "zc_mt_neighbors" to Res.string.radio_cmd_zc_mt_neighbors,
        "zc_mt_trace" to Res.string.radio_cmd_zc_mt_trace,
        "zc_mt_ping" to Res.string.radio_cmd_zc_mt_ping,
        "zc_mt_ping_on" to Res.string.radio_cmd_zc_mt_ping_on,
        "zc_mt_ping_trigger" to Res.string.radio_cmd_zc_mt_ping_trigger,
        "zc_mt_ping_status" to Res.string.radio_cmd_zc_mt_ping_status,
        "zc_gps" to Res.string.radio_cmd_zc_gps,
        "zc_gps_get" to Res.string.radio_cmd_zc_gps_get,
        "zc_gps_on" to Res.string.radio_cmd_zc_gps_on,
        "zc_gps_off" to Res.string.radio_cmd_zc_gps_off,
        "zc_gps_diag" to Res.string.radio_cmd_zc_gps_diag,
        "zc_gps_sync" to Res.string.radio_cmd_zc_gps_sync,
        "zc_gps_fix" to Res.string.radio_cmd_zc_gps_fix,
        "zc_gps_once" to Res.string.radio_cmd_zc_gps_once,
        "zc_gps_period" to Res.string.radio_cmd_zc_gps_period,
        "zc_gps_firstfix" to Res.string.radio_cmd_zc_gps_firstfix,
        "zc_gps_stats" to Res.string.radio_cmd_zc_gps_stats,
        "zc_gps_guard" to Res.string.radio_cmd_zc_gps_guard,
        "zc_gps_fence" to Res.string.radio_cmd_zc_gps_fence,
        "zc_gps_ref" to Res.string.radio_cmd_zc_gps_ref,
        "zc_gps_setloc" to Res.string.radio_cmd_zc_gps_setloc,
        "zc_gps_advert" to Res.string.radio_cmd_zc_gps_advert,
        "zc_gps_duty" to Res.string.radio_cmd_zc_gps_duty,
        "zc_gps_standby" to Res.string.radio_cmd_zc_gps_standby,
        "zc_gps_diag_set" to Res.string.radio_cmd_zc_gps_diag_set,
        "zc_sensor_list" to Res.string.radio_cmd_zc_sensor_list,
        "zc_sensor_get" to Res.string.radio_cmd_zc_sensor_get,
        "zc_sensor_set" to Res.string.radio_cmd_zc_sensor_set,
        "zc_power" to Res.string.radio_cmd_zc_power,
        "zc_powersaving" to Res.string.radio_cmd_zc_powersaving,
        "zc_autoshutdown" to Res.string.radio_cmd_zc_autoshutdown,
        "zc_batteryalert" to Res.string.radio_cmd_zc_batteryalert,
        "zc_vcontact" to Res.string.radio_cmd_zc_vcontact,
        "zc_buzzer" to Res.string.radio_cmd_zc_buzzer,
        "zc_leds" to Res.string.radio_cmd_zc_leds,
        "zc_leds_radio" to Res.string.radio_cmd_zc_leds_radio,
        "zc_leds_hb" to Res.string.radio_cmd_zc_leds_hb,
        "zc_leds_bright" to Res.string.radio_cmd_zc_leds_bright,
        "zc_display_rotate" to Res.string.radio_cmd_zc_display_rotate,
        "zc_input_rotate" to Res.string.radio_cmd_zc_input_rotate,
        "zc_adc_get" to Res.string.radio_cmd_zc_adc_get,
        "zc_adc" to Res.string.radio_cmd_zc_adc,
        "zc_adc_target" to Res.string.radio_cmd_zc_adc_target,
        "zc_adc_full" to Res.string.radio_cmd_zc_adc_full,
        "zc_pm" to Res.string.radio_cmd_zc_pm,
        "zc_pwr_support" to Res.string.radio_cmd_zc_pwr_support,
        "zc_pwr_source" to Res.string.radio_cmd_zc_pwr_source,
        "zc_pwr_boot" to Res.string.radio_cmd_zc_pwr_boot,
        "zc_pwr_bootmv" to Res.string.radio_cmd_zc_pwr_bootmv,
        "zc_mem" to Res.string.radio_cmd_zc_mem,
        "zc_wakes" to Res.string.radio_cmd_zc_wakes,
        "zc_wifi_status" to Res.string.radio_cmd_zc_wifi_status,
        "zc_wifi_ip" to Res.string.radio_cmd_zc_wifi_ip,
        "zc_wifi_ssid" to Res.string.radio_cmd_zc_wifi_ssid,
        "zc_wifi_pwd" to Res.string.radio_cmd_zc_wifi_pwd,
        "zc_wifi_pwd_get" to Res.string.radio_cmd_zc_wifi_pwd_get,
        "zc_wifi_enabled" to Res.string.radio_cmd_zc_wifi_enabled,
        "zc_wifi_clear" to Res.string.radio_cmd_zc_wifi_clear,
    )
