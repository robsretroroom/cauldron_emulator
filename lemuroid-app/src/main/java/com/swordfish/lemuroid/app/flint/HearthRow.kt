package com.swordfish.lemuroid.app.flint

/**
 * Hearth's answer on content://app.hearth.home.theme/current: one row, read by column name. The colors are used as delivered.
 * [right] is the confirm button: true when the right button confirms, false for the bottom one, null when Hearth doesn't say.
 */
class HearthRow private constructor(private val values: Map<String, String>) {
    val mode = values["mode"].orEmpty()
    val accentName = values["accentName"].orEmpty()
    val dark = values["isDark"] == "1"
    val right: Boolean? =
        when (values["confirm"]) {
            "bottom" -> false
            "right" -> true
            else -> null
        }

    /** The letter printed on the button that confirms, "A" or "B" (kit 32); null while nobody answered there, or from an older Hearth. */
    val confirmLetter: String? = values["confirmLetter"]?.takeIf { it == "A" || it == "B" }

    /** The Hearth folder of the suite, a full path, empty when Hearth has none (column folder). */
    val folder: String = values["folder"].orEmpty()

    /** How loud the menu sounds are, 0 to 100, as Hearth's "Sound volume" sets it; null from a Hearth without the column. */
    val soundVolume: Int? = values["soundVolume"]?.toIntOrNull()?.coerceIn(0, 100)

    /** Hearth's Background blur, 0 (off) to 30 (kit 38); null from a Hearth without the column. */
    val backgroundBlur: Int? = values["backgroundBlur"]?.toIntOrNull()?.coerceIn(0, 30)

    /** Hearth's "See-through menus"; null from a Hearth without the column. */
    val seeThrough: Boolean? = when (values["seeThrough"]) { "1" -> true; "0" -> false; else -> null }

    /**
     * The cover shapes Hearth uses (column coverShapes, "snes=4:3,nes=2:3,favorites=2:3"): Hearth's system ids, and
     * "favorites" for Favorites and Recent, each with one of the five shapes. Empty from a Hearth without the column.
     */
    val shapes: Map<String, String> =
        values["coverShapes"].orEmpty().split(',').mapNotNull { e ->
            val k = e.substringBefore('=', "").trim().lowercase()
            val v = e.substringAfter('=', "").trim()
            if (k.isEmpty() || v !in FlintPrefs.coverRatios) null else k to v
        }.toMap()

    /** A color of [COLORS] as 0xAARRGGBB. */
    fun color(name: String): Int = argb(values[name])!!

    /** For saving: one "name=value" a line. */
    fun text() = values.entries.joinToString("\n") { it.key + "=" + it.value }

    companion object {
        val COLORS = listOf("bg", "surface", "surface2", "text", "sub", "line", "accent", "onAccent", "btn")
        private val KNOWN = listOf("format", "mode", "isDark", "accentName", "confirm", "confirmLetter", "soundVolume", "backgroundBlur", "seeThrough", "coverShapes", "folder") + COLORS
        private val HEX = Regex("#[0-9A-Fa-f]{8}")

        private fun argb(s: String?): Int? = s?.takeIf { HEX.matches(it) }?.drop(1)?.toLong(16)?.toInt()

        /** Null when this is no answer: format missing or below 1, isDark missing, or a color that can't be read. */
        fun of(row: Map<String, String?>): HearthRow? {
            val v = LinkedHashMap<String, String>()
            KNOWN.forEach { k -> row[k]?.trim()?.let { v[k] = it } }
            if ((v["format"]?.toIntOrNull() ?: 0) < 1) return null
            if (v["isDark"] != "1" && v["isDark"] != "0") return null
            if (COLORS.any { argb(v[it]) == null }) return null
            return HearthRow(v)
        }

        fun parse(text: String): HearthRow? = of(text.lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') })
    }
}
