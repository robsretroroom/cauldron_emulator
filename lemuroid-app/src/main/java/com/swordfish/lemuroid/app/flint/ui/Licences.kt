package com.swordfish.lemuroid.app.flint.ui

import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import androidx.compose.foundation.layout.Row
import android.content.Context
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.Dlg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The notices are Markdown: links show as their words. */
private val markdownLink = Regex("""\[([^\]]+)]\([^)]+\)""")

/**
 * The repository's NOTICE.md, the third-party licences and COPYING, which the build copies into the app
 * (see lemuroid-app/build.gradle.kts). [licenceParagraphs] joins their fixed lines, as in Hearth.
 */
private fun loadLicences(ctx: Context): List<String> =
    listOf("NOTICE.md", "Apache-2.0.txt", "MIT.txt", "COPYING").flatMap { name ->
        val raw = ctx.assets.open("licences/$name").bufferedReader().use { it.readText() }
        licenceParagraphs(if (name.endsWith(".md")) raw.replace(markdownLink, "$1").replace("`", "") else raw)
    }

/**
 * Settings, System, Licences: the notices and the whole licence in one popup. The title and Close stay in place while the
 * text between them scrolls, by finger or with the d-pad. Hearth and Ember have the same popup.
 */
@Composable
fun LicencesPopup(onClose: () -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val text by produceState(emptyList<String>()) { value = withContext(Dispatchers.IO) { loadLicences(ctx) } }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 64.dp.toPx() }
    val close = remember { FocusRequester() }
    val body = remember { FocusRequester() }
    // buttons can't hold the focus while the screen is being touched, so the text takes it: the d-pad then still works here
    val touch = LocalInputModeManager.current.inputMode == InputMode.Touch
    LaunchedEffect(touch) {
        delay(80)
        runCatching { (if (touch) body else close).requestFocus() }
    }
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    val card = RoundedCornerShape(com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.CARD_RADIUS)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // the dimmed layer that closes it is a box of its own, behind the card
        com.swordfish.lemuroid.app.flint.ui.firelight.FireScrim(
            f,
            Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
        )
        // overlays stop above the hint bar
        Column(
            Modifier
                .padding(bottom = com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.BAR)
                .padding(if (LocalCompact.current) 12.dp else 24.dp)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .clip(card)
                .fireSolid(f, card)
                .onPreviewKeyEvent { e ->
                    val dir =
                        when (e.key) {
                            Key.DirectionUp -> -1
                            Key.DirectionDown -> 1
                            Key.DirectionLeft, Key.DirectionRight -> 0
                            else -> return@onPreviewKeyEvent false
                        }
                    if (dir != 0 && e.type == KeyEventType.KeyDown) {
                        // one press glides one step; a held button keeps going
                        val held = e.nativeKeyEvent.repeatCount > 0
                        scope.launch { if (held) list.scrollBy(dir * step / 2) else list.animateScrollBy(dir * step, tween(120)) }
                    }
                    true
                }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .holdFocus(Dlg.Licences)
                .focusGroup()
                .padding(if (LocalCompact.current) 18.dp else 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            androidx.compose.foundation.text.BasicText("Licences", style = com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(22.sp, f.text), maxLines = 1)
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().focusRequester(body).focusable(),
                state = list,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(text) { t ->
                    if (t.startsWith("#")) {
                        Label(t.trimStart('#', ' '), size = 16, weight = FontWeight.SemiBold)
                    } else {
                        Text(t, color = p.sub, fontSize = 14.sp)
                    }
                }
            }
            // at the bottom right, as Firelight's dialogs; no main action, so no accent
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                HButton(onClose, label = "Close", focusRequester = close, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
            }
        }
    }
}
