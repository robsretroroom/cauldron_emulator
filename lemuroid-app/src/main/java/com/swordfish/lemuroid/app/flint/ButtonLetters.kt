package com.swordfish.lemuroid.app.flint

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLetters

/**
 * Which letter is printed on the controller's buttons (the guide, "The confirm button is learned by pressing it"). Android
 * reports a button as A that says B on many handhelds. What is saved is only whether the print is the other way round: it
 * belongs to the controller, not to the layout, so it stays right when the layout changes, and it goes into no backup.
 * Until somebody has answered, every hint and "Button layout" stay as they were before kit 32: [of] is null.
 */
object ButtonLetters {
    private const val KEY = "cauldron_letters_swapped"

    /** Read by whatever draws a letter, so it is drawn again after an answer. */
    private var version by mutableIntStateOf(0)

    /** The letter Hearth hands over with its layout, "A" or "B". Null without one: nobody answered there, or an older Hearth. */
    fun hearth(ctx: Context): String? = if (FlintPrefs.hearthButtons(ctx)) HearthTheme.last(ctx)?.takeIf { it.right != null }?.confirmLetter else null

    fun of(ctx: Context): FireLetters? {
        version
        val right = FlintPrefs.nintendoLayout(ctx)
        hearth(ctx)?.let { return FireLetters.from(right, it) }
        return when (FlintPrefs.p(ctx).getString(KEY, null)) {
            "no" -> FireLetters(right, swapped = false)
            "yes" -> FireLetters(right, swapped = true)
            else -> null
        }
    }

    /** The answer: [letter] ("A" or "B") is printed on the button that confirms now. */
    fun answer(
        ctx: Context,
        letter: String,
    ) {
        val swapped = FireLetters.from(FlintPrefs.nintendoLayout(ctx), letter).swapped
        FlintPrefs.p(ctx).edit().putString(KEY, if (swapped) "yes" else "no").apply()
        version++
    }

    /** What to draw for a button by what it does in the menus: "A" confirms, "B" goes back, "X" and "Y" as in the hints. */
    fun shown(
        ctx: Context,
        role: String,
    ): String {
        val l = of(ctx) ?: return role
        return when (role) {
            "A" -> l.confirm
            "B" -> l.back
            // with the other layout X and Y trade places too (KeyRouter)
            "X" -> l.printed(if (l.confirmIsB) "Y" else "X")
            "Y" -> l.printed(if (l.confirmIsB) "X" else "Y")
            else -> role
        }
    }

    /** What to draw for a button by the name Android gives it (the layout editor and the button test take the buttons as they are). */
    fun printed(
        ctx: Context,
        code: String,
    ): String = of(ctx)?.printed(code) ?: code
}
