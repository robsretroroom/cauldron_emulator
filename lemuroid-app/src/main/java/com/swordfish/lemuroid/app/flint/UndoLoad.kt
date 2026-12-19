package com.swordfish.lemuroid.app.flint

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** After loading a save slot, a note offers to go back for a few seconds: Select (or a tap on the note) undoes the load. */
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
