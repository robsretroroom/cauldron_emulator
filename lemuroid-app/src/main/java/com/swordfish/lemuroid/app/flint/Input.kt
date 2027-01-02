package com.swordfish.lemuroid.app.flint

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import com.swordfish.lemuroid.app.flint.ui.firelight.FireController
import com.swordfish.lemuroid.app.flint.ui.firelight.fireControllerInUse
import kotlinx.coroutines.flow.MutableSharedFlow

/** Controller buttons that Compose does not handle by itself. */
enum class Pad { L1, R1, L2, R2, X, Y, START, SELECT }

/** Whether a controller counts as in use here: the kit notices it ([FireController]), the setting "Controller" can overrule it. */
fun controllerInUse(ctx: android.content.Context): Boolean = fireControllerInUse(FlintPrefs.controller(ctx))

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

    /** Start closes the window without an answer: A and B are both one. */
    @Volatile var onCancel: (() -> Unit)? = null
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
class KeyRouter(
    private val activity: Activity,
    /** One step back: true for the controller's button, false for Android's back (its gesture or its button). */
    private val onBack: (byController: Boolean) -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var aDown = false

    /** The button for back that went down here and is still held. Let go anywhere else it is forgotten ([forget]). */
    private var backDown = 0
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

    init {
        // in the back: what is held now is let go in another app, or there is none of it when this one comes back
        (activity as? androidx.lifecycle.LifecycleOwner)?.lifecycle?.addObserver(
            androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) forget() },
        )
    }

    /** Presses that began here no longer count. */
    fun forget() {
        aDown = false
        aLong = false
        backDown = 0
        handler.removeCallbacks(longRun)
    }

    /**
     * For a press of the controller's button for back, down and up: true once it is let go, if it went down in this app too and Android
     * didn't cancel it. So one press never does something in two apps. Android's own back isn't asked here.
     */
    fun backPressed(e: KeyEvent): Boolean {
        if (e.action == KeyEvent.ACTION_DOWN) {
            if (e.repeatCount == 0) backDown = e.keyCode
            return false
        }
        val here = backDown == e.keyCode
        backDown = 0
        return here && !e.isCanceled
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
        FireController.onKey(e)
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
            if (code == KeyEvent.KEYCODE_BUTTON_START) {
                if (down && e.repeatCount == 0) ConfirmLearn.onCancel?.invoke()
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
            if (wasDown && !e.isCanceled) {
                superDispatch(synthetic(KeyEvent(e.downTime, e.downTime, KeyEvent.ACTION_DOWN, code, 0), KeyEvent.KEYCODE_DPAD_CENTER))
                superDispatch(synthetic(e, KeyEvent.KEYCODE_DPAD_CENTER))
            }
            // always handled: an unhandled B would come back from Android as a Back press and leave the screen
            return true
        }
        if (code == backKey) {
            if (backPressed(e)) onBack(true)
            return true
        }
        if (code == KeyEvent.KEYCODE_BACK) {
            if (e.action == KeyEvent.ACTION_UP) onBack(false)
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
