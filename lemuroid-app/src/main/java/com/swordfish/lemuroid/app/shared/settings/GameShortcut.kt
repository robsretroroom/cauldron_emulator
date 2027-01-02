package com.swordfish.lemuroid.app.shared.settings

import android.view.InputDevice
import android.view.KeyEvent
import com.swordfish.lemuroid.app.shared.input.InputKey

data class GameShortcut(
    val type: GameShortcutType,
    val keys: Set<Int>,
) {
    val name: String = keys.joinToString(" + ") { InputKey(it).displayName() }

    companion object {
        fun getDefault(
            inputDevice: InputDevice,
            type: GameShortcutType,
        ): GameShortcut? {
            if (type != GameShortcutType.MENU) return null
            return if (inputDevice.hasKeys(KeyEvent.KEYCODE_BUTTON_THUMBL, KeyEvent.KEYCODE_BUTTON_THUMBR).all { it }) {
                GameShortcut(keys = setOf(KeyEvent.KEYCODE_BUTTON_THUMBL, KeyEvent.KEYCODE_BUTTON_THUMBR), type = type)
            } else if (inputDevice.hasKeys(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_START).all { it }) {
                GameShortcut(keys = setOf(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_START), type = type)
            } else {
                null
            }
        }
    }
}

/**
 * Every action a button combination can start in a game. Only the pause menu has a combination by default; the others
 * have none until the player sets one (Settings, Controls). The names stay: they are the keys of the saved combinations.
 */
enum class GameShortcutType(private val label: String) {
    MENU("Open the pause menu"),
    QUICK_LOAD("Quick load"),
    QUICK_SAVE("Quick save"),
    TOGGLE_FAST_FORWARD("Fast forward"),
    SAVE_SLOT("Save to the slot"),
    LOAD_SLOT("Load the slot"),
    NEXT_SLOT("Next save slot"),
    PREVIOUS_SLOT("Previous save slot"),
    SCREENSHOT("Screenshot"),
    MUTE("Sound on or off"),
    ;

    fun displayName() = label
}
