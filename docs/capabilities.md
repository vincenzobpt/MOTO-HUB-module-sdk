# Capabilities

A capability is an interface from `io.motohub.android.module` that your module returns from
`capability(type)`. The app asks for each one when it needs it. One object may implement several,
as the Android Auto module does.

| Capability | Since contract | The app asks for it when… |
|---|---|---|
| [`ModuleFeatures`](#pages-modulefeatures-and-moduleui) | 1 | it draws Modules, Settings, or the RIDE mode list |
| [`ModuleProjection`](#projection-moduleprojection) | 2 | the rider starts a projection onto the motorcycle's screen, or picks your tile for a dashboard's map panel |
| [`ModuleProjectionReach`](#panel-only-projections-moduleprojectionreach) | 20 | it decides whether your projection may run the whole screen |
| [`ModuleProjectionTile`](#your-own-map-source-tile-moduleprojectiontile) | 20 | it draws your tile in the Dashboard map card |
| [`ModuleNavigation`](#turn-by-turn-from-a-projection-modulenavigation) | 3 | the Ride Dashboard wants the projected app's guidance |
| [`ModuleAccessoryProbe`](#usb-accessories-moduleaccessoryprobe-and-moduleaccessorybridge) | 3 | the rider tests a USB head unit in Diagnostics |
| [`ModuleAudio`](#projected-audio-moduleaudio) | 6 | projected audio is shared, e.g. with the group intercom |
| [`ModuleNavigator`](#the-dashboard-on-someone-elses-screen-modulenavigator) | 7 | a third-party head unit opens MOTO-HUB through the Car App Library |
| [`ModuleAccessoryBridge`](#usb-accessories-moduleaccessoryprobe-and-moduleaccessorybridge) | 10 | diagnostics bridge a USB head unit to Android Auto |
| [`ModuleExtensions`](#adding-to-another-module-moduleextensions-and-modulebridge) | 22 | it draws the card of the module you add to, or that module asks `host.modules.extensions()` |
| [`ModuleLiveStatus`](#something-live-modulelivestatus) | 27 | it draws the Ride page |
| [`ModuleStatus`](#how-a-module-is-doing-modulestatus) | 50 | it draws Settings ▸ Modules |
| [`ModuleRideShortcut`](#a-shortcut-on-the-ride-page-modulerideshortcut) | 46 | it draws the Ride page: about every second while it shows |
| [`ModuleMapLayer`](#pins-on-the-nav-map-modulemaplayer) | 30 | the NAV map settles somewhere new, every `refreshSeconds` while it shows your layer (44), or the rider taps one of your pins |
| [`ModuleMapOverlay`](#your-data-in-the-nav-phone-only) | 32 | the rider switches your layer on in the NAV map's layers menu |
| [`ModulePlaceProvider`](#your-data-in-the-nav-phone-only) | 32 | the rider picks your source of place icons and the NAV map settles somewhere new |
| [`ModuleGeocoder`](#your-data-in-the-nav-phone-only) | 32 | the rider types in the NAV search box or drops a pin |
| [`ModuleTravelTimes`](#your-data-in-the-nav-phone-only) | 32 | the route preview lists fuel stations |
| [`ModuleMapboxAccount`](#the-riders-mapbox-account-modulemapboxaccount) | 36 | a 3D POV opens, or the rider turns on the NAV map's Mapbox switch |
| `ModuleSpeechRecognizers` | 39 | voice control starts listening for "Hey Motohub"; it opens the offline recogniser from your model folder. Native libraries in the module jar under `lib/<abi>/` are on the loader's library path |
| `ModuleVoiceBrain` | 40 | voice control needs its languages, the wake and yes/no words, or the meaning of a request. The app keeps the microphone, speech services, panel and actions (`ModuleVoiceHost`) |

Where only one module can serve (the whole-screen projection, navigator), the app takes the
**first installed** module that answers. That is a deliberate, predictable choice. A dashboard's
map panel is different: from contract 20 every installed projection module gets a tile of its
own in the Dashboard map card, and the rider picks one per screen (the motorcycle's and the
phone's).

What the host *lends* your module (its storage, log, UI, the rider's rides, the 3D scene, the
rider's AI, the NAV's routing and places, a flat map, the other modules) is not a capability: see
[contract.md](contract.md#what-the-host-lends-you) and [rides-and-scene.md](rides-and-scene.md).

---

## Pages: `ModuleFeatures` and `ModuleUi`

The app ships no words for any module. Every screen a rider sees about yours comes from here.

```kotlin
interface ModuleFeatures {
    fun features(): List<ModuleFeature>
}

class ModuleFeature(
    val id: String,
    val title: String,
    val description: String,
    val placement: ModuleFeaturePlacement,
    val screen: @Composable (onBack: () -> Unit) -> Unit
)
```

| `placement` | Where it appears |
|---|---|
| `MODULES` | Behind **About** on your module's card under Modules. The page that describes the module and its state. |
| `SETTINGS` | A row in Settings. Only for a real choice the rider makes. |
| `RIDE_MODE` | Listed with the app's own ways of driving the motorcycle's screen. |
| `NONE` | Nowhere. Reached from your own pages with `host.openFeature(id)`. |
| `RIDE_ACTION` | On a recorded trip's page, as an action on that ride (contract 14). |
| `ROUTE_ACTION` | On a route's preview, as an action on that route (contract 14). |
| `TRIPS_HEADER` | A key with your `title` at the top of Trips (contract 14): the way in to what your module **made from the rides**, its own list of them. Not a status light and not a way to your settings: use [`ModuleLiveStatus`](#something-live-modulelivestatus) and `MODULES` for those. |
| `NAV_PANEL` | A key with your `title` on the NAV map (contract 32) that opens a panel over the bottom of the map, the map still alive above. The app draws the key and the panel's frame; your `screen` fills it and its `onBack` closes it. For something glanced at while the map is open. Phone only. |
| `DASHBOARD_EDITOR` | The dashboard editor (contract 53): **New dash** and **Edit in Dash** on the app's Dashboards page and in the community open your `screen` full-screen. One editor at a time: the first module that declares it. See [`ModuleDashboards`](#editing-dashboards-moduledashboards). |

For `RIDE_ACTION` and `ROUTE_ACTION`, `host.openedFor()` says which ride or route; see
[rides-and-scene.md](rides-and-scene.md#actions-on-one-ride-or-route).

`features()` is called again after every install, so the list can depend on state. It must be
cheap, because it is called from the UI. `screen` is called with the back action the host chose:
never decide yourself what "back" means.

**Draw with `host.ui`**, so your pages look like the rest of the app and follow its changes
without a rebuild:

| `ModuleUi` | |
|---|---|
| `Screen(title, onBack) { … }` | A full page with a back link and a title, scrolling its content. |
| `Paragraph(text)` | Explanation, in the app's secondary text style. |
| `SectionLabel(text)` | A small heading between groups of rows. |
| `Fact(label, value, technical)` | A read-only line. `technical = true` for ports, paths and versions: shown so a rider can tell they are not for them. |
| `ActionRow(title, description) { … }` | A tappable row that opens something. |
| `PrimaryButton(text, enabled) { … }` | The page's main action. |
| `Backdrop(onBack) { … }` | The app's page ground (the rider's theme colour and backdrop) for a full-screen layout of your own instead of a `Screen`. Back goes to `onBack`, not out of the app (contract 12). |

None of these have default arguments, so always pass every one (see
[contract.md](contract.md#rules-that-are-easy-to-break)). Plain Compose is available for anything
genuinely your own, within the limits of [borrowed-libraries.md](borrowed-libraries.md).

Strings are yours to localise. The app's catalogue does not know them.

---

## Projection: `ModuleProjection`

For a module that can **fill the motorcycle's screen** or a **dashboard's map panel**: it produces
a picture and the app composes its own overlays on top, encodes, and streams it to the dashboard.
Android Auto is one; the Dashcam module, which only ever fills a panel, is another.

```kotlin
interface ModuleProjection {
    fun createSource(host: MotoHubModuleHost, spec: ModuleProjectionSpec): ModuleProjectionSource
    suspend fun awaken(host: MotoHubModuleHost, onProgress: (ModuleSessionDetail) -> Unit, log: (String) -> Unit)
    fun explainNoConnection(host: MotoHubModuleHost, connectedAtLeastOnce: Boolean): String
}
```

The sequence, all driven by the app's foreground service:

1. The app publishes `Preparing`, sets up its compositor, and calls **`createSource(host, spec)`**.
   - `spec.videoSurface`: draw or decode your picture here.
   - `spec.video`: the negotiated geometry (`preset`, `densityDpi`, video and touch size, margins).
   - `spec.onVideoReady()`: call it once the first real frame is on the surface. The app starts
     streaming to the bike from that moment.
   - `spec.onEnded(clean, userExit)`: call it when your far side goes away.
     `userExit = true` if the rider left from your own interface.
   - `spec.mapTouchToSource(x, y)`: turns an output-canvas point into your coordinates, or
     returns `null` for a point outside your picture.
   - `spec.log(line)`: the session's log.
2. The app calls **`source.start()`**. Return `false` and leave nothing running if you cannot. The
   app then publishes `Ready`.
3. The app calls **`awaken(...)`**: do whatever makes the far side connect (dial, poke an app, ask
   the rider). Report each step with `onProgress(ModuleSessionDetail(text, actionable, where,
   prerequisite))`. Mark `actionable = true` only for something the **rider must do by hand**;
   the app shows those differently. Return once connected or once there is nothing left to try.
4. If no video arrives in time, the app ends the session with **`explainNoConnection(...)`**, your
   explanation in the rider's words. That text is what they read on the side of a road.
5. While running: `sendTouch` / `sendSourceTouch` (actions in `ModuleTouchAction`), and
   `setNightMode`. Register a `ModuleKeySink` with `host.keySinks.install(...)` to receive handlebar
   and phone keys, and clear it when the projection ends.
6. `source.stop()` when the rider stops or the session fails.

`host.session` exposes the state (`Idle`, `Preparing`, `Ready`, `Streaming`, `Stopped`, `Failed`)
as a `StateFlow`. The app publishes it, and a module only reads it. Whatever you pass to
`onProgress` during `awaken` becomes the session's `startupDetail`: what the rider reads during
the "ready, but nothing yet" wait, which is the moment most likely to be mistaken for a failure.

The Android Auto module (`modules/android-auto`, `aa.plugin.AaPluginEntry`) is the reference
implementation for a whole-screen projection. The Dashcam module (`modules/dashcam`,
`dashcam.plugin.DashcamProjection`) is the one for a panel.

### In a dashboard's map panel

The same calls run when the rider picks your tile for the Ride Dashboard's map panel. `spec.video`
still describes the screen the dashboard runs on; the app scales your picture into the panel, so
draw it for that geometry and let the app fit it. A touch on the panel reaches you through `sendTouch` / `sendSourceTouch` like any other: a module with nothing to
press in its picture can use it to open its own full page, with `host.openFeature(id)` on a
lifted finger (`ModuleTouchAction.UP`). On the phone's own dashboard that page opens over the
dashboard, and the rider's Back lands on the dashboard again.

### Panel only: `ModuleProjectionReach`

Offered beside `ModuleProjection` (return the same object for both types if you like):

```kotlin
interface ModuleProjectionReach {
    val wholeScreen: Boolean
}
```

Answer `wholeScreen = false` when your picture belongs in a panel and nowhere else, a camera for
example. The app then never takes your module for *the* projection: the mode page, its settings
and its name stay with a whole-screen one, and yours is offered only as a map-source tile. A module
that does not offer this capability counts as whole-screen, as every projection did before
contract 20.

It is a capability of its own, not a member of `ModuleProjection`, because modules built before
contract 20 implement that interface and would fail on a member they never compiled.

### Your own map-source tile: `ModuleProjectionTile`

Without it your tile shows the app's generic picture of a projected screen, right for Android Auto
and wrong for most else. With it you draw the tile yourself:

```kotlin
interface ModuleProjectionTile {
    val accent: Int        // ARGB: the tile, and the card around it while chosen
    val caption: String    // one line under the tiles: what the panel will show
    fun drawPicture(canvas: android.graphics.Canvas, width: Float, height: Float, accent: Int, phase: Float)
    fun drawMark(canvas: android.graphics.Canvas, size: Float, color: Int)
}
```

- `drawPicture` paints the tile's thumbnail. `phase` runs from 0 to 1 and loops while the tile is
  chosen, for a little motion; it stays still otherwise.
- `drawMark` paints the small icon beside your module's name, in `color`.
- Both are called on the main thread, every frame while the tile animates. Allocate your `Paint`s
  and `Path`s once and only draw here. The app catches a call that throws, so a bug costs you
  your picture, not the rider's app.
- The tile's name is your manifest's `displayName`.

---

## Turn-by-turn from a projection: `ModuleNavigation`

```kotlin
interface ModuleNavigation {
    fun setGuidanceListener(listener: ModuleGuidanceListener?)
}
```

While a projected app is navigating, push `ModuleGuidance` snapshots (maneuver type, roundabout
exit, road, distances and times) to the listener. The Ride Dashboard draws them in its own turn
card. `null` means stop.

From contract 29 a snapshot can also carry the turn after the next one (`thenManeuverType`, same
vocabulary as `maneuverType`, `-1` when not sent) and the lanes at the next turn (`lanes`, left
to right, each a `ModuleGuidanceLane(maneuverType, recommended)`). The Navigation widget draws
them at the foot of its turn card when the card is tall enough. Fill them only with what the
navigating app sends. A module built for 28 or older keeps linking: the constructor without the
two fields is still there. A module that fills them declares contract **29** (ADV-SOLO 0.1.44).

---

## Projected audio: `ModuleAudio`

```kotlin
interface ModuleAudio {
    fun setAudioSink(sink: ModuleAudioSink?)
}
```

When the app asks, hand over the sound you receive: `onStreamStarted(stream, sampleRateHz,
channels)`, then `onPcm(...)` packets of **16-bit little-endian PCM**, interleaved, then
`onStreamStopped`. Streams are `MEDIA`, `GUIDANCE` and `SYSTEM`. You map your protocol's channels
onto them, so the app never learns channel numbers. The sink is called on your transport thread
and must not block. The `pcm` buffer is only valid during the call.

---

## The dashboard on someone else's screen: `ModuleNavigator`

The opposite direction from projection. The screen belongs to a third-party head unit (a
Carpuride or Chigee on the bars, a car), and MOTO-HUB puts **its own Ride Dashboard** on it through
the Car App Library.

```kotlin
interface ModuleNavigator {
    fun createSession(host: MotoHubModuleHost, cluster: Boolean): androidx.car.app.Session
}
```

The app declares the `CarAppService`, because only an APK can. For each display the head unit
offers it calls `createSession`, and your `Session` drives the templates. The dashboard itself you
get from `host.dashboard`:

- `attach(surface, width, height, densityDpi, cluster, listener)` starts drawing on a surface the
  Car App Library gave you. It returns `null` when the app cannot draw right now (a T-Box session
  is already streaming, for example); the reason arrives through `listener.onStopped`. Show it
  instead of a black screen.
- The returned `ModuleDashboardSession` takes visible and stable areas, night mode, taps, scroll,
  scale and the dashboard's own actions (`cyclePanels`, `toggleFullscreenMap`, `toggleMapZoom`),
  and `detach()`.
- `navigateTo(lat, lon, label)`, `navigateToQuery(text)`, `stopNavigating()`, `setAutoDrive(on)`
  and `distanceUnits()` answer what a head unit's assistant can ask.
- `host.guidance.setListener(...)` delivers `ModuleRideGuidance` for the head unit's own trip
  card.

### Raw touches and keys: `ModuleDashboardPointer` (contract 33) and `ModuleDashboardArrows` (35)

From ADV-SOLO 0.1.46 the session `attach` returns also implements `ModuleDashboardPointer`. Reach
it with `as?`: an older app never matches, and you keep sending taps and scrolls.

```kotlin
interface ModuleDashboardPointer {
    fun pointer(action: Int, x: Float, y: Float, eventTimeMillis: Long)  // first finger, surface pixels
    fun input(id: String): Boolean   // "handlebar.next", ".previous", ".select", ".back"
}
interface ModuleDashboardArrows      // marker, contract 35: input() also takes ".up", ".down", ".left", ".right"
```

`pointer` takes `MotionEvent.ACTION_DOWN`, `ACTION_MOVE`, `ACTION_UP` and `ACTION_CANCEL` as they
come, with `eventTimeMillis` in the `SystemClock.uptimeMillis` timebase, on the main thread. A module
that sends raw touches stops sending `tap` and `scroll`: the app decides what a gesture is. Pinch
stays on `scale`. `input` returning false means the dashboard has nothing bound to that key; do what
you did before (cycle the panels, toggle the map).

From ADV-SOLO 0.1.47 the session is also a `ModuleDashboardArrows`. Check with `is`: when it
matches, send the head unit's arrows as `handlebar.up`, `.down`, `.left` and `.right`, and a touch
dashboard moves its focus the way the arrow points. Without it, send next and previous.

### Keeping the app alive: `host.keepAlive` (contract 34)

A head unit session, or anything long a module runs from its own page, dies when Android stops a
background app. `host.keepAlive(reason)` keeps MOTO-HUB in the foreground with a notification
titled `reason` and returns an `AutoCloseable`: close it when the run ends (closing twice is
harmless). Call it from the rider's tap, on the main thread, because Android refuses to start a
foreground service once the app is in the background. A refusal is logged and the handle still
closes cleanly. Needs ADV-SOLO 0.1.47 or later.

Sideloaded Car App Library apps only appear on a head unit with Android Auto's developer
"Unknown sources" enabled on the phone. Distribution through the store is a separate matter.

---

## USB accessories: `ModuleAccessoryProbe` and `ModuleAccessoryBridge`

Diagnostics. The app owns the USB accessory, because Android gives the permission and the intent
to it, and hands your module its two streams (`ModuleAccessoryStreams`: `input`, `write`,
`close`).

- `probe(host, streams)`: does this accessory speak your protocol? Return a
  `ModuleProbeOutcome(success, detail)`, where `detail` is a sentence a diagnostics report can
  carry.
- `bridge(host, streams)`: sit between the accessory and something else and report what passes.

Neither may start a session.

---

## Something live: `ModuleLiveStatus`

For a module that **does something while the rider rides** and should show it: sending the
position to a server, recording. The app draws a small animated pill at the top of the Ride page
for as long as your state holds a value, on every page of the Ride tab, with or without a
session. Tapping it opens the feature you name.

```kotlin
interface ModuleLiveStatus {                       // a capability, since contract 27
    val live: StateFlow<ModuleLiveState?>          // null while nothing is live
}

class ModuleLiveState(
    val label: String,                             // short: your module's name is usually enough
    val featureId: String? = null                  // one of your features, opened on a tap
)
```

Keep one `MutableStateFlow` and set it from wherever the work starts and stops; any thread will
do. The app draws the pill itself, the same for every module, so `label` is the only thing you
choose: the pill already says "live", so do not repeat it. A module that answers
`ModuleLiveStatus` declares contract **27**, and needs ADV-SOLO 0.1.40 or later.

---

## How a module is doing: `ModuleStatus`

For a module whose **state the rider wants to see in the list of modules**: online or offline,
a sensor connected or not, recording or idle. The app draws it on your module's card in
Settings ▸ Modules, all the time, quiet states included. It is not drawn on the Ride page: that
is what [`ModuleLiveStatus`](#something-live-modulelivestatus) is for.

```kotlin
interface ModuleStatus {                           // a capability, since contract 50
    val status: StateFlow<ModuleStatusState?>      // null: nothing to say
}

class ModuleStatusState(
    val level: ModuleStatusLevel,                  // the colour of the mark
    val label: String,                             // one or two words: "Online", "Connected"
    val detail: String? = null                     // a line under it: "Sunday group · 4 riders"
)

enum class ModuleStatusLevel { ACTIVE, READY, CONNECTING, ATTENTION, OFF }
```

`ACTIVE` is green and pulses (in touch, sending, recording), `READY` is green and still,
`CONNECTING` amber, `ATTENTION` red (something needs the rider), `OFF` grey. Keep one
`MutableStateFlow` and set it from anywhere. A module that answers `ModuleStatus` declares
contract **50**, and needs ADV-SOLO 0.1.77 or later; to keep loading on an older app, hand the
capability out by class name, as `ModuleRideShortcut` explains.

---

## A shortcut on the Ride page: `ModuleRideShortcut`

For a module the rider **goes back to while riding**: a group ride's rooms, say. The app puts
one card under Connect, beside "Hey Motohub" when the Voice module is installed and the whole
width otherwise, never taller than the Connect card. A tap opens `featureId` full-screen, as a
feature opened from Modules. Nothing shows while `shown()` is false.

```kotlin
interface ModuleRideShortcut {                     // a capability, since contract 46
    val featureId: String                          // one of your features, opened on a tap
    fun shown(): Boolean                           // false hides the card
    fun title(): String                            // "Go to your Paddock"
    fun subtitle(): String                         // "Riding with Sunday group", "3 rooms"
    fun badge(): Int = 0                           // unread messages, on the icon ("99+" above 99)
    fun alert(): String? = null                    // "Luca: Stop": in place of the subtitle, in amber
    fun alertUrgent(): Boolean = false             // an emergency: the alert in red, its mark pulsing
    fun liveSinceMillis(): Long = 0                // > 0: sharing the position since then (epoch ms)
    fun icon(sizePx: Int): Bitmap? = null          // square; null draws a generic module glyph
}
```

The app asks every member but `icon` about once a second while the Ride page is in front (there
is a timer), on the main thread: answer from fields you already hold, never from disk or the
network. `icon` is asked once, off the main thread, and kept until your module's version
changes. The app draws the badge, the alert mark, the timer ("Sharing · 12:34", "1:05:12" past
an hour) and a soft glow while `liveSinceMillis` is above 0, all over your static icon; your
title, subtitle and alert are shown as you wrote them. A member that throws gets its default
(`shown` that throws hides the card). When several modules answer, the first by id that is
shown wins. A module that answers `ModuleRideShortcut` declares contract **46**, and needs the
ADV-SOLO 0.1.73.

---

## A motion sensor on the motorcycle: `ModuleMotionSource`

For a module that reads an IMU **fixed to the motorcycle** - over Bluetooth, USB, anything. While
it streams, MOTO-HUB records lean, g-forces and yaw rate from it in every trip instead of from the
phone, switches the phone's motion sensors off (its barometer stays), and the Ride Dashboard's
lean, pitch, g-force and compass widgets show it. When the stream stops for a second and a half
the phone takes over by itself; each record in the trip says which source it came from.

```kotlin
interface ModuleMotionSource {                     // a capability, since contract 43
    fun addMotionListener(listener: ModuleMotionListener)
    fun removeMotionListener(listener: ModuleMotionListener)
}

fun interface ModuleMotionListener { fun onMotion(sample: ModuleMotionSample) }

class ModuleMotionSample(
    val elapsedRealtimeNanos: Long,                // SystemClock.elapsedRealtimeNanos()
    val leanDegrees: Float,                        // + right
    val pitchDegrees: Float,                       // + nose up
    val forwardG: Float, val leftG: Float, val upG: Float,   // specific force: 0, 0, +1 at rest
    val rollRateRadiansPerSecond: Float,           // right-hand about forward: + leaning right
    val pitchRateRadiansPerSecond: Float,          // right-hand about left: + nose DOWN
    val yawRateRadiansPerSecond: Float,            // right-hand about up: + turning left
    val magneticHeadingDegrees: Float? = null,
    val zeroed: Boolean = false                    // the rider zeroed it upright
)
```

The axes are the **motorcycle's** (x forward, y left, z up): undo the way your sensor is mounted
before you call the listener, with your own switches or a zero if the sensor cannot know. Send
what the sensor measures, gravity included; the app takes gravity out and turns the vector to the
road itself, so every source reaches a trip the same way. Call the listener from any thread, as
often as the sensor reports (20 Hz is plenty), and never let it throw back into your code. A
module that answers `ModuleMotionSource` declares contract **43**. The WT9011 module in
[`modules/wt9011`](../modules/wt9011) is a complete example.

---

## Pins on the NAV map: `ModuleMapLayer`

For a module that knows **where things are**: photos from the rider's own server, places from a
service, anything with a position. The app draws your pins on the NAV map in the same style as
its own, and lists your layer by `title` in the map's layers menu, where the rider switches it
on and off.

```kotlin
interface ModuleMapLayer {                         // a capability, since contract 30
    val title: String                              // the name in the layers menu: "Immich photos"
    fun pinsNear(latitude: Double, longitude: Double, radiusMeters: Int, limit: Int): Array<ModuleMapLayerPin>
    fun onPinTap(pinId: String)                    // main thread; usually host.openFeature(...)
    fun pinImage(pinId: String, sizePx: Int): Bitmap? = null   // contract 31: a photo instead of the symbol
    val refreshSeconds: Int get() = 0              // contract 44: above 0, pinsNear is asked again on that period
    val live: Boolean get() = false                // contract 45: people/things that move, drawn on top
}

class ModuleMapLayerPin(
    val id: String,                                // yours, handed back to onPinTap and pinImage
    val latitude: Double,
    val longitude: Double,
    val colorArgb: Int,
    val symbol: String,                            // one emoji drawn inside the pin: "📷"
    val label: String                              // beside the pin, or a badge on its photo; "" for none
)
```

`pinsNear` is asked each time the map settles somewhere new, on a background thread: it may
block on the network, and each answer replaces the previous one. Return at most `limit` pins,
or an empty array. `pinImage` is asked off the main thread too, and the app keeps what it gets,
so a pin is not asked again while the rider pans; `null` keeps the symbol.

Pins that move on their own - the other riders of a group ride - set `refreshSeconds` above 0
(contract 44): while the map shows the layer, `pinsNear` is asked again every that many seconds,
not only when the map settles. The app reads it once, when the map opens. Keep it at a few
seconds or more, and answer from memory: the call runs on every period.

Such pins are people, not photos: set `live = true` (contract 45) and the flat map draws them
above everything else, never grouped with places or photos and never hidden by a collision, each
as its `pinImage` (a round avatar) or its coloured pin, with the `label` beside it. The Ride
Dashboard's maps on the motorcycle's screen draw live pins too, since ADV-SOLO 0.1.73: the flat,
MapLibre and 3D POV maps and the north-up mini map show each as a dot in `colorArgb`
with its `label`, asking `pinsNear` around the rider every few seconds while the layer is on in
the layers menu, so `pinsNear` may be called from two places at once. To show the
rider one of them, `host.showOnMap(latitude, longitude)` opens the NAV centred there, with no
destination. A feature with `ModuleFeaturePlacement.NAV_MENU` is listed first in the NAV's app
menu (the grid button beside the microphone), the way back to a module during a ride.

To send the rider to a place, call `host.navigateTo(latitude, longitude, label)` (contract 31):
the NAV opens with that point as the destination and its route preview on screen. Nothing is
guided until the rider starts the ride.

A layer declares contract **30**; pictures and `navigateTo` need **31**. Both need ADV-SOLO
0.1.44 or later. A layer built against 30 has no `pinImage`, and the app draws it with symbols.
The [Immich module](../modules/immich) is the complete reference.

---

## Your data in the NAV, phone only

Four capabilities (contract 32) let a module put a service's data into the NAV itself: tiles over
the map, a source of place icons, search, and drive times. All four are declared in
`ModuleProviders.kt`.

```kotlin
interface ModuleMapOverlay {                       // tiles over the NAV map
    val title: String                              // the switch in the layers menu: "Traffic"
    val attribution: String                        // a corner of the map while drawn: "© Example"
    fun tiles(dark: Boolean): Array<ModuleOverlayTiles>   // https URL templates with {z}/{x}/{y}
}

interface ModulePlaceProvider {                    // "Place icons: <title>" in the layers menu
    val title: String
    val attribution: String                        // the foot of a place's sheet
    fun categories(): Array<String>                // ModulePoiCategory names you answer
    fun nearby(latitude: Double, longitude: Double, radiusMeters: Int,
               categories: Array<String>, limit: Int): ModulePoiAnswer
    fun details(placeId: String): Map<String, String>?   // asked when the sheet opens
}

interface ModuleGeocoder {                         // before the app's own search
    val attribution: String
    fun suggest(query: String, nearLatitude: Double, nearLongitude: Double, limit: Int): ModuleGeocodeResult
    fun search(query: String, nearLatitude: Double, nearLongitude: Double, limit: Int): ModuleGeocodeResult
    fun reverse(latitude: Double, longitude: Double): String?
}

interface ModuleTravelTimes {                      // ranks places the app already has
    val attribution: String
    fun secondsTo(fromLatitude: Double, fromLongitude: Double,
                  toLatitudes: DoubleArray, toLongitudes: DoubleArray): DoubleArray?
}
```

**The app's promise.** What these give stays on the phone. The app never shows it on the
motorcycle's screen (the Ride Dashboard, Android Auto, a projection), never writes it to its own
storage (recent places, trip names, saved routes) and never lends it to another module. When the
rider navigates to or saves a place one of these named, the app keeps the coordinates and finds
its own name for them. Drive times rank places; the NAV's own routing draws and guides the way.
That is what lets a service whose terms allow its data on a phone, but not in a vehicle, sit
behind these interfaces. Keep your side of it: hold results in memory only, and show the
service's attribution string where the terms ask for it.

A place's `tags` use OpenStreetMap's words (`opening_hours`, `phone`, `website`, `addr:street`),
so the place sheet reads your places as it reads any other. Answers that cannot be given are
ordinary answers: `ok = false`, `exhausted = true` when the month's allowance is used up (the app
falls back on its own sources), `null`, an empty array. Every call is made off the main thread.

`ModulePlaces.mapCenter()` (contract 32) gives where the NAV map rests, `[latitude, longitude,
zoom]`, for a `NAV_PANEL` about what the rider is looking at; the app draws a small ring at the
map's centre while a panel is open. `ModulePlaces.livePosition()` gives the phone's latest GPS
fix, at most ten seconds old, for one that follows the rider. These need ADV-SOLO 0.1.45 or later. The
[TomTom module](../modules/tomtom) is the complete reference.


---

## A route for the rider: `ModuleRouteImport`

Contract 52: a track from your module (the one a group follows, say) saved among the rider's own
routes, with turn instructions from its shape as for an imported GPX file, and previewed in the
NAV. The rider starts it from there. The app's host implements it:

```kotlin
interface ModuleRouteImport {
    fun openRoute(
        key: String, title: String,
        latitudes: DoubleArray, longitudes: DoubleArray, altitudesMeters: DoubleArray
    ): Boolean                                     // call it from the rider's tap, on any thread
}

val routes = host as? ModuleRouteImport            // null: no such door on this app
```

A second call with the same `key` replaces the route saved before. `altitudesMeters` is empty when
unknown, otherwise one per point. `false`, and nothing saved, when the line is not a route: fewer
than two points, arrays that do not pair up, more than `MAX_POINTS` (50 000), or a position that
does not exist. A module that calls it declares contract **52** (ADV-SOLO 0.1.80 or later); to keep
loading on an older app, look the class name up (`Class.forName`) before naming the type.

---

## The rider's Mapbox account: `ModuleMapboxAccount`

Contract 36 lets a module hand the app the rider's own Mapbox token. With one, the 3D POV (the trip
replay's on the phone and the Ride Dashboard's on the motorcycle's screen) and, from ADV-SOLO
0.1.48, the NAV map's **Mapbox** switch load Mapbox GL JS from Mapbox's CDN and draw Mapbox
Standard: terrain, trees, landmarks and light by the hour. Declared in `ModuleMapbox.kt`.

```kotlin
interface ModuleMapboxAccount {
    fun accessToken(): String?   // the rider's public "pk." token, or null while not set up or switched off
    fun countMapLoad()           // a Mapbox map was opened: one billed load, for your meter
}
```

Unlike the NAV data above, this is drawn on the TFT too: the token is the rider's, under the
rider's own Mapbox account and terms. `accessToken` is asked on any thread whenever a map opens, so
answer from memory, never from the network. Only `pk.` tokens reach the page, and the app masks
them in its logs. If Mapbox GL JS cannot be reached or the style fails, the page falls back on the
app's own map. The [MapOpt module](../modules/mapopt) is the complete reference: token check,
sealed storage, an on/off switch and a monthly meter. Needs ADV-SOLO 0.1.48 or later.
---

## Editing dashboards: `ModuleDashboards`

Contract 53: for a module that **is** a dashboard editor. The module's dashboards are the ones the
app lists, selects and draws on the motorcycle: one list, no copy to keep in step. A dashboard
crosses as its `.mhd` file, and every install passes the same checks as a file the rider imports.
Declare a feature with `ModuleFeaturePlacement.DASHBOARD_EDITOR` and reach the interface from the
host:

```kotlin
val dashboards = host as? ModuleDashboards         // null: no such door on this app
```

| `ModuleDashboards` | |
|---|---|
| `list()` | The dashboards the rider added, newest first. `madeInDash`: it carries a `look.json`. |
| `read(id)` | The stored `.mhd`, never with the rider's photos laid over it. |
| `install(bytes, replacing)` | Validates and keeps it, without selecting it. `replacing` is the id before a rename: for the rider's own Dash file their choices move to the new id; a community or built-in dashboard is kept and the edit becomes a copy. |
| `delete(id)` | Removes a dashboard the rider added. |
| `version()` | Changes whenever the list does. |
| `motorcycleScreen()` | Size and shape (`RECT`, `ROUND`, `ROUNDED`) of the motorcycle's screen, or null when never learned. |
| `previewOnMotorcycle(bytes)` | A draft on the motorcycle's screen, gone after 45 seconds unless sent again. Null when shown, otherwise why not. It waits for the screen: call it off the main thread. |
| `stopPreview()` | Back to the rider's dashboard. The app also does this when the editor closes. |
| `phoneApps()` | The apps a dock button can open, as JSON. |
| `opened()` | What the rider opened the editor on: their own dashboard (id), a community one (bytes) or a new one. Read it when your screen opens. |

A module that declares the editor declares contract **53** and needs ADV-SOLO 0.1.80 or later.

---

## Adding to another module: `ModuleExtensions` and `ModuleBridge`

A module can put something of its own **inside another module**, without that module having to
know it exists: a simulator that adds "Simulate this ride" to a film maker, a tool that adds a
page to a logbook. The module being added to does not need to be rebuilt, or even to support
extensions at all. It only needs an id.

```kotlin
interface ModuleExtensions {                       // a capability, since contract 22
    fun extensions(): List<ModuleExtension>
}

class ModuleExtension(
    val targetModuleId: String,                    // the module you add to
    val feature: ModuleFeature                     // the entry, and the screen it opens
)
```

**Your side.** Answer `ModuleExtensions` from `capability(type)` and return one `ModuleExtension`
for each thing you add. `targetModuleId` is the **id of the module you aim at**, as its manifest
gives it. The `feature` is an ordinary [`ModuleFeature`](#pages-modulefeatures-and-moduleui):
its `title` and `description` are what the rider reads, its `screen` is what opens. An extension
`feature` is **not** part of your own `ModuleFeatures`, so the app does not place it anywhere
else; use `ModuleFeaturePlacement.NONE` for it. The app asks each time it needs the
list, so it may depend on state; keep it as cheap as `features()`.

The target need not know you. The app lists what is aimed at a module on that module's own card
under Modules, in your words. An extension aimed at a module that is not installed is simply
never shown.

**The target's side.** A module that wants to draw what others add to it asks the host:

```kotlin
val added: List<ModuleExtensionEntry> = host.modules.extensions()   // moduleId, featureId, title, description
added.forEach { entry -> /* draw a row or a button with entry.title and entry.description */ }
host.modules.openExtension(entry)                                   // when the rider chooses one
```

`extensions()` returns only the entries aimed at **your** module's id, in the order the offering
modules were installed. A module that breaks while being asked is skipped, so one broken module
cannot empty the list. `openExtension(entry)` opens the offered screen, and its Back
closes it. A target that does not call these still shows the entries
on its card under Modules.

### Opening another module's feature on a ride: `openFeatureOn`

```kotlin
interface ModuleBridge {
    fun isInstalled(moduleId: String): Boolean
    fun openFeatureOn(moduleId: String, featureId: String, entry: ModuleRideEntry): Boolean
    fun extensions(): List<ModuleExtensionEntry>
    fun openExtension(entry: ModuleExtensionEntry)
}
```

`openFeatureOn` opens the feature `featureId` of module `moduleId` **on a ride or route**,
exactly as if the rider had chosen it from that ride's page: the feature reads the ride through
`host.openedFor()` (see [rides-and-scene.md](rides-and-scene.md#actions-on-one-ride-or-route)),
so it should be a `RIDE_ACTION` or `ROUTE_ACTION` feature. The rider's Back leaves it and lands
on the screen beneath, not on your module.

- It returns `false` when the module is not installed or has no such feature, so ask
  `isInstalled` first and offer the button only when it is there.
- **The `entry` must be one your module received from `ModuleRideLibrary`**
  (`recordedRides`, `savedRoutes`, `activeRoute` or `openedFor()`), never one you built: the app
  reads its `kind` and `id` to find the ride. For a ride you just saved with
  [`ModuleRideWriter`](rides-and-scene.md#writing-rides-and-routes-moduleridewriter), list
  `host.rides.recordedRides(limit)` again and take the entry whose `id` is the one you were
  given.
- You need to know the other module's id and the id of the feature, which is why this is for
  modules that are published together or document those ids.

None of these have default arguments, so always pass every one (see
[contract.md](contract.md#rules-that-are-easy-to-break)). A module that uses `host.modules` or
answers `ModuleExtensions` declares contract **22**, and needs ADV-SOLO 0.1.33 or later.
