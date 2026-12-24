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

internal val CHANNELS_COMMANDS =
    RadioCommandCategory.CHANNELS.of(
        read("mtc_chash", "CHASH"),
        read("mtc_ch", "CH"),
        danger("mtc_chname", "CHNAME {channel} {name}", text("channel", 12), text("name", 11)).readback("CH"),
        danger("mtc_chpsk", "CHPSK {channel} {psk}", text("channel", 12), secretText("psk", 44)).secret(),
        change("mtc_addch", "ADDCH {name} {psk}", text("name", 11), secretText("psk", 44, optional = true))
            .readback("CH")
            .secret(),
        danger("mtc_delch", "DELCH {channel}", text("channel", 12)).readback("CH"),
        read("mtc_config", "CONFIG"),
        change(
            "mtc_config_interval",
            "CONFIG {key} {seconds}",
            choice("key", "NI", "TEL_D", "TEL_E", "TEL_P", "POS"),
            integer("seconds", 0, 1000000),
        )
            .readback("CONFIG"),
        change(
            "mtc_config_flag",
            "CONFIG {key} {state}",
            choice("key", "SMART", "FIXED", "GPS"),
            toggle("state", "ON", "OFF"),
        )
            .readback("CONFIG"),
        change("mtc_config_loc", "CONFIG LOC {coords}", text("coords", 40)).readback("CONFIG"),
        read("mtc_fcd", "FULLCONFIGDUMP"),
        read("mtc_st", "ST"),
        danger("mtc_uchname", "UCHNAME {channel} {name}", text("channel", 12), text("name", 11)).readback("CH"),
        danger("mtc_uchpsk", "UCHPSK {channel} {psk}", text("channel", 12), secretText("psk", 44)).secret(),
        danger("mtc_udelch", "UDELCH {channel}", text("channel", 12)).readback("CH"),
    )

internal val HARDWARE_COMMANDS =
    RadioCommandCategory.HARDWARE.of(
        read("mtc_pmgt", "PMGT"),
        danger(
            "mtc_pmgt_set",
            "PMGT {key} {value}",
            choice("key", "SAVING", "SHUTDOWN", "BT_WAIT", "SDS", "LS", "MIN_WAKE", "ADC"),
            text("value", 10),
        )
            .readback("PMGT"),
        read("mtc_wifi", "WIFI"),
        read("mtc_wifi_status", "WIFI STATUS").secret(),
        danger("mtc_wifi_state", "WIFI {state}", toggle("state", "ON", "OFF")).readback("WIFI"),
        danger("mtc_wifi_ssid", "WIFI SSID {ssid}", text("ssid", 32)).readback("WIFI"),
        danger("mtc_wifi_psk", "WIFI PSK {psk}", secretText("psk", 63)).secret(),
        read("mtc_ota", "WIFIOTA"),
        read("mtc_mcuinfo", "MCUINFO"),
        read("mtc_ram", "RAM"),
        danger("mtc_gpio_write", "GPIO W {pin} {level}", integer("pin", 0, 63), choice("level", "H", "L")),
        read("mtc_gpio_read", "GPIO R {pin}", integer("pin", 0, 63)),
        danger("mtc_gpio_mode", "GPIO M {pin} {mode}", integer("pin", 0, 63), choice("mode", "IN", "OUT", "PU")),
        change("mtc_gpio_watch", "GPIO WATCH {pin}", text("pin", 3)),
        change("mtc_ta", "TA {state} {mode}", toggle("state", "ON", "OFF"), integer("mode", 0, 2, optional = true))
            .readback("TA"),
        change(
            "mtc_ma",
            "META_ALERT {state} {mode}",
            toggle("state", "ON", "OFF"),
            integer("mode", 0, 2, optional = true),
        )
            .readback("META_ALERT"),
        change("mtc_inalm", "INALM {state}", toggle("state", "ON", "OFF")).readback("INALM"),
        read("mtc_volt", "VOLT LIST"),
        read("mtc_volt_one", "VOLT {rule}", integer("rule", 1, 4)),
        danger(
            "mtc_volt_set",
            "VOLT {rule} {volts} {edge} {action} {args}",
            integer("rule", 1, 4),
            decimal("volts", 0.0, 6000.0),
            choice("edge", "HIGH", "LOW"),
            choice("action", "CMD", "HIB", "WAKE"),
            text("args", 60, optional = true),
        )
            .readback("VOLT LIST"),
        change("mtc_volt_off", "VOLT {rule} OFF", integer("rule", 1, 4)).readback("VOLT LIST"),
        change("mtc_volt_wake", "VOLT WAKE"),
    )

internal val MESSAGING_COMMANDS =
    RadioCommandCategory.MESSAGING.of(
        change("mtc_text", "TEXT {message}", text("message", 150)),
        change("mtc_textc", "TEXTC {channel} {message}", integer("channel", 0, 7), text("message", 150)),
        change("mtc_dm", "DM {node} {message}", text("node", 12), text("message", 140)),
        danger("mtc_dmf", "DM-FORWARD {state}", toggle("state", "ON", "OFF")).readback("DM-FORWARD"),
        read("mtc_pping", "PPING"),
        change("mtc_pping_state", "PPING {state}", toggle("state", "ON", "OFF")).readback("PPING"),
        change("mtc_pping_cmd", "PPING CMD {command}", text("command", 15)).readback("PPING"),
        change("mtc_pping_emoji", "PPING EMOJI {mode}", choice("mode", "OFF", "INDIRECT", "ALWAYS")).readback("PPING"),
        change(
            "mtc_pping_flag",
            "PPING {flag} {state}",
            choice("flag", "RSSI", "SNR", "FREQERR", "FLAGS", "OM", "ALLOWDM"),
            toggle("state", "ON", "OFF"),
        )
            .readback("PPING"),
        change("mtc_pping_direct", "PPING DIRECT IGNORE").readback("PPING"),
        change("mtc_pping_remote", "PPING IGNORE REMOTE").readback("PPING"),
        change("mtc_pping_chan", "PPING CHAN {state} {channel}", toggle("state", "ON", "OFF"), integer("channel", 0, 7))
            .readback("PPING"),
        change("mtc_pping_sethex", "PPING SETHEX {mask}", text("mask", 18)).readback("PPING GETHEX"),
        read("mtc_pping_gethex", "PPING GETHEX"),
        change("mtc_play", "PLAY {melody}", text("melody", 150, optional = true)),
        change("mtc_oktomqtt", "OKTOMQTT {state}", toggle("state", "ON", "OFF")).readback("OKTOMQTT"),
        danger("mtc_goodpractices", "GOODPRACTICES"),
        read("mtc_mqtt", "MQTT"),
        change("mtc_mqtt_mode", "MQTT {mode}", choice("mode", "DEFAULT", "ALWAYS", "STRICT")).readback("MQTT"),
        change("mtc_sendpos", "SENDPOS"),
        change("mtc_sendmynode", "SENDMYNODE"),
        change("mtc_sendnode", "SENDNODE {node}", text("node", 30)),
    )

internal val AUTOMATION_COMMANDS =
    RadioCommandCategory.AUTOMATION.of(
        read("mtc_alias_list", "ALIAS LIST"),
        change("mtc_alias_set", "ALIAS SET {node} {alias}", text("node", 10), text("alias", 4)).readback("ALIAS LIST"),
        change("mtc_alias_del", "ALIAS DEL {alias}", text("alias", 4)).readback("ALIAS LIST"),
        read("mtc_macro_list", "MACRO LIST"),
        change("mtc_macro_set", "MACRO SET {name} {commands}", text("name", 8), text("commands", 100))
            .readback("MACRO LIST"),
        danger("mtc_macro_run", "MACRO RUN {name}", text("name", 8)),
        change("mtc_macro_del", "MACRO DEL {name}", text("name", 8)).readback("MACRO LIST"),
        read("mtc_group_list", "GROUP LIST"),
        change("mtc_group_add", "GROUP ADD {name}", text("name", 8)).readback("GROUP LIST"),
        change("mtc_group_rem", "GROUP REM {name}", text("name", 8)).readback("GROUP LIST"),
        danger("mtc_group_clear", "GROUP CLEAR").readback("GROUP LIST"),
        read("mtc_cron_list", "CRON LIST"),
        danger(
            "mtc_cron_per",
            "CRON ADD PER {seconds} {command}",
            integer("seconds", 60, 1000000),
            text("command", 100),
        )
            .readback("CRON LIST"),
        danger("mtc_cron_sch", "CRON ADD SCH {time} {command}", text("time", 5), text("command", 100))
            .readback("CRON LIST"),
        danger("mtc_cron_at", "CRON ADD AT {when} {command}", text("when", 12), text("command", 100))
            .readback("CRON LIST"),
        change("mtc_cron_rem", "CRON REM {id}", integer("id", 0, 15)).readback("CRON LIST"),
    )

internal val SYSTEM_COMMANDS =
    RadioCommandCategory.SYSTEM.of(
        read("mtc_help", "HELP {topic}", text("topic", 16, optional = true)),
        read("mtc_info", "INFO"),
        read("mtc_version", "VERSION"),
        read("mtc_time", "TIME"),
        change("mtc_time_set", "TIME {epoch}", integer("epoch", 1700000000, 4102444800L)).readback("TIME"),
        danger("mtc_reboot", "REBOOT"),
        read("mtc_ls", "LS"),
        read("mtc_cat", "CAT {file}", text("file", 60)).secret(),
        danger("mtc_rm", "RM {file}", text("file", 60)).readback("LS"),
        read("mtc_fs", "FS"),
    )

internal val MESHCORE_COMMANDS =
    RadioCommandCategory.MESHCORE.of(
        read("mc_info", "INFO"),
        read("mc_stats", "STATS {full}", choice("full", "FULL", optional = true)),
        read("mc_nodes", "NODES"),
        read("mc_contacts", "CONTACTS"),
        read("mc_repeaters", "REPEATERS"),
        read("mc_node", "NODE {node}", text("node", 30)),
        read("mc_path", "PATH {node}", text("node", 30)),
        change("mc_trace", "TRACE {node}", text("node", 30)),
        change("mc_ping", "PING {node}", text("node", 30)),
        change("mc_send", "SEND {target} {message}", text("target", 30), text("message", 120)),
        read("mc_drops", "DROPS"),
        change("mc_drop", "DROP {prefix}", text("prefix", 11)).readback("DROPS"),
        change("mc_undrop", "UNDROP {prefix}", text("prefix", 11)).readback("DROPS"),
        danger("mc_drop_clear", "DROP CLEAR").readback("DROPS"),
        danger("mc_relay", "RELAY {mode}", choice("mode", "ON", "OFF", "AUTO")).readback("RELAY"),
        read("mc_advert_get", "ADVERT"),
        change("mc_advert_hours", "ADVERT {hours}", integer("hours", 1, 168)).readback("ADVERT"),
        change("mc_advert_now", "ADVERT NOW"),
        read("mc_neighbors", "VECINOS"),
        change("mc_discover", "DESCUBRIR {seconds}", integer("seconds", 5, 60, optional = true)),
        change("mc_fav", "FAV {prefix} {state}", text("prefix", 11), toggle("state", "ON", "OFF", optional = true))
            .readback("FAV"),
        read("mc_key", "KEY {hex}", secretText("hex", 32)).secret(),
        read("mc_identity", "IDENTITY"),
        change("mc_pathsize", "PATHSIZE {bytes}", choice("bytes", "1", "2", "3", "DEFAULT")).readback("PATHSIZE"),
        change(
            "mc_floodmax",
            "FLOODMAX {any} {unscoped} {advert}",
            integer("any", 1, 64),
            integer("unscoped", 1, 64),
            integer("advert", 1, 64),
        )
            .readback("FLOODMAX"),
        change("mc_floodmax_default", "FLOODMAX DEFAULT").readback("FLOODMAX"),
        change("mc_ceiling", "CEILING {seconds}", integer("seconds", 5, 59)).readback("CEILING"),
        change("mc_ceiling_default", "CEILING DEFAULT").readback("CEILING"),
        read("mc_lbt", "LBT"),
        change("mc_lbt_clear", "LBT CLEAR"),
        read("mc_txdelay", "TXDELAY"),
        change("mc_twin", "TWIN {state}", toggle("state", "ON", "OFF")).readback("TWIN"),
        read("mc_cad", "CAD"),
        change("mc_cad_auto", "CAD AUTO {state}", toggle("state", "ON", "OFF")).readback("CAD"),
        change("mc_cad_offset", "CAD OFFSET {offset}", integer("offset", -8, 12)).readback("CAD"),
        change("mc_cad_probe", "CAD PROBE {value}", text("value", 7)).readback("CAD"),
        change("mc_cad_busycap", "CAD BUSYCAP {value}", text("value", 7)).readback("CAD"),
        change("mc_cad_reset", "CAD RESET"),
        read("mc_hybrid_get", "HYBRID"),
        danger("mc_hybrid", "HYBRID {mode}", choice("mode", "ON", "OFF", "MC", "MT")).readback("HYBRID"),
        read("mc_pping_status", "PPING STATUS"),
        change("mc_pping", "PPING {state}", toggle("state", "ON", "OFF")).readback("PPING STATUS"),
        change("mc_pping_set", "PPING {setting}", text("setting", 60)).readback("PPING STATUS"),
        read("mc_region_tree", "REGION TREE"),
        read("mc_region_list", "REGION LIST {filter}", choice("filter", "ALLOWED", "DENIED")),
        read("mc_region_get", "REGION GET {region}", text("region", 30)),
        change("mc_region_put", "REGION PUT {region} {parent}", text("region", 30), text("parent", 30, optional = true))
            .readback("REGION TREE"),
        danger("mc_region_remove", "REGION REMOVE {region}", text("region", 30)).readback("REGION TREE"),
        change("mc_region_allow", "REGION ALLOWF {region}", text("region", 30)).readback("REGION TREE"),
        danger("mc_region_deny", "REGION DENYF {region}", text("region", 30)).readback("REGION TREE"),
        change("mc_region_home", "REGION HOME {region}", text("region", 30, optional = true)).readback("REGION HOME"),
        change("mc_region_default", "REGION DEFAULT {region}", text("region", 30, optional = true))
            .readback("REGION DEFAULT"),
        danger("mc_region_def", "REGION DEF {tokens}", text("tokens", 100)).readback("REGION TREE"),
        change("mc_region_save", "REGION SAVE"),
        danger("mc_region_load", "REGION LOAD"),
        danger("mc_region_clear", "REGION CLEAR").readback("REGION TREE"),
        danger("mc_reset", "RESET"),
    )
