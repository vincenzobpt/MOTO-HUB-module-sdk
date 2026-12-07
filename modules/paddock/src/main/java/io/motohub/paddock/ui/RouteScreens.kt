// SPDX-License-Identifier: MPL-2.0
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
// of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
package io.motohub.paddock.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ComposableTarget
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.motohub.android.module.ModuleRideEntry
import io.motohub.android.module.ModuleUi
import io.motohub.paddock.engine.PaddockController
import io.motohub.paddock.engine.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The room's route on its page: what it is, opening it in the NAV, and for the leader sharing one.
 * Nothing at all for a rider before the leader shares one.
 */
@Composable
@ComposableTarget(ModuleUi.UI_APPLIER)
internal fun RouteSection(controller: PaddockController, room: Room, onShare: () -> Unit) {
    val sharing by controller.sharingRoute.collectAsState()
    val route = room.route
    if (route == null && !room.iAmLeader) return
    SectionLabel(tr("Route"))
    if (sharing == room.id) {
        WaitingRow(tr("Sending the route…"), tr("Reading it from the NAV and sending it to the room."))
    } else {
        if (route != null) {
            Txt(route.title, Ty.BODY_STRONG, P.text)
            Txt(
                distanceText(route.distanceMeters) + " · " + if (room.iAmLeader) tr("shared with the room") else tr("from the leader"),
                Ty.SMALL, P.dim
            )
            Spacer(Modifier.height(12.dp))
            if (!room.iAmLeader) OpenRoute(controller, room.id)
        }
        if (room.iAmLeader) {
            Card {
                if (route == null) NavRow(PI.MAP, tr("Share a route"), tr("Send one of your NAV routes to every rider"), onShare)
                else NavRow(PI.MAP, tr("Share another route"), tr("It replaces this one on every rider's phone"), onShare)
            }
        }
    }
    if (room.iAmLeader) {
        val behind = room.members.filter { !it.isMe && !it.takesRoute }.map { it.name }
        if (behind.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Txt(tr("Needs a newer Paddock to receive routes: %1\$s", behind.joinToString(", ")), Ty.SMALL, P.warn)
        }
    }
    Spacer(Modifier.height(S.section))
}

/** "Open in NAV", or what to do on an app that cannot take a route from a module. */
@Composable
@ComposableTarget(ModuleUi.UI_APPLIER)
internal fun OpenRoute(controller: PaddockController, roomId: String) {
    if (!controller.canOpenRoute) {
        Notice(PI.WARNING, P.warn, P.warnSoft, tr("Update MOTO-HUB SOLO to open this route in the NAV."))
        return
    }
    Column {
        SecondaryButton(tr("Open in NAV"), PI.MAP) { controller.openRoute(roomId) }
        Spacer(Modifier.height(6.dp))
        Txt(tr("Saved in your NAV routes in place of this room's earlier one. Start it from the NAV."), Ty.SMALL, P.dim)
    }
}

/** The leader picks one of the NAV's routes and confirms: it goes to every rider. */
@Composable
@ComposableTarget(ModuleUi.UI_APPLIER)
internal fun ShareRouteScreen(
    controller: PaddockController,
    room: Room,
    slot: BackSlot,
    onShared: () -> Unit,
    onBack: () -> Unit
) {
    var choices by remember { mutableStateOf<List<ModuleRideEntry>?>(null) }
    var picked by remember { mutableStateOf<ModuleRideEntry?>(null) }
    LaunchedEffect(Unit) { choices = withContext(Dispatchers.IO) { controller.routeChoices() } }
    Box(Modifier.fillMaxSize()) {
        Page(tr("Share a route"), onBack) {
            val list = choices
            when {
                list == null -> WaitingRow(tr("Reading your NAV routes…"), null)
                list.isEmpty() -> Txt(
                    tr("No routes in the NAV yet. Plan one or import a GPX file in the NAV, then come back."),
                    Ty.BODY, P.dim
                )
                else -> Card {
                    list.forEachIndexed { i, r ->
                        if (i > 0) Hairline(start = 70.dp)
                        NavRow(PI.MAP, r.title, routeDetail(r)) { picked = r }
                    }
                }
            }
        }
        val entry = picked
        ConfirmSheet(
            entry != null, slot, PI.MAP, danger = false,
            title = tr("Share with %1\$s?", room.name),
            body = tr("Every rider in the room gets \"%1\$s\".", entry?.title.orEmpty()) +
                (room.route?.let { " " + tr("It replaces \"%1\$s\".", it.title) } ?: ""),
            confirm = tr("Share route"),
            onDismiss = { picked = null },
            onConfirm = {
                if (entry != null) {
                    controller.shareRoute(room.id, entry)
                    picked = null
                    onShared()
                }
            }
        )
    }
}

private fun routeDetail(r: ModuleRideEntry): String {
    val length = distanceText(r.distanceMeters)
    return if (r.kind == ModuleRideEntry.KIND_ACTIVE_ROUTE) tr("The route on the NAV now") + " · $length"
    else "$length · " + tr("saved %1\$s", SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(r.dateMillis)))
}
