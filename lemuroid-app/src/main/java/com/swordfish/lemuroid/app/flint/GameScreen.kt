package com.swordfish.lemuroid.app.flint

import android.content.Context
import androidx.compose.ui.geometry.Rect
import com.swordfish.lemuroid.lib.library.MetaSystemID

/**
 * Where the game stands on the screen, and what is around it: Cauldron's own per-system settings "Border" and "Screen size"
 * (not shared with Hearth). LibretroDroid has no whole-pixel scaling and does not tell the app the game's resolution, so
 * Cauldron works out the game's rectangle itself from this table and always sets it as the viewport: the game and the
 * border's hole then match exactly.
 */
object GameScreen {
    /**
     * A system's picture: its shape (width / height, as the core shows it) and its lines, NTSC and PAL. [ntsc] null: the
     * lines are not reliable (they change from game to game or with core options), so Whole pixels is not offered.
     */
    class Spec(val aspect: Float, val ntsc: Int?, val pal: Int?, val handheld: Boolean)

    /**
     * The systems Cauldron knows the picture of, by database id, with the values the shipped cores report:
     * Gambatte 160×144, mGBA 240×160, Genesis Plus GX 160×144 (Game Gear), 256×192 (Master System) and 320×224/240
     * (Mega Drive, Mega-CD), Snes9x 256×224/239 with its overscan cropped, Mednafen NGP 160×152. NES (FCEUmm's 8:7 pixel
     * shape and overscan options), PlayStation and PC Engine (lines change per game), PSP (internal resolution), the
     * WonderSwan and Lynx (games turn the screen) keep Fill only.
     */
    private val table =
        mapOf(
            "gb" to Spec(10f / 9f, 144, 144, true),
            "gbc" to Spec(10f / 9f, 144, 144, true),
            "gba" to Spec(3f / 2f, 160, 160, true),
            "gg" to Spec(10f / 9f, 144, 144, true),
            "ngp" to Spec(160f / 152f, 152, 152, true),
            "ngc" to Spec(160f / 152f, 152, 152, true),
            "snes" to Spec(4f / 3f, 224, 239, false),
            "md" to Spec(4f / 3f, 224, 240, false),
            "scd" to Spec(4f / 3f, 224, 240, false),
            "sms" to Spec(4f / 3f, 192, 192, false),
            "nes" to Spec(4f / 3f, null, null, false),
            "psx" to Spec(4f / 3f, null, null, false),
            "n64" to Spec(4f / 3f, null, null, false),
            "pce" to Spec(4f / 3f, null, null, false),
            "32x" to Spec(4f / 3f, null, null, false),
            "saturn" to Spec(4f / 3f, null, null, false),
            "dc" to Spec(4f / 3f, null, null, false),
            "atari7800" to Spec(4f / 3f, null, null, false),
            "atari2600" to Spec(4f / 3f, null, null, false),
            "psp" to Spec(480f / 272f, null, null, true),
            "lynx" to Spec(160f / 102f, null, null, true),
            "ws" to Spec(224f / 144f, null, null, true),
            "wsc" to Spec(224f / 144f, null, null, true),
        )

    /** The system's picture, or null where it changes too much to frame (arcade, DOS, the DS and 3DS): then today's screen. */
    fun spec(systemId: String): Spec? = table[systemId]

    /**
     * Black, or the bezel (board "Bezel power light", B): plain black, the game in a dark lens with a thin rim, a power
     * light a quarter of the way down, centred in the space left of the lens. The bezel leaves the game a little smaller
     * in Fill ([inset]) and keeps [marginDp] free all round in Whole pixels, so the lens shows all round. Borders that were removed (embers, the game's
     * art, the Cauldron mark, the handheld frame) are no longer read: a system that had one shows Black.
     */
    enum class Border(val key: String, val label: String, val inset: Float = 1f, val marginDp: Float = 0f) {
        BLACK("black", "Black"),
        BEZEL("bezel", "Bezel", inset = 0.94f, marginDp = 18f),
    }

    /** The borders a system offers: both, for every system whose picture Cauldron knows. */
    fun borders(systemIds: Collection<String>): List<Border> {
        val specs = systemIds.mapNotNull { spec(it) }
        if (specs.isEmpty()) return emptyList()
        return Border.values().toList()
    }

    /** Whole pixels is offered where every system of the tab has reliable lines. */
    fun wholeOffered(systemIds: Collection<String>): Boolean = systemIds.isNotEmpty() && systemIds.all { spec(it)?.ntsc != null }

    private fun metaOf(systemId: String) = MetaSystemID.values().firstOrNull { m -> m.systemIDs.any { it.dbname == systemId } }

    fun border(
        ctx: Context,
        systemId: String,
    ): Border {
        val meta = metaOf(systemId) ?: return Border.BLACK
        val k = FlintPrefs.p(ctx).getString("cauldron_border_" + meta.name, null)
        val b = Border.values().firstOrNull { it.key == k } ?: Border.BLACK
        return if (b in borders(listOf(systemId))) b else Border.BLACK
    }

    fun setBorder(
        ctx: Context,
        meta: String,
        b: Border,
    ) = FlintPrefs.p(ctx).edit().putString("cauldron_border_$meta", b.key).apply()

    /** Whole pixels (true) or Fill (false, as before). */
    fun wholePixels(
        ctx: Context,
        systemId: String,
    ): Boolean {
        val meta = metaOf(systemId) ?: return false
        return spec(systemId)?.ntsc != null && FlintPrefs.p(ctx).getBoolean("cauldron_whole_pixels_" + meta.name, false)
    }

    fun setWholePixels(
        ctx: Context,
        meta: String,
        on: Boolean,
    ) = FlintPrefs.p(ctx).edit().putBoolean("cauldron_whole_pixels_$meta", on).apply()

    /**
     * The region from the file name: true for PAL ("(Europe)", "(PAL)", "(E)" and the European countries), false for NTSC
     * ("(USA)", "(Japan)", "(U)", "(J)"), null when the name does not say.
     */
    fun palFromName(name: String): Boolean? {
        val tags = Regex("\\(([^)]*)\\)").findAll(name).flatMap { it.groupValues[1].split(',').map { t -> t.trim().lowercase() } }.toList()
        val pal = setOf("europe", "pal", "e", "eu", "uk", "germany", "france", "spain", "italy", "netherlands", "sweden", "australia", "scandinavia")
        val ntsc = setOf("usa", "us", "u", "japan", "j", "ntsc", "korea", "brazil", "ju", "ue")
        return when {
            tags.any { it in pal } -> true
            tags.any { it in ntsc } -> false
            else -> null
        }
    }

    /**
     * The game's rectangle inside [area] (pixels): Fill is as big as fits in the system's shape; Whole pixels makes the height
     * the largest whole multiple of the lines that fits (the width follows the shape), and falls back to Fill when not even
     * one fits. [lines] null: Fill. [align] is the screen position setting: "top", "center" or "bottom". The handheld frame
     * in Fill leaves the game a little smaller ([inset], about 0.83), and in Whole pixels keeps [margin] free all round, so its
     * bezel shows all round.
     */
    fun gameRect(
        area: Rect,
        aspect: Float,
        lines: Int?,
        align: String,
        inset: Float = 1f,
        /** Room kept free all round first (the handheld frame's bezel in Whole pixels), in pixels. */
        margin: Float = 0f,
    ): Rect {
        if (area.width <= 0f || area.height <= 0f) return area
        if (margin > 0f && lines != null && area.width > 4 * margin && area.height > 4 * margin) {
            return gameRect(Rect(area.left + margin, area.top + margin, area.right - margin, area.bottom - margin), aspect, lines, align, inset)
        }
        var w: Float
        var h: Float
        var n = if (lines != null && lines > 0) kotlin.math.floor(area.height / lines).toInt() else 0
        while (n > 0 && n * lines!! * aspect > area.width) n--
        if (n > 0) {
            h = (n * lines!!).toFloat()
            w = h * aspect
        } else {
            w = area.width
            h = w / aspect
            if (h > area.height) {
                h = area.height
                w = h * aspect
            }
            w *= inset
            h *= inset
        }
        // whole device pixels, so the edges stay sharp and the border's hole meets the game exactly
        w = kotlin.math.floor(w)
        h = kotlin.math.floor(h)
        val left = kotlin.math.floor(area.left + (area.width - w) / 2f)
        val top =
            when (align) {
                "top" -> area.top
                "bottom" -> area.bottom - h
                else -> kotlin.math.floor(area.top + (area.height - h) / 2f)
            }
        return Rect(left, top, left + w, top + h)
    }
}
