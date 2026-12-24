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
import org.meshtastic.core.resources.radio_cmd_mtc_acc
import org.meshtastic.core.resources.radio_cmd_mtc_admins
import org.meshtastic.core.resources.radio_cmd_mtc_basetexts
import org.meshtastic.core.resources.radio_cmd_mtc_chm
import org.meshtastic.core.resources.radio_cmd_mtc_chm_off
import org.meshtastic.core.resources.radio_cmd_mtc_chm_set
import org.meshtastic.core.resources.radio_cmd_mtc_clientalways
import org.meshtastic.core.resources.radio_cmd_mtc_conv
import org.meshtastic.core.resources.radio_cmd_mtc_dbinfo
import org.meshtastic.core.resources.radio_cmd_mtc_delnode
import org.meshtastic.core.resources.radio_cmd_mtc_drop
import org.meshtastic.core.resources.radio_cmd_mtc_drops
import org.meshtastic.core.resources.radio_cmd_mtc_fav
import org.meshtastic.core.resources.radio_cmd_mtc_favs
import org.meshtastic.core.resources.radio_cmd_mtc_feature
import org.meshtastic.core.resources.radio_cmd_mtc_features
import org.meshtastic.core.resources.radio_cmd_mtc_features_mask
import org.meshtastic.core.resources.radio_cmd_mtc_features_off
import org.meshtastic.core.resources.radio_cmd_mtc_ffav
import org.meshtastic.core.resources.radio_cmd_mtc_firewall
import org.meshtastic.core.resources.radio_cmd_mtc_fixmyinfo
import org.meshtastic.core.resources.radio_cmd_mtc_flrc
import org.meshtastic.core.resources.radio_cmd_mtc_flrc_off
import org.meshtastic.core.resources.radio_cmd_mtc_flrc_status
import org.meshtastic.core.resources.radio_cmd_mtc_fnode
import org.meshtastic.core.resources.radio_cmd_mtc_fsig
import org.meshtastic.core.resources.radio_cmd_mtc_fsig_off
import org.meshtastic.core.resources.radio_cmd_mtc_fsig_set
import org.meshtastic.core.resources.radio_cmd_mtc_fsk
import org.meshtastic.core.resources.radio_cmd_mtc_fsk_off
import org.meshtastic.core.resources.radio_cmd_mtc_fsk_status
import org.meshtastic.core.resources.radio_cmd_mtc_funfav
import org.meshtastic.core.resources.radio_cmd_mtc_fw_section
import org.meshtastic.core.resources.radio_cmd_mtc_fws
import org.meshtastic.core.resources.radio_cmd_mtc_g3
import org.meshtastic.core.resources.radio_cmd_mtc_g3_lna
import org.meshtastic.core.resources.radio_cmd_mtc_g3_pa
import org.meshtastic.core.resources.radio_cmd_mtc_g3_reinit
import org.meshtastic.core.resources.radio_cmd_mtc_hex
import org.meshtastic.core.resources.radio_cmd_mtc_hexdrops
import org.meshtastic.core.resources.radio_cmd_mtc_hexout
import org.meshtastic.core.resources.radio_cmd_mtc_hexoutdrops
import org.meshtastic.core.resources.radio_cmd_mtc_hopmask
import org.meshtastic.core.resources.radio_cmd_mtc_hopmask_off
import org.meshtastic.core.resources.radio_cmd_mtc_hopmask_set
import org.meshtastic.core.resources.radio_cmd_mtc_hopmatrix
import org.meshtastic.core.resources.radio_cmd_mtc_hopscale
import org.meshtastic.core.resources.radio_cmd_mtc_hopscale_wants
import org.meshtastic.core.resources.radio_cmd_mtc_hopstats
import org.meshtastic.core.resources.radio_cmd_mtc_hw
import org.meshtastic.core.resources.radio_cmd_mtc_idr
import org.meshtastic.core.resources.radio_cmd_mtc_idr_clear
import org.meshtastic.core.resources.radio_cmd_mtc_idr_list
import org.meshtastic.core.resources.radio_cmd_mtc_ignore
import org.meshtastic.core.resources.radio_cmd_mtc_ignored
import org.meshtastic.core.resources.radio_cmd_mtc_ignormqtt
import org.meshtastic.core.resources.radio_cmd_mtc_invalid
import org.meshtastic.core.resources.radio_cmd_mtc_invalids
import org.meshtastic.core.resources.radio_cmd_mtc_lna
import org.meshtastic.core.resources.radio_cmd_mtc_lna_get
import org.meshtastic.core.resources.radio_cmd_mtc_lora
import org.meshtastic.core.resources.radio_cmd_mtc_lora_set
import org.meshtastic.core.resources.radio_cmd_mtc_lora_status
import org.meshtastic.core.resources.radio_cmd_mtc_mcgap
import org.meshtastic.core.resources.radio_cmd_mtc_mcrate
import org.meshtastic.core.resources.radio_cmd_mtc_multisf
import org.meshtastic.core.resources.radio_cmd_mtc_name
import org.meshtastic.core.resources.radio_cmd_mtc_neighbors
import org.meshtastic.core.resources.radio_cmd_mtc_nodedb
import org.meshtastic.core.resources.radio_cmd_mtc_nodes
import org.meshtastic.core.resources.radio_cmd_mtc_nodes28
import org.meshtastic.core.resources.radio_cmd_mtc_outdrop
import org.meshtastic.core.resources.radio_cmd_mtc_outdrops
import org.meshtastic.core.resources.radio_cmd_mtc_owner
import org.meshtastic.core.resources.radio_cmd_mtc_phm
import org.meshtastic.core.resources.radio_cmd_mtc_phm_off
import org.meshtastic.core.resources.radio_cmd_mtc_phm_set
import org.meshtastic.core.resources.radio_cmd_mtc_phone
import org.meshtastic.core.resources.radio_cmd_mtc_pos
import org.meshtastic.core.resources.radio_cmd_mtc_power
import org.meshtastic.core.resources.radio_cmd_mtc_prallow_add
import org.meshtastic.core.resources.radio_cmd_mtc_prallow_list
import org.meshtastic.core.resources.radio_cmd_mtc_prallow_rem
import org.meshtastic.core.resources.radio_cmd_mtc_prblock_add
import org.meshtastic.core.resources.radio_cmd_mtc_prblock_list
import org.meshtastic.core.resources.radio_cmd_mtc_prblock_rem
import org.meshtastic.core.resources.radio_cmd_mtc_preamble
import org.meshtastic.core.resources.radio_cmd_mtc_preset
import org.meshtastic.core.resources.radio_cmd_mtc_rdrop
import org.meshtastic.core.resources.radio_cmd_mtc_rdrop_clear
import org.meshtastic.core.resources.radio_cmd_mtc_rdrop_list
import org.meshtastic.core.resources.radio_cmd_mtc_rebroadcast
import org.meshtastic.core.resources.radio_cmd_mtc_rl
import org.meshtastic.core.resources.radio_cmd_mtc_rl_set
import org.meshtastic.core.resources.radio_cmd_mtc_rl_status
import org.meshtastic.core.resources.radio_cmd_mtc_rls
import org.meshtastic.core.resources.radio_cmd_mtc_role
import org.meshtastic.core.resources.radio_cmd_mtc_rundrop
import org.meshtastic.core.resources.radio_cmd_mtc_security
import org.meshtastic.core.resources.radio_cmd_mtc_security_afx
import org.meshtastic.core.resources.radio_cmd_mtc_security_all
import org.meshtastic.core.resources.radio_cmd_mtc_security_rule
import org.meshtastic.core.resources.radio_cmd_mtc_skey
import org.meshtastic.core.resources.radio_cmd_mtc_syncword
import org.meshtastic.core.resources.radio_cmd_mtc_trusted
import org.meshtastic.core.resources.radio_cmd_mtc_trusted_set
import org.meshtastic.core.resources.radio_cmd_mtc_tx
import org.meshtastic.core.resources.radio_cmd_mtc_txpower_get
import org.meshtastic.core.resources.radio_cmd_mtc_undrop
import org.meshtastic.core.resources.radio_cmd_mtc_unfav
import org.meshtastic.core.resources.radio_cmd_mtc_unidr
import org.meshtastic.core.resources.radio_cmd_mtc_uninvalid
import org.meshtastic.core.resources.radio_cmd_mtc_unoutdrop
import org.meshtastic.core.resources.radio_cmd_mtc_zh
import org.meshtastic.core.resources.radio_cmd_mtc_zh_add
import org.meshtastic.core.resources.radio_cmd_mtc_zh_clear
import org.meshtastic.core.resources.radio_cmd_mtc_zh_clear_auto
import org.meshtastic.core.resources.radio_cmd_mtc_zh_client
import org.meshtastic.core.resources.radio_cmd_mtc_zh_del
import org.meshtastic.core.resources.radio_cmd_mtc_zh_enable
import org.meshtastic.core.resources.radio_cmd_mtc_zh_export
import org.meshtastic.core.resources.radio_cmd_mtc_zh_import
import org.meshtastic.core.resources.radio_cmd_mtc_zh_list
import org.meshtastic.core.resources.radio_cmd_mtc_zh_lists
import org.meshtastic.core.resources.radio_cmd_mtc_zh_paged
import org.meshtastic.core.resources.radio_cmd_mtc_zh_pos
import org.meshtastic.core.resources.radio_cmd_mtc_zh_router
import org.meshtastic.core.resources.radio_cmd_mtc_zh_short
import org.meshtastic.core.resources.radio_cmd_mtc_zh_sync
import org.meshtastic.core.resources.radio_cmd_mtc_zh_tele

internal val RADIO_COMMAND_TITLES_1: Map<String, StringResource> =
    mapOf(
        "mtc_drops" to Res.string.radio_cmd_mtc_drops,
        "mtc_outdrops" to Res.string.radio_cmd_mtc_outdrops,
        "mtc_drop" to Res.string.radio_cmd_mtc_drop,
        "mtc_undrop" to Res.string.radio_cmd_mtc_undrop,
        "mtc_outdrop" to Res.string.radio_cmd_mtc_outdrop,
        "mtc_unoutdrop" to Res.string.radio_cmd_mtc_unoutdrop,
        "mtc_hexdrops" to Res.string.radio_cmd_mtc_hexdrops,
        "mtc_hexoutdrops" to Res.string.radio_cmd_mtc_hexoutdrops,
        "mtc_hex" to Res.string.radio_cmd_mtc_hex,
        "mtc_hexout" to Res.string.radio_cmd_mtc_hexout,
        "mtc_firewall" to Res.string.radio_cmd_mtc_firewall,
        "mtc_fw_section" to Res.string.radio_cmd_mtc_fw_section,
        "mtc_mcgap" to Res.string.radio_cmd_mtc_mcgap,
        "mtc_mcrate" to Res.string.radio_cmd_mtc_mcrate,
        "mtc_prallow_add" to Res.string.radio_cmd_mtc_prallow_add,
        "mtc_prallow_rem" to Res.string.radio_cmd_mtc_prallow_rem,
        "mtc_prallow_list" to Res.string.radio_cmd_mtc_prallow_list,
        "mtc_prblock_add" to Res.string.radio_cmd_mtc_prblock_add,
        "mtc_prblock_rem" to Res.string.radio_cmd_mtc_prblock_rem,
        "mtc_prblock_list" to Res.string.radio_cmd_mtc_prblock_list,
        "mtc_invalids" to Res.string.radio_cmd_mtc_invalids,
        "mtc_invalid" to Res.string.radio_cmd_mtc_invalid,
        "mtc_uninvalid" to Res.string.radio_cmd_mtc_uninvalid,
        "mtc_rdrop_list" to Res.string.radio_cmd_mtc_rdrop_list,
        "mtc_rdrop" to Res.string.radio_cmd_mtc_rdrop,
        "mtc_rundrop" to Res.string.radio_cmd_mtc_rundrop,
        "mtc_rdrop_clear" to Res.string.radio_cmd_mtc_rdrop_clear,
        "mtc_idr_list" to Res.string.radio_cmd_mtc_idr_list,
        "mtc_idr" to Res.string.radio_cmd_mtc_idr,
        "mtc_unidr" to Res.string.radio_cmd_mtc_unidr,
        "mtc_idr_clear" to Res.string.radio_cmd_mtc_idr_clear,
        "mtc_fsig" to Res.string.radio_cmd_mtc_fsig,
        "mtc_fsig_set" to Res.string.radio_cmd_mtc_fsig_set,
        "mtc_fsig_off" to Res.string.radio_cmd_mtc_fsig_off,
        "mtc_rl" to Res.string.radio_cmd_mtc_rl,
        "mtc_rl_status" to Res.string.radio_cmd_mtc_rl_status,
        "mtc_rl_set" to Res.string.radio_cmd_mtc_rl_set,
        "mtc_rls" to Res.string.radio_cmd_mtc_rls,
        "mtc_fws" to Res.string.radio_cmd_mtc_fws,
        "mtc_hopmask" to Res.string.radio_cmd_mtc_hopmask,
        "mtc_hopmask_set" to Res.string.radio_cmd_mtc_hopmask_set,
        "mtc_hopmask_off" to Res.string.radio_cmd_mtc_hopmask_off,
        "mtc_chm" to Res.string.radio_cmd_mtc_chm,
        "mtc_chm_set" to Res.string.radio_cmd_mtc_chm_set,
        "mtc_chm_off" to Res.string.radio_cmd_mtc_chm_off,
        "mtc_phm" to Res.string.radio_cmd_mtc_phm,
        "mtc_phm_set" to Res.string.radio_cmd_mtc_phm_set,
        "mtc_phm_off" to Res.string.radio_cmd_mtc_phm_off,
        "mtc_hopscale" to Res.string.radio_cmd_mtc_hopscale,
        "mtc_hopscale_wants" to Res.string.radio_cmd_mtc_hopscale_wants,
        "mtc_hopstats" to Res.string.radio_cmd_mtc_hopstats,
        "mtc_hopmatrix" to Res.string.radio_cmd_mtc_hopmatrix,
        "mtc_zh" to Res.string.radio_cmd_mtc_zh,
        "mtc_zh_enable" to Res.string.radio_cmd_mtc_zh_enable,
        "mtc_zh_pos" to Res.string.radio_cmd_mtc_zh_pos,
        "mtc_zh_tele" to Res.string.radio_cmd_mtc_zh_tele,
        "mtc_zh_router" to Res.string.radio_cmd_mtc_zh_router,
        "mtc_zh_client" to Res.string.radio_cmd_mtc_zh_client,
        "mtc_zh_add" to Res.string.radio_cmd_mtc_zh_add,
        "mtc_zh_del" to Res.string.radio_cmd_mtc_zh_del,
        "mtc_zh_sync" to Res.string.radio_cmd_mtc_zh_sync,
        "mtc_zh_clear" to Res.string.radio_cmd_mtc_zh_clear,
        "mtc_zh_clear_auto" to Res.string.radio_cmd_mtc_zh_clear_auto,
        "mtc_zh_export" to Res.string.radio_cmd_mtc_zh_export,
        "mtc_zh_import" to Res.string.radio_cmd_mtc_zh_import,
        "mtc_zh_list" to Res.string.radio_cmd_mtc_zh_list,
        "mtc_zh_short" to Res.string.radio_cmd_mtc_zh_short,
        "mtc_zh_paged" to Res.string.radio_cmd_mtc_zh_paged,
        "mtc_zh_lists" to Res.string.radio_cmd_mtc_zh_lists,
        "mtc_security" to Res.string.radio_cmd_mtc_security,
        "mtc_security_rule" to Res.string.radio_cmd_mtc_security_rule,
        "mtc_security_all" to Res.string.radio_cmd_mtc_security_all,
        "mtc_security_afx" to Res.string.radio_cmd_mtc_security_afx,
        "mtc_features" to Res.string.radio_cmd_mtc_features,
        "mtc_feature" to Res.string.radio_cmd_mtc_feature,
        "mtc_features_mask" to Res.string.radio_cmd_mtc_features_mask,
        "mtc_features_off" to Res.string.radio_cmd_mtc_features_off,
        "mtc_skey" to Res.string.radio_cmd_mtc_skey,
        "mtc_trusted" to Res.string.radio_cmd_mtc_trusted,
        "mtc_trusted_set" to Res.string.radio_cmd_mtc_trusted_set,
        "mtc_lora" to Res.string.radio_cmd_mtc_lora,
        "mtc_lora_status" to Res.string.radio_cmd_mtc_lora_status,
        "mtc_lora_set" to Res.string.radio_cmd_mtc_lora_set,
        "mtc_preset" to Res.string.radio_cmd_mtc_preset,
        "mtc_fsk_status" to Res.string.radio_cmd_mtc_fsk_status,
        "mtc_fsk" to Res.string.radio_cmd_mtc_fsk,
        "mtc_fsk_off" to Res.string.radio_cmd_mtc_fsk_off,
        "mtc_flrc_status" to Res.string.radio_cmd_mtc_flrc_status,
        "mtc_flrc" to Res.string.radio_cmd_mtc_flrc,
        "mtc_flrc_off" to Res.string.radio_cmd_mtc_flrc_off,
        "mtc_preamble" to Res.string.radio_cmd_mtc_preamble,
        "mtc_syncword" to Res.string.radio_cmd_mtc_syncword,
        "mtc_power" to Res.string.radio_cmd_mtc_power,
        "mtc_txpower_get" to Res.string.radio_cmd_mtc_txpower_get,
        "mtc_lna_get" to Res.string.radio_cmd_mtc_lna_get,
        "mtc_lna" to Res.string.radio_cmd_mtc_lna,
        "mtc_tx" to Res.string.radio_cmd_mtc_tx,
        "mtc_rebroadcast" to Res.string.radio_cmd_mtc_rebroadcast,
        "mtc_ignormqtt" to Res.string.radio_cmd_mtc_ignormqtt,
        "mtc_clientalways" to Res.string.radio_cmd_mtc_clientalways,
        "mtc_basetexts" to Res.string.radio_cmd_mtc_basetexts,
        "mtc_role" to Res.string.radio_cmd_mtc_role,
        "mtc_multisf" to Res.string.radio_cmd_mtc_multisf,
        "mtc_conv" to Res.string.radio_cmd_mtc_conv,
        "mtc_g3" to Res.string.radio_cmd_mtc_g3,
        "mtc_g3_lna" to Res.string.radio_cmd_mtc_g3_lna,
        "mtc_g3_pa" to Res.string.radio_cmd_mtc_g3_pa,
        "mtc_g3_reinit" to Res.string.radio_cmd_mtc_g3_reinit,
        "mtc_name" to Res.string.radio_cmd_mtc_name,
        "mtc_owner" to Res.string.radio_cmd_mtc_owner,
        "mtc_hw" to Res.string.radio_cmd_mtc_hw,
        "mtc_acc" to Res.string.radio_cmd_mtc_acc,
        "mtc_pos" to Res.string.radio_cmd_mtc_pos,
        "mtc_phone" to Res.string.radio_cmd_mtc_phone,
        "mtc_nodes" to Res.string.radio_cmd_mtc_nodes,
        "mtc_fnode" to Res.string.radio_cmd_mtc_fnode,
        "mtc_nodedb" to Res.string.radio_cmd_mtc_nodedb,
        "mtc_nodes28" to Res.string.radio_cmd_mtc_nodes28,
        "mtc_dbinfo" to Res.string.radio_cmd_mtc_dbinfo,
        "mtc_fixmyinfo" to Res.string.radio_cmd_mtc_fixmyinfo,
        "mtc_admins" to Res.string.radio_cmd_mtc_admins,
        "mtc_neighbors" to Res.string.radio_cmd_mtc_neighbors,
        "mtc_delnode" to Res.string.radio_cmd_mtc_delnode,
        "mtc_favs" to Res.string.radio_cmd_mtc_favs,
        "mtc_fav" to Res.string.radio_cmd_mtc_fav,
        "mtc_unfav" to Res.string.radio_cmd_mtc_unfav,
        "mtc_ffav" to Res.string.radio_cmd_mtc_ffav,
        "mtc_funfav" to Res.string.radio_cmd_mtc_funfav,
        "mtc_ignored" to Res.string.radio_cmd_mtc_ignored,
        "mtc_ignore" to Res.string.radio_cmd_mtc_ignore,
    )
