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

internal val Z_SYSTEM_COMMANDS =
    RadioCommandCategory.Z_SYSTEM.of(
        read("zc_ver", "ver"),
        read("zc_board", "board"),
        read("zc_role", "get role"),
        read("zc_help", "help"),
        read("zc_info", "zc.info"),
        read("zc_stats", "zc.stats"),
        read("zc_tx_stalls", "zc.tx.stalls"),
        read("zc_stats_core", "stats-core"),
        read("zc_stats_radio", "stats-radio"),
        read("zc_stats_packets", "stats-packets"),
        change("zc_clear_stats", "clear stats"),
        read("zc_dc_restarts", "get dc.restarts"),
        read("zc_bootloader", "get bootloader.ver"),
        danger("zc_reboot", "reboot"),
        danger("zc_poweroff", "poweroff"),
        danger("zc_shutdown", "shutdown"),
        danger("zc_dfu", "start dfu"),
        danger("zc_ota", "start ota"),
        change("zc_ota_stop", "stop ota"),
        danger("zc_erase", "erase"),
    )

internal val Z_CLOCK_COMMANDS =
    RadioCommandCategory.Z_CLOCK.of(
        read("zc_clock", "clock"),
        change("zc_time", "time {epoch}", integer("epoch", 1700000000, 4102444800L)).readback("clock"),
        danger("zc_clkreboot", "clkreboot"),
        change("zc_advert", "advert"),
        change("zc_advert_zero", "advert.zerohop"),
        read("zc_meshtimesync_get", "get meshtimesync"),
        change("zc_meshtimesync", "set meshtimesync {value}", toggle("value", "on", "off"))
            .readback("get meshtimesync"),
        change("zc_tz", "set tz.offset {value}", decimal("value", -12.0, 14.0)).readback("get tz.offset"),
    )

internal val Z_RADIO_COMMANDS =
    RadioCommandCategory.Z_RADIO.of(
        danger(
            "zc_radio",
            "set radio {freq},{bw},{sf},{cr}",
            decimal("freq", 150.0, 2500.0),
            choice("bw", "7.8", "10.4", "15.6", "20.8", "31.25", "41.7", "62.5", "125", "250", "500"),
            integer("sf", 5, 12),
            integer("cr", 5, 8),
        )
            .readback("get radio"),
        danger("zc_freq", "set freq {value}", decimal("value", 150.0, 2500.0)).readback("get freq"),
        danger("zc_tx", "set tx {value}", integer("value", -9, 30)).readback("get tx"),
        danger("zc_dutycycle", "set dutycycle {value}", integer("value", 10, 100)).readback("get dutycycle"),
        danger("zc_af", "set af {value}", decimal("value", 0.0, 9.0)).readback("get af"),
        read("zc_txdelay_get", "get txdelay"),
        change("zc_txdelay", "set txdelay {value}", text("value", 8)).readback("get txdelay"),
        change("zc_rxdelay", "set rxdelay {value}", text("value", 8)).readback("get rxdelay"),
        change("zc_direct_txdelay", "set direct.txdelay {value}", text("value", 8)).readback("get direct.txdelay"),
        read("zc_freqerr", "get freqerr"),
        read("zc_cad_get", "get cad"),
        change("zc_cad_auto", "set cad.auto {value}", toggle("value", "on", "off")).readback("get cad.auto"),
        change("zc_cad_offset", "set cad.offset {value}", integer("value", -8, 12)).readback("get cad.offset"),
        change("zc_cad_ceiling", "set cad.ceiling {value}", integer("value", 5, 59)).readback("get cad.ceiling"),
        change("zc_cad_busycap", "set cad.busycap {value}", integer("value", 0, 90)).readback("get cad.busycap"),
        change("zc_cad_reset", "set cad.reset"),
        read("zc_cad_stats", "get cad.stats"),
        read("zc_lbt_stats", "get lbt.stats"),
        change("zc_lbt_cadsym", "set lbt.cadsym {value}", choice("value", "4", "8", "16")).readback("get lbt.cadsym"),
        change("zc_probe", "set probe.interval {value}", integer("value", 0, 255)).readback("get probe.interval"),
        change("zc_rxgain", "set radio.rxgain {value}", toggle("value", "on", "off")).readback("get radio.rxgain"),
        change("zc_femgain", "set radio.fem.rxgain {value}", toggle("value", "on", "off"))
            .readback("get radio.fem.rxgain"),
        change("zc_rxduty", "set rxduty {value}", toggle("value", "on", "off")).readback("get rxduty"),
        change("zc_extra_sf", "set extra.sf {value}", text("value", 12)).readback("get extra.sf"),
        change("zc_agc", "set agc.reset.interval {value}", integer("value", 0, 100000))
            .readback("get agc.reset.interval"),
    )

internal val Z_IDENTITY_COMMANDS =
    RadioCommandCategory.Z_IDENTITY.of(
        change("zc_name", "set name {value}", text("value", 31)).readback("get name"),
        change("zc_lat", "set lat {value}", decimal("value", -90.0, 90.0)).readback("get lat"),
        change("zc_lon", "set lon {value}", decimal("value", -180.0, 180.0)).readback("get lon"),
        read("zc_public_key", "get public.key"),
        read("zc_prv_key", "get prv.key").secret(),
        danger("zc_prv_key_set", "set prv.key {value}", secretText("value", 128)).secret(),
        change("zc_advert_loc", "set advert.loc {value}", choice("value", "none", "share", "prefs"))
            .readback("get advert.loc"),
        danger("zc_ble_name", "set ble.name {value}", text("value", 29, optional = true)).readback("get ble.name"),
    )

internal val Z_MESHCORE_COMMANDS =
    RadioCommandCategory.Z_MESHCORE.of(
        danger("zc_repeat", "set repeat {value}", toggle("value", "on", "off")).readback("get repeat"),
        danger("zc_path_hash", "set path.hash.mode {value}", choice("value", "0", "1", "2"))
            .readback("get path.hash.mode"),
        change("zc_multi_acks", "set multi.acks {value}", choice("value", "0", "1")).readback("get multi.acks"),
        read("zc_mc_neighbors", "mc.neighbors"),
        change("zc_mc_ping_enabled", "mc.ping.enable {state}", toggle("state", "on", "off", optional = true))
            .readback("mc.ping.enable"),
        change("zc_mc_ping_on", "mc.ping.enable on {command}", text("command", 15)).readback("mc.ping"),
        change("zc_mc_ping_trigger", "mc.ping.trigger {command}", text("command", 15)).readback("mc.ping.trigger"),
        read("zc_mc_ping", "mc.ping"),
        change("zc_ping_snr", "zc.ping.snr {state}", toggle("state", "on", "off", optional = true))
            .readback("zc.ping.snr"),
        change("zc_ping_rssi", "zc.ping.rssi {state}", toggle("state", "on", "off", optional = true))
            .readback("zc.ping.rssi"),
        change("zc_ping_direct", "zc.ping.ignore.direct {state}", toggle("state", "on", "off", optional = true))
            .readback("zc.ping.ignore.direct"),
        change("zc_ping_remote", "zc.ping.ignore.remote {state}", toggle("state", "on", "off", optional = true))
            .readback("zc.ping.ignore.remote"),
    )

internal val Z_MESHTASTIC_COMMANDS =
    RadioCommandCategory.Z_MESHTASTIC.of(
        danger("zc_mt_enable", "mt.enable {state}", toggle("state", "on", "off", optional = true))
            .readback("mt.enable"),
        change("zc_mt_role", "mt.role {role}", choice("role", "client_mute", "client", optional = true))
            .readback("mt.role"),
        danger("zc_mt_relay", "mt.relay {mode}", choice("mode", "off", "essential", "all", optional = true))
            .readback("mt.relay"),
        change("zc_mt_opaque", "mt.relay.opaque {state}", toggle("state", "on", "off", optional = true))
            .readback("mt.relay.opaque"),
        change("zc_mt_hops", "mt.hops {hops}", integer("hops", 0, 7, optional = true)).readback("mt.hops"),
        change("zc_mt_zerohop", "mt.zerohop {mode}", choice("mode", "off", "auto", optional = true))
            .readback("mt.zerohop"),
        change("zc_mt_zerohop_add", "mt.zerohop.add {node}", text("node", 9)),
        change("zc_mt_zerohop_remove", "mt.zerohop.remove {node}", text("node", 9)),
        danger("zc_mt_zerohop_clear", "mt.zerohop.clear"),
        change("zc_mt_nodeinfo", "mt.nodeinfo"),
        change(
            "zc_mt_nodeinfo_interval",
            "mt.nodeinfo.interval {seconds}",
            integer("seconds", 0, 604800, optional = true),
        )
            .readback("mt.nodeinfo.interval"),
        read("zc_mt_channel", "mt.channel").secret(),
        change(
            "zc_mt_channel_add",
            "mt.channel.add {name} {key}",
            text("name", 11),
            secretText("key", 44, optional = true),
        )
            .secret(),
        danger("zc_mt_channel_remove", "mt.channel.remove {name}", text("name", 11)),
        read("zc_mt_stats", "mt.stats"),
        read("zc_mt_neighbors", "mt.neighbors {page}", integer("page", 1, 20, optional = true)),
        change("zc_mt_trace", "mt.trace {node}", text("node", 24, optional = true)),
        change("zc_mt_ping", "mt.ping.enable {state}", toggle("state", "on", "off", optional = true))
            .readback("mt.ping.enable"),
        change("zc_mt_ping_on", "mt.ping.enable on {command}", text("command", 15)).readback("mt.ping"),
        change("zc_mt_ping_trigger", "mt.ping.trigger {command}", text("command", 15)).readback("mt.ping.trigger"),
        read("zc_mt_ping_status", "mt.ping"),
    )

internal val Z_GPS_COMMANDS =
    RadioCommandCategory.Z_GPS.of(
        read("zc_gps", "gps"),
        read("zc_gps_get", "get gps"),
        change("zc_gps_on", "gps on").readback("gps"),
        change("zc_gps_off", "gps off").readback("gps"),
        read("zc_gps_diag", "gps diag"),
        change("zc_gps_sync", "gps sync"),
        read("zc_gps_fix", "gps fix"),
        change("zc_gps_once", "gps once"),
        change("zc_gps_period", "gps period {value}", text("value", 8, optional = true)).readback("gps period"),
        change("zc_gps_firstfix", "gps firstfix {value}", text("value", 8, optional = true)).readback("gps firstfix"),
        read("zc_gps_stats", "gps fix_stats"),
        change("zc_gps_guard", "gps guard {action}", choice("action", "on", "off", "accept", optional = true))
            .readback("gps guard"),
        change("zc_gps_fence", "gps fence {metres}", integer("metres", 0, 20000000, optional = true))
            .readback("gps fence"),
        read("zc_gps_ref", "gps ref"),
        change("zc_gps_setloc", "gps setloc"),
        change("zc_gps_advert", "gps advert {policy}", choice("policy", "none", "share", "prefs", optional = true))
            .readback("gps advert"),
        change("zc_gps_duty", "set gps duty {value}", text("value", 10)).readback("get gps duty"),
        change("zc_gps_standby", "set gps standby {value}", text("value", 10)).readback("get gps standby"),
        change("zc_gps_diag_set", "set gps diag {value}", toggle("value", "on", "off")).readback("get gps diag"),
        read("zc_sensor_list", "sensor list {start}", integer("start", 0, 200, optional = true)),
        read("zc_sensor_get", "sensor get {key}", text("key", 32)),
        change("zc_sensor_set", "sensor set {key} {value}", text("key", 32), text("value", 64)),
    )

internal val Z_BOARD_COMMANDS =
    RadioCommandCategory.Z_BOARD.of(
        read("zc_power", "power"),
        danger("zc_powersaving", "powersaving {state}", toggle("state", "on", "off", optional = true))
            .readback("powersaving"),
        danger("zc_autoshutdown", "set autoshutdown {value}", integer("value", 0, 4200)).readback("get autoshutdown"),
        change("zc_batteryalert", "set v.batteryalert {value}", text("value", 8)).readback("get v.batteryalert"),
        change("zc_vcontact", "set v.contact {value}", toggle("value", "on", "off")).readback("get v.contact"),
        change("zc_buzzer", "set buzzer {value}", choice("value", "off", "on", "vibrate", "sound"))
            .readback("get buzzer"),
        change("zc_leds", "set leds {value}", toggle("value", "on", "off")).readback("get leds"),
        change("zc_leds_radio", "set leds.radio {value}", choice("value", "tx", "rx", "all", "off"))
            .readback("get leds.radio"),
        change("zc_leds_hb", "set leds.hb {value}", choice("value", "hb", "unread", "all", "off"))
            .readback("get leds.hb"),
        change("zc_leds_bright", "set leds.brightness {value}", integer("value", 0, 100))
            .readback("get leds.brightness"),
        change("zc_display_rotate", "set display.rotate {value}", toggle("value", "on", "off"))
            .readback("get display.rotate"),
        change("zc_input_rotate", "set input.rotate {value}", toggle("value", "on", "off"))
            .readback("get input.rotate"),
        read("zc_adc_get", "get adc.multiplier"),
        danger("zc_adc", "set adc.multiplier {value}", integer("value", 0, 30000)).readback("get adc.multiplier"),
        danger("zc_adc_target", "set adc.multiplier target {millivolts}", integer("millivolts", 3000, 4400))
            .readback("get adc.multiplier"),
        danger("zc_adc_full", "set adc.multiplier full"),
        read("zc_pm", "get pm"),
        read("zc_pwr_support", "get pwrmgt.support"),
        read("zc_pwr_source", "get pwrmgt.source"),
        read("zc_pwr_boot", "get pwrmgt.bootreason"),
        read("zc_pwr_bootmv", "get pwrmgt.bootmv"),
        read("zc_mem", "get mem"),
        read("zc_wakes", "get loop.wakes"),
    )

internal val Z_WIFI_COMMANDS =
    RadioCommandCategory.Z_WIFI.of(
        read("zc_wifi_status", "get wifi.status"),
        read("zc_wifi_ip", "get wifi.ip"),
        danger("zc_wifi_ssid", "set wifi.ssid {value}", text("value", 32)).readback("get wifi.ssid"),
        danger("zc_wifi_pwd", "set wifi.pwd {value}", secretText("value", 63, optional = true)).secret(),
        read("zc_wifi_pwd_get", "get wifi.pwd").secret(),
        danger("zc_wifi_enabled", "set wifi.enabled {value}", toggle("value", "1", "0")).readback("get wifi.enabled"),
        danger("zc_wifi_clear", "set wifi.clear"),
    )
