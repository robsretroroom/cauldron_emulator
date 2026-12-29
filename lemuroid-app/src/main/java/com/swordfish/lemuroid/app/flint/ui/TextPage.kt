package com.swordfish.lemuroid.app.flint.ui

import android.content.ClipboardManager
import android.view.InputDevice
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBackdrop
import com.swordfish.lemuroid.app.flint.ui.firelight.FireField
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHint
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHintRow
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLines
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import android.view.KeyEvent as Key

/** What "Paste" makes of the text on the clipboard: one line. A key replaces the old one as a whole, everything else is added. */
internal fun pasted(
    was: String,
    clip: String,
    key: Boolean,
): String {
    val line = clip.filterNot { it == '\uFEFF' || it == '\u200B' }.replace(Regex("[\\r\\n]+"), "")
    return if (key) line.trim() else was + line
}

/** Whether there is text to paste. Android is only asked what kind of thing it is; the text itself is read when "Paste" is pressed. */
@Composable
private fun rememberCanPaste(): Boolean {
    val cm = LocalContext.current.getSystemService(ClipboardManager::class.java)
    fun there() = runCatching { cm.hasPrimaryClip() && cm.primaryClipDescription?.hasMimeType("text/*") == true }.getOrDefault(false)
    var can by remember { mutableStateOf(there()) }
    DisposableEffect(cm) {
        val l = ClipboardManager.OnPrimaryClipChangedListener { can = there() }
        cm.addPrimaryClipChangedListener(l)
        onDispose { cm.removePrimaryClipChangedListener(l) }
    }
    // Android only answers the app in front: asked again on the way back from the browser the key was copied in
    val front = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(front) { if (front) can = there() }
    return can
}

/**
 * A page of its own for typing one text on a screen held sideways, as Hearth's: Cauldron's own keys at the left, the field and
 * "Done" at the right. It is opened like a window ([Dlg.Text]), so the focus goes back to the row that opened it.
 */
@Composable
internal fun TextPage(
    st: FlintState,
    d: Dlg.Text,
    text: MutableState<String>,
) {
    val f = LocalFire.current
    val ctx = LocalContext.current
    var value by text
    var shift by remember { mutableStateOf(false) }
    var onKeys by remember { mutableStateOf(true) }
    val canPaste = rememberCanPaste()
    val first = rememberAutoFocus()

    fun type(s: String) {
        if (s == " " && value.isEmpty()) return
        value += s
        shift = false
    }

    fun delete() {
        value = FireLines(value).delete().text
    }

    fun done() {
        st.dialog = null
        d.onDone(value)
    }

    fun paste() {
        val cm = ctx.getSystemService(ClipboardManager::class.java)
        val clip = runCatching { cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString() }.getOrNull()
        if (!clip.isNullOrEmpty()) value = pasted(value, clip, d.key)
    }

    PadEffect(enabled = st.dialog === d) {
        when (it) {
            Pad.X -> delete()
            Pad.Y -> type(" ")
            Pad.L1 -> shift = !shift
            Pad.SELECT -> value = ""
            Pad.START -> done()
            else -> {}
        }
    }

    // a real keyboard types into the field too
    fun real(e: KeyEvent): Boolean {
        val n = e.nativeKeyEvent
        if ((n.device?.keyboardType ?: InputDevice.KEYBOARD_TYPE_ALPHABETIC) != InputDevice.KEYBOARD_TYPE_ALPHABETIC) return false
        val down = n.action == Key.ACTION_DOWN
        when {
            n.isCtrlPressed && n.keyCode == Key.KEYCODE_V -> if (down) paste()
            n.isCtrlPressed || n.isAltPressed -> return false
            n.keyCode == Key.KEYCODE_ENTER || n.keyCode == Key.KEYCODE_NUMPAD_ENTER -> if (down && n.repeatCount == 0) done()
            n.keyCode == Key.KEYCODE_DEL -> if (down) delete()
            n.unicodeChar >= 32 -> if (down) type(n.unicodeChar.toChar().toString())
            else -> return false
        }
        return true
    }

    // Delete, Space and Clear only do something once there is text
    val typed = value.isNotEmpty()
    val hints =
        buildList {
            add("A" to if (onKeys) "Type" else "Select")
            if (typed) {
                add("X" to "Delete")
                add("Y" to "Space")
            }
            add("L1" to "Shift")
            if (typed) add("Select" to "Clear")
            add("Start" to "Done")
            add("B" to "Cancel")
        }

    // what goes first on a narrow bar
    fun order(k: String) = if (k == "Y") 1 else if (k == "L1") 4 else if (k == "Select") 5 else 0

    // the page lies over the one that opened it, which gets no taps through it
    FireBackdrop(f, Modifier.pointerInput(Unit) { detectTapGestures {} }) {
        CompositionLocalProvider(LocalBack provides { st.dialog = null }) {
            Box(Modifier.fillMaxSize().holdFocus(d, first).focusGroup().onPreviewKeyEvent(::real)) {
                Frame(
                    d.title,
                    hints,
                    // a long name still fits beside the clock
                    headerCenter = if (d.title.length <= 20) null else ({ Label(d.title, size = 22, weight = FontWeight.SemiBold) }),
                    bar = {
                        if (showHints()) {
                            Row(Modifier.fillMaxWidth().height(FireSpec.BAR).padding(horizontal = sidePad()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                                FireHintRow(hints.map { (k, v) -> FireHint(k, v, order(k)) }, spacing = 0.dp) { HintItems(listOf(it.key to it.label)) }
                            }
                        }
                    },
                ) {
                    Row(Modifier.fillMaxSize().padding(horizontal = sidePad(), vertical = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                        Box(Modifier.onFocusChanged { onKeys = it.hasFocus }) {
                            HearthKeyboard(onType = ::type, onDelete = ::delete, onClear = { value = "" }, shift = shift, onShift = { shift = !shift }, first = first, small = LocalScreenSize.current.width < 800.dp)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FireField(value, "", f, focused = false, modifier = Modifier.fillMaxWidth(), icon = null, height = 42.dp, animate = LocalFireAnimate.current, typing = true)
                            // the words take what the buttons leave
                            if (d.hint != null) {
                                Column(Modifier.weight(1f, fill = false).panelScroll().padding(horizontal = 18.dp)) { SubLabel(d.hint, size = 14, maxLines = 12) }
                            }
                            var onPaste by remember { mutableStateOf(false) }
                            // there is nothing to paste any more: the button goes, but only after the focus has left it
                            LaunchedEffect(canPaste) { if (!canPaste && onPaste && !runCatching { first.requestFocus() }.isSuccess) onPaste = false }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                HButton(::done, label = "Done", kind = BtnKind.Page)
                                if (canPaste || onPaste) HButton(::paste, Modifier.onFocusChanged { onPaste = it.hasFocus }, label = "Paste")
                            }
                        }
                    }
                }
            }
        }
    }
}
