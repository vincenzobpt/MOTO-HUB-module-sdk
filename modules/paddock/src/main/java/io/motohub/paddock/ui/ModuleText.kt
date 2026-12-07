// SPDX-License-Identifier: MPL-2.0
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
// of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
package io.motohub.paddock.ui

import java.util.Locale

/**
 * [source] in the app's language, from this module's own catalogue (`paddock/i18n/<language>.tsv`
 * inside the module jar), with `%1$s`-style [arguments] filled in. English, or a line the catalogue
 * lacks, falls back to [source] itself: a missing translation shows English, never nothing.
 * The module's text lives here, not in the app.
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
            ?.getResourceAsStream("paddock/i18n/$language.tsv")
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
