package com.swordfish.lemuroid.app.flint

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** After loading a save slot, or saving over a used one, a note offers to take it back for a few seconds: Select, or a tap on the note. */
object UndoLoad {
    var message by mutableStateOf<String?>(null)
    private var until = 0L

    fun show(text: String) {
        message = text
        until = System.currentTimeMillis() + 5000
    }

    fun active() = message != null && System.currentTimeMillis() < until

    fun clear() {
        message = null
    }
}

/** A short message over a running game, drawn by the kit as everywhere else, without a sound. [ok]: done, failed, or null where it only explains. */
object GameNote {
    class Note(val text: String, val ok: Boolean?)

    var now by mutableStateOf<Note?>(null)

    fun say(
        text: String,
        ok: Boolean? = null,
    ) {
        now = Note(text, ok)
    }
}
