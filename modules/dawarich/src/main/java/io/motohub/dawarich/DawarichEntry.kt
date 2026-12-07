// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// Part of MOTO-HUB. Free software under the GNU AGPL v3; see LICENSE.
package io.motohub.dawarich

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ComposableTarget
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.motohub.android.module.ModuleFeature
import io.motohub.android.module.ModuleFeaturePlacement
import io.motohub.android.module.ModuleFeatures
import io.motohub.android.module.ModuleLiveStatus
import io.motohub.android.module.ModuleManifest
import io.motohub.android.module.ModuleRideTrack
import io.motohub.android.module.ModuleUi
import io.motohub.android.module.MotoHubModule
import io.motohub.android.module.MotoHubModuleEntry
import io.motohub.android.module.MotoHubModuleHost

class DawarichEntry : MotoHubModuleEntry {
    override fun create(host: MotoHubModuleHost): MotoHubModule = DawarichModule(host)
}

private class DawarichModule(private val host: MotoHubModuleHost) : MotoHubModule {

    // Must agree with motohubModule { } in build.gradle.kts.
    override val manifest = ModuleManifest(
        id = "dawarich",
        version = "0.6.0",
        contractVersion = 37,
        entryClass = "io.motohub.dawarich.DawarichEntry",
        displayName = "Dawarich",
        description = "Sends your position to your own Dawarich server while you ride."
    )

    private val tracker = Tracker(host)
    private val features = DawarichFeatures(host, tracker)
    private val liveStatus = object : ModuleLiveStatus {
        override val live = tracker.pill
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> capability(type: Class<T>): T? = when (type) {
        ModuleFeatures::class.java -> features as T
        ModuleLiveStatus::class.java -> liveStatus as T
        else -> null
    }

    override fun release() = tracker.release()
}

private class DawarichFeatures(private val host: MotoHubModuleHost, private val tracker: Tracker) : ModuleFeatures {

    override fun features(): List<ModuleFeature> = listOf(
        ModuleFeature(
            id = "dawarich-settings",
            title = "Dawarich",
            description = tr("Records your rides to your own Dawarich server"),
            placement = ModuleFeaturePlacement.MODULES,
            screen = { onBack -> Page(onBack) }
        ),
        ModuleFeature(
            id = SERVER_FEATURE,
            title = tr("Server settings"),
            description = tr("Address, API key, connection test"),
            placement = ModuleFeaturePlacement.NONE,
            screen = { onBack -> ServerPage(onBack) }
        ),
        ModuleFeature(
            id = STATUS_FEATURE,
            title = tr("Status"),
            description = tr("What is waiting, what was sent, permissions"),
            placement = ModuleFeaturePlacement.NONE,
            screen = { onBack -> StatusPage(onBack) }
        ),
        ModuleFeature(
            id = "dawarich-send-ride",
            title = tr("Send to Dawarich"),
            description = tr("Sends this ride's track to your Dawarich server"),
            placement = ModuleFeaturePlacement.RIDE_ACTION,
            screen = { onBack -> SendRide(onBack) }
        )
    )

    @Composable
    private fun SendRide(onBack: () -> Unit) {
        val entry = remember { host.openedFor() }
        var status by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        // Sent whole before: the first tap only asks, the second sends again.
        var sentBefore by remember { mutableStateOf(entry?.let { tracker.sentRides.get(it.id) }) }
        var confirming by remember { mutableStateOf(false) }
        // Rides sent before this module kept a record: the server itself says whether it has them.
        var onServer by remember { mutableStateOf<Int?>(null) }
        var checking by remember { mutableStateOf(entry != null && sentBefore == null && tracker.configured) }
        LaunchedEffect(entry) {
            if (!checking || entry == null) return@LaunchedEffect
            onServer = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                tracker.pointsOnServer(entry.dateMillis, entry.dateMillis + entry.durationMillis)
            }
            checking = false
        }
        host.ui.Screen(tr("Send to Dawarich"), onBack) {
            if (entry == null) {
                host.ui.Paragraph(tr("Open this from a recorded ride."))
                return@Screen
            }
            host.ui.Fact(tr("Ride"), entry.title, false)
            host.ui.Fact(tr("Distance"), String.format("%.1f km", entry.distanceMeters / 1000.0), false)
            val previous = sentBefore
            if (previous != null) {
                host.ui.SectionLabel(tr("ALREADY SENT"))
                host.ui.Fact(tr("Sent on"), dateTime(previous.atMillis), false)
                host.ui.Fact(tr("Points"), previous.points.toString(), false)
                host.ui.Fact(tr("To"), previous.server, false)
                host.ui.Paragraph(
                    if (previous.server == tracker.serverUrl.trim()) {
                        tr(
                            "This ride is already on your server. Send it again only if you deleted it there: " +
                                "points the server already has are ignored."
                        )
                    } else {
                        tr("It went to a different server than the one set now. Send it again to put it on this one too.")
                    }
                )
            } else if ((onServer ?: 0) > 0) {
                host.ui.SectionLabel(tr("ALREADY ON YOUR SERVER"))
                host.ui.Fact(tr("Points in this ride's time"), onServer.toString(), false)
                host.ui.Paragraph(
                    tr(
                        "Your server already has points from this ride, sent earlier or by live tracking. " +
                            "Send it again only to fill gaps: points the server already has are ignored."
                    )
                )
            } else {
                host.ui.Paragraph(
                    tr(
                        "Fills any gap live tracking left. Points the server already has are ignored, " +
                            "so sending a ride twice is harmless."
                    )
                )
            }
            if (checking) host.ui.Fact(tr("Server"), tr("Checking whether it has this ride…"), false)
            if (!tracker.configured) host.ui.Paragraph(tr("Set the server address and API key on the Dawarich page first."))
            if (status.isNotEmpty()) host.ui.Fact(tr("Status"), status, false)
            if (confirming) host.ui.Paragraph(tr("Send this ride again?"))
            val askFirst = previous != null || (onServer ?: 0) > 0
            val label = when {
                busy -> tr("Sending…")
                !askFirst -> tr("Send")
                confirming -> tr("Yes, send it again")
                else -> tr("Send again…")
            }
            host.ui.PrimaryButton(label, !busy && !checking && tracker.configured) {
                if (askFirst && !confirming) {
                    confirming = true
                    return@PrimaryButton
                }
                confirming = false
                busy = true
                status = tr("Reading the ride…")
                Thread {
                    try {
                        val track = host.rides.track(entry, MAX_POINTS)
                        if (track == null) {
                            status = tr("This ride no longer exists.")
                        } else {
                            val fixes = fixesOf(entry.dateMillis, track)
                            val result = tracker.sendTrack(fixes) { status = tr("Sent %1\$s of %2\$s", it, fixes.size) }
                            status = result.message
                            if (result.complete) {
                                val sent = SentRide(System.currentTimeMillis(), fixes.size, tracker.serverUrl.trim())
                                tracker.sentRides.mark(entry.id, sent)
                                sentBefore = sent
                            }
                        }
                    } catch (e: Exception) {
                        status = tr("Failed: %1\$s", e.message)
                    } finally {
                        busy = false
                    }
                }.start()
            }
        }
    }

    private fun dateTime(millis: Long): String =
        java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
            .format(java.util.Date(millis))

    /** A recorded track as fixes. Times are milliseconds since the first point; the ride starts at [startMillis]. */
    private fun fixesOf(startMillis: Long, t: ModuleRideTrack): List<Fix> {
        val out = ArrayList<Fix>(t.latitudes.size)
        for (i in 0 until t.latitudes.size) {
            if (t.latitudes[i].isNaN() || t.longitudes[i].isNaN()) continue
            val kph = t.speedsKph[i]
            out.add(
                Fix(
                    t.latitudes[i], t.longitudes[i], (startMillis + t.timesMillis[i]) / 1000L, -1f,
                    t.altitudesMeters[i], if (kph.isNaN()) -1f else kph / 3.6f, -1f, -1f, false
                )
            )
        }
        return out
    }

    /** Re-reads the tracker every second: it works on its own threads. */
    @Composable
    private fun ticking(): Int {
        var tick by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) {
            while (true) {
                kotlinx.coroutines.delay(1000)
                tick++
            }
        }
        return tick
    }

    /** One thing per screen: is it recording, start or stop it, and who records. The rest is one tap away. */
    @Composable
    private fun Page(onBack: () -> Unit) {
        var useApp by remember { mutableStateOf(tracker.useApp) }
        var auto by remember { mutableStateOf(tracker.autoTrack) }
        val appInstalled = remember { tracker.app.installed() }
        ticking().let { }
        host.ui.Screen("Dawarich", onBack) {
            val recording = tracker.recording
            StatusCard(
                recording = recording,
                title = if (recording) tr("Recording") else tr("Not recording"),
                detail = when {
                    useApp -> tr("With the Dawarich app · %1\$s", tracker.app.lastResult.ifEmpty { tr("Nothing sent yet") })
                    recording -> tr("With MOTO-HUB · %1\$s points sent", tracker.sent)
                    !tracker.configured -> tr("Set your server first: Server settings, below")
                    else -> tr("With MOTO-HUB")
                }
            )
            host.ui.PrimaryButton(if (recording) tr("Stop recording") else tr("Start recording"), useApp || tracker.configured) {
                if (recording) tracker.stopNow() else tracker.startNow()
            }

            host.ui.SectionLabel(tr("WHO RECORDS"))
            ChoiceCard("MOTO-HUB", tr("Follows the GPS itself and sends it to your server"), !useApp) {
                choose(false)
                useApp = false
            }
            ChoiceCard(
                tr("The Dawarich app"),
                if (appInstalled) tr("MOTO-HUB starts and stops the Dawarich app") else tr("Install the Dawarich app to choose it"),
                useApp
            ) {
                if (appInstalled) {
                    choose(true)
                    useApp = true
                }
            }
            if (useApp) {
                host.ui.ActionRow(tr("Allow MOTO-HUB in the Dawarich app"), tr("Once: turn on Android automation there")) {
                    tracker.app.openAutomationSettings()
                    tracker.retryApp()
                }
            }

            host.ui.SectionLabel(tr("AUTOMATIC"))
            host.ui.ActionRow(
                if (auto) tr("Start with the ride: on") else tr("Start with the ride: off"),
                tr("Records whenever MOTO-HUB is connected to the motorcycle")
            ) { auto = !auto; tracker.autoTrack = auto; tracker.save() }

            host.ui.SectionLabel(tr("MORE"))
            host.ui.ActionRow(tr("Server settings"), tr("Address, API key, connection test")) { host.openFeature(SERVER_FEATURE) }
            host.ui.ActionRow(tr("Status"), tr("What is waiting, what was sent, permissions")) { host.openFeature(STATUS_FEATURE) }
        }
    }

    private fun choose(app: Boolean) {
        tracker.useApp = app
        tracker.retryApp()
        tracker.save()
    }

    @Composable
    private fun ServerPage(onBack: () -> Unit) {
        var url by remember { mutableStateOf(tracker.serverUrl) }
        var key by remember { mutableStateOf(tracker.apiKey) }
        var live by remember { mutableStateOf(tracker.live) }
        var test by remember { mutableStateOf("") }
        host.ui.Screen(tr("Server settings"), onBack) {
            host.ui.Paragraph(tr("Your own Dawarich server. MOTO-HUB sends rides here, and its own recording when it records."))
            Field(tr("Address (https://…)"), url, false) { url = it; tracker.serverUrl = it; tracker.save() }
            Field(tr("API key"), key, true) { key = it; tracker.apiKey = it; tracker.save() }
            host.ui.ActionRow(tr("Test connection"), tr("Asks the server whether it accepts this key")) {
                test = tr("Testing…")
                Thread { test = tracker.check() }.start()
            }
            if (test.isNotEmpty()) host.ui.Fact(tr("Connection"), test, false)
            host.ui.SectionLabel(tr("WHEN MOTO-HUB RECORDS"))
            host.ui.ActionRow(
                if (live) tr("Send each point at once: on") else tr("Send each point at once: off"),
                if (live) tr("Each point goes out the moment it arrives") else tr("Points go out together every 20 seconds")
            ) { live = !live; tracker.live = live; tracker.save() }
        }
    }

    @Composable
    private fun StatusPage(onBack: () -> Unit) {
        ticking().let { }
        host.ui.Screen(tr("Status"), onBack) {
            if (tracker.useApp) {
                host.ui.Fact(tr("Dawarich app"), tracker.app.lastResult.ifEmpty { tr("Nothing sent yet") }, false)
            } else {
                host.ui.Fact(tr("Following the GPS"), if (tracker.tracking) tr("yes") else tr("no"), false)
                host.ui.Fact(
                    tr("Location permission"),
                    if (tracker.hasPermission) tr("granted") else tr("missing: grant it to MOTO-HUB in Android settings"),
                    false
                )
            }
            host.ui.Fact(tr("Waiting to send"), tracker.queued().toString(), false)
            host.ui.Fact(tr("Sent"), tracker.sent.toString(), false)
            host.ui.Fact(tr("Last upload"), tracker.lastUpload.ifEmpty { tr("Nothing sent yet") }, false)
        }
    }

    @Composable
    @ComposableTarget(ModuleUi.UI_APPLIER)
    private fun StatusCard(recording: Boolean, title: String, detail: String) {
        val accent = if (recording) Color(0xFF34C759) else Color(0x80808080)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .border(2.dp, accent, RoundedCornerShape(16.dp)).padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(10.dp))
                BasicText(title, style = TextStyle(color = LocalContentColor.current, fontSize = 26.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(Modifier.height(6.dp))
            BasicText(detail, style = TextStyle(color = LocalContentColor.current.copy(alpha = 0.7f), fontSize = 15.sp))
        }
    }

    @Composable
    @ComposableTarget(ModuleUi.UI_APPLIER)
    private fun ChoiceCard(title: String, detail: String, selected: Boolean, onClick: () -> Unit) {
        val edge = if (selected) Color(0xFF34C759) else Color(0x40808080)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .border(if (selected) 2.dp else 1.dp, edge, RoundedCornerShape(14.dp))
                .clickable(onClick = onClick).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(20.dp).clip(CircleShape).border(2.dp, edge, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) Box(Modifier.size(10.dp).clip(CircleShape).background(edge))
            }
            Spacer(Modifier.width(14.dp))
            Column {
                BasicText(title, style = TextStyle(color = LocalContentColor.current, fontSize = 18.sp, fontWeight = FontWeight.SemiBold))
                BasicText(detail, style = TextStyle(color = LocalContentColor.current.copy(alpha = 0.7f), fontSize = 14.sp))
            }
        }
    }

    @Composable
    @ComposableTarget(ModuleUi.UI_APPLIER)
    private fun Field(label: String, value: String, secret: Boolean, onChange: (String) -> Unit) {
        var shown by remember { mutableStateOf(!secret) }
        host.ui.Fact(label, if (secret) (if (shown) tr("shown") else tr("hidden")) else "", false)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .border(1.dp, Color(0x80808080), RoundedCornerShape(12.dp)).padding(14.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = LocalContentColor.current, fontSize = 16.sp),
                cursorBrush = SolidColor(LocalContentColor.current),
                visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (secret) host.ui.ActionRow(if (shown) tr("Hide the key") else tr("Show the key"), "") { shown = !shown }
    }
}

private const val MAX_POINTS = 100_000
private const val SERVER_FEATURE = "dawarich-server"
private const val STATUS_FEATURE = "dawarich-status"
