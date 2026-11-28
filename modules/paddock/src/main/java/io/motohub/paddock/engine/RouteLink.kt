// SPDX-License-Identifier: MPL-2.0
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
// of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
package io.motohub.paddock.engine

import io.motohub.android.module.ModuleRideTrack
import io.motohub.android.module.MotoHubModuleHost
import org.json.JSONArray
import org.json.JSONObject

/** The room's route between the NAV and the engine's JSON. */
internal object RouteLink {
    /** Enough to keep a long day's bends (the app thins to 3 m at most), and a few tens of KB on the air. */
    const val MAX_POINTS = 8000

    private const val IMPORT = "io.motohub.android.module.ModuleRouteImport"

    /** By name: naming the type on an app before contract 52 fails to resolve. */
    fun supported(host: MotoHubModuleHost): Boolean = try {
        Class.forName(IMPORT, false, host.javaClass.classLoader).isInstance(host)
    } catch (_: ClassNotFoundException) {
        false
    }

    /** share_route()'s geometry. Altitudes go only when complete: JSON has no "unknown" number. */
    fun geometry(track: ModuleRideTrack): String {
        fun array(values: DoubleArray) = JSONArray().also { a -> values.forEach { a.put(it) } }
        val altitudes = track.altitudesMeters
        return JSONObject()
            .put("lat", array(track.latitudes))
            .put("lon", array(track.longitudes))
            .put("alt", if (altitudes.all { it.isFinite() }) array(altitudes) else JSONArray())
            .toString()
    }

    /** Hands route()'s answer to the NAV. Only when [supported] said so. */
    fun open(host: MotoHubModuleHost, key: String, route: JSONObject): Boolean {
        fun doubles(name: String): DoubleArray {
            val a = route.optJSONArray(name) ?: return DoubleArray(0)
            return DoubleArray(a.length()) { a.optDouble(it) }
        }
        return Importer.open(host, key, route.optString("title"), doubles("lat"), doubles("lon"), doubles("alt"))
    }

    /** The only code naming the contract-52 type: never loaded on an older app. */
    private object Importer {
        fun open(
            host: MotoHubModuleHost, key: String, title: String,
            lat: DoubleArray, lon: DoubleArray, alt: DoubleArray
        ): Boolean = (host as io.motohub.android.module.ModuleRouteImport).openRoute(key, title, lat, lon, alt)
    }
}
