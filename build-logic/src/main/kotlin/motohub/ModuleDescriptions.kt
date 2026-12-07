// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Vincenzo Buonomano.
// Part of the MOTO-HUB module SDK; see module-api/LICENSE.
package motohub

import java.io.File

/**
 * The module's description in every language its own catalogue translates it into, as a JSON
 * object for the manifest's `descriptions` (`{"it": "...", "fr": "..."}`); `{}` when none does.
 *
 * The catalogue is the one the module already reads its text from: `<prefix>/i18n/<language>.tsv`
 * under [resources], one `English<TAB>translation` line per sentence. The description is looked
 * up there by its English, so it is translated where every other sentence of the module is. The
 * app shows the entry for its language and the English `description` otherwise - which is also
 * all an older app reads.
 */
fun localizedDescriptionsJson(resources: File, english: String): String {
    val catalogues = resources.listFiles().orEmpty()
        .map { File(it, "i18n") }
        .filter(File::isDirectory)
        .flatMap { dir -> dir.listFiles().orEmpty().filter { it.name.endsWith(".tsv") } }
        .sortedBy { it.name }
    val translations = catalogues.mapNotNull { file ->
        file.readLines(Charsets.UTF_8)
            .firstOrNull { line -> '\t' in line && tsvUnescape(line.substringBefore('\t')) == english }
            ?.let { line -> file.nameWithoutExtension to tsvUnescape(line.substringAfter('\t')) }
    }
    return translations.joinToString(", ", "{", "}") { (language, text) -> "${jsonString(language)}: ${jsonString(text)}" }
}

/** The escapes of a module catalogue line: `\\`, `\t` and `\n`. */
private fun tsvUnescape(value: String): String {
    if ('\\' !in value) return value
    val out = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
        val c = value[i]
        if (c == '\\' && i + 1 < value.length) {
            when (value[i + 1]) {
                'n' -> out.append('\n')
                't' -> out.append('\t')
                '\\' -> out.append('\\')
                else -> out.append(c).append(value[i + 1])
            }
            i += 2
        } else {
            out.append(c)
            i++
        }
    }
    return out.toString()
}

/** [value] as a JSON string literal. */
private fun jsonString(value: String): String = buildString {
    append('"')
    for (c in value) {
        when {
            c == '"' -> append("\\\"")
            c == '\\' -> append("\\\\")
            c == '\n' -> append("\\n")
            c == '\t' -> append("\\t")
            c < ' ' -> append("\\u%04x".format(c.code))
            else -> append(c)
        }
    }
    append('"')
}
