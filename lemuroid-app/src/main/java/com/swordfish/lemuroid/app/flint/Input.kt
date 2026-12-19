package com.swordfish.lemuroid.app.flint

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableSharedFlow

/** Controller buttons that Compose does not handle by itself. */
enum class Pad { L1, R1, X, Y, START, SELECT }

object InputBus {
    val events = MutableSharedFlow<Pad>(extraBufferCapacity = 8)
}

/** The long-press action of the item that has the controller focus. A held A button runs it, like a long press with a finger. */
object LongPress {
    @Volatile var current: (() -> Unit)? = null
}

/**
 * Turns controller buttons into what Flint's screens expect, like Hearth does:
 * A clicks the focused item (held, it long-presses), B goes back, and X, Y, L1, R1, Start and Select go to [InputBus].
 * With the Nintendo layout A and B (and X and Y) swap places.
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
        val nintendo = FlintPrefs.nintendoLayout(activity)
        val confirmKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A
        val backKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B
        val xKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_Y else KeyEvent.KEYCODE_BUTTON_X
        val yKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_X else KeyEvent.KEYCODE_BUTTON_Y
        val code = e.keyCode
        val down = e.action == KeyEvent.ACTION_DOWN
        val pad: Pad? =
            when (code) {
                xKey -> Pad.X
                yKey -> Pad.Y
                KeyEvent.KEYCODE_BUTTON_L1 -> Pad.L1
                KeyEvent.KEYCODE_BUTTON_R1 -> Pad.R1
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
                return superDispatch(synthetic(e, KeyEvent.KEYCODE_DPAD_CENTER))
            }
            return true
        }
        if (code == backKey || code == KeyEvent.KEYCODE_BACK) {
            if (e.action == KeyEvent.ACTION_UP) onBack()
            return true
        }
        return null
    }
}
