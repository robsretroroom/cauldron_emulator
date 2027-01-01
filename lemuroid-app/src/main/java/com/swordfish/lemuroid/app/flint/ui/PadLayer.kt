package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.PadLayouts
import com.swordfish.lemuroid.app.flint.Sounds
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSound
import com.swordfish.lemuroid.app.flint.PadLayouts.El
import com.swordfish.lemuroid.app.flint.PadLayouts.Kind
import com.swordfish.touchinput.radial.ui.LemuroidButtonForeground
import com.swordfish.touchinput.radial.ui.LemuroidControlBackground
import com.swordfish.touchinput.radial.ui.LemuroidCrossForeground
import com.swordfish.touchinput.radial.ui.N64CButtonsForeground
import gg.padkit.PadKitScope
import androidx.compose.foundation.shape.CircleShape
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.fire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.FireSurface
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocus
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocusFill
import com.swordfish.lemuroid.app.flint.ui.firelight.fireInk
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import gg.padkit.controls.ControlAnalog
import gg.padkit.controls.ControlButton
import gg.padkit.controls.ControlCross
import gg.padkit.ids.Id

/** The game activity asks this first for each key while the layout editor is open. */
object PadEditorKeys {
    var handler: ((Int) -> Boolean)? = null
}

/**
 * Draws Cauldron's on-screen controller: each button at its own place, size and opacity, in Firelight's look (the hint keys'
 * letters and shapes, outlined and see-through; a pressed button fills with the cream of focus).
 */
@Composable
fun PadKitScope.CauldronPad(
    els: List<El>,
    wDp: Float,
    hDp: Float,
) {
    val ctx = LocalContext.current
    val f = remember(ThemeVersion.value) { currentPalette(ctx).fire() }
    // the chosen style (Settings, Controls; the pause menu), read again each time the game comes back
    val style = remember(ThemeVersion.value, PadStyleVersion.value.intValue) { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle.of(com.swordfish.lemuroid.app.flint.FlintPrefs.padStyle(ctx)) }
    val look = remember(f, style) { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.cauldronPadLook(style, f) }
    // Button opacity (Settings and the pause menu): all buttons at once, times each button's own opacity
    val all = remember(PadStyleVersion.value.intValue) { com.swordfish.lemuroid.app.flint.FlintPrefs.padOpacity(ctx) / 100f }
    // Fade when not touched: after that many seconds without a touch the buttons fade out; any touch brings them back
    val fadeAfter = remember(PadStyleVersion.value.intValue) { com.swordfish.lemuroid.app.flint.FlintPrefs.padFade(ctx) }
    var touchedAt by remember { mutableStateOf(android.os.SystemClock.uptimeMillis()) }
    var faded by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(fadeAfter, touchedAt) {
        faded = false
        if (fadeAfter > 0) {
            kotlinx.coroutines.delay(fadeAfter * 1000L)
            faded = true
        }
    }
    val moves = remember(PadStyleVersion.value.intValue) { com.swordfish.lemuroid.app.flint.FlintPrefs.moves(ctx) }
    val shown by androidx.compose.animation.core.animateFloatAsState(if (faded) 0f else 1f, androidx.compose.animation.core.tween(if (!moves) 0 else if (faded) 600 else 120), label = "fade")
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            // only watches: the touch still goes to the buttons
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    touchedAt = android.os.SystemClock.uptimeMillis()
                }
            }
        },
    ) {
        els.filter { !it.hidden }.forEach { e ->
            // a button's and the D-pad's touch area is a little larger than what is drawn (as Delta's padding), so a press
            // just beside it still counts; the drawing stays its size, in the middle
            val touch = if (e.kind == Kind.BUTTON || e.kind == Kind.CROSS) e.size * TOUCH_AREA else e.size
            Box(
                Modifier
                    .offset((e.x * wDp - touch / 2f).dp, (e.y * hDp - touch / 2f).dp)
                    .size(touch.dp)
                    .alpha(e.opacity.coerceIn(0.15f, 1f) * all * shown),
            ) {
                // face buttons, extras and the pause button are round, the others pills as wide as their place; a part with a
                // picture shows it (the PlayStation shapes, Coin, the microphone…), Select and Start their names
                val round = e.group == "face" || e.group == "extras" || e.key == PadLayouts.MENU
                val icon = e.icon?.let { androidx.compose.ui.res.painterResource(it) }
                val label =
                    when {
                        e.label != null -> if (e.group == "system") e.label.lowercase().replaceFirstChar { it.uppercase() } else e.label
                        e.icon == com.swordfish.touchinput.controller.R.drawable.button_coin -> "Coin"
                        e.key == android.view.KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
                        e.key == android.view.KeyEvent.KEYCODE_BUTTON_START -> "Start"
                        else -> null
                    }
                // Select and Start show their names, not the old pictures
                val shownIcon = if (e.key == android.view.KeyEvent.KEYCODE_BUTTON_SELECT || e.key == android.view.KeyEvent.KEYCODE_BUTTON_START) null else icon
                when (e.kind) {
                    Kind.BUTTON ->
                        ControlButton(
                            id = Id.Key(e.key),
                            background = { },
                            foreground = { pressed ->
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(
                                        look,
                                        round = round,
                                        pressed = pressed.value,
                                        width = e.size.dp,
                                        height = if (round) e.size.dp else (e.size * 0.46f).dp,
                                        label = label,
                                        icon = shownIcon,
                                    )
                                }
                            },
                        )
                    Kind.CROSS ->
                        ControlCross(
                            id = Id.DiscreteDirection(e.source),
                            background = { },
                            // the pad reports up as a positive y; drawn, up is the top arm
                            foreground = { dir ->
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCross(look, androidx.compose.ui.geometry.Offset(dir.value.x, -dir.value.y), e.size.dp)
                                }
                            },
                        )
                    Kind.CBUTTONS ->
                        ControlCross(
                            id = Id.DiscreteDirection(e.source),
                            allowDiagonals = false,
                            background = { },
                            foreground = { dir -> com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCButtons(look, f, androidx.compose.ui.geometry.Offset(dir.value.x, -dir.value.y)) },
                        )
                    Kind.ANALOG ->
                        ControlAnalog(
                            id = Id.ContinuousDirection(e.source),
                            analogPressId = e.pressKey?.let { Id.Key(it) },
                            // the stick's room, and the knob, a round key that follows the thumb
                            background = { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStickBase(look) },
                            foreground = { pressed ->
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = true, pressed = pressed.value, width = (e.size * 0.44f).dp, height = (e.size * 0.44f).dp)
                                }
                            },
                        )
                }
            }
        }
    }
}

/** Bumped when the on-screen controls' style changes, so a running game draws it at once. */
/**
 * Hearth's slider dialog for Button opacity, in steps of 5 %. The buttons follow while it moves (behind the pause menu they
 * show once the game is back); Cancel puts the old value back.
 */
fun buttonOpacityDialog(
    ctx: android.content.Context,
    changed: () -> Unit,
): com.swordfish.lemuroid.app.flint.Dlg.Slider {
    val before = com.swordfish.lemuroid.app.flint.FlintPrefs.padOpacity(ctx)
    return com.swordfish.lemuroid.app.flint.Dlg.Slider(
        "Touch controls opacity", 20, 100, before, "%", step = 5,
        onMove = {
            com.swordfish.lemuroid.app.flint.FlintPrefs.setPadOpacity(ctx, it)
            PadStyleVersion.value.intValue++
        },
        onCancel = {
            com.swordfish.lemuroid.app.flint.FlintPrefs.setPadOpacity(ctx, before)
            PadStyleVersion.value.intValue++
        },
    ) {
        com.swordfish.lemuroid.app.flint.FlintPrefs.setPadOpacity(ctx, it)
        PadStyleVersion.value.intValue++
        changed()
    }
}

/** How much larger than the drawn button its touch area is. */
private const val TOUCH_AREA = 1.15f

object PadStyleVersion {
    val value = androidx.compose.runtime.mutableIntStateOf(0)
}

/**
 * Whether the on-screen controller shows: Show always, Hide never, Auto only while no controller is connected.
 * Read again every time the game comes back (after the pause menu), and when a controller connects or leaves.
 */
@Composable
fun rememberPadVisible(): Boolean {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf(com.swordfish.lemuroid.app.flint.FlintPrefs.touchMode(ctx)) }
    var pads by remember { mutableStateOf(hasGamepad()) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs =
            androidx.lifecycle.LifecycleEventObserver { _, e ->
                if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    mode = com.swordfish.lemuroid.app.flint.FlintPrefs.touchMode(ctx)
                    pads = hasGamepad()
                }
            }
        owner.lifecycle.addObserver(obs)
        val im = ctx.getSystemService(android.hardware.input.InputManager::class.java)
        val listener =
            object : android.hardware.input.InputManager.InputDeviceListener {
                override fun onInputDeviceAdded(id: Int) {
                    pads = hasGamepad()
                }

                override fun onInputDeviceRemoved(id: Int) {
                    pads = hasGamepad()
                }

                override fun onInputDeviceChanged(id: Int) {
                    pads = hasGamepad()
                }
            }
        im?.registerInputDeviceListener(listener, null)
        onDispose {
            owner.lifecycle.removeObserver(obs)
            im?.unregisterInputDeviceListener(listener)
        }
    }
    return when (mode) {
        "always" -> true
        "never" -> false
        else -> !pads
    }
}

private fun hasGamepad(): Boolean =
    android.view.InputDevice.getDeviceIds().any { id ->
        val d = android.view.InputDevice.getDevice(id) ?: return@any false
        val s = d.sources
        !d.isVirtual && ((s and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD ||
            (s and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK)
    }

/** The note after loading a save slot: Select (or a tap) goes back to where the game was. */
@Composable
fun UndoNote(
    text: String,
    onUndo: () -> Unit,
) {
    val p = LocalPal.current
    Row(
        Modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).fireSolid(LocalFire.current, RoundedCornerShape(26.dp))
            .pointerInput(text) { detectTapGestures { onUndo() } }
            .padding(start = 20.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // it only stands here after a save or a load that worked
        com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot(true, LocalFire.current)
        Label(text, size = FireType.BODY)
        if (com.swordfish.lemuroid.app.flint.controllerInUse(LocalContext.current)) HintItem("Select", "Undo") else Label("Tap to undo", size = FireType.HINT, color = p.sub)
    }
}

/** Fade when not touched (the board "Pause menu Controls page"): Off, or after 3, 5 or 10 seconds; a touch brings them back. */
@Composable
fun FadeRow(changed: () -> Unit) {
    readsSettings()
    val ctx = LocalContext.current
    val picker = LocalPicker.current
    val secs = listOf(0, 3, 5, 10)
    val names = listOf("Off", "After 3 seconds", "After 5 seconds", "After 10 seconds")
    val cur = secs.indexOf(com.swordfish.lemuroid.app.flint.FlintPrefs.padFade(ctx)).coerceAtLeast(0)
    SettingRow("Fade when not touched", "The touch controls fade out when not used; a touch brings them back", names[cur], line = "A touch brings them back", opens = true) {
        picker?.invoke(
            com.swordfish.lemuroid.app.flint.Dlg.Pick("Fade when not touched", names, cur) { i ->
                com.swordfish.lemuroid.app.flint.FlintPrefs.setPadFade(ctx, secs[i])
                PadStyleVersion.value.intValue++
                changed()
            },
        )
    }
}

/** Game buttons in Settings: which of the controller's buttons is the game's A, in every game. */
@Composable
fun GameButtonsRow(changed: () -> Unit) {
    readsSettings()
    val ctx = LocalContext.current
    val picker = LocalPicker.current
    val gb = com.swordfish.lemuroid.app.flint.GameButtons
    val layouts = com.swordfish.lemuroid.app.flint.GameButtons.Layout.values().toList()
    val layout = gb.layout(ctx)
    SettingRow("Game buttons", "Which button is the game's A, in every game", layout.title, line = "Which one is the game's A", opens = true) {
        picker?.invoke(
            com.swordfish.lemuroid.app.flint.Dlg.Pick("Game buttons", layouts.map { it.title }, layouts.indexOf(layout), subs = layouts.map { it.sub }) { i ->
                gb.setLayout(ctx, layouts[i])
                changed()
            },
        )
    }
}
