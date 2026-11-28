// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Vincenzo Buonomano.
// Part of the MOTO-HUB module SDK; see module-api/LICENSE.
package io.motohub.android.module

/**
 * A route a module hands to the rider (contract 52): a track the rest of a group follows, say.
 * Unlike [ModuleRideWriter.saveSimulatedRoute] it lands among the rider's own saved routes, with
 * turn instructions derived from its shape as for an imported GPX file.
 *
 * An optional interface: the app's [MotoHubModuleHost] implements it from contract 52 on, and a
 * module reaches it with `as?`. A module that must still load into older apps looks the name up
 * first (`Class.forName`): on an app without it, naming the type at all fails to resolve.
 */
interface ModuleRouteImport {

    /**
     * Saves the line and opens the NAV on its preview; the rider starts it from there, as any
     * route. [key] names the route among this module's own: a second call with the same key
     * replaces the route saved before. Call it from the rider's tap, on any thread.
     *
     * [altitudesMeters] is empty when unknown, otherwise one per point. False, and nothing saved,
     * when the line is not a route: fewer than two points, arrays that do not pair up, more than
     * [MAX_POINTS], or a position that does not exist.
     */
    fun openRoute(
        key: String,
        title: String,
        latitudes: DoubleArray,
        longitudes: DoubleArray,
        altitudesMeters: DoubleArray
    ): Boolean

    companion object {
        const val MAX_POINTS = 50_000
    }
}
