// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 sur00t (https://github.com/sur00t), who wrote the WT9011 module.
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// Part of MOTO-HUB. Free software under the GNU AGPL v3; see LICENSE.
package io.github.sur00t.wt9011

import java.util.Locale
import org.junit.Assert.assertEquals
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
            val text = javaClass.classLoader!!.getResourceAsStream("wt9011/i18n/$language.tsv")!!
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
            assertEquals("Last sensor: x", tr("Last sensor: %1\$s", "x"))
        } finally {
            Locale.setDefault(saved)
        }
    }
}
