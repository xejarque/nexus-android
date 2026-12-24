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
import org.meshtastic.core.resources.radio_cmd_mc_advert_get
import org.meshtastic.core.resources.radio_cmd_mc_advert_hours
import org.meshtastic.core.resources.radio_cmd_mc_advert_now
import org.meshtastic.core.resources.radio_cmd_mc_cad
import org.meshtastic.core.resources.radio_cmd_mc_cad_auto
import org.meshtastic.core.resources.radio_cmd_mc_cad_busycap
import org.meshtastic.core.resources.radio_cmd_mc_cad_offset
import org.meshtastic.core.resources.radio_cmd_mc_cad_probe
import org.meshtastic.core.resources.radio_cmd_mc_cad_reset
import org.meshtastic.core.resources.radio_cmd_mc_ceiling
import org.meshtastic.core.resources.radio_cmd_mc_ceiling_default
import org.meshtastic.core.resources.radio_cmd_mc_contacts
import org.meshtastic.core.resources.radio_cmd_mc_discover
import org.meshtastic.core.resources.radio_cmd_mc_drop
import org.meshtastic.core.resources.radio_cmd_mc_drop_clear
import org.meshtastic.core.resources.radio_cmd_mc_drops
import org.meshtastic.core.resources.radio_cmd_mc_fav
import org.meshtastic.core.resources.radio_cmd_mc_floodmax
import org.meshtastic.core.resources.radio_cmd_mc_floodmax_default
import org.meshtastic.core.resources.radio_cmd_mc_hybrid
import org.meshtastic.core.resources.radio_cmd_mc_hybrid_get
import org.meshtastic.core.resources.radio_cmd_mc_identity
import org.meshtastic.core.resources.radio_cmd_mc_info
import org.meshtastic.core.resources.radio_cmd_mc_key
import org.meshtastic.core.resources.radio_cmd_mc_lbt
import org.meshtastic.core.resources.radio_cmd_mc_lbt_clear
import org.meshtastic.core.resources.radio_cmd_mc_neighbors
import org.meshtastic.core.resources.radio_cmd_mc_node
import org.meshtastic.core.resources.radio_cmd_mc_nodes
import org.meshtastic.core.resources.radio_cmd_mc_path
import org.meshtastic.core.resources.radio_cmd_mc_pathsize
import org.meshtastic.core.resources.radio_cmd_mc_ping
import org.meshtastic.core.resources.radio_cmd_mc_pping
import org.meshtastic.core.resources.radio_cmd_mc_pping_set
import org.meshtastic.core.resources.radio_cmd_mc_pping_status
import org.meshtastic.core.resources.radio_cmd_mc_region_allow
import org.meshtastic.core.resources.radio_cmd_mc_region_clear
import org.meshtastic.core.resources.radio_cmd_mc_region_def
import org.meshtastic.core.resources.radio_cmd_mc_region_default
import org.meshtastic.core.resources.radio_cmd_mc_region_deny
import org.meshtastic.core.resources.radio_cmd_mc_region_get
import org.meshtastic.core.resources.radio_cmd_mc_region_home
import org.meshtastic.core.resources.radio_cmd_mc_region_list
import org.meshtastic.core.resources.radio_cmd_mc_region_load
import org.meshtastic.core.resources.radio_cmd_mc_region_put
import org.meshtastic.core.resources.radio_cmd_mc_region_remove
import org.meshtastic.core.resources.radio_cmd_mc_region_save
import org.meshtastic.core.resources.radio_cmd_mc_region_tree
import org.meshtastic.core.resources.radio_cmd_mc_relay
import org.meshtastic.core.resources.radio_cmd_mc_repeaters
import org.meshtastic.core.resources.radio_cmd_mc_reset
import org.meshtastic.core.resources.radio_cmd_mc_send
import org.meshtastic.core.resources.radio_cmd_mc_stats
import org.meshtastic.core.resources.radio_cmd_mc_trace
import org.meshtastic.core.resources.radio_cmd_mc_twin
import org.meshtastic.core.resources.radio_cmd_mc_txdelay
import org.meshtastic.core.resources.radio_cmd_mc_undrop
import org.meshtastic.core.resources.radio_cmd_mtc_alias_del
import org.meshtastic.core.resources.radio_cmd_mtc_alias_list
import org.meshtastic.core.resources.radio_cmd_mtc_alias_set
import org.meshtastic.core.resources.radio_cmd_mtc_cat
import org.meshtastic.core.resources.radio_cmd_mtc_cron_at
import org.meshtastic.core.resources.radio_cmd_mtc_cron_list
import org.meshtastic.core.resources.radio_cmd_mtc_cron_per
import org.meshtastic.core.resources.radio_cmd_mtc_cron_rem
import org.meshtastic.core.resources.radio_cmd_mtc_cron_sch
import org.meshtastic.core.resources.radio_cmd_mtc_fs
import org.meshtastic.core.resources.radio_cmd_mtc_goodpractices
import org.meshtastic.core.resources.radio_cmd_mtc_group_add
import org.meshtastic.core.resources.radio_cmd_mtc_group_clear
import org.meshtastic.core.resources.radio_cmd_mtc_group_list
import org.meshtastic.core.resources.radio_cmd_mtc_group_rem
import org.meshtastic.core.resources.radio_cmd_mtc_help
import org.meshtastic.core.resources.radio_cmd_mtc_info
import org.meshtastic.core.resources.radio_cmd_mtc_ls
import org.meshtastic.core.resources.radio_cmd_mtc_macro_del
import org.meshtastic.core.resources.radio_cmd_mtc_macro_list
import org.meshtastic.core.resources.radio_cmd_mtc_macro_run
import org.meshtastic.core.resources.radio_cmd_mtc_macro_set
import org.meshtastic.core.resources.radio_cmd_mtc_mqtt
import org.meshtastic.core.resources.radio_cmd_mtc_mqtt_mode
import org.meshtastic.core.resources.radio_cmd_mtc_oktomqtt
import org.meshtastic.core.resources.radio_cmd_mtc_reboot
import org.meshtastic.core.resources.radio_cmd_mtc_rm
import org.meshtastic.core.resources.radio_cmd_mtc_sendmynode
import org.meshtastic.core.resources.radio_cmd_mtc_sendnode
import org.meshtastic.core.resources.radio_cmd_mtc_sendpos
import org.meshtastic.core.resources.radio_cmd_mtc_time
import org.meshtastic.core.resources.radio_cmd_mtc_time_set
import org.meshtastic.core.resources.radio_cmd_mtc_version

internal val RADIO_COMMAND_TITLES_3: Map<String, StringResource> =
    mapOf(
        "mtc_oktomqtt" to Res.string.radio_cmd_mtc_oktomqtt,
        "mtc_goodpractices" to Res.string.radio_cmd_mtc_goodpractices,
        "mtc_mqtt" to Res.string.radio_cmd_mtc_mqtt,
        "mtc_mqtt_mode" to Res.string.radio_cmd_mtc_mqtt_mode,
        "mtc_sendpos" to Res.string.radio_cmd_mtc_sendpos,
        "mtc_sendmynode" to Res.string.radio_cmd_mtc_sendmynode,
        "mtc_sendnode" to Res.string.radio_cmd_mtc_sendnode,
        "mtc_alias_list" to Res.string.radio_cmd_mtc_alias_list,
        "mtc_alias_set" to Res.string.radio_cmd_mtc_alias_set,
        "mtc_alias_del" to Res.string.radio_cmd_mtc_alias_del,
        "mtc_macro_list" to Res.string.radio_cmd_mtc_macro_list,
        "mtc_macro_set" to Res.string.radio_cmd_mtc_macro_set,
        "mtc_macro_run" to Res.string.radio_cmd_mtc_macro_run,
        "mtc_macro_del" to Res.string.radio_cmd_mtc_macro_del,
        "mtc_group_list" to Res.string.radio_cmd_mtc_group_list,
        "mtc_group_add" to Res.string.radio_cmd_mtc_group_add,
        "mtc_group_rem" to Res.string.radio_cmd_mtc_group_rem,
        "mtc_group_clear" to Res.string.radio_cmd_mtc_group_clear,
        "mtc_cron_list" to Res.string.radio_cmd_mtc_cron_list,
        "mtc_cron_per" to Res.string.radio_cmd_mtc_cron_per,
        "mtc_cron_sch" to Res.string.radio_cmd_mtc_cron_sch,
        "mtc_cron_at" to Res.string.radio_cmd_mtc_cron_at,
        "mtc_cron_rem" to Res.string.radio_cmd_mtc_cron_rem,
        "mtc_help" to Res.string.radio_cmd_mtc_help,
        "mtc_info" to Res.string.radio_cmd_mtc_info,
        "mtc_version" to Res.string.radio_cmd_mtc_version,
        "mtc_time" to Res.string.radio_cmd_mtc_time,
        "mtc_time_set" to Res.string.radio_cmd_mtc_time_set,
        "mtc_reboot" to Res.string.radio_cmd_mtc_reboot,
        "mtc_ls" to Res.string.radio_cmd_mtc_ls,
        "mtc_cat" to Res.string.radio_cmd_mtc_cat,
        "mtc_rm" to Res.string.radio_cmd_mtc_rm,
        "mtc_fs" to Res.string.radio_cmd_mtc_fs,
        "mc_info" to Res.string.radio_cmd_mc_info,
        "mc_stats" to Res.string.radio_cmd_mc_stats,
        "mc_nodes" to Res.string.radio_cmd_mc_nodes,
        "mc_contacts" to Res.string.radio_cmd_mc_contacts,
        "mc_repeaters" to Res.string.radio_cmd_mc_repeaters,
        "mc_node" to Res.string.radio_cmd_mc_node,
        "mc_path" to Res.string.radio_cmd_mc_path,
        "mc_trace" to Res.string.radio_cmd_mc_trace,
        "mc_ping" to Res.string.radio_cmd_mc_ping,
        "mc_send" to Res.string.radio_cmd_mc_send,
        "mc_drops" to Res.string.radio_cmd_mc_drops,
        "mc_drop" to Res.string.radio_cmd_mc_drop,
        "mc_undrop" to Res.string.radio_cmd_mc_undrop,
        "mc_drop_clear" to Res.string.radio_cmd_mc_drop_clear,
        "mc_relay" to Res.string.radio_cmd_mc_relay,
        "mc_advert_get" to Res.string.radio_cmd_mc_advert_get,
        "mc_advert_hours" to Res.string.radio_cmd_mc_advert_hours,
        "mc_advert_now" to Res.string.radio_cmd_mc_advert_now,
        "mc_neighbors" to Res.string.radio_cmd_mc_neighbors,
        "mc_discover" to Res.string.radio_cmd_mc_discover,
        "mc_fav" to Res.string.radio_cmd_mc_fav,
        "mc_key" to Res.string.radio_cmd_mc_key,
        "mc_identity" to Res.string.radio_cmd_mc_identity,
        "mc_pathsize" to Res.string.radio_cmd_mc_pathsize,
        "mc_floodmax" to Res.string.radio_cmd_mc_floodmax,
        "mc_floodmax_default" to Res.string.radio_cmd_mc_floodmax_default,
        "mc_ceiling" to Res.string.radio_cmd_mc_ceiling,
        "mc_ceiling_default" to Res.string.radio_cmd_mc_ceiling_default,
        "mc_lbt" to Res.string.radio_cmd_mc_lbt,
        "mc_lbt_clear" to Res.string.radio_cmd_mc_lbt_clear,
        "mc_txdelay" to Res.string.radio_cmd_mc_txdelay,
        "mc_twin" to Res.string.radio_cmd_mc_twin,
        "mc_cad" to Res.string.radio_cmd_mc_cad,
        "mc_cad_auto" to Res.string.radio_cmd_mc_cad_auto,
        "mc_cad_offset" to Res.string.radio_cmd_mc_cad_offset,
        "mc_cad_probe" to Res.string.radio_cmd_mc_cad_probe,
        "mc_cad_busycap" to Res.string.radio_cmd_mc_cad_busycap,
        "mc_cad_reset" to Res.string.radio_cmd_mc_cad_reset,
        "mc_hybrid_get" to Res.string.radio_cmd_mc_hybrid_get,
        "mc_hybrid" to Res.string.radio_cmd_mc_hybrid,
        "mc_pping_status" to Res.string.radio_cmd_mc_pping_status,
        "mc_pping" to Res.string.radio_cmd_mc_pping,
        "mc_pping_set" to Res.string.radio_cmd_mc_pping_set,
        "mc_region_tree" to Res.string.radio_cmd_mc_region_tree,
        "mc_region_list" to Res.string.radio_cmd_mc_region_list,
        "mc_region_get" to Res.string.radio_cmd_mc_region_get,
        "mc_region_put" to Res.string.radio_cmd_mc_region_put,
        "mc_region_remove" to Res.string.radio_cmd_mc_region_remove,
        "mc_region_allow" to Res.string.radio_cmd_mc_region_allow,
        "mc_region_deny" to Res.string.radio_cmd_mc_region_deny,
        "mc_region_home" to Res.string.radio_cmd_mc_region_home,
        "mc_region_default" to Res.string.radio_cmd_mc_region_default,
        "mc_region_def" to Res.string.radio_cmd_mc_region_def,
        "mc_region_save" to Res.string.radio_cmd_mc_region_save,
        "mc_region_load" to Res.string.radio_cmd_mc_region_load,
        "mc_region_clear" to Res.string.radio_cmd_mc_region_clear,
        "mc_reset" to Res.string.radio_cmd_mc_reset,
    )
