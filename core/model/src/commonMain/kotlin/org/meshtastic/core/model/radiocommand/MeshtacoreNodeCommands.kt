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
@file:Suppress("MagicNumber", "MaxLineLength")

package org.meshtastic.core.model.radiocommand

internal val RADIO_LINK_COMMANDS =
    RadioCommandCategory.RADIO.of(
        read("mtc_lora", "LORA"),
        read("mtc_lora_status", "LORA-STATUS"),
        danger(
            "mtc_lora_set",
            "LORA {sf} {bw} {cr} {freq}",
            integer("sf", 5, 12),
            decimal("bw", 7.0, 1625.0),
            integer("cr", 5, 8),
            decimal("freq", 100.0, 2500.0),
        )
            .readback("LORA"),
        danger("mtc_preset", "PRESET {preset}", text("preset", 20)).readback("LORA"),
        read("mtc_fsk_status", "FSK"),
        danger(
            "mtc_fsk",
            "FSK {bitrate} {deviation} {bandwidth} {preamble}",
            decimal("bitrate", 0.6, 2000.0),
            decimal("deviation", 1.5, 1000.0, optional = true),
            decimal("bandwidth", 4.8, 500.0, optional = true),
            integer("preamble", 4, 1024, optional = true),
        )
            .readback("FSK"),
        danger("mtc_fsk_off", "FSK OFF").readback("FSK"),
        read("mtc_flrc_status", "FLRC"),
        danger(
            "mtc_flrc",
            "FLRC {bitrate} {cr} {bt} {preamble}",
            integer("bitrate", 260, 2600),
            choice("cr", "2", "3", "4"),
            choice("bt", "0", "1", "2", optional = true),
            integer("preamble", 4, 1024, optional = true),
        )
            .readback("FLRC"),
        danger("mtc_flrc_off", "FLRC OFF").readback("FLRC"),
        danger("mtc_preamble", "PREAMBLE {length}", integer("length", 6, 1024)).readback("PREAMBLE"),
        danger("mtc_syncword", "SYNCWORD {word}", text("word", 5)).readback("SYNCWORD"),
        danger("mtc_power", "POWER {dbm}", integer("dbm", -9, 31)).readback("GETTXPOWER"),
        read("mtc_txpower_get", "GETTXPOWER"),
        read("mtc_lna_get", "LNA"),
        change("mtc_lna", "LNA {mode}", text("mode", 8)).readback("LNA"),
        danger("mtc_tx", "TX {state}", toggle("state", "ON", "OFF")),
        danger(
            "mtc_rebroadcast",
            "REBROADCAST {mode}",
            choice("mode", "ALL", "ALL_SKIP", "LOCAL_ONLY", "KNOWN_ONLY", "NONE", "CORE_ONLY"),
        )
            .readback("LORA"),
        change("mtc_ignormqtt", "IGNORMQTT {state}", toggle("state", "ON", "OFF")).readback("IGNORMQTT"),
        change("mtc_clientalways", "CLIENTALWAYS {state}", toggle("state", "ON", "OFF")).readback("CLIENTALWAYS"),
        change("mtc_basetexts", "BASETEXTS {state}", toggle("state", "ON", "OFF")).readback("BASETEXTS"),
        danger("mtc_role", "ROLE {role}", choice("role", "CLIENT", "SENSOR", "ROUTER", "CLIENT_BASE", "RTR_CLIENT"))
            .readback("ROLE"),
        change("mtc_multisf", "LR2021_SF {sfs}", text("sfs", 20, optional = true)).readback("LR2021_SF"),
        danger("mtc_conv", "CONVOLUTIONAL {state}", choice("state", "ON", "ON 8", "ON 9", "OFF"))
            .readback("CONVOLUTIONAL"),
        read("mtc_g3", "G3 STATUS"),
        danger("mtc_g3_lna", "G3 LNA {state}", choice("state", "ON", "OFF", "BYPASS")).readback("G3 STATUS"),
        danger("mtc_g3_pa", "G3 PA {state}", toggle("state", "ON", "OFF")).readback("G3 STATUS"),
        change("mtc_g3_reinit", "G3 REINIT").readback("G3 STATUS"),
    )

internal val IDENTITY_COMMANDS =
    RadioCommandCategory.IDENTITY.of(
        danger("mtc_name", "NAME {long}", text("long", 36)),
        danger("mtc_owner", "OWNER {short} {long}", text("short", 4), text("long", 36)),
        read("mtc_hw", "HW"),
        read("mtc_acc", "ACC"),
        read("mtc_pos", "POS"),
        read("mtc_phone", "PHONE"),
        read("mtc_nodes", "NODES {search}", text("search", 30, optional = true)),
        read("mtc_fnode", "FNODE {node}", text("node", 30)),
        read("mtc_nodedb", "NODEDB {node}", text("node", 30)),
        read("mtc_nodes28", "NODES28"),
        read("mtc_dbinfo", "DBINFO"),
        change("mtc_fixmyinfo", "FIXMYINFO"),
        read("mtc_admins", "ADMINS"),
        read("mtc_neighbors", "NEIGHBORS"),
        danger("mtc_delnode", "DELNODE {node}", text("node", 30)),
        read("mtc_favs", "FAVS"),
        change("mtc_fav", "FAV {node}", text("node", 30)),
        change("mtc_unfav", "UNFAV {node}", text("node", 30)),
        change("mtc_ffav", "FFAV {node}", text("node", 30)),
        change("mtc_funfav", "FUNFAV {node}", text("node", 30)),
        read("mtc_ignored", "IGNORED"),
        change("mtc_ignore", "IGNORE {node}", text("node", 30)),
        change("mtc_unignore", "UNIGNORE {node}", text("node", 30)),
        change("mtc_fignore", "FIGNORE {node}", text("node", 30)),
        change("mtc_funignore", "FUNIGNORE {node}", text("node", 30)),
        read("mtc_nign", "NIGN"),
        change("mtc_nign_add", "NIGN ADD {node}", text("node", 10)).readback("NIGN"),
        change("mtc_nign_rem", "NIGN REM {node}", text("node", 10)).readback("NIGN"),
        read("mtc_share", "SHARE {node}", text("node", 30)),
        read("mtc_du", "DU {url}", text("url", 160)),
        change("mtc_addurl", "ADDURL {url}", text("url", 160)),
        read("mtc_nodecrc", "NODECRC {key}", text("key", 44)),
        read("mtc_checksig", "CHECKSIG"),
    )

internal val OBSERVE_COMMANDS =
    RadioCommandCategory.OBSERVE.of(
        read("mtc_noise", "NOISE"),
        change("mtc_freqscan", "FREQSCAN {freq} {bw}", decimal("freq", 100.0, 2500.0), decimal("bw", 7.0, 1625.0)),
        change("mtc_netscan", "NETSCAN"),
        change("mtc_clientscan", "CLIENTSCAN {seconds}", integer("seconds", 1, 600, optional = true)),
        read("mtc_rssi", "RSSI"),
        read("mtc_shortrssi", "SHORTRSSI"),
        read("mtc_rssitel", "RSSITEL"),
        read("mtc_rssilog", "RSSILOG {count}", integer("count", 1, 32, optional = true)),
        read("mtc_stats", "STATS"),
        read("mtc_sigstats", "SIGSTATS"),
        read("mtc_verifystats", "VERIFYSTATS"),
        read("mtc_crstats", "CRSTATS"),
        change("mtc_clrstats", "CLRSTATS"),
        read("mtc_transstats", "TRANSSTATS"),
        read("mtc_lcs", "LORACHIPSTATS"),
        change("mtc_lcs_reset", "LORACHIPSTATS RESET"),
        read("mtc_mqttstats", "MQTTSTATS"),
        read("mtc_searchkey", "SEARCHKEY {key}", text("key", 44)),
        read("mtc_searchrelay", "SEARCHRELAY {relay}", text("relay", 6)),
        read("mtc_relays", "RELAYS {filter}", text("filter", 4, optional = true)),
        read("mtc_packetstats", "PACKETSTATS {top}", integer("top", 1, 64, optional = true)),
        read("mtc_channelstats", "CHANNELSTATS {top}", integer("top", 1, 64, optional = true)),
        change("mtc_trace", "TRACE {node}", text("node", 30)),
        change("mtc_sendstatus", "SENDSTATUS {text}", text("text", 79)),
        change("mtc_statusps", "STATUSPS {top}", integer("top", 1, 20, optional = true)),
        read("mtc_infra", "INFRA"),
        read("mtc_modules", "MODULES"),
        read("mtc_tm", "TM"),
        read("mtc_tm_config", "TM CONFIG"),
        danger(
            "mtc_tm_set",
            "TM {key} {value}",
            choice("key", "DEDUP_INT", "CACHE_HOPS", "RATELIMIT_WIN", "RATELIMIT_MAX", "UNKNOWN_TH"),
            integer("value", 0, 86400),
        )
            .readback("TM CONFIG"),
    )

internal val TELEMETRY_COMMANDS =
    RadioCommandCategory.TELEMETRY.of(
        read("mtc_telemetry", "TELEMETRY"),
        read("mtc_env", "ENV"),
        read("mtc_powerread", "POWER"),
        read("mtc_health", "HEALTH"),
        read("mtc_sensors", "SENSORS"),
        read("mtc_metrics", "METRICS {node}", text("node", 30)),
        read("mtc_teledia", "TELEDIA"),
        change(
            "mtc_teledia_series",
            "TELEDIA {series} {minutes}",
            choice(
                "series",
                "TEMP",
                "INA",
                "VOLT",
                "CHUTIL",
                "AIRTIME",
                "INA2",
                "INA3",
                "VOLT2",
                "VOLT3",
                "MWH1",
                "MWH2",
                "MWH3",
            ),
            text("minutes", 5),
        )
            .readback("TELEDIA"),
        change("mtc_teledia_time", "TELEDIA TIME {time}", text("time", 5)).readback("TELEDIA"),
        change("mtc_teledia_repeat", "TELEDIA REPEAT {state}", toggle("state", "ON", "OFF")).readback("TELEDIA"),
        change("mtc_teledia_port", "TELEDIA PORT {port}", choice("port", "TEXT", "PRIVATE")).readback("TELEDIA"),
        change("mtc_teledia_send", "TELEDIA SEND {days}", integer("days", 0, 30, optional = true)),
        change("mtc_teledia_off", "TELEDIA OFF").readback("TELEDIA"),
        danger("mtc_teledia_clear", "TELEDIA CLEAR").readback("TELEDIA"),
    )

internal val WATCHLIST_COMMANDS =
    RadioCommandCategory.WATCHLIST.of(
        read("mtc_watch_list", "WATCH LIST"),
        change("mtc_watch_add", "WATCH ADD {node}", text("node", 30)).readback("WATCH LIST"),
        change("mtc_watch_del", "WATCH DEL {node}", text("node", 30)).readback("WATCH LIST"),
        read("mtc_watch_stats", "WATCH STATS {node}", text("node", 30)),
        read("mtc_watch_all", "WATCH ALL"),
        change("mtc_watch_reset", "WATCH RESET"),
        danger("mtc_watch_clear", "WATCH CLEAR").readback("WATCH LIST"),
    )

internal val VAULT_COMMANDS =
    RadioCommandCategory.VAULT.of(
        change("mtc_save", "SAVE"),
        danger("mtc_load", "LOAD"),
        read("mtc_vault", "VAULT"),
        read("mtc_vault_diff", "VAULT DIFF"),
        read("mtc_freeze", "FREEZE"),
        danger("mtc_freeze_set", "FREEZE {state}", toggle("state", "ON", "OFF")).readback("FREEZE"),
        danger(
            "mtc_freeze_sub",
            "FREEZE {subsystem} {state}",
            choice("subsystem", "NODEFREEZE", "WARMFREEZE", "DEVICEFREEZE", "CONFIGFREEZE"),
            toggle("state", "ON", "OFF"),
        )
            .readback("FREEZE"),
        change("mtc_dbflush", "DBFLUSH"),
        read("mtc_oxi", "OXIBACKUP"),
        change("mtc_oxi_now", "OXIBACKUP NOW"),
        danger("mtc_oxi_restore", "OXIBACKUP RESTORE {confirm}", choice("confirm", "CONFIRM", optional = true)),
        read("mtc_bd_get", "BD GET"),
        change("mtc_bd_set", "BD SET {seconds}", integer("seconds", 1, 300)).readback("BD GET"),
        read("mtc_build", "BUILD"),
        change("mtc_save_backup", "SAVE BACKUP"),
        danger("mtc_load_backup", "LOAD BACKUP"),
    )
