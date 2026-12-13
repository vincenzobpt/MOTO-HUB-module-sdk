// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Vincenzo Buonomano.
// Part of the MOTO-HUB module SDK; see module-api/LICENSE.
package io.motohub.android.module

import android.content.Context
import java.io.File

/**
 * The contract every ADV-SOLO module is loaded against.
 *
 * A module is a file the app fetches and loads at runtime, in this process, through a class
 * loader whose parent is the app's own - so everything in this package resolves to the app's
 * copy on both sides. Android Auto is the first one; nothing here knows that. A module offers
 * [capabilities][MotoHubModule.capability], the app asks for the one it wants by type, and the
 * two only ever meet through an interface the app already ships.
 *
 * Rule of the road: **append, never insert or rename.** An older module answering a newer app
 * must fail on the capability it lacks, not misbehave on one it misreads.
 * See docs/contract.md in the MOTO-HUB module SDK.
 */
object MotoHubModuleContract {
    /**
     * Bump whenever anything in this package changes shape.
     *
     * 1: the initial contract.
     * 2: projection moved here from the Android Auto contract and was renamed to say what it is
     *    (ModuleProjectionSource/Spec/VideoConfig); the host gained a shared session runtime.
     *    Not an append - the shapes changed - so 1 is no longer loadable.
     * 3: the last three things the app still asked a module in Android Auto's words became
     *    ordinary capabilities: waking the far side (ModuleProjection.awaken), turn-by-turn
     *    guidance (ModuleNavigation) and the USB accessory probe (ModuleAccessoryProbe). With
     *    those moved, the app no longer ships an Android-Auto-shaped contract at all - so a
     *    module built against 2 has nothing left to talk to.
     * 4: the host gained openFeature, so a module's screen can reach another of its own. An
     *    append, and on an interface the app implements rather than the module - a module built
     *    against 3 never calls it and keeps working, which is why the minimum stayed at 3.
     * 5: the host gained ui, lending a module the app's own screen vocabulary, and features
     *    gained the MODULES placement - a page about the module, where a rider goes looking for
     *    it. Both appends, both on the app's side of the boundary.
     * 6: a module can hand over the sound of what it projects (ModuleAudio). A new capability,
     *    which an older module simply does not answer - so the minimum stays at 3.
     * 7: the other direction. A module can put the app's own Ride Dashboard on somebody else's
     *    head unit (ModuleNavigator), and to do it the host lends it the dashboard itself
     *    (MotoHubModuleHost.dashboard) and where the rider is going (MotoHubModuleHost.guidance).
     *    The capability is the module's and an older one does not answer it; both host members
     *    are appends on the app's side of the boundary - so, again, the minimum stays at 3.
     * 8: ModuleDashboardHost.setAutoDrive, so a head unit's "drive this route for me" reaches the
     *    only side that has positions to move. An append on the app's side again; the minimum
     *    stays at 3, and a module built against 7 simply never asks.
     * 9: the three things a head unit could ask for and the app had no way to answer - ending the
     *    ride it started (stopNavigating), a destination named rather than located
     *    (navigateToQuery), and which unit the rider reads distances in (distanceUnits). All
     *    appends on the app's side; the minimum stays at 3.
     * 10: ModuleAccessoryBridge, for a module that can sit between a real head unit and Android
     *    Auto and read what passes. The capability is the module's and an older one does not
     *    answer it, so the minimum stays at 3.
     * 11: the host lends the rider's rides and routes (MotoHubModuleHost.rides) and a 3D terrain
     *    scene a module can direct (MotoHubModuleHost.scene) - for a module that turns a ride into
     *    a film. Both appends on the app's side; the minimum stays at 3.
     * 12: ModuleScene.setLook (map style, relief, haze, how the track is drawn),
     *    ModuleScene.setMarkers (labelled pins on the terrain), ModuleRideLibrary.engineRpm
     *    (the OBD engine speed along a ride) and ModuleUi.Backdrop (the app's page ground for a
     *    module's own full-screen layout). Appends to interfaces the app implements; the minimum
     *    stays at 3.
     * 13: ModuleScene.export, rendering a scene's film to a video frame by frame with a module's
     *    overlay drawn over it. An append on the app's side; the minimum stays at 3.
     * 14: features can be actions on one ride or route - the RIDE_ACTION and ROUTE_ACTION
     *    placements, drawn on a recorded trip's page and on a route's preview - and the host says
     *    which one a feature was opened on (MotoHubModuleHost.openedFor). A route only previewed,
     *    neither saved nor being navigated, is ModuleRideEntry.KIND_PREVIEW_ROUTE. A scene can
     *    film through a 360° or little-planet lens (ModuleScene.setLens), be drawn by ArcGIS with its
     *    weather (ModuleScene.setEngine, setWeather), blend a second camera for dissolves
     *    (ModuleScene.setBlend), a feature can be a button at the top of Trips (the TRIPS_HEADER
     *    placement), and a module can ask the rider's own language model (MotoHubModuleHost.ai).
     *    All appends; the minimum stays at 3.
     * 15: ModuleExportSpec.draft, a lighter 3D picture for checking a film before the real export
     *    (ArcGIS: medium quality, no shadows, reflections or buildings), and realTime, captureSpeed,
     *    warmUp and hevc: a film recorded as it plays instead of frame by frame, and H.265. Appends
     *    with defaults, so a module built against 14 still constructs its spec; the minimum stays at 3.
     * 16: ModuleScene.setCredits, credit lines a module owes for what it put in a film (its music,
     *    its photos), written into the credit roll that already names the maps. An append; the
     *    minimum stays at 3.
     * 17: ModuleScene.setActionPath and ModuleSceneAction, the rider's figure playing little
     *    scenes along the film (a thumb up, a wave, a wheelie, a stop for a selfie); and the
     *    models of real motorcycles among the ModuleSceneRider figures. An append; the minimum
     *    stays at 3.
     * 18: ModuleSceneEngine.ULTRA, a third engine for ModuleScene.setEngine: MOTO-HUB's own
     *    game-grade world - the road as real road, forests, sky and weather drawn around it. A new
     *    value for an existing call; an older app clamps it to an engine it has, so the minimum
     *    stays at 3.
     * 19: ModuleRenderSettings and ModuleExportSpec.render, segments and preview: the Real 3D
     *    engine's export finish (TAA or SMAA, motion blur, depth of field, volumetric clouds,
     *    water), a render of only a few stretches of the film kept as a throw-away preview,
     *    ModuleScene.setDiagnostics and ModuleScene.setBasicMode (the live scene drawn without any
     *    effect, for a phone that stutters). Appends with defaults; the minimum stays at 3.
     * 20: ModuleProjectionReach, a projection that only fills a dashboard's panel (a camera)
     *    rather than the whole screen. Every installed projection module gets its own tile among
     *    the dashboard's map sources, and ModuleProjectionTile lets a module draw that tile itself
     *    (picture, mark, colour, caption). New capabilities, asked for and absent in older modules;
     *    the minimum stays at 3.
     * 21: ModuleRenderSettings.realistic, the Real 3D engine's highest tier for a film (ULTRA-REALISTIC).
     *    Appended with a default; the minimum stays at 3.
     * 22: ModuleRideWriter (a module saves simulated rides and routes), ModuleRouting, ModulePlaces,
     *    ModuleSights and ModuleMapHost (the NAV's routing, speed limits, elevation, place search
     *    (and the rider's last known position), the viewpoints, passes and landmarks near a road, and a flat map lent to a module), ModuleBridge and ModuleExtensions (a module opens another's feature
     *    on a ride, and adds an entry to another module), ModuleRideLibrary.isSimulated. New host
     *    members and a new capability; the minimum stays at 3.
     * 23: remote rendering. A film can be drawn on another computer on the rider's network: a module
     *    lists those computers (ModuleScene.renderServers, watchRenderServers, pairRenderServer),
     *    hands over its overlay as data (ModuleRemoteRender, ModuleExportSpec.withRemoteRender) and
     *    says where the film should be drawn (ModuleExportSpec.renderOn); ModuleExportJob.renderedOn
     *    says where it is. Appends with defaults, and none of them in an existing constructor; the
     *    minimum stays at 3.
     * 24: the look of a valley after the rain. ModuleSceneWeather.AFTER_RAIN, and ModuleRenderSettings
     *    gains the Real 3D export's wet road and its reflections, valley mist and low cloud, season,
     *    dense grass and flowers, fences, waterfalls and a colour grade. Appended with defaults that
     *    draw today's picture; the minimum stays at 3.
     * 25: spread rendering. A film can be cut into pieces drawn at the same time by several devices
     *    and put together on the phone: ModuleExportSpec.RENDER_SPREAD asks for it (RENDER_AUTO
     *    still means one device), ModuleScene.spreadDevices lists the devices it would use,
     *    ModuleRenderServer.kind and .spreads say what each device is and whether it can draw a
     *    piece, ModuleExportJob.renderedOnAll and spreadProgress say who draws and how far each one
     *    is (ModuleSpreadDevice), and renderedOn is null for such a film. Appends with defaults, none
     *    in an existing constructor; the minimum stays at 3.
     * 26: a project edited on a computer. ModuleSceneHost.remoteEditing lists the paired computers
     *    that open a module's projects (ModuleRemoteEditing.editors, watchEditors) and sends one there
     *    (send: ModuleRemoteEdit, followed through ModuleRemoteEditState, stopped or left with
     *    ModuleRemoteEditJob). A default method and new types only; the minimum stays at 3.
     * 27: a live pill on the Ride page. ModuleLiveStatus, a new capability, says what a module is
     *    doing right now (ModuleLiveState); the app draws it while it lasts. New types only; the
     *    minimum stays at 3.
     * 28: only the ridden line. ModuleScene.setTrackAhead hides the faint track still ahead of the
     *    rider. A default method only; the minimum stays at 3.
     * 29: the turn after the next one and the lanes. ModuleGuidance.thenManeuverType and .lanes
     *    (ModuleGuidanceLane), appended to the constructor; the contract-28 constructor is kept
     *    as a secondary one so older modules still link. The minimum stays at 3.
     * 30: pins on the NAV map. ModuleMapLayer, a new capability, gives the pins near the map's centre
     *    (ModuleMapLayerPin) and hears a tap on one; the app draws them and lists the layer in the
     *    map's layers menu. New types only; the minimum stays at 3.
     * 31: photos on the NAV map and a way there. ModuleMapLayer.pinImage gives a pin a picture the
     *    flat map draws instead of its symbol - a default method, and a layer built against 30, whose
     *    class has none, reads to the app as a layer without pictures - and MotoHubModuleHost.navigateTo opens the NAV on a point with its route preview,
     *    for the rider to confirm. An append on the app's side; the minimum stays at 3.
     * 32: a module's data in the NAV, on the phone only. ModuleMapOverlay (tiles over the map),
     *    ModulePlaceProvider (a source of place icons), ModuleGeocoder (search) and
     *    ModuleTravelTimes (drive times), new capabilities; ModulePlaces.livePosition (ModuleFix)
     *    and .mapCenter, default methods; ModuleFeaturePlacement.NAV_PANEL, appended. The minimum stays at 3.
     * 33: raw touch and keys from a head unit. ModuleDashboardPointer, an optional interface that
     *    the app's dashboard session implements and a module reaches with `as?`: the first finger's
     *    DOWN/MOVE/UP/CANCEL in surface pixels, and the unit's keys as handlebar inputs. New type
     *    only; the minimum stays at 3.
     * 34: MotoHubModuleHost.keepAlive, so a module running something long from its own page - a
     *    wireless head unit session above all - keeps the app in the foreground with the screen
     *    off. Without it the process is "cached" the moment the rider leaves the app, and Android
     *    kills it for CPU or freezes it within minutes. An append on the app's side; the minimum
     *    stays at 3.
     * 35: a head unit's arrows. ModuleDashboardArrows, an optional marker on the dashboard session:
     *    its input takes up, down, left and right, which move a touch dashboard's focus that way on
     *    screen. New type only; the minimum stays at 3.
     * 36: the rider's own Mapbox account. ModuleMapboxAccount, a new capability, hands the 3D POV
     *    (the trip replay's and the Ride Dashboard's) a Mapbox token; with one the stage is drawn
     *    by Mapbox GL JS with Mapbox Standard, and each map load is counted back to the module.
     *    New type only; the minimum stays at 3.
     * 37: the app is built with Kotlin 2.4, and lends a module that runtime. A module built with
     *    Kotlin 2.4 calls into its standard library (SpillingKt.nullOutSpilledVariable, for one)
     *    where an app built with 2.0 has nothing, and fails on its first coroutine there. Nothing
     *    in the contract's shape changed; the number only keeps such a module off an older app.
     *    The minimum stays at 3.
     * 38: the app's diagnostics report. ModuleDiagnosticReports, an optional interface the app's
     *    host implements and a module reaches with `as?` - or by name first, to keep loading into
     *    older apps: the rider's Support ID, and the report sent now, as "Send diagnostics now"
     *    sends it. New type only; the minimum stays at 3.
     * 39: native code in a module, and speech. A module jar may carry native libraries under
     *    `lib/<abi>/`; the app unpacks them after the signature check and makes them the module loader's library path,
     *    so System.loadLibrary from the module finds its own. ModuleSpeechRecognizers, a new
     *    capability, is the offline recogniser voice control listens for "Hey Motohub" with.
     *    New type only; the minimum stays at 3.
     * 40: voice control's mind in a module. ModuleVoiceBrain, a new capability: the languages, the
     *    wake and yes/no words, what a request means and what to answer, while the app keeps the
     *    microphone, the speech services, the panel and the actions (ModuleVoiceHost). New types
     *    only, and ModuleAi.complete with a timeout - one attempt, no retry, for a rider waiting
     *    on an answer; an append on the app's side. The minimum stays at 3.
     * 41: voice control moves around MOTO-HUB itself. ModuleVoiceHost.pages, the app's own screens
     *    (its tabs and every numbered Settings entry) the brain may open with
     *    ModuleVoiceActions.PAGE_OPEN, and VOICE_MARK_WRONG, which marks the last request in the
     *    app's voice journal for review. New members only; the minimum stays at 3.
     * 42: the Compose a module borrows from the app goes from 1.7 to 1.11 (BOM 2026.06.00, Material3
     *    1.4). Nothing in the contract's shape changed; the number only keeps a module compiled
     *    against the newer Compose off an app that still carries the older one. The minimum stays
     *    at 3: a module built against Compose 1.7 runs on 1.11.
     * 43: a motion sensor on the motorcycle. ModuleMotionSource, a new capability, streams lean,
     *    pitch, specific force and angular rate in the motorcycle's frame (ModuleMotionSample);
     *    while it streams, the trip's sensor log and the Ride Dashboard use it instead of the
     *    phone's sensors. New types only; the minimum stays at 3.
     * 44: pins that move. ModuleMapLayer.refreshSeconds: a layer above 0 is asked for its pins
     *    again on that period while the NAV map shows it, not only when the map settles somewhere
     *    new - riders of a group ride, say. A new member with a default; a layer built against an
     *    older contract keeps 0. The minimum stays at 3.
     * 45: people on the map. ModuleMapLayer.live: a live layer's pins (riders of a group ride) are
     *    drawn on the flat NAV map above everything else, never grouped with places or photos and
     *    never hidden by a collision, each with its picture and its name beside it.
     *    MotoHubModuleHost.showOnMap opens the NAV centred on a point, with no destination and no
     *    preview. ModuleFeaturePlacement.NAV_MENU lists a feature first in the NAV's app menu.
     *    New members with defaults, an append on the app's side and an appended placement; a
     *    layer built against an older contract is not live. The minimum stays at 3.
     * 46: a module's shortcut on the Ride page. ModuleRideShortcut, a new capability: under
     *    Connect, beside "Hey Motohub", while the module has something to go back to (a group
     *    ride's rooms), with its title, subtitle, unread badge, a live alert (red when urgent) and
     *    a running timer with a glow while it shares the rider's position. A tap opens one of its
     *    features. New type only, every member past the first four with a default; the minimum
     *    stays at 3.
     * 47: a voice call from the pocket. MotoHubModuleHost.keepAliveWithMicrophone, the keep-alive of
     *    contract 34 that also holds the microphone, so a module's call or radio goes on with the
     *    screen off. An append on the app's side: an older app answers it with AbstractMethodError
     *    (catch LinkageError and fall back to keepAlive). The minimum stays at 3.
     * 48: a group ride on the rider's own dashboard. ModuleGroupRide, a new capability: the riding
     *    room's name, state and riders (distance, speed), its latest messages, and sendQuick for the
     *    one-tap messages (Stop, Fuel, Help...) a dashboard button sends. The app draws it as the
     *    Paddock card of a dash; the module owns the room and the chat. New types only; the minimum
     *    stays at 3.
     * 49: what reached the screen. ModuleDashboardFrames, implemented by a dashboard listener: the
     *    frames a module sent since attach, so the app can rebuild a scene that composes nothing
     *    into the module's surface. New type only; the minimum stays at 3.
     * 50: how a module is doing. ModuleStatus, a new capability: a level, a label and a detail
     *    line, drawn on the module's card in Settings > Modules all the time, quiet states
     *    included. New type only; the minimum stays at 3.
     * 51: a doorbell for a module whose rider is away. MotoHubModuleHost.pushToken, this install's
     *    Firebase Cloud Messaging token, which a module shares with the people who may ring this
     *    phone (Paddock: the riders of a room); ModulePushReceiver, a new capability, gets the data
     *    of a push sent to that token with "m" = the module's id and shows the notification. An
     *    append on the app's side (an older app answers pushToken with AbstractMethodError: catch
     *    LinkageError) and a new type; the minimum stays at 3.
     * 52: a route handed to the rider. ModuleRouteImport, an optional interface the app's host
     *    implements and a module reaches with `as?` - or by name first, to keep loading into older
     *    apps: a line saved among the rider's routes, with turns from its shape, and previewed in
     *    the NAV (Paddock: the track a room's leader shares). New type only; the minimum stays at 3.
     * 53: the rider's dashboards, for an editor. ModuleDashboards, an optional interface the host implements
     *    (reached with `as?`): list, read without the rider's photos, install (a rename moves the rider's
     *    choices to the new id), delete, the motorcycle's screen, a live draft on it, the phone's apps, and
     *    what the editor was opened on; ModuleFeaturePlacement.DASHBOARD_EDITOR, where the app opens it
     *    (Dashboards: New dash, Edit in Dash). New types and an enum entry; the minimum stays at 3.
     * 54: AI on the phone. ModuleAiProvider, a new capability: a language model a module runs on the
     *    phone, which the rider can pick in the app's AI settings to answer in place of an online
     *    provider (MotoHub AI). New type only; the minimum stays at 3.
     * 55: voice control does more. ModuleVoiceHost.weather (the forecast at a place) and messages (the
     *    rider's latest messages, from the notification access) with ModuleVoiceActions.MESSAGE_REPLY;
     *    ModuleVoiceBrain.carryOut, which runs the module's own actions (ModuleVoiceActions.BRAIN_PREFIX:
     *    a few steps in the apps, one confirmation); ModuleAiProvider.warmUp, called when the rider says
     *    "Hey Motohub". Calls with defaults only; the minimum stays at 3.
     * 56: AI on the phone shows its work. ModuleAiProvider.completeShowingWork: the steps in words
     *    while it answers and the pages the answer was written from, with their address. A call
     *    with a default only; the minimum stays at 3.
     * 57: the phone's cameras record the ride. ModulePhoneCamera, an optional interface the host
     *    implements (reached with `as?`): the lenses, clips into the gallery, and whether recording
     *    goes on with the app off screen (Shizuku). New types only; the minimum stays at 3.
     * 58: video recorded with a ride. ModuleRideVideo, a new capability: the ride recorder's
     *    "Start + video" starts and stops the module's filming with the ride, and the ride's page
     *    opens the module's feature on it. New type only; the minimum stays at 3.
     */
    const val CONTRACT_VERSION = 58

    /**
     * The oldest contract this app can still run.
     *
     * Without it a module built against an older, incompatible shape loads happily and then
     * throws AbstractMethodError on the first call - which is what a stale module looked like
     * before this existed, and reads to a rider as the app being broken rather than the module
     * being old. Raised only when a change is genuinely not backwards compatible; appended calls
     * do not need it.
     */
    const val MINIMUM_CONTRACT_VERSION = 3

    /**
     * Where a module keeps its own description, inside the module file itself.
     *
     * A plain entry in the zip rather than something only code can answer: the app has to be
     * able to say what a file claims to be - and refuse it - before it loads a single class
     * out of it.
     */
    const val MANIFEST_ENTRY = "META-INF/motohub-module.json"
}

/**
 * What a module says about itself, read out of [MotoHubModuleContract.MANIFEST_ENTRY] before any
 * of its code runs.
 *
 * [id] is the stable name the app installs and looks the module up by ("android-auto"), and it
 * is what a file is filed under on disk - so it may only contain characters that are safe in a
 * directory name. [version] is the module's own, and is what an update compares.
 * [contractVersion] is the [MotoHubModuleContract.CONTRACT_VERSION] it was built against.
 */
data class ModuleManifest(
    val id: String,
    val version: String,
    val contractVersion: Int,
    val entryClass: String,
    val displayName: String,
    val description: String
) {
    val isIdSafe: Boolean get() = id.isNotEmpty() && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }
}

/** Where a module's log lines go: the app's own event log, so a diagnostics report stays one log. */
fun interface ModuleLogSink {
    fun log(line: String)
}

/**
 * Keys and scroll from the phone's own controls into whatever is running.
 *
 * A module installs one of these while its projection is up and clears it when the projection
 * ends; the app keeps the registry and decides who is allowed to press. Generic because it always
 * was: a handlebar button and a phone control do not care what is on the screen.
 */
interface ModuleKeySink {
    fun sendKey(keycode: Int)
    fun sendScroll(delta: Int)
}

interface ModuleKeySinkRegistry {
    fun install(sink: ModuleKeySink)

    /** Clears [sink] if it is the installed one, or whatever is installed when [sink] is null. */
    fun clear(sink: ModuleKeySink?)
}

/**
 * The motorcycle's own access point, when a session is up.
 *
 * A projection may need to describe the network the dashboard is on - Android Auto stores it
 * against the car it is asked to remember - and only the app knows it. Null when nothing is
 * connected or the credentials are not known, which is an ordinary answer: without it there is
 * nothing truthful to say, and a module should say nothing rather than guess.
 */
class ModuleDashboardNetwork(val ssid: String, val password: String)

/**
 * What the app lends every module, whatever it does.
 *
 * [storage] is a directory of the module's own, which survives an app update and is removed when
 * the module is uninstalled. A module writes nothing anywhere else: it has no idea where the app
 * keeps its own files, and should not.
 */
interface MotoHubModuleHost {
    val context: Context
    val storage: File
    val log: ModuleLogSink

    /**
     * The session this module shares with the app: the module drives it, the app keeps it alive
     * and reports it. See [ModuleSessionRuntime].
     */
    val session: ModuleSessionRuntime

    /** Where a running projection publishes its key/scroll sender. */
    val keySinks: ModuleKeySinkRegistry

    /** The dashboard's network, or null when there is nothing truthful to report. */
    fun dashboardNetwork(): ModuleDashboardNetwork?

    /**
     * Opens another of this module's own features, by the id it filed the feature under.
     *
     * This is what makes [ModuleFeaturePlacement.NONE] mean something: a feature the app shows
     * nowhere, reached from a screen the module already has open. Without it a module could only
     * ever offer as many screens as it had places to be listed.
     *
     * Scoped to the module this host belongs to, deliberately - a module addresses its own
     * screens and cannot summon another module's. An unknown id does nothing rather than
     * throwing: the feature list is the module's own, and a typo should not take the app down.
     */
    fun openFeature(featureId: String)

    /**
     * The app's screen vocabulary, so a module's pages look like the app's. See [ModuleUi].
     *
     * A module is free to ignore it and draw with plain Compose; what it cannot do is reach the
     * app's own components, which is why this exists at all.
     */
    val ui: ModuleUi

    /**
     * The app's own Ride Dashboard, for a module that has somebody else's screen to fill.
     *
     * The mirror image of [ModuleProjection]: there the module supplies the picture and the app
     * owns the screen; here the app supplies the picture and the module owns the screen. See
     * [ModuleDashboardHost].
     */
    val dashboard: ModuleDashboardHost

    /** Where the rider is going, for a module whose host wants to draw its own turn card. */
    val guidance: ModuleGuidanceSource

    /** The rider's recorded rides and saved routes, read-only. See [ModuleRideLibrary]. */
    val rides: ModuleRideLibrary

    /** The app's 3D terrain scene, for a module that directs a camera over a track. See [ModuleSceneHost]. */
    val scene: ModuleSceneHost

    /**
     * The ride or route a [ModuleFeaturePlacement.RIDE_ACTION] or
     * [ModuleFeaturePlacement.ROUTE_ACTION] feature was opened on, handed to [rides] as it is;
     * null for a feature opened anywhere else.
     */
    fun openedFor(): ModuleRideEntry?

    /** The language model the rider set up in the app's AI settings, if any. See [ModuleAi]. */
    val ai: ModuleAi

    /** Saves simulated rides and routes into TRIPS and the NAV (contract 22). See [ModuleRideWriter]. */
    val rideWriter: ModuleRideWriter

    /** The NAV's routing, speed limits and elevation (contract 22). See [ModuleRouting]. */
    val routing: ModuleRouting

    /** The NAV's place search (contract 22). See [ModulePlaces]. */
    val places: ModulePlaces

    /** The viewpoints, passes and landmarks near a road, from OpenStreetMap (contract 22). See [ModuleSights]. */
    val sights: ModuleSights

    /** A flat map lent by the app (contract 22). See [ModuleMapHost]. */
    val maps: ModuleMapHost

    /** Other modules: whether they are installed, opening their features, their extensions (contract 22). See [ModuleBridge]. */
    val modules: ModuleBridge

    /**
     * Opens the NAV with ([latitude], [longitude]) as the destination and its route preview on
     * screen (contract 31), named [label] (empty: its coordinates). The rider starts the ride from
     * the preview as for any destination; nothing is guided until they do. Main thread or not.
     */
    fun navigateTo(latitude: Double, longitude: Double, label: String)

    /**
     * Keeps the app alive while a module runs something the rider started (contract 34): a
     * foreground service with the phone's location and a CPU wake lock, shown as an ongoing
     * notification titled [reason]. Close the handle when the run ends; closing twice is harmless.
     *
     * Call it from the rider's tap, on the main thread: Android refuses to start a foreground
     * service, and above all one with location, once the app is in the background. A refusal
     * is logged and the handle still closes cleanly - the run goes on, it is just not protected.
     */
    fun keepAlive(reason: String): AutoCloseable

    /**
     * Opens the NAV with its map centred on ([latitude], [longitude]) at street level (contract
     * 45): no destination, no route preview, nothing routed - the rider only looks, a rider of a
     * group ride, say. The module's page over the tabs makes way. Main thread or not.
     */
    fun showOnMap(latitude: Double, longitude: Double)

    /**
     * [keepAlive] that also holds the microphone (contract 47): Android lets an app record with the
     * screen off only from a foreground service of type microphone, started while the app is in
     * front. Call it from the rider's tap, like [keepAlive]; without the microphone permission it
     * is a plain [keepAlive]. Nothing is recorded by it: the module opens the microphone itself.
     */
    fun keepAliveWithMicrophone(reason: String): AutoCloseable

    /**
     * This install's Firebase Cloud Messaging token (contract 51), or null: no Google Play services,
     * a build without Firebase, or not known yet (the app asks for it at start; ask again later).
     * The token changes now and then: read it each time it is shared, not once. A push sent to it
     * whose data has "m" = this module's id reaches the module's [ModulePushReceiver].
     */
    fun pushToken(): String?
}

/**
 * The rider's own language model, as the app's AI settings configure it (an OpenAI-compatible
 * endpoint with the rider's key). The key never reaches the module: it asks, the app sends.
 */
interface ModuleAi {
    /** Whether a key and a model are set, so [complete] can be tried at all. */
    fun isReady(): Boolean

    /**
     * Sends [system] and [user] and returns the model's text, or throws with why not. Blocking:
     * call it off the main thread. [json] asks for a JSON object where the server honours it.
     */
    fun complete(system: String, user: String, maxTokens: Int, json: Boolean): String

    /**
     * [complete] for a caller that cannot wait: one attempt, no retry, failing after
     * [timeoutMillis] (contract 40). The plain [complete] reads for up to 150 s and asks again
     * when the provider is busy, right for a film's direction and wrong for a rider on the bike
     * who spoke a request a few seconds ago.
     */
    fun complete(system: String, user: String, maxTokens: Int, json: Boolean, timeoutMillis: Int): String
}

/**
 * A loaded module.
 *
 * [capability] is the whole of how the app reaches what a module does: it asks for an interface
 * it ships itself, and gets an implementation or null. Null is an ordinary answer - a module
 * built before that capability existed simply does not offer it, and the caller degrades instead
 * of failing.
 */
interface MotoHubModule {
    val manifest: ModuleManifest

    fun <T : Any> capability(type: Class<T>): T?

    /** Drops everything the module holds. The app calls it before unloading or replacing it. */
    fun release()
}

/**
 * Implemented by the class the manifest names in [ModuleManifest.entryClass]. Must have a public
 * no-argument constructor: it is built reflectively, and it is the only class in a module that is.
 *
 * [create] may run on any thread, usually a background one at app start: build objects there, and
 * leave anything that needs the main thread for later.
 */
interface MotoHubModuleEntry {
    fun create(host: MotoHubModuleHost): MotoHubModule
}

/** Convenience for the common `capability(Foo::class.java)` call. */
inline fun <reified T : Any> MotoHubModule.capability(): T? = capability(T::class.java)
