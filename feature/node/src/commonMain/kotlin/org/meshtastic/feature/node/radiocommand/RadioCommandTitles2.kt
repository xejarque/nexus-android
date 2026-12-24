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
import org.meshtastic.core.resources.radio_cmd_mtc_addch
import org.meshtastic.core.resources.radio_cmd_mtc_addurl
import org.meshtastic.core.resources.radio_cmd_mtc_bd_get
import org.meshtastic.core.resources.radio_cmd_mtc_bd_set
import org.meshtastic.core.resources.radio_cmd_mtc_build
import org.meshtastic.core.resources.radio_cmd_mtc_ch
import org.meshtastic.core.resources.radio_cmd_mtc_channelstats
import org.meshtastic.core.resources.radio_cmd_mtc_chash
import org.meshtastic.core.resources.radio_cmd_mtc_checksig
import org.meshtastic.core.resources.radio_cmd_mtc_chname
import org.meshtastic.core.resources.radio_cmd_mtc_chpsk
import org.meshtastic.core.resources.radio_cmd_mtc_clientscan
import org.meshtastic.core.resources.radio_cmd_mtc_clrstats
import org.meshtastic.core.resources.radio_cmd_mtc_config
import org.meshtastic.core.resources.radio_cmd_mtc_config_flag
import org.meshtastic.core.resources.radio_cmd_mtc_config_interval
import org.meshtastic.core.resources.radio_cmd_mtc_config_loc
import org.meshtastic.core.resources.radio_cmd_mtc_crstats
import org.meshtastic.core.resources.radio_cmd_mtc_dbflush
import org.meshtastic.core.resources.radio_cmd_mtc_delch
import org.meshtastic.core.resources.radio_cmd_mtc_dm
import org.meshtastic.core.resources.radio_cmd_mtc_dmf
import org.meshtastic.core.resources.radio_cmd_mtc_du
import org.meshtastic.core.resources.radio_cmd_mtc_env
import org.meshtastic.core.resources.radio_cmd_mtc_fcd
import org.meshtastic.core.resources.radio_cmd_mtc_fignore
import org.meshtastic.core.resources.radio_cmd_mtc_freeze
import org.meshtastic.core.resources.radio_cmd_mtc_freeze_set
import org.meshtastic.core.resources.radio_cmd_mtc_freeze_sub
import org.meshtastic.core.resources.radio_cmd_mtc_freqscan
import org.meshtastic.core.resources.radio_cmd_mtc_funignore
import org.meshtastic.core.resources.radio_cmd_mtc_gpio_mode
import org.meshtastic.core.resources.radio_cmd_mtc_gpio_read
import org.meshtastic.core.resources.radio_cmd_mtc_gpio_watch
import org.meshtastic.core.resources.radio_cmd_mtc_gpio_write
import org.meshtastic.core.resources.radio_cmd_mtc_health
import org.meshtastic.core.resources.radio_cmd_mtc_inalm
import org.meshtastic.core.resources.radio_cmd_mtc_infra
import org.meshtastic.core.resources.radio_cmd_mtc_lcs
import org.meshtastic.core.resources.radio_cmd_mtc_lcs_reset
import org.meshtastic.core.resources.radio_cmd_mtc_load
import org.meshtastic.core.resources.radio_cmd_mtc_load_backup
import org.meshtastic.core.resources.radio_cmd_mtc_ma
import org.meshtastic.core.resources.radio_cmd_mtc_mcuinfo
import org.meshtastic.core.resources.radio_cmd_mtc_metrics
import org.meshtastic.core.resources.radio_cmd_mtc_modules
import org.meshtastic.core.resources.radio_cmd_mtc_mqttstats
import org.meshtastic.core.resources.radio_cmd_mtc_netscan
import org.meshtastic.core.resources.radio_cmd_mtc_nign
import org.meshtastic.core.resources.radio_cmd_mtc_nign_add
import org.meshtastic.core.resources.radio_cmd_mtc_nign_rem
import org.meshtastic.core.resources.radio_cmd_mtc_nodecrc
import org.meshtastic.core.resources.radio_cmd_mtc_noise
import org.meshtastic.core.resources.radio_cmd_mtc_ota
import org.meshtastic.core.resources.radio_cmd_mtc_oxi
import org.meshtastic.core.resources.radio_cmd_mtc_oxi_now
import org.meshtastic.core.resources.radio_cmd_mtc_oxi_restore
import org.meshtastic.core.resources.radio_cmd_mtc_packetstats
import org.meshtastic.core.resources.radio_cmd_mtc_play
import org.meshtastic.core.resources.radio_cmd_mtc_pmgt
import org.meshtastic.core.resources.radio_cmd_mtc_pmgt_set
import org.meshtastic.core.resources.radio_cmd_mtc_powerread
import org.meshtastic.core.resources.radio_cmd_mtc_pping
import org.meshtastic.core.resources.radio_cmd_mtc_pping_chan
import org.meshtastic.core.resources.radio_cmd_mtc_pping_cmd
import org.meshtastic.core.resources.radio_cmd_mtc_pping_direct
import org.meshtastic.core.resources.radio_cmd_mtc_pping_emoji
import org.meshtastic.core.resources.radio_cmd_mtc_pping_flag
import org.meshtastic.core.resources.radio_cmd_mtc_pping_gethex
import org.meshtastic.core.resources.radio_cmd_mtc_pping_remote
import org.meshtastic.core.resources.radio_cmd_mtc_pping_sethex
import org.meshtastic.core.resources.radio_cmd_mtc_pping_state
import org.meshtastic.core.resources.radio_cmd_mtc_ram
import org.meshtastic.core.resources.radio_cmd_mtc_relays
import org.meshtastic.core.resources.radio_cmd_mtc_rssi
import org.meshtastic.core.resources.radio_cmd_mtc_rssilog
import org.meshtastic.core.resources.radio_cmd_mtc_rssitel
import org.meshtastic.core.resources.radio_cmd_mtc_save
import org.meshtastic.core.resources.radio_cmd_mtc_save_backup
import org.meshtastic.core.resources.radio_cmd_mtc_searchkey
import org.meshtastic.core.resources.radio_cmd_mtc_searchrelay
import org.meshtastic.core.resources.radio_cmd_mtc_sendstatus
import org.meshtastic.core.resources.radio_cmd_mtc_sensors
import org.meshtastic.core.resources.radio_cmd_mtc_share
import org.meshtastic.core.resources.radio_cmd_mtc_shortrssi
import org.meshtastic.core.resources.radio_cmd_mtc_sigstats
import org.meshtastic.core.resources.radio_cmd_mtc_st
import org.meshtastic.core.resources.radio_cmd_mtc_stats
import org.meshtastic.core.resources.radio_cmd_mtc_statusps
import org.meshtastic.core.resources.radio_cmd_mtc_ta
import org.meshtastic.core.resources.radio_cmd_mtc_teledia
import org.meshtastic.core.resources.radio_cmd_mtc_teledia_clear
import org.meshtastic.core.resources.radio_cmd_mtc_teledia_off
import org.meshtastic.core.resources.radio_cmd_mtc_teledia_port
import org.meshtastic.core.resources.radio_cmd_mtc_teledia_repeat
import org.meshtastic.core.resources.radio_cmd_mtc_teledia_send
import org.meshtastic.core.resources.radio_cmd_mtc_teledia_series
import org.meshtastic.core.resources.radio_cmd_mtc_teledia_time
import org.meshtastic.core.resources.radio_cmd_mtc_telemetry
import org.meshtastic.core.resources.radio_cmd_mtc_text
import org.meshtastic.core.resources.radio_cmd_mtc_textc
import org.meshtastic.core.resources.radio_cmd_mtc_tm
import org.meshtastic.core.resources.radio_cmd_mtc_tm_config
import org.meshtastic.core.resources.radio_cmd_mtc_tm_set
import org.meshtastic.core.resources.radio_cmd_mtc_trace
import org.meshtastic.core.resources.radio_cmd_mtc_transstats
import org.meshtastic.core.resources.radio_cmd_mtc_uchname
import org.meshtastic.core.resources.radio_cmd_mtc_uchpsk
import org.meshtastic.core.resources.radio_cmd_mtc_udelch
import org.meshtastic.core.resources.radio_cmd_mtc_unignore
import org.meshtastic.core.resources.radio_cmd_mtc_vault
import org.meshtastic.core.resources.radio_cmd_mtc_vault_diff
import org.meshtastic.core.resources.radio_cmd_mtc_verifystats
import org.meshtastic.core.resources.radio_cmd_mtc_volt
import org.meshtastic.core.resources.radio_cmd_mtc_volt_off
import org.meshtastic.core.resources.radio_cmd_mtc_volt_one
import org.meshtastic.core.resources.radio_cmd_mtc_volt_set
import org.meshtastic.core.resources.radio_cmd_mtc_volt_wake
import org.meshtastic.core.resources.radio_cmd_mtc_watch_add
import org.meshtastic.core.resources.radio_cmd_mtc_watch_all
import org.meshtastic.core.resources.radio_cmd_mtc_watch_clear
import org.meshtastic.core.resources.radio_cmd_mtc_watch_del
import org.meshtastic.core.resources.radio_cmd_mtc_watch_list
import org.meshtastic.core.resources.radio_cmd_mtc_watch_reset
import org.meshtastic.core.resources.radio_cmd_mtc_watch_stats
import org.meshtastic.core.resources.radio_cmd_mtc_wifi
import org.meshtastic.core.resources.radio_cmd_mtc_wifi_psk
import org.meshtastic.core.resources.radio_cmd_mtc_wifi_ssid
import org.meshtastic.core.resources.radio_cmd_mtc_wifi_state
import org.meshtastic.core.resources.radio_cmd_mtc_wifi_status

internal val RADIO_COMMAND_TITLES_2: Map<String, StringResource> =
    mapOf(
        "mtc_unignore" to Res.string.radio_cmd_mtc_unignore,
        "mtc_fignore" to Res.string.radio_cmd_mtc_fignore,
        "mtc_funignore" to Res.string.radio_cmd_mtc_funignore,
        "mtc_nign" to Res.string.radio_cmd_mtc_nign,
        "mtc_nign_add" to Res.string.radio_cmd_mtc_nign_add,
        "mtc_nign_rem" to Res.string.radio_cmd_mtc_nign_rem,
        "mtc_share" to Res.string.radio_cmd_mtc_share,
        "mtc_du" to Res.string.radio_cmd_mtc_du,
        "mtc_addurl" to Res.string.radio_cmd_mtc_addurl,
        "mtc_nodecrc" to Res.string.radio_cmd_mtc_nodecrc,
        "mtc_checksig" to Res.string.radio_cmd_mtc_checksig,
        "mtc_noise" to Res.string.radio_cmd_mtc_noise,
        "mtc_freqscan" to Res.string.radio_cmd_mtc_freqscan,
        "mtc_netscan" to Res.string.radio_cmd_mtc_netscan,
        "mtc_clientscan" to Res.string.radio_cmd_mtc_clientscan,
        "mtc_rssi" to Res.string.radio_cmd_mtc_rssi,
        "mtc_shortrssi" to Res.string.radio_cmd_mtc_shortrssi,
        "mtc_rssitel" to Res.string.radio_cmd_mtc_rssitel,
        "mtc_rssilog" to Res.string.radio_cmd_mtc_rssilog,
        "mtc_stats" to Res.string.radio_cmd_mtc_stats,
        "mtc_sigstats" to Res.string.radio_cmd_mtc_sigstats,
        "mtc_verifystats" to Res.string.radio_cmd_mtc_verifystats,
        "mtc_crstats" to Res.string.radio_cmd_mtc_crstats,
        "mtc_clrstats" to Res.string.radio_cmd_mtc_clrstats,
        "mtc_transstats" to Res.string.radio_cmd_mtc_transstats,
        "mtc_lcs" to Res.string.radio_cmd_mtc_lcs,
        "mtc_lcs_reset" to Res.string.radio_cmd_mtc_lcs_reset,
        "mtc_mqttstats" to Res.string.radio_cmd_mtc_mqttstats,
        "mtc_searchkey" to Res.string.radio_cmd_mtc_searchkey,
        "mtc_searchrelay" to Res.string.radio_cmd_mtc_searchrelay,
        "mtc_relays" to Res.string.radio_cmd_mtc_relays,
        "mtc_packetstats" to Res.string.radio_cmd_mtc_packetstats,
        "mtc_channelstats" to Res.string.radio_cmd_mtc_channelstats,
        "mtc_trace" to Res.string.radio_cmd_mtc_trace,
        "mtc_sendstatus" to Res.string.radio_cmd_mtc_sendstatus,
        "mtc_statusps" to Res.string.radio_cmd_mtc_statusps,
        "mtc_infra" to Res.string.radio_cmd_mtc_infra,
        "mtc_modules" to Res.string.radio_cmd_mtc_modules,
        "mtc_tm" to Res.string.radio_cmd_mtc_tm,
        "mtc_tm_config" to Res.string.radio_cmd_mtc_tm_config,
        "mtc_tm_set" to Res.string.radio_cmd_mtc_tm_set,
        "mtc_telemetry" to Res.string.radio_cmd_mtc_telemetry,
        "mtc_env" to Res.string.radio_cmd_mtc_env,
        "mtc_powerread" to Res.string.radio_cmd_mtc_powerread,
        "mtc_health" to Res.string.radio_cmd_mtc_health,
        "mtc_sensors" to Res.string.radio_cmd_mtc_sensors,
        "mtc_metrics" to Res.string.radio_cmd_mtc_metrics,
        "mtc_teledia" to Res.string.radio_cmd_mtc_teledia,
        "mtc_teledia_series" to Res.string.radio_cmd_mtc_teledia_series,
        "mtc_teledia_time" to Res.string.radio_cmd_mtc_teledia_time,
        "mtc_teledia_repeat" to Res.string.radio_cmd_mtc_teledia_repeat,
        "mtc_teledia_port" to Res.string.radio_cmd_mtc_teledia_port,
        "mtc_teledia_send" to Res.string.radio_cmd_mtc_teledia_send,
        "mtc_teledia_off" to Res.string.radio_cmd_mtc_teledia_off,
        "mtc_teledia_clear" to Res.string.radio_cmd_mtc_teledia_clear,
        "mtc_watch_list" to Res.string.radio_cmd_mtc_watch_list,
        "mtc_watch_add" to Res.string.radio_cmd_mtc_watch_add,
        "mtc_watch_del" to Res.string.radio_cmd_mtc_watch_del,
        "mtc_watch_stats" to Res.string.radio_cmd_mtc_watch_stats,
        "mtc_watch_all" to Res.string.radio_cmd_mtc_watch_all,
        "mtc_watch_reset" to Res.string.radio_cmd_mtc_watch_reset,
        "mtc_watch_clear" to Res.string.radio_cmd_mtc_watch_clear,
        "mtc_save" to Res.string.radio_cmd_mtc_save,
        "mtc_load" to Res.string.radio_cmd_mtc_load,
        "mtc_vault" to Res.string.radio_cmd_mtc_vault,
        "mtc_vault_diff" to Res.string.radio_cmd_mtc_vault_diff,
        "mtc_freeze" to Res.string.radio_cmd_mtc_freeze,
        "mtc_freeze_set" to Res.string.radio_cmd_mtc_freeze_set,
        "mtc_freeze_sub" to Res.string.radio_cmd_mtc_freeze_sub,
        "mtc_dbflush" to Res.string.radio_cmd_mtc_dbflush,
        "mtc_oxi" to Res.string.radio_cmd_mtc_oxi,
        "mtc_oxi_now" to Res.string.radio_cmd_mtc_oxi_now,
        "mtc_oxi_restore" to Res.string.radio_cmd_mtc_oxi_restore,
        "mtc_bd_get" to Res.string.radio_cmd_mtc_bd_get,
        "mtc_bd_set" to Res.string.radio_cmd_mtc_bd_set,
        "mtc_build" to Res.string.radio_cmd_mtc_build,
        "mtc_save_backup" to Res.string.radio_cmd_mtc_save_backup,
        "mtc_load_backup" to Res.string.radio_cmd_mtc_load_backup,
        "mtc_chash" to Res.string.radio_cmd_mtc_chash,
        "mtc_ch" to Res.string.radio_cmd_mtc_ch,
        "mtc_chname" to Res.string.radio_cmd_mtc_chname,
        "mtc_chpsk" to Res.string.radio_cmd_mtc_chpsk,
        "mtc_addch" to Res.string.radio_cmd_mtc_addch,
        "mtc_delch" to Res.string.radio_cmd_mtc_delch,
        "mtc_config" to Res.string.radio_cmd_mtc_config,
        "mtc_config_interval" to Res.string.radio_cmd_mtc_config_interval,
        "mtc_config_flag" to Res.string.radio_cmd_mtc_config_flag,
        "mtc_config_loc" to Res.string.radio_cmd_mtc_config_loc,
        "mtc_fcd" to Res.string.radio_cmd_mtc_fcd,
        "mtc_st" to Res.string.radio_cmd_mtc_st,
        "mtc_uchname" to Res.string.radio_cmd_mtc_uchname,
        "mtc_uchpsk" to Res.string.radio_cmd_mtc_uchpsk,
        "mtc_udelch" to Res.string.radio_cmd_mtc_udelch,
        "mtc_pmgt" to Res.string.radio_cmd_mtc_pmgt,
        "mtc_pmgt_set" to Res.string.radio_cmd_mtc_pmgt_set,
        "mtc_wifi" to Res.string.radio_cmd_mtc_wifi,
        "mtc_wifi_status" to Res.string.radio_cmd_mtc_wifi_status,
        "mtc_wifi_state" to Res.string.radio_cmd_mtc_wifi_state,
        "mtc_wifi_ssid" to Res.string.radio_cmd_mtc_wifi_ssid,
        "mtc_wifi_psk" to Res.string.radio_cmd_mtc_wifi_psk,
        "mtc_ota" to Res.string.radio_cmd_mtc_ota,
        "mtc_mcuinfo" to Res.string.radio_cmd_mtc_mcuinfo,
        "mtc_ram" to Res.string.radio_cmd_mtc_ram,
        "mtc_gpio_write" to Res.string.radio_cmd_mtc_gpio_write,
        "mtc_gpio_read" to Res.string.radio_cmd_mtc_gpio_read,
        "mtc_gpio_mode" to Res.string.radio_cmd_mtc_gpio_mode,
        "mtc_gpio_watch" to Res.string.radio_cmd_mtc_gpio_watch,
        "mtc_ta" to Res.string.radio_cmd_mtc_ta,
        "mtc_ma" to Res.string.radio_cmd_mtc_ma,
        "mtc_inalm" to Res.string.radio_cmd_mtc_inalm,
        "mtc_volt" to Res.string.radio_cmd_mtc_volt,
        "mtc_volt_one" to Res.string.radio_cmd_mtc_volt_one,
        "mtc_volt_set" to Res.string.radio_cmd_mtc_volt_set,
        "mtc_volt_off" to Res.string.radio_cmd_mtc_volt_off,
        "mtc_volt_wake" to Res.string.radio_cmd_mtc_volt_wake,
        "mtc_text" to Res.string.radio_cmd_mtc_text,
        "mtc_textc" to Res.string.radio_cmd_mtc_textc,
        "mtc_dm" to Res.string.radio_cmd_mtc_dm,
        "mtc_dmf" to Res.string.radio_cmd_mtc_dmf,
        "mtc_pping" to Res.string.radio_cmd_mtc_pping,
        "mtc_pping_state" to Res.string.radio_cmd_mtc_pping_state,
        "mtc_pping_cmd" to Res.string.radio_cmd_mtc_pping_cmd,
        "mtc_pping_emoji" to Res.string.radio_cmd_mtc_pping_emoji,
        "mtc_pping_flag" to Res.string.radio_cmd_mtc_pping_flag,
        "mtc_pping_direct" to Res.string.radio_cmd_mtc_pping_direct,
        "mtc_pping_remote" to Res.string.radio_cmd_mtc_pping_remote,
        "mtc_pping_chan" to Res.string.radio_cmd_mtc_pping_chan,
        "mtc_pping_sethex" to Res.string.radio_cmd_mtc_pping_sethex,
        "mtc_pping_gethex" to Res.string.radio_cmd_mtc_pping_gethex,
        "mtc_play" to Res.string.radio_cmd_mtc_play,
    )
