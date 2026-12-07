// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// Part of MOTO-HUB. Free software under the GNU AGPL v3; see LICENSE.
package io.motohub.android.routesim.ui

import io.motohub.android.routesim.sim.RideStyle
import io.motohub.android.routesim.sim.TrafficLevel
import java.util.Locale

/**
 * Every word the module shows, in one place.
 *
 * Each one goes through [tr], so the screens follow the app's language from the module's own
 * catalogue: nothing about this module's text lives in the app.
 */
internal object Strings {

    // The module's card under Modules, and the entry offered inside Flyby.
    val ABOUT_TITLE get() = tr("Route Simulator")
    val ABOUT_DESCRIPTION get() = tr("Plan a route and ride it virtually, to make a flyby of it")
    val SIMULATE_TITLE get() = tr("Simulate a ride")

    /** The one name the app shows outside the module - the key on top of TRIPS, the entry in Flyby. */
    val simulateTitle: String get() = SIMULATE_TITLE
    val SIMULATE_DESCRIPTION get() = tr("Plan a route and generate a ride to make a flyby of")
    val ABOUT_BLURB get() = tr("Plan a route on the map, choose when and how it is ridden, and the module rides it " + "virtually: speeds that follow the real limits and the bends, lean, engine speed, " + "stops in traffic. The result is saved in TRIPS, marked as simulated, ready for a flyby.")
    val ABOUT_NOW get() = tr("Right now")
    val ABOUT_START get() = tr("Plan a ride")
    val ABOUT_START_HINT get() = tr("Choose a ready-made ride, or pick the places yourself")
    val ABOUT_FACT_FLYBY get() = tr("Flyby")
    val ABOUT_FACT_PLANS get() = tr("Saved plans")
    val ABOUT_FACT_NETWORK get() = tr("Needs")
    val ABOUT_FACT_TUNED get() = tr("Tuned to your rides")
    val ABOUT_CALIBRATE get() = tr("Learn from my rides")
    val ABOUT_CALIBRATE_HINT get() = tr("Make the riding styles follow the way you ride")
    val YES get() = tr("Yes")
    val NO get() = tr("No")
    val ABOUT_NETWORK_VALUE get() = tr("An internet connection, to plan the route")
    val INSTALLED get() = tr("Installed")
    val NOT_INSTALLED get() = tr("Not installed")
    val CHECKING get() = tr("Checking…")

    // Shared.
    val BACK get() = tr("Back")
    val CANCEL get() = tr("Cancel")
    val CLOSE get() = tr("Close")

    // Planner.
    val PLANNER_TITLE get() = tr("Plan a ride")
    val PLANS_BUTTON get() = tr("Plans")
    val MAP_BIGGER get() = tr("Bigger map")
    val MAP_SMALLER get() = tr("Smaller map")
    val MAP_HINT get() = tr("Long-press the map to drop a pin: the first is the start, the last the destination, " + "the ones between are places to pass through.")
    val STOPS_TITLE get() = tr("Route")
    val STOPS_EMPTY get() = tr("No places yet. Long-press the map or search below.")
    val STOP_START get() = tr("Start")
    val STOP_FINISH get() = tr("Finish")
    val CLEAR_ALL get() = tr("Clear all")

    val SEARCH_TITLE get() = tr("Add a place")
    val SEARCH_HINT get() = tr("Search a place, or paste lat, lon")
    val SEARCHING get() = tr("Searching…")
    val NO_RESULTS get() = tr("Nothing found. Try another spelling.")
    val SEARCH_TOO_SHORT get() = tr("Type at least 3 letters.")

    val WHEN_TITLE get() = tr("When")
    val DATE_LABEL get() = tr("Date")
    val TIME_LABEL get() = tr("Start time")
    val DATE_HINT get() = tr("yyyy-mm-dd")
    val TIME_HINT get() = tr("hh:mm")
    val WHEN_NOTE get() = tr("Any day is fine, in the past too. Flyby places the sun from it.")

    val STYLE_TITLE get() = tr("Riding style")
    val TRAFFIC_TITLE get() = tr("Traffic")
    val ADVANCED_TITLE get() = tr("Advanced")
    val ADVANCED_NOTE get() = tr("Starts from the style above, with your learned numbers if there are any. Choosing another style puts these back.")
    val ADVANCED_RESET get() = tr("Back to the style's values")

    val GENERATE get() = tr("Generate")
    val PREVIEW get() = tr("Preview")
    val GENERATE_AND_OPEN get() = tr("Generate and open in Flyby")
    val FLYBY_MISSING get() = tr("Flyby is not installed, so the ride cannot be opened there.")
    val SAVE_PLAN get() = tr("Save this plan")
    val NEED_TWO_STOPS get() = tr("Add at least a start and a destination.")

    // Progress and results.
    val PROGRESS_ROUTING get() = tr("Planning the route…")
    val PROGRESS_SIMULATING get() = tr("Riding it virtually…")
    val PROGRESS_SAVING get() = tr("Saving to TRIPS…")
    val PROGRESS_OPENING get() = tr("Opening Flyby…")
    val OFFLINE get() = tr("No internet connection. The route is planned online, so connect and try again.")
    val RATE_LIMITED get() = tr("The routing service is busy. Wait a minute and try again.")
    val NO_API_KEY get() = tr("The routing service needs a key. Set one in the NAV settings.")
    val GENERIC_FAILURE get() = tr("The route could not be planned.")
    val OPEN_IN_FLYBY get() = tr("Open in Flyby")
    val FLYBY_OPEN_FAILED get() = tr("Flyby could not be opened. Find the ride in TRIPS.")
    val SAVE_FAILED get() = tr("The ride could not be saved.")

    // Preview.
    val PREVIEW_TITLE get() = tr("Preview")
    val REGENERATE get() = tr("Regenerate")
    val SAVE get() = tr("Save to TRIPS")
    val SAVING get() = tr("Saving…")
    val SAVED get() = tr("Saved to TRIPS")
    val PREVIEW_HINT get() = tr("Drag across a chart to move along the ride.")
    val FACT_DISTANCE get() = tr("Distance")
    val FACT_DURATION get() = tr("Duration")
    val FACT_AVERAGE get() = tr("Average")
    val FACT_TOP get() = tr("Top speed")
    val NO_DATA get() = tr("No data")
    val CHART_SPEED get() = tr("Speed")
    val CHART_ALTITUDE get() = tr("Altitude")
    val CHART_LEAN get() = tr("Lean")
    val CHART_RPM get() = tr("Engine")

    // Calibration: learning the rider's style from the recorded rides.
    val CALIBRATE_TITLE get() = tr("Learn from my rides")
    val CALIBRATE_DESCRIPTION get() = tr("Tune the simulated riding styles to the way you ride")
    val CALIBRATE_LINK get() = tr("Calibrate")
    val STYLE_TUNED get() = tr("Style: tuned to your rides")
    val STYLE_GENERIC get() = tr("Generic style")
    val CALIBRATE_STATUS_TITLE get() = tr("Your riding style")
    val STATUS_GENERIC get() = tr("Generic style. Nothing has been learned yet.")
    val CALIBRATE_NETWORK_NOTE get() = tr("The speed limits of your latest rides are looked up online. Without a connection that part stays generic.")
    val LEARN_BUTTON get() = tr("Learn from my rides")
    val BACK_TO_GENERIC get() = tr("Back to generic style")
    val LEARN_STARTING get() = tr("Starting…")
    val LEARNED_TITLE get() = tr("What was learned")
    val IN_USE_TITLE get() = tr("What is in use")
    val LEARNED_APPLIED get() = tr("Calm, Normal and Sporty now start from your numbers, each keeping its own character.")
    val LEARN_NOT_APPLIED get() = tr("Nothing was changed: the riding styles stay as they were.")
    val LEARN_SAVE_FAILED get() = tr("What was learned could not be stored, so the styles stay as they were.")
    val CLEARED get() = tr("Back to the generic style.")
    val CLEAR_FAILED get() = tr("The learned style could not be removed.")

    // Saved plans.
    val PLANS_TITLE get() = tr("Saved plans")
    val PLANS_EMPTY get() = tr("No saved plans yet. Plan a ride and choose Save this plan.")
    val PLAN_OPEN get() = tr("Open")
    val PLAN_DELETE get() = tr("Delete")
    val PLAN_DELETE_CONFIRM get() = tr("Tap again to delete")
    val PLAN_SAVE_AS_ROUTE get() = tr("Save as route in NAV")
    val PLAN_ROUTE_SAVED get() = tr("Saved among your routes in NAV")
    val PLAN_ROUTE_FAILED get() = tr("The route could not be saved in NAV.")

    // Experiences: the first page, ready-made rides to choose from.
    val EXPERIENCES_TITLE get() = tr("Experiences")
    val PLAN_BY_HAND get() = tr("Plan by hand")
    val LOADING_RIDES get() = tr("Loading rides…")
    val CATALOGUE_EMPTY get() = tr("The ride catalogue is not available right now. You can still plan a ride by hand.")
    val OFFLINE_BANNER get() = tr("Offline: detours and ride generation are not available.")
    val DETOURS_BANNER get() = tr("Some detours could not be found. Try again.")
    val RETRY get() = tr("Try again")
    val OTHER_IDEAS get() = tr("Other ideas")
    val FINDING_DETOURS get() = tr("Finding detours…")
    val DETOURS_UNAVAILABLE get() = tr("Detours unavailable")
    val DETOURS_SLOW_NOTICE get() = tr("Detours were not added: the map service is slow. You can plan them by hand.")
    val FILTERS_TITLE get() = tr("Filters")
    val FILTERS_RESET get() = tr("Reset filters")
    val FILTER_DISTANCE get() = tr("Distance")
    val FILTER_DURATION get() = tr("Time")
    val FILTER_REGION get() = tr("Region")
    val FILTER_DETOURS get() = tr("Detours")
    val FILTER_ANY get() = tr("Any")
    val FILTER_ANY_NOTE get() = tr("Doesn't matter")
    val REGION_ALL get() = tr("All")
    val AXIS_CITY get() = tr("City")
    val AXIS_NATURE get() = tr("Nature")
    val AXIS_FAST get() = tr("Fast roads")
    val AXIS_BENDS get() = tr("Bends")
    val AXIS_TARMAC get() = tr("Tarmac")
    val AXIS_GRAVEL get() = tr("Gravel")
    val AXIS_SCENERY get() = tr("Scenery")
    val AXIS_CULTURE get() = tr("Culture")
    val ANY_DISTANCE get() = tr("Any distance")
    val ANY_TIME get() = tr("Any time")
    val DETOURS_NONE get() = tr("None")
    val MISMATCH_LITTLE_NATURE get() = tr("Not much nature")
    val MISMATCH_LITTLE_CITY get() = tr("Not much city")
    val MISMATCH_FEW_BENDS get() = tr("Not many bends")
    val MISMATCH_MANY_BENDS get() = tr("Too many bends")
    val MISMATCH_LITTLE_GRAVEL get() = tr("Not much gravel")
    val MISMATCH_MUCH_GRAVEL get() = tr("Too much gravel")

    fun style(style: RideStyle): String = when (style) {
        RideStyle.CALM -> tr("Calm")
        RideStyle.NORMAL -> tr("Normal")
        RideStyle.SPORTY -> tr("Sporty")
    }

    fun styleNote(style: RideStyle): String = when (style) {
        RideStyle.CALM -> tr("Below the limits, gentle on the throttle and the brakes")
        RideStyle.NORMAL -> tr("About the limits, as most riders go")
        RideStyle.SPORTY -> tr("Above the limits, harder on the bends")
    }

    fun traffic(level: TrafficLevel): String = when (level) {
        TrafficLevel.NONE -> tr("None")
        TrafficLevel.LIGHT -> tr("Light")
        TrafficLevel.HEAVY -> tr("Heavy")
    }

    fun trafficNote(level: TrafficLevel): String = when (level) {
        TrafficLevel.NONE -> tr("An empty road")
        TrafficLevel.LIGHT -> tr("A few slowdowns and stops")
        TrafficLevel.HEAVY -> tr("Queues, lights, overtakes")
    }

    fun param(param: AdvancedParam): String = when (param) {
        AdvancedParam.ACCEL -> tr("Acceleration")
        AdvancedParam.BRAKE -> tr("Braking")
        AdvancedParam.LATERAL -> tr("Cornering force")
        AdvancedParam.OVER_LIMIT -> tr("Speed against the limit")
        AdvancedParam.MAX_LEAN -> tr("Maximum lean")
        AdvancedParam.MAX_RPM -> tr("Maximum engine speed")
        AdvancedParam.SHIFT_UP_RPM -> tr("Shift up at")
    }

    fun pinLabel(index: Int, count: Int): String = when {
        index == 0 -> "A"
        index == count - 1 -> "B"
        else -> index.toString()
    }

    fun stopRole(index: Int, count: Int): String = when {
        index == 0 -> STOP_START
        index == count - 1 -> STOP_FINISH
        else -> tr("Via %1\$s", index)
    }

    fun droppedPin(latitude: Double, longitude: Double): String =
        tr("Pin at %1\$s, %2\$s", coordinate(latitude), coordinate(longitude))

    fun useCoordinates(latitude: Double, longitude: Double): String =
        tr("Use %1\$s, %2\$s", coordinate(latitude), coordinate(longitude))

    private fun coordinate(value: Double): String = String.format(Locale.US, "%.5f", value)

    fun searchFailed(message: String?): String =
        if (message.isNullOrBlank()) tr("The search did not work. Check the connection.") else message

    fun tooLong(maxKm: Int): String =
        tr("That route is longer than %1\$s km. Shorten it, or split it in two rides.", maxKm)

    fun unexpected(message: String?): String =
        if (message.isNullOrBlank()) tr("Something went wrong.") else tr("Something went wrong: %1\$s", message)

    fun savedToTrips(title: String): String = tr("Saved to TRIPS: %1\$s", title)

    fun planSaved(name: String): String = tr("Plan saved: %1\$s", name)

    fun planStops(count: Int): String = if (count == 1) tr("1 place") else tr("%1\$s places", count)

    fun plansCount(count: Int): String = when (count) {
        0 -> tr("None yet")
        1 -> tr("1 plan")
        else -> tr("%1\$s plans", count)
    }

    fun learnedOn(date: String): String = tr("Tuned to your rides, learned on %1\$s", date)

    fun calibrateIntro(needed: Int, minKm: Int): String =
        tr(
            "Reads your recorded rides, not simulated ones, and works out how you accelerate, brake, corner " +
                "and lean. It needs at least %1\$s rides of %2\$s km or more. Nothing is learned unless you ask.",
            needed, minKm
        )

    fun distanceKm(km: Int): String = "$km km"

    fun elevationMax(meters: Int): String = tr("max %1\$s m", meters)

    fun kmLonger(km: Int): String = tr("%1\$s km longer than your maximum", km)

    fun kmShorter(km: Int): String = tr("%1\$s km shorter than your minimum", km)

    fun timeLonger(text: String): String = tr("%1\$s longer than your maximum", text)

    fun timeShorter(text: String): String = tr("%1\$s shorter than your minimum", text)

    fun notInRegion(region: String): String = if (region.isBlank()) tr("Another region") else tr("Not in %1\$s", region)

    fun moreMismatches(count: Int): String = tr("+%1\$s more", count)

    fun rangeUpTo(text: String): String = tr("Up to %1\$s", text)

    fun rangeFrom(text: String): String = tr("%1\$s or more", text)

    fun rangeBetween(low: String, high: String): String = "$low – $high"

    fun ideaNumber(number: Int): String = tr("Idea %1\$s", number)

    fun filtersSet(count: Int): String = if (count == 0) FILTERS_TITLE else tr("Filters · %1\$s set", count)

    fun planningExperience(name: String): String = tr("Planning %1\$s…", name)

    fun rideName(title: String): String = tr("Ride name: %1\$s", title)

    fun targetValue(label: String, percent: Int): String = "$label $percent%"

    fun defaultPlanName(labels: List<String>): String {
        if (labels.isEmpty()) return tr("New plan")
        if (labels.size == 1) return labels[0]
        return labels[0] + " → " + labels[labels.size - 1]
    }
}

/**
 * [source] in the app's language, from this module's own catalogue (`routesim/i18n/<language>.tsv`
 * inside the module jar), with `%1$s`-style [arguments] filled in. English, or a line the catalogue
 * lacks, falls back to [source] itself: a missing translation shows English, never nothing.
 */
internal fun tr(source: String, vararg arguments: Any?): String {
    val text = ModuleCatalogue.lookup(source)
    return if (arguments.isEmpty()) text else runCatching { String.format(Locale.US, text, *arguments) }
        .getOrElse { String.format(Locale.US, source, *arguments) }
}

/**
 * One catalogue per language, read from the module jar the first time that language is asked for.
 * The language is the process's default locale, which Android sets from the app's own language
 * choice (Settings), not only from the phone's.
 */
internal object ModuleCatalogue {
    @Volatile private var loaded: Pair<String, Map<String, String>> = "" to emptyMap()

    fun lookup(source: String): String {
        val language = Locale.getDefault().language
        if (language == "en" || language.isEmpty()) return source
        var current = loaded
        if (current.first != language) {
            current = language to read(language)
            loaded = current
        }
        return current.second[source] ?: source
    }

    private fun read(language: String): Map<String, String> = runCatching {
        ModuleCatalogue::class.java.classLoader
            ?.getResourceAsStream("routesim/i18n/$language.tsv")
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { parse(it.readText()) }
    }.getOrNull() ?: emptyMap()

    /** `English<TAB>translation` per line; `\n`, `\t` and `\\` are escaped inside both. */
    internal fun parse(text: String): Map<String, String> {
        // A plain loop: Sequence.toMap() is shrunk out of the app, so a module calling it fails checkModuleLinkage.
        val parsed = HashMap<String, String>()
        var start = 0
        while (start < text.length) {
            var end = text.indexOf('\n', start)
            if (end < 0) end = text.length
            var line = text.substring(start, end)
            start = end + 1
            if (line.isNotEmpty() && line[line.length - 1] == '\r') line = line.substring(0, line.length - 1)
            if (line.isBlank() || line.startsWith("#")) continue
            val tab = line.indexOf('\t')
            if (tab > 0) parsed[unescape(line.substring(0, tab))] = unescape(line.substring(tab + 1))
        }
        return parsed
    }

    private fun unescape(value: String): String {
        if ('\\' !in value) return value
        val out = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    'n' -> out.append('\n')
                    't' -> out.append('\t')
                    else -> out.append(value[i + 1])
                }
                i += 2
            } else {
                out.append(c); i++
            }
        }
        return out.toString()
    }
}
