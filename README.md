# MOTO-HUB module SDK

Everything you need to write a **module** for [MOTO-HUB ADV-SOLO](https://github.com/vincenzobpt/MOTO-HUB-ADV-SOLO-releases), the Android app that connects
a phone to a motorcycle's TFT dashboard.

[![Discord](https://img.shields.io/badge/Discord-module%20ideas%20%26%20help-5865F2?logo=discord&logoColor=white)](https://discord.gg/FzhXZtPhC8)
[![Facebook](https://img.shields.io/badge/Facebook-follow%20the%20page-1877F2?logo=facebook&logoColor=white)](https://www.facebook.com/motohub.techub.eu/)
[![Website](https://img.shields.io/badge/website-motohub.techub.eu-111111)](https://motohub.techub.eu)
[![Module catalogue](https://img.shields.io/badge/catalogue-MOTO--HUB--modules-e10600)](https://github.com/vincenzobpt/MOTO-HUB-modules)

A module is a single file (`.mhm`) that MOTO-HUB downloads or installs from storage and **loads
into its own process while it runs**. It can add pages to the app, fill the motorcycle's screen
(Android Auto is a module), put the Ride Dashboard on a third-party head unit, receive
turn-by-turn guidance and projected audio, turn the rider's rides into 3D films, and more. The app itself knows nothing about any
particular module: it asks for *capabilities* by interface and draws whatever the module offers.

## What is in this repository

| Path | What | Licence |
|---|---|---|
| [`module-api/`](module-api) | The contract every module is compiled against. The app ships these exact classes. | Apache-2.0 |
| [`build-logic/`](build-logic) | The `motohub.module` Gradle plugin: manifest, dex, signing, `.mhm`, linkage check. | Apache-2.0 |
| [`examples/hello-module/`](examples/hello-module) | The smallest useful module: one page, one button, a file in its own storage. Start here. | Apache-2.0 |
| [`modules/android-auto/`](modules/android-auto) | The complete source of the Android Auto module MOTO-HUB installs. | **AGPL-3.0** |
| [`modules/dashcam/`](modules/dashcam) | The complete source of the Dashcam module: a Wi-Fi dashcam on the phone and in the dashboard's map panel. | **AGPL-3.0** |
| [`modules/flyby-route-simulator/`](modules/flyby-route-simulator) | The complete source of the Flyby Route Simulator: plans a route and rides it virtually. The reference for rides, routing, places, maps and extensions; see [docs/example-route-simulator.md](docs/example-route-simulator.md). | **AGPL-3.0** |
| [`modules/dawarich/`](modules/dawarich) | The complete source of the Dawarich module: sends your position to your own [Dawarich](https://dawarich.app) server while you ride, and sends recorded rides on request. | **AGPL-3.0** |
| [`modules/immich/`](modules/immich) | The complete source of the Immich module: the photos of your own [Immich](https://immich.app) server as pins on the NAV map, opened full screen with everything Immich knows about them. The reference for map layers (contract 30). | **AGPL-3.0** |
| [`modules/tomtom/`](modules/tomtom) | The complete source of the TomTom module: live traffic, places, search, drive times and road info from the rider's own free TomTom key, on the phone only. The reference for a service's data in the NAV (contract 32). | **AGPL-3.0** |
| [`modules/mapopt/`](modules/mapopt) | The complete source of the MapOpt module: the rider's own Mapbox token for the 3D POV. The reference for a Mapbox account (contract 36). | **AGPL-3.0** |
| [`modules/motion-sensor/`](modules/motion-sensor) | The complete source of the Motion sensor module: diagnostics for the ESP32 motion sensor over Bluetooth. Not in the catalogue yet. | **AGPL-3.0** |
| [`modules/wt9011/`](modules/wt9011) | The complete source of the WT9011 IMU module by [sur00t](https://github.com/sur00t): a WitMotion WT9011DCL over Bluetooth, streaming lean and g-forces into MOTO-HUB's trips and Ride Dashboard (contract 43). In the catalogue. | **AGPL-3.0** |
| [`modules/paddock/`](modules/paddock) | The complete source of Paddock: ride together, privately. Rooms opened with a QR code or a link, everyone live on the NAV map and on the motorcycle's maps, room chat and quick messages, messages kept for a rider who is offline, and voice calls to a room-mate, end to end encrypted over [Reticulum](https://reticulum.network) with no account and no server. Carries its own CPython (contract 39); the reference for live map pins, the NAV menu, the Ride page shortcut and a call with the screen off (contracts 44-47). Bundles Reticulum and LXMF under the Reticulum License; see its NOTICE.md. In the catalogue. | **MPL-2.0** |
| [`docs/`](docs) | The developer guide. | Apache-2.0 |

The contract and tooling are Apache-2.0 so that you can write a module under any licence you
like, including a closed one. The Android Auto module is AGPL-3.0 because it is derived from
[headunit-revived](https://github.com/andreknieriem/headunit-revived); its source is published
here to meet that licence, and each published version of it has a matching tag in this repository.
The Dashcam, Flyby Route Simulator, Dawarich, Immich, TomTom, MapOpt and Motion sensor modules are AGPL-3.0 by choice, and each published version is tagged the same way.

## Quick start

Requirements: JDK 17 or 21, the Android SDK (platform 36, build-tools with `d8`), `adb`, and a
phone running **[ADV-SOLO](https://github.com/vincenzobpt/MOTO-HUB-ADV-SOLO-releases/releases/latest) 0.1.25 or later**.

```bash
git clone https://github.com/vincenzobpt/MOTO-HUB-module-sdk
cd MOTO-HUB-module-sdk
./gradlew :examples:hello-module:pushModule
```

Then on the phone: **Settings ▸ 9 Modules**, turn on **Developer mode** at the bottom, **Install from a file…**, pick
`hello-0.1.0.mhm` from Download. The module's card appears; **About** opens the page it brought.

The full walk-through, including how to start your own module, is in
[docs/getting-started.md](docs/getting-started.md).

## The developer guide

1. [Getting started](docs/getting-started.md): build, install and change the example
2. [The contract](docs/contract.md): how a module is loaded, the manifest, versioning and the rules
3. [Capabilities](docs/capabilities.md): everything a module can offer
4. [Rides, the 3D scene and the rider's AI](docs/rides-and-scene.md): what the host lends a module from contract 11, from contract 22 saving rides, routing, places, sights and a flat map, from 23 drawing a film on another computer, from 26 sending a project to a computer to be edited there, and from 28 showing only the ridden line
5. [Borrowed libraries](docs/borrowed-libraries.md): what you may call, and the linkage check (**read this one**)
6. [Packaging and signing](docs/packaging-and-signing.md): the `.mhm` format, your developer key, developer mode
7. [Publishing](docs/publishing.md): getting a module into the in-app catalogue
8. [Troubleshooting](docs/troubleshooting.md)
9. [Example: the route simulator](docs/example-route-simulator.md): a module that makes rides, as a reference

## Status

The contract is at **version 58**. It only grows by appending, and the app still loads modules
built against contract 3 or later. Contracts 11 to 14 (rides, the 3D scene, ride and route
actions, the rider's AI) need ADV-SOLO 0.1.29, contract 15 (draft, real-time and H.265 video
exports) ADV-SOLO 0.1.30, contract 16 (credits in the film's credit roll) ADV-SOLO 0.1.31,
contracts 17 to 20 (the rider's figure in action, the Ultra and Real 3D finishes, projections
that fill only a dashboard panel, and their own map-source tiles), 21 (the Real 3D engine's
highest tier) and 22 (modules that make rides: saving simulated rides and routes, the NAV's
routing, place search, sights near a road and a flat map, and adding to another module) and 23
(drawing a film on a computer running MOTO-HUB Studio) ADV-SOLO 0.1.33,
contracts 24 (the weather after the rain) and 25 (one film drawn by every ready device at once)
ADV-SOLO 0.1.34, contract 26 (a project sent to a paired computer and edited there) ADV-SOLO
0.1.36, contract 27 (a live pill on the Ride page) ADV-SOLO 0.1.40, contract 28 (only the
ridden line in a film) ADV-SOLO 0.1.42, contracts 29 to 31 (lanes and the turn after in the
guidance, pins and photos on the NAV map, and a way there) ADV-SOLO 0.1.44, contract 32 (a
service's data in the NAV, on the phone only) ADV-SOLO 0.1.45, contract 33 (a head unit's
touches and keys on the dashboard) ADV-SOLO 0.1.46, contracts 34 and 35 (the app kept alive
while a module runs, and a head unit's arrows) ADV-SOLO 0.1.47, contract 36 (the rider's own
Mapbox account for the 3D POV) ADV-SOLO 0.1.48, contract 37 (the Kotlin 2.4 runtime) ADV-SOLO
0.1.54, contract 38 (the app's diagnostics report, for a module's "Send report") and 39 (native code in
a module, and offline speech recognition) ADV-SOLO 0.1.56, contract 40 (`ModuleVoiceBrain` and `ModuleVoiceHost`: voice control's languages, wake and
yes/no words and the meaning of requests live in a module) and 41 (voice control opening the app's own
pages) ADV-SOLO 0.1.58, contract 42 (the borrowed Compose moving to 1.11) ADV-SOLO 0.1.67, contract 43
(`ModuleMotionSource`, a motion sensor on the motorcycle) ADV-SOLO 0.1.72, and contracts 44
(`ModuleMapLayer.refreshSeconds`: NAV map pins that move on their own) and 45 (`ModuleMapLayer.live`
pins drawn above everything, `host.showOnMap` and `ModuleFeaturePlacement.NAV_MENU`) and 46 (a module's
shortcut on the Ride page) ADV-SOLO 0.1.73, contract 47 (the keep-alive that also holds the microphone)
ADV-SOLO 0.1.74, and contracts 48 (`ModuleGroupRide`, a group ride on the rider's dashboard) and 49
(`ModuleDashboardFrames`, the frames a dashboard listener sent) ADV-SOLO 0.1.76, and contract 50
(`ModuleStatus`, how a module is doing, on its card in Settings ▸ Modules) ADV-SOLO 0.1.77, contract 51
(`pushToken` and `ModulePushReceiver`, a push doorbell for a rider whose MOTO-HUB is in the background)
ADV-SOLO 0.1.77, contract 52 (`ModuleRouteImport`, a route handed to the rider and previewed in
the NAV) ADV-SOLO 0.1.80, contract 53 (`ModuleDashboards`, a dashboard editor in a module)
ADV-SOLO 0.1.80, and contracts 54 and 55 (`ModuleAiProvider`, a language model on the phone, and voice
control that reads the weather and messages and runs a module's own actions) ADV-SOLO 0.1.84,
contract 56 (`ModuleAiProvider.completeShowingWork`: AI on the phone shows its work) ADV-SOLO 0.1.89,
and contracts 57 and 58 (`ModulePhoneCamera`, the phone's cameras record the ride, and `ModuleRideVideo`,
video started and stopped with a ride) ADV-SOLO 0.1.91.
This SDK builds with Kotlin 2.4 and Compose 1.11, so a module built here declares **42 or later**
(contract 42 is the app that lends Compose 1.11: on an older app a Compose call fails with
`NoSuchMethodError`); a module built with Kotlin 2.0 that uses none of the newer calls can keep declaring 10 and run on
0.1.25 and later. See [docs/contract.md](docs/contract.md#versioning).

## Community

Questions and module ideas: the **[MOTO-HUB Discord](https://discord.gg/FzhXZtPhC8)**, or an issue in this repository.

- **[motohub.techub.eu](https://motohub.techub.eu)**: the MOTO-HUB website, with news, release notes and the dashboard gallery.
- **[MOTO-HUB-modules](https://github.com/vincenzobpt/MOTO-HUB-modules)**: the catalogue the app reads, where published modules live.
- **[MOTO-HUB ADV-SOLO](https://github.com/vincenzobpt/MOTO-HUB-ADV-SOLO-releases)**: the app that loads your module.
