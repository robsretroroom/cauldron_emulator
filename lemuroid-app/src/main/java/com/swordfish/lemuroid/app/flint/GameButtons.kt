package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.view.KeyEvent

/**
 * The game's buttons on a controller (the boards "Pause menu game buttons" and "Pause menu Controls page"). Game buttons
 * decides which of the controller's buttons is the game's A, B, X and Y, in every game; "Own buttons" gives one core its own
 * buttons on top of it. Both act after the controller's mapping in Settings, which stays the base.
 */
object GameButtons {
    enum class Layout(val key: String, val title: String, val sub: String) {
        /** The default: the button that confirms in Cauldron's menus also confirms in games. */
        MENU("menu", "Follow the menu layout", "The button that confirms in menus is the game's A"),
        /** As on the console's own pad: the right button is A (Lemuroid's mapping). */
        POSITION("position", "By position", "The same places as on the original pad"),
        /** The button labelled A is the game's A. */
        LETTERS("letters", "By the letters", "The button labelled A is A"),
        ;

        companion object {
            fun of(key: String?): Layout = values().firstOrNull { it.key == key } ?: MENU
        }
    }

    fun layout(ctx: Context): Layout = Layout.of(FlintPrefs.p(ctx).getString("cauldron_game_buttons", null))

    fun setLayout(
        ctx: Context,
        l: Layout,
    ) = FlintPrefs.p(ctx).edit().putString("cauldron_game_buttons", l.key).apply()

    /** Whether the game's A and B (and X and Y) trade places against the controller's mapping. */
    fun letters(ctx: Context): Boolean =
        when (layout(ctx)) {
            // the printed letters, once they are known (the player's own answer or Hearth's); until then those Android reports.
            // Printed the other way round, the button that says A is already the game's A in the controller's mapping
            Layout.LETTERS -> ButtonLetters.of(ctx)?.swapped != true
            Layout.POSITION -> false
            // the bottom button confirms in the menus: the labels' layout, where A sits at the bottom
            Layout.MENU -> !FlintPrefs.nintendoLayout(ctx)
        }

    private fun swap(k: Int): Int =
        when (k) {
            KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_BUTTON_B
            KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BUTTON_A
            KeyEvent.KEYCODE_BUTTON_X -> KeyEvent.KEYCODE_BUTTON_Y
            KeyEvent.KEYCODE_BUTTON_Y -> KeyEvent.KEYCODE_BUTTON_X
            else -> k
        }

    private fun ownKey(core: String) = "cauldron_own_buttons_$core"

    fun ownOn(
        ctx: Context,
        core: String,
    ) = FlintPrefs.p(ctx).getBoolean(ownKey(core) + "_on", false)

    fun setOwnOn(
        ctx: Context,
        core: String,
        on: Boolean,
    ) = FlintPrefs.p(ctx).edit().putBoolean(ownKey(core) + "_on", on).apply()

    /** The core's own buttons: the game's button to the controller's button that presses it. Kept while switched off. */
    fun own(
        ctx: Context,
        core: String,
    ): Map<Int, Int> =
        FlintPrefs.p(ctx).getString(ownKey(core), null).orEmpty().split(',').mapNotNull { pair ->
            val (a, b) = pair.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
            val k = a.toIntOrNull() ?: return@mapNotNull null
            val v = b.toIntOrNull() ?: return@mapNotNull null
            k to v
        }.toMap()

    fun setOwn(
        ctx: Context,
        core: String,
        map: Map<Int, Int>,
    ) = FlintPrefs.p(ctx).edit().putString(ownKey(core), map.entries.joinToString(",") { "${it.key}:${it.value}" }).apply()

    /** The controller's button that presses the game's [game] under the layout alone (before own buttons). */
    fun physicalFor(
        ctx: Context,
        game: Int,
    ): Int {
        // Lemuroid's mapping puts the controller's A on the game's B (by position); letters undoes that
        val byPosition = swap(game)
        return if (letters(ctx)) swap(byPosition) else byPosition
    }

    /**
     * The core's own buttons, filled in where something is missing with what the layout gives, for the rows:
     * every button of the pad has a controller button.
     */
    fun ownComplete(
        ctx: Context,
        core: String,
        buttons: List<Int>,
    ): Map<Int, Int> {
        val saved = own(ctx, core)
        return buttons.associateWith { saved[it] ?: physicalFor(ctx, it) }
    }

    /**
     * Gives [game] the controller's [physical] button. The button that had it before gets [game]'s old one, so nothing is
     * left without a button and no button presses two.
     */
    fun assign(
        ctx: Context,
        core: String,
        buttons: List<Int>,
        game: Int,
        physical: Int,
    ) {
        val m = ownComplete(ctx, core, buttons).toMutableMap()
        val old = m[game] ?: return
        m.entries.firstOrNull { it.key != game && it.value == physical }?.let { m[it.key] = old }
        m[game] = physical
        setOwn(ctx, core, m)
    }

    /** What the running game uses; read again now and then, as the pause menu runs in a process of its own. */
    class Mapper(private val ctx: Context, private val core: String) {
        private var readAt = 0L
        private var swapLetters = false
        private var inverse: Map<Int, Int>? = null

        private fun refresh() {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - readAt < 1000) return
            readAt = now
            swapLetters = letters(ctx)
            inverse = if (ownOn(ctx, core)) own(ctx, core).entries.associate { it.value to it.key }.takeIf { it.isNotEmpty() } else null
        }

        /** The game's button for a press: [mapped] is what the controller's mapping made of the controller's [physical] key. */
        fun map(
            mapped: Int,
            physical: Int,
        ): Int {
            refresh()
            inverse?.get(physical)?.let { return it }
            return if (swapLetters) swap(mapped) else mapped
        }
    }
}
