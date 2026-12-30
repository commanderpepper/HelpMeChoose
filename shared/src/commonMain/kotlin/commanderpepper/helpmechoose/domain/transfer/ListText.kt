package commanderpepper.helpmechoose.domain.transfer

import commanderpepper.helpmechoose.domain.model.ExportSettings
import commanderpepper.helpmechoose.domain.model.Placing
import commanderpepper.helpmechoose.domain.validation.itemKey

// A bullet or a number at the start of a line, as notes and messages often have: "- ", "• ", "1. ", "2) "
private val listMarker = Regex("""^(?:[-*•]|\d+[.)])\s+""")

/**
 * The items in pasted text. Two or more lines give one item per line, so a comma inside a line stays
 * part of its item; a single line is split at commas. Each item is trimmed and loses a leading list
 * marker, and blank items and repeats (ignoring case, as the list form does) are dropped.
 */
fun parseItems(text: String): List<String> {
    val lines = text.lines().filter { it.isNotBlank() }
    val pieces = if (lines.size >= 2) lines else lines.flatMap { it.split(',') }
    return pieces
        .map { it.trim().replaceFirst(listMarker, "").trim() }
        .filter { it.isNotEmpty() }
        .distinctBy(::itemKey)
}

/**
 * Text with two or more lines split into its first line, trimmed, and the rest, for reading the
 * first line as the list's name. Null for text with fewer lines.
 */
fun splitNameLine(text: String): Pair<String, String>? {
    val lines = text.lines().filter { it.isNotBlank() }
    if (lines.size < 2) return null
    return lines.first().trim() to lines.drop(1).joinToString("\n")
}

/**
 * A list as plain text: its name, then one item per line, in the order of [placings]. With
 * [ExportSettings.numberItems], each item starts with its place ("2. Coffee"), shared by tied items.
 * [parseItems] and [splitNameLine] read it back, numbers or not.
 */
fun exportText(name: String, placings: List<Placing>, settings: ExportSettings): String {
    val lines = placings.flatMap { placing ->
        placing.names.map { item -> if (settings.numberItems) "${placing.place}. $item" else item }
    }
    return (listOf(name) + lines).joinToString("\n")
}
