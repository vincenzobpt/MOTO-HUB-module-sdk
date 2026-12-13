// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Vincenzo Buonomano.
// Part of the MOTO-HUB module SDK; see module-api/LICENSE.
package io.motohub.android.module

/**
 * Video recorded together with a ride (contract 58).
 *
 * A module that films offers this capability. The app's ride recorder then offers a second way to
 * start, "Start + video": the app asks Android for the camera, starts the ride, calls [start] as
 * soon as the ride is recording, and calls [stop] when that ride ends, however it ends (Finish,
 * Discard, the motorcycle leaving, the notification). The app keeps on the ride which module
 * filmed it and when, shows a camera mark on it in the list, and puts a Video key on its page
 * that opens [featureId] with [MotoHubModuleHost.openedFor] set to that ride.
 *
 * The module keeps what it filmed: the app never learns where the files are. The first installed
 * module that answers, by id, is the one the recorder uses.
 */
interface ModuleRideVideo {
    /**
     * The module's own feature, usually placed [ModuleFeaturePlacement.NONE], that shows the
     * video of the ride [MotoHubModuleHost.openedFor] names. That entry's [ModuleRideEntry.dateMillis]
     * is when the filming started and its [ModuleRideEntry.durationMillis] how long it ran (from
     * [start] to [stop], first to last for merged rides), not the ride's moving time. A ride too
     * short to keep, or discarded, still opens it, so its video can be found: then the entry's id
     * names no saved ride and its distance is 0.
     */
    val featureId: String

    /**
     * Starts filming with the choices the rider made in the module. Called on the main thread,
     * with the app on screen, right after the ride started recording. False when nothing started:
     * the ride goes on without video and the app tells the rider.
     */
    fun start(): Boolean

    /** Stops what [start] started. Called on the main thread; harmless when nothing records. */
    fun stop()
}
