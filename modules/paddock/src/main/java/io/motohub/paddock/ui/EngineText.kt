// SPDX-License-Identifier: MPL-2.0
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
// of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
package io.motohub.paddock.ui

/**
 * A sentence the engine wrote in English, in the app's language, where it is shown. The Python
 * engine's sentences (errors, room and call events, chat events) and the start state stay English
 * where they are kept and compared: the chat stores them, the tests read them. A sentence the
 * catalogue has whole is looked up as it is; one carrying a name or a number is matched against
 * [ENGINE_TEMPLATES] and translated with that name put back. Anything else is shown as it came.
 */
internal fun trEngine(text: String): String {
    for ((template, pattern) in ENGINE_TEMPLATES) {
        val m = pattern.matcher(text)
        if (m.matches()) return tr(template, *Array(m.groupCount()) { m.group(it + 1) })
    }
    return tr(text)
}

// Declared before ENGINE_TEMPLATES, which reads it while it is built.
private val PLACEHOLDER: java.util.regex.Pattern = java.util.regex.Pattern.compile("%\\d+\\\$s")

/**
 * The engine's sentences with a name or number in them, as paddock_engine.py and paddock_voice.py write them.
 * java.util.regex, not kotlin.text.Regex: the platform's classes are always there, while stdlib members
 * only this module calls can be stripped from the app by R8 (see ModuleLinkageCheck).
 */
private val ENGINE_TEMPLATES: List<Pair<String, java.util.regex.Pattern>> = listOf(
    "The room was closed by %1\$s.",
    "%1\$s left the room.",
    "You were removed from %1\$s.",
    "%1\$s joined the room.",
    "You joined %1\$s.",
    "The room is now called %1\$s.",
    "%1\$s was removed from the room.",
    "%1\$s answered.",
    "%1\$s is calling.",
    "%1\$s cannot be reached: MOTO-HUB may be closed on their phone.",
    "%1\$s cannot be reached.",
    "%1\$s did not answer the network.",
    "No answer from %1\$s.",
    "Missed call from %1\$s.",
    "%1\$s declined the call.",
    "%1\$s is in another call.",
    "%1\$s hung up.",
    "Paddock is connected to 1 relay. A room needs at least %1\$s, so your riders can always reach you: " +
        "it is connecting to more. Try again in a few seconds.",
    "Paddock is connected to %1\$s relays. A room needs at least %2\$s, so your riders can always reach you: " +
        "it is connecting to more. Try again in a few seconds.",
    "Route: %1\$s",
    "Automatic: %1\$s",
    "Paddock could not start: %1\$s",
).map { template ->
    template to java.util.regex.Pattern.compile(
        PLACEHOLDER.split(template, -1).joinToString("(.+)") { java.util.regex.Pattern.quote(it) }
    )
}
