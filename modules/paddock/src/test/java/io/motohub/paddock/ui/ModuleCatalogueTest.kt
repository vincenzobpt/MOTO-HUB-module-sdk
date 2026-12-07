// SPDX-License-Identifier: MPL-2.0
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
// of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
package io.motohub.paddock.ui

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ModuleCatalogueTest {

    @Test
    fun `parse reads tab-separated lines and their escapes`() {
        val parsed = ModuleCatalogue.parse("# comment\nSave\tSalva\n\nLine one\\nLine two\tUno\\nDue\nno tab here\n")
        assertEquals(mapOf("Save" to "Salva", "Line one\nLine two" to "Uno\nDue"), parsed)
    }

    @Test
    fun `every shipped catalogue line keeps the placeholders of its English`() {
        val placeholder = Regex("%\\d+\\\$s")
        for (language in listOf("it", "fr", "de", "es", "pt", "nl", "cs", "ru", "tr", "ko", "pl", "th", "zh")) {
            val text = javaClass.classLoader!!.getResourceAsStream("paddock/i18n/$language.tsv")!!
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            for ((english, translated) in ModuleCatalogue.parse(text)) {
                assertEquals("$language: $english", placeholder.findAll(english).map { it.value }.sorted().toList(),
                    placeholder.findAll(translated).map { it.value }.sorted().toList())
            }
        }
    }

    @Test
    fun `English falls back to the source`() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            assertEquals("Delivered to 2 of 3", tr("Delivered to %1\$s of %2\$s", 2, 3))
            assertEquals("Marco joined the room.", trEngine("Marco joined the room."))
        } finally {
            Locale.setDefault(saved)
        }
    }

    @Test
    fun `an engine sentence with a name is translated with the name kept`() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ITALIAN)
            val translated = trEngine("Marco joined the room.")
            assertNotEquals("Marco joined the room.", translated)
            assertEquals(tr("%1\$s joined the room.", "Marco"), translated)
            assertEquals("Un nome che il catalogo non ha", trEngine("Un nome che il catalogo non ha"))
        } finally {
            Locale.setDefault(saved)
        }
    }
}
