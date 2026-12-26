package com.swordfish.lemuroid.app.flint

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableSharedFlow

/** Controller buttons that Compose does not handle by itself. */
enum class Pad { L1, R1, L2, R2, X, Y, START, SELECT }

/**
 * Whether a controller is in use, as in Hearth: a real (not virtual) gamepad device is there, or a button press came
 * from one. Handhelds with built-in buttons report a gamepad, so they count. A phone stays touch-style until one connects.
 * One per process (the game menu runs in its own); started by [com.swordfish.lemuroid.app.flint.ui.HearthScale].
 */
object Controller {
    var inUse by androidx.compose.runtime.mutableStateOf(false)
        private set

    /** The device that switched controller mode on, for the diagnostic row. */
    var source by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set
    private var started = false

    /** A real (not virtual) gamepad, or a device with an A button: built-in buttons are not always reported as a gamepad. */
    private fun gamepad(): android.view.InputDevice? =
        (android.view.InputDevice.getDeviceIds() ?: IntArray(0)).asSequence().mapNotNull { id: Int -> android.view.InputDevice.getDevice(id) }.firstOrNull { d ->
            !d.isVirtual &&
                ((d.sources and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD ||
                    d.hasKeys(KeyEvent.KEYCODE_BUTTON_A)?.firstOrNull() == true)
        }

    fun hasGamepad(): Boolean = gamepad() != null

    private fun refresh(keep: Boolean) {
        val d = gamepad()
        if (d != null) {
            inUse = true
            source = d.name
        } else if (!keep) {
            inUse = false
            source = null
        }
    }

    fun start(ctx: android.content.Context) {
        if (started) return
        started = true
        refresh(keep = false)
        val im = ctx.applicationContext.getSystemService(android.content.Context.INPUT_SERVICE) as? android.hardware.input.InputManager ?: return
        im.registerInputDeviceListener(
            object : android.hardware.input.InputManager.InputDeviceListener {
                override fun onInputDeviceAdded(deviceId: Int) = refresh(keep = true)

                override fun onInputDeviceChanged(deviceId: Int) = refresh(keep = true)

                override fun onInputDeviceRemoved(deviceId: Int) = refresh(keep = false)
            },
            Handler(Looper.getMainLooper()),
        )
    }

    private val buttons =
        setOf(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_BUTTON_START)
    private val dpad =
        setOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER)

    /**
     * A key that only a controller sends means one is in use, even if it wasn't seen connecting: anything from a gamepad,
     * A/B/X/Y/Start from any real device, and the d-pad from any real device that is not a typing keyboard (so a
     * Bluetooth keyboard's arrow keys don't switch a phone to controller mode).
     */
    fun onKey(e: KeyEvent) {
        if (inUse) return
        val d: android.view.InputDevice = e.device ?: return
        if (d.isVirtual) return
        val fromPad = (e.source and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD
        val ok =
            fromPad || e.keyCode in buttons ||
                (e.keyCode in dpad && d.keyboardType != android.view.InputDevice.KEYBOARD_TYPE_ALPHABETIC)
        if (ok) {
            inUse = true
            source = d.name
        }
    }
}

/** What was used last: a finger on the screen, or a button. It decides which keyboard a text field gets (the guide). */
object LastInput {
    @Volatile var finger = false
}

object InputBus {
    val events = MutableSharedFlow<Pad>(extraBufferCapacity = 8)
}

/** While set, the next press of the A or B button is passed here instead (Learn the confirm button). */
object ConfirmLearn {
    @Volatile var onKey: ((Int) -> Unit)? = null
}

/**
 * The pause menu's "Press a button for A": while set, every button of a controller goes here (B too), as it is, before any
 * other handling. The D-pad keeps moving the focus.
 */
object KeyCapture {
    @Volatile var onKey: ((Int) -> Unit)? = null
}

/** The long-press action of the item that has the controller focus. A held A button runs it, like a long press with a finger. */
object LongPress {
    @Volatile var current: (() -> Unit)? = null
}

/**
 * Turns controller buttons into what Cauldron's screens expect, like Hearth does:
 * A clicks the focused item (held, it long-presses), B goes back, and X, Y, L1, R1, Start and Select go to [InputBus].
 * With the swapped layout the buttons labeled A and B (and X and Y) trade places.
 */
class KeyRouter(private val activity: Activity, private val onBack: () -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var aDown = false
    private var aLong = false
    private val longRun =
        Runnable {
            val action = LongPress.current
            if (aDown && action != null) {
                aLong = true
                activity.window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                action()
            }
        }

    private fun synthetic(
        e: KeyEvent,
        code: Int,
    ) = KeyEvent(e.downTime, e.eventTime, e.action, code, e.repeatCount, e.metaState, e.deviceId, e.scanCode, e.flags, e.source)

    /** Returns null when the event should go on to the normal handling, else whether it was consumed. */
    fun handle(
        e: KeyEvent,
        superDispatch: (KeyEvent) -> Boolean,
    ): Boolean? {
        Controller.onKey(e)
        val nintendo = FlintPrefs.nintendoLayout(activity)
        val confirmKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A
        val backKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B
        val xKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_Y else KeyEvent.KEYCODE_BUTTON_X
        val yKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_X else KeyEvent.KEYCODE_BUTTON_Y
        val code = e.keyCode
        val down = e.action == KeyEvent.ACTION_DOWN
        KeyCapture.onKey?.let { take ->
            if (KeyEvent.isGamepadButton(code)) {
                if (down && e.repeatCount == 0) take(code)
                return true
            }
        }
        ConfirmLearn.onKey?.let { learn ->
            if (code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_BUTTON_B) {
                if (down && e.repeatCount == 0) {
                    ConfirmLearn.onKey = null
                    learn(code)
                }
                return true
            }
        }
        val pad: Pad? =
            when (code) {
                xKey -> Pad.X
                yKey -> Pad.Y
                KeyEvent.KEYCODE_BUTTON_L1 -> Pad.L1
                KeyEvent.KEYCODE_BUTTON_R1 -> Pad.R1
                KeyEvent.KEYCODE_BUTTON_L2 -> Pad.L2
                KeyEvent.KEYCODE_BUTTON_R2 -> Pad.R2
                KeyEvent.KEYCODE_BUTTON_START -> Pad.START
                KeyEvent.KEYCODE_BUTTON_SELECT -> Pad.SELECT
                else -> null
            }
        if (pad != null) {
            if (down && e.repeatCount == 0) InputBus.events.tryEmit(pad)
            return true
        }
        if (code == confirmKey) {
            if (e.action == KeyEvent.ACTION_DOWN) {
                if (e.repeatCount == 0) {
                    aLong = false
                    aDown = true
                    handler.removeCallbacks(longRun)
                    handler.postDelayed(longRun, 500)
                }
                return true
            }
            handler.removeCallbacks(longRun)
            val wasDown = aDown
            aDown = false
            if (aLong) {
                aLong = false
                return true
            }
            if (wasDown) {
                superDispatch(synthetic(KeyEvent(e.downTime, e.downTime, KeyEvent.ACTION_DOWN, code, 0), KeyEvent.KEYCODE_DPAD_CENTER))
                superDispatch(synthetic(e, KeyEvent.KEYCODE_DPAD_CENTER))
            }
            // always handled: an unhandled B would come back from Android as a Back press and leave the screen
            return true
        }
        if (code == backKey || code == KeyEvent.KEYCODE_BACK) {
            if (e.action == KeyEvent.ACTION_UP) onBack()
            return true
        }
        if (code in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_RIGHT) return walk(e, superDispatch)
        return null
    }

    private var atEdge = false

    /**
     * The arrows, as ever. When a press led nowhere, neither to another item nor to anything that answered with a sound,
     * it sounds like the end of the list: once, also while it is held.
     */
    private fun walk(
        e: KeyEvent,
        superDispatch: (KeyEvent) -> Boolean,
    ): Boolean {
        if (e.action != KeyEvent.ACTION_DOWN) {
            atEdge = false
            return superDispatch(e)
        }
        val answered = Sounds.count
        val at = com.swordfish.lemuroid.app.flint.ui.LastFocus.focused
        val used = superDispatch(e)
        val nowhere = Sounds.count == answered && com.swordfish.lemuroid.app.flint.ui.LastFocus.focused === at && !Sounds.typing
        if (nowhere && !atEdge) Sounds.edge()
        atEdge = nowhere
        return used
    }
}
