package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.view.KeyEvent
import com.swordfish.touchinput.controller.R
import com.swordfish.touchinput.radial.layouts.shared.ComposeTouchLayouts
import com.swordfish.touchinput.radial.settings.TouchControllerID
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cauldron's on-screen controller: every button is its own element with a place, a size, an opacity and a group.
 * Buttons in the same group move and resize together in the editor; a button can be unlinked to move alone.
 * Places are fractions of the screen (the middle of the button), sizes are dp.
 */
object PadLayouts {
    enum class Kind { BUTTON, CROSS, ANALOG, CBUTTONS }

    data class El(
        val id: String,
        val kind: Kind,
        val key: Int = 0,
        val source: Int = 0,
        val label: String? = null,
        val icon: Int? = null,
        val pressKey: Int? = null,
        val x: Float,
        val y: Float,
        val size: Float,
        val opacity: Float = 1f,
        val hidden: Boolean = false,
        val group: String,
    )

    /** Who a saved layout is for: one game, every game of a system, or every system with this pad shape. */
    enum class Scope { GAME, SYSTEM, SHAPE }

    private const val PREFIX = "cauldron_pad_"

    private fun key(
        scope: Scope,
        id: String,
        portrait: Boolean,
    ) = PREFIX + scope.name.lowercase() + "_" + id + if (portrait) "_p" else "_l"

    private fun prefs(ctx: Context) = FreshPrefs.of(com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper.getSharedPreferences(ctx.applicationContext))

    /** The layout to use, the most specific one first: this game, then its system, then its pad shape, then the default. */
    fun load(
        ctx: Context,
        controller: TouchControllerID,
        gameId: Int,
        systemId: String,
        portrait: Boolean,
        wDp: Float,
        hDp: Float,
    ): Pair<List<El>, Scope?> {
        val p = prefs(ctx)
        for ((scope, id) in listOf(Scope.GAME to gameId.toString(), Scope.SYSTEM to systemId, Scope.SHAPE to controller.name)) {
            val json = p.getString(key(scope, id, portrait), null) ?: continue
            val els = runCatching { decode(json) }.getOrNull()
            val now = defaults(controller, portrait, wDp, hDp).associateBy { it.id }
            // a saved layout only fits when it has the same buttons as this controller. The pictures on them are this version's:
            // their numbers change from version to version, and a backup may come from another one
            if (els != null && els.map { it.id }.toSet() == now.keys) return els.map { it.copy(icon = now[it.id]?.icon) } to scope
        }
        return defaults(controller, portrait, wDp, hDp) to null
    }

    fun save(
        ctx: Context,
        scope: Scope,
        controller: TouchControllerID,
        gameId: Int,
        systemId: String,
        portrait: Boolean,
        els: List<El>,
    ) {
        val id =
            when (scope) {
                Scope.GAME -> gameId.toString()
                Scope.SYSTEM -> systemId
                Scope.SHAPE -> controller.name
            }
        prefs(ctx).edit().putString(key(scope, id, portrait), encode(els)).apply()
    }

    /** Forgets every saved layout for this game, its system and its pad shape, in this orientation. */
    fun reset(
        ctx: Context,
        controller: TouchControllerID,
        gameId: Int,
        systemId: String,
        portrait: Boolean,
    ) {
        val e = prefs(ctx).edit()
        listOf(Scope.GAME to gameId.toString(), Scope.SYSTEM to systemId, Scope.SHAPE to controller.name).forEach { (s, id) -> e.remove(key(s, id, portrait)) }
        e.apply()
    }

    fun savedCount(ctx: Context) = prefs(ctx).all.keys.count { it.startsWith(PREFIX) }

    fun resetAll(ctx: Context) {
        val e = prefs(ctx).edit()
        prefs(ctx).all.keys.filter { it.startsWith(PREFIX) }.forEach { e.remove(it) }
        e.apply()
    }

    private fun encode(els: List<El>): String {
        val arr = JSONArray()
        els.forEach { e ->
            arr.put(
                JSONObject().put("id", e.id).put("x", e.x.toDouble()).put("y", e.y.toDouble()).put("size", e.size.toDouble())
                    .put("opacity", e.opacity.toDouble()).put("hidden", e.hidden).put("group", e.group).put("kind", e.kind.name)
                    .put("key", e.key).put("source", e.source).put("label", e.label ?: "").put("icon", e.icon ?: 0).put("press", e.pressKey ?: 0),
            )
        }
        return arr.toString()
    }

    private fun decode(json: String): List<El> {
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            El(
                id = o.getString("id"),
                kind = Kind.valueOf(o.getString("kind")),
                key = o.optInt("key"),
                source = o.optInt("source"),
                label = o.optString("label").ifBlank { null },
                icon = o.optInt("icon").takeIf { it != 0 },
                pressKey = o.optInt("press").takeIf { it != 0 },
                x = o.getDouble("x").toFloat(),
                y = o.getDouble("y").toFloat(),
                size = o.getDouble("size").toFloat(),
                opacity = o.optDouble("opacity", 1.0).toFloat(),
                hidden = o.optBoolean("hidden", false),
                group = o.optString("group", o.getString("id")),
            )
        }
    }

    // ----------------------------------------------------------------------------------------------------- defaults

    private const val A = KeyEvent.KEYCODE_BUTTON_A
    private const val B = KeyEvent.KEYCODE_BUTTON_B
    private const val X = KeyEvent.KEYCODE_BUTTON_X
    private const val Y = KeyEvent.KEYCODE_BUTTON_Y
    private const val L1 = KeyEvent.KEYCODE_BUTTON_L1
    private const val R1 = KeyEvent.KEYCODE_BUTTON_R1
    private const val L2 = KeyEvent.KEYCODE_BUTTON_L2
    private const val R2 = KeyEvent.KEYCODE_BUTTON_R2
    private const val SELECT = KeyEvent.KEYCODE_BUTTON_SELECT
    private const val START = KeyEvent.KEYCODE_BUTTON_START
    const val MENU = KeyEvent.KEYCODE_BUTTON_MODE
    private const val THUMBL = KeyEvent.KEYCODE_BUTTON_THUMBL
    private const val THUMBR = KeyEvent.KEYCODE_BUTTON_THUMBR

    /** A face button: its key, what it shows (label or icon). */
    private class F(val key: Int, val label: String? = null, val icon: Int? = null)

    /** What a pad shape has. Face buttons are listed in diamond order: right, bottom, left, top (or a row for two or three). */
    private class Spec(
        val cross: Int = ComposeTouchLayouts.MOTION_SOURCE_DPAD,
        val face: List<F>,
        val faceStyle: String = "diamond",
        val left: List<F> = emptyList(),
        val right: List<F> = emptyList(),
        val select: F? = F(SELECT, icon = R.drawable.button_select),
        val start: F? = F(START, icon = R.drawable.button_start),
        val stickL: Boolean = false,
        val stickR: Boolean = false,
        val cButtons: Boolean = false,
        val extras: List<F> = emptyList(),
    )

    /**
     * The buttons of a pad shape's controller that a game reads, in the console's own names and order (face buttons, then
     * the shoulders, Select and Start), for the pause menu's "Own buttons". The microphone and the DS screen key are not
     * buttons of the pad and are left out.
     */
    fun gameButtons(id: TouchControllerID): List<Pair<Int, String>> {
        val s = spec(id)
        fun name(f: F): String =
            f.label?.takeIf { it.isNotBlank() } ?: when (f.icon) {
                R.drawable.psx_circle -> "Circle"
                R.drawable.psx_cross -> "Cross"
                R.drawable.psx_square -> "Square"
                R.drawable.psx_triangle -> "Triangle"
                R.drawable.button_coin -> "Coin"
                else -> when (f.key) {
                    SELECT -> "Select"
                    START -> "Start"
                    KeyEvent.KEYCODE_BUTTON_A -> "A"
                    KeyEvent.KEYCODE_BUTTON_B -> "B"
                    KeyEvent.KEYCODE_BUTTON_X -> "X"
                    KeyEvent.KEYCODE_BUTTON_Y -> "Y"
                    else -> "Button"
                }
            }
        val all = s.face + s.left + s.right + listOfNotNull(s.select, s.start)
        return all.filter { it.key != MENU && it.key != THUMBL && it.key != THUMBR }.distinctBy { it.key }.map { it.key to name(it) }
    }

    private fun spec(id: TouchControllerID): Spec =
        when (id) {
            TouchControllerID.GB, TouchControllerID.NES -> Spec(face = listOf(F(A, "A"), F(B, "B")), faceStyle = "two")
            TouchControllerID.GBA -> Spec(face = listOf(F(A, "A"), F(B, "B")), faceStyle = "two", left = listOf(F(L1, "L")), right = listOf(F(R1, "R")))
            TouchControllerID.SNES ->
                Spec(face = listOf(F(A, "A"), F(B, "B"), F(Y, "Y"), F(X, "X")), left = listOf(F(L1, "L")), right = listOf(F(R1, "R")))
            TouchControllerID.NINTENDO_3DS ->
                Spec(face = listOf(F(A, "A"), F(B, "B"), F(Y, "Y"), F(X, "X")), left = listOf(F(L1, "L")), right = listOf(F(R1, "R")), stickL = true)
            TouchControllerID.DESMUME, TouchControllerID.MELONDS ->
                Spec(
                    face = listOf(F(A, "A"), F(B, "B"), F(Y, "Y"), F(X, "X")),
                    left = listOf(F(L1, "L")),
                    right = listOf(F(R1, "R")),
                    extras = listOf(F(THUMBL, icon = R.drawable.button_mic), F(L2, icon = R.drawable.button_close_screen)),
                )
            TouchControllerID.PSX ->
                Spec(
                    face = listOf(F(A, icon = R.drawable.psx_circle), F(B, icon = R.drawable.psx_cross), F(Y, icon = R.drawable.psx_square), F(X, icon = R.drawable.psx_triangle)),
                    left = listOf(F(L1, "L1"), F(L2, "L2")),
                    right = listOf(F(R1, "R1"), F(R2, "R2")),
                )
            TouchControllerID.PSX_DUALSHOCK ->
                Spec(
                    face = listOf(F(A, icon = R.drawable.psx_circle), F(B, icon = R.drawable.psx_cross), F(Y, icon = R.drawable.psx_square), F(X, icon = R.drawable.psx_triangle)),
                    left = listOf(F(L1, "L1"), F(L2, "L2")),
                    right = listOf(F(R1, "R1"), F(R2, "R2")),
                    stickL = true,
                    stickR = true,
                )
            TouchControllerID.PSP ->
                Spec(
                    face = listOf(F(A, icon = R.drawable.psx_circle), F(B, icon = R.drawable.psx_cross), F(Y, icon = R.drawable.psx_square), F(X, icon = R.drawable.psx_triangle)),
                    left = listOf(F(L1, "L")),
                    right = listOf(F(R1, "R")),
                    stickL = true,
                )
            TouchControllerID.N64 ->
                Spec(face = listOf(F(B, "A"), F(Y, "B")), faceStyle = "two", left = listOf(F(L1, "L"), F(L2, "Z")), right = listOf(F(R1, "R")), select = null, stickL = true, cButtons = true)
            TouchControllerID.GENESIS_3 -> Spec(face = listOf(F(Y, "A"), F(B, "B"), F(A, "C")), faceStyle = "three")
            TouchControllerID.GENESIS_6 ->
                Spec(face = listOf(F(Y, "A"), F(B, "B"), F(A, "C"), F(L1, "X"), F(X, "Y"), F(R1, "Z")), faceStyle = "six")
            TouchControllerID.ATARI2600 ->
                Spec(
                    face = listOf(F(B, "FIRE")),
                    faceStyle = "one",
                    left = listOf(F(L1, "DIFF.A"), F(L2, "DIFF.B")),
                    select = F(SELECT, "SELECT"),
                    start = F(START, "RESET"),
                )
            TouchControllerID.ATARI7800 -> Spec(face = listOf(F(A, "2"), F(B, "1")), faceStyle = "two")
            TouchControllerID.SMS, TouchControllerID.GG -> Spec(face = listOf(F(A, "2"), F(B, "1")), faceStyle = "two", select = null)
            TouchControllerID.PCE -> Spec(face = listOf(F(A, "II"), F(B, "I")), faceStyle = "two")
            TouchControllerID.NGP -> Spec(face = listOf(F(A, "B"), F(B, "A")), faceStyle = "two", select = null)
            TouchControllerID.LYNX -> Spec(face = listOf(F(A, "A"), F(B, "B")), faceStyle = "two", left = listOf(F(L1, "OPT 1")), right = listOf(F(R1, "OPT 2")), select = null)
            TouchControllerID.ARCADE_4 ->
                Spec(
                    cross = ComposeTouchLayouts.MOTION_SOURCE_DPAD_AND_LEFT_STICK,
                    face = listOf(F(A), F(B), F(Y), F(X)),
                    select = F(SELECT, icon = R.drawable.button_coin),
                )
            TouchControllerID.ARCADE_6 ->
                Spec(
                    cross = ComposeTouchLayouts.MOTION_SOURCE_DPAD_AND_LEFT_STICK,
                    face = listOf(F(Y), F(X), F(R1), F(B), F(A), F(L1)),
                    faceStyle = "six",
                    select = F(SELECT, icon = R.drawable.button_coin),
                )
            TouchControllerID.DOS ->
                Spec(
                    face = listOf(F(A, "A"), F(B, "B"), F(Y, "Y"), F(X, "X")),
                    left = listOf(F(L1, "L1"), F(L2, "L2")),
                    right = listOf(F(R1, "R1"), F(R2, "R2")),
                    stickL = true,
                    stickR = true,
                    extras = listOf(F(THUMBL, icon = R.drawable.button_keyboard)),
                )
            TouchControllerID.WS_LANDSCAPE, TouchControllerID.WS_PORTRAIT ->
                Spec(face = listOf(F(A, "A"), F(B, "B")), faceStyle = "two", left = listOf(F(Y, "X1"), F(X, "X2")), select = null)
        }

    /** The default layout of a pad shape, laid out for a screen of [w] by [h] dp. */
    fun defaults(
        id: TouchControllerID,
        portrait: Boolean,
        w: Float,
        h: Float,
    ): List<El> {
        val s = spec(id)
        val out = ArrayList<El>()
        fun fx(dp: Float) = dp / w
        fun fy(dp: Float) = dp / h
        // where the two clusters sit
        val lx = if (portrait) 0.24f else fx(150f)
        val rx = if (portrait) 0.76f else 1f - fx(150f)
        val cy = if (portrait) 0.74f else 1f - fy(160f)
        val pad = if (portrait) 140f else 150f
        out += El("dpad", Kind.CROSS, source = s.cross, x = lx, y = cy, size = pad, group = "dpad")
        val b = 64f
        val g = 70f
        val face = s.face
        val pos: List<Pair<Float, Float>> =
            when (s.faceStyle) {
                "one" -> listOf(0f to 0f)
                "two" -> listOf(g * 0.62f to -g * 0.35f, -g * 0.62f to g * 0.35f)
                "three" -> listOf(-g to g * 0.2f, 0f to 0f, g to -g * 0.2f)
                "six" -> listOf(-g to -g * 0.5f, 0f to -g * 0.6f, g to -g * 0.7f, -g to g * 0.5f, 0f to g * 0.4f, g to g * 0.3f)
                // diamond: right, bottom, left, top
                else -> listOf(g to 0f, 0f to g, -g to 0f, 0f to -g)
            }
        face.forEachIndexed { i, f ->
            val (dx, dy) = pos.getOrElse(i) { 0f to 0f }
            out += El("face_${f.key}", Kind.BUTTON, key = f.key, label = f.label, icon = f.icon, x = rx + fx(dx), y = cy + fy(dy), size = b, group = "face")
        }
        // shoulders above the clusters
        val sy = if (portrait) cy - fy(130f) else fy(60f)
        s.left.forEachIndexed { i, f ->
            out += El("left_${f.key}", Kind.BUTTON, key = f.key, label = f.label, icon = f.icon, x = lx - fx(40f) + fx(i * 84f), y = sy, size = 60f, group = "shoulders")
        }
        s.right.forEachIndexed { i, f ->
            out += El("right_${f.key}", Kind.BUTTON, key = f.key, label = f.label, icon = f.icon, x = rx + fx(40f) - fx(i * 84f), y = sy, size = 60f, group = "shoulders")
        }
        val my = if (portrait) 0.95f else 1f - fy(34f)
        s.select?.let { out += El("select", Kind.BUTTON, key = it.key, label = it.label, icon = it.icon, x = 0.5f - fx(70f), y = my, size = 50f, group = "system") }
        s.start?.let { out += El("start", Kind.BUTTON, key = it.key, label = it.label, icon = it.icon, x = 0.5f + fx(10f), y = my, size = 50f, group = "system") }
        out += El("menu", Kind.BUTTON, key = MENU, icon = R.drawable.button_menu, x = 0.5f + fx(90f), y = my, size = 50f, group = "system")
        if (s.stickL) {
            out += El(
                "stickL", Kind.ANALOG, source = ComposeTouchLayouts.MOTION_SOURCE_LEFT_STICK, pressKey = THUMBL,
                x = lx + fx(if (portrait) 0f else 150f), y = if (portrait) cy - fy(260f) else cy + fy(20f), size = 120f, group = "sticks",
            )
        }
        if (s.stickR) {
            out += El(
                "stickR", Kind.ANALOG, source = ComposeTouchLayouts.MOTION_SOURCE_RIGHT_STICK, pressKey = THUMBR,
                x = rx - fx(if (portrait) 0f else 150f), y = if (portrait) cy - fy(260f) else cy + fy(20f), size = 120f, group = "sticks",
            )
        }
        if (s.cButtons) {
            out += El("cbuttons", Kind.CBUTTONS, source = ComposeTouchLayouts.MOTION_SOURCE_RIGHT_STICK, x = rx - fx(if (portrait) 0f else 150f), y = if (portrait) cy - fy(250f) else cy - fy(40f), size = 120f, group = "cbuttons")
        }
        s.extras.forEachIndexed { i, f ->
            out += El("extra_${f.key}", Kind.BUTTON, key = f.key, label = f.label, icon = f.icon, x = 0.5f - fx(150f) + fx(i * 64f) - fx(64f), y = my, size = 50f, group = "extras")
        }
        // keep everything on screen
        return out.map { e ->
            val hx = fx(e.size / 2f)
            val hy = fy(e.size / 2f)
            e.copy(x = e.x.coerceIn(hx, 1f - hx), y = e.y.coerceIn(hy, 1f - hy))
        }
    }
}
