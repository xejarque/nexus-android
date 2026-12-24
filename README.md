<div align="center">

<img src="landing/img/logo.svg" alt="MeshtaCore logo" width="104" />

# MeshtaCore for Android

**One Android app for Meshtastic® and MeshCore radios, with radio diagnostics and repeater administration.**

[**Website**](https://xejarque.github.io/nexus-android/) · [Download](https://github.com/xejarque/nexus-android/releases) · [Features](#features) · [Build](#build) · [Legal](#license-and-trademarks)

</div>

MeshtaCore works with stock Meshtastic firmware and with MeshCore companion radios over Bluetooth. It does more
when the radio runs [Meshtacore](https://xejarque.github.io/meshtacore-firmware/) or
[ZephtaCore](https://xejarque.github.io/ZephtaCore/). Version **2.8.526**, Android 8.0+ (API 26), application ID
`io.github.xejarque.meshtacore`. The interface comes in seven themes.

It is maintained by xejarque and based on Jentastic, by derpyspike, which is a fork of
[Meshtastic-Android](https://github.com/meshtastic/Meshtastic-Android).

> [!NOTE]
> Meshtastic® is a registered trademark of Meshtastic LLC. MeshtaCore is an independent community project. It is
> **not affiliated with or endorsed by** Meshtastic LLC or MeshCore. Based on Meshtastic-Android, Copyright (c)
> Meshtastic LLC, and on Jentastic, modified in 2026, and distributed under the GNU GPL v3 or later.

## Features

| Area | What it adds to the official app |
| :--- | :--- |
| **Two networks** | Switch between Meshtastic (MT) and MeshCore (MC). MeshCore companion radios connect over Bluetooth. |
| **Chat** | Signal, hops, relay, frequency error and coding rate on each message, message routes on a map, MeshCore replies and reactions, scheduled messages, GIFs and an SOS alert (off by default; it does not replace emergency services). |
| **Packets** | Live Meshtastic, MeshCore and RNode traffic, decoded when you hold the key, with statistics. |
| **Routes** | Ping, manual routes and traces through chosen repeaters. |
| **Repeaters** | Log in over the air, read status and history, change settings. |
| **Console** | 496 documented commands: 350 for Meshtacore and 146 for ZephtaCore. |
| **Fleet** | Reports, vault and settings of several Meshtacore nodes, and firmware update checks with SHA-256. |
| **Wardrive** | Record which repeaters answer and where. Export to CSV or GeoJSON. |
| **Virtual companion** | Use a Meshtacore node as a MeshCore radio through its RAW tunnel. |
| **My panel** | Your nodes with the figures you choose. |

Details for each: **[feature guide](guide/features.md)**. What changed: **[releases](https://github.com/xejarque/nexus-android/releases)**.

GIFs come from GIPHY, which sees your IP address. You can turn automatic loading off.

## Compatible radios

| Firmware | What works |
| :--- | :--- |
| Meshtastic | The whole MT network, plus signal diagnostics |
| Meshtacore | MT and MC with one radio, console, vault and RAW tunnel |
| ZephtaCore companion | As a MeshCore radio, over Bluetooth |
| MeshCore companion | The MC network, over Bluetooth only |

## Install

Get the APK and `SHA256SUMS` from [Releases](https://github.com/xejarque/nexus-android/releases), or
[build it](guide/building.md). It installs next to the official Meshtastic app. It is not on Google Play or F-Droid.

```shell
sha256sum -c SHA256SUMS --ignore-missing
```

## Build

JDK 25 is required; the Nix flake provides it together with the Android SDK.

```shell
nix develop
./gradlew :androidApp:assembleFdroidDebug
```

## Docs

| Guide | What is in it |
| :--- | :--- |
| [Features](guide/features.md) | Every fork feature in detail |
| [Building](guide/building.md) | Nix and plain Gradle builds, checks, release signing, GitHub Actions, versioning |
| [Releases](guide/releases.md) | How a version is published |
| [Desktop](guide/desktop.md) | The Linux app, which has no published binaries and keeps the Jentastic name |
| [Reference](guide/reference.md) | Database changes and known limitations |
| [Developer docs](docs/en/developer/) | Architecture and contribution notes, mostly from upstream |

## Related projects

- [Meshtacore](https://xejarque.github.io/meshtacore-firmware/). Firmware. It starts from Meshtastic and adds MeshCore on the same radio, commands over the air and tools for remote nodes.
- [ZephtaCore](https://xejarque.github.io/ZephtaCore/). Firmware. It starts from ZephCore, compatible with MeshCore, and adds Meshtastic. It can host a BBS inside the repeater.
- [RemoteTerm](https://xejarque.github.io/Remote-Terminal-for-MeshCore/). Web server. Leave the radio at home and use it from the browser. This fork understands both firmwares.
- [ZephBBS](https://xejarque.github.io/zephbbs-app/). Graphical app for the BBS over radio: boards, mail and games. It has a demo in the browser.
- [zbbs](https://xejarque.github.io/zephbbs-cli/). The same BBS from a terminal window.

## License and trademarks

- **GPL-3.0-or-later**; see [LICENSE](LICENSE). The source for the published APKs is this repository.
- Based on Meshtastic-Android, Copyright (c) Meshtastic LLC and contributors, and on Jentastic by derpyspike.
  Modified in 2026.
- Meshtastic® is a registered trademark of Meshtastic LLC, used here only to describe compatibility. MeshtaCore is
  not affiliated with or endorsed by the Meshtastic project.
- Third-party licenses are listed in the app under **Settings → About → Acknowledgements**.
