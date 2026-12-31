package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLoadingLine
import com.swordfish.lemuroid.app.flint.ui.firelight.FireScrim
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSound
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid

/** Where the question about a game that is still open stands (Cauldron's first screen, board "Game still running"). */
sealed class StillRunning {
    abstract val title: String

    data class Ask(override val title: String) : StillRunning()

    data class Saving(override val title: String) : StillRunning()

    data class Failed(override val title: String) : StillRunning()
}

/**
 * A game is still open and Hearth starts another: the kit's dialog over the dimmed screen. Cauldron's screen is
 * see-through here, so what is dimmed is what lies behind it: the paused game (started from Hearth, same task), or
 * Hearth's Starting picture (the game was started in the library, another task). Cancel has the focus.
 */
@Composable
fun StillRunningScreen(
    state: StillRunning,
    newTitle: String,
    onStart: () -> Unit,
    onBack: () -> Unit,
) {
    val f = LocalFire.current
    val old = state.title.ifBlank { "Your game" }
    val hints =
        when (state) {
            is StillRunning.Ask -> listOf("A" to "Select", "B" to "Cancel")
            is StillRunning.Failed -> listOf("A" to "OK")
            is StillRunning.Saving -> emptyList()
        }
    // over the library its bar shows them; from Hearth there is no bar, so they stand on the dimmed layer
    val alone = LocalWindowHints.current == null
    WindowHints(hints)
    val back = { com.swordfish.lemuroid.app.flint.Sounds.tap(FireSound.Back) { onBack() } }
    Box(Modifier.fillMaxSize()) {
        // the dimmed layer takes no taps of its own: the question is answered with a button, not by tapping beside it
        FireScrim(f, Modifier.padding(bottom = windowBar()).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {})
        Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .padding(FireSpec.EDGE)
                    .widthIn(max = FireDialogSpec.MAX_WIDTH)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(FireSpec.CARD_RADIUS))
                    .fireSolid(f, RoundedCornerShape(FireSpec.CARD_RADIUS))
                    .holdFocus(state::class)
                    .focusGroup()
                    .padding(FireDialogSpec.PADDING),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (state) {
                    is StillRunning.Ask -> {
                        val fr = rememberAutoFocus(state)
                        WindowPart { DialogTitle("$old is still running", "Save and close it, and start $newTitle?") }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Spacer(Modifier.weight(1f))
                            HButton(onBack, label = "Cancel", kind = BtnKind.Quiet, focusRequester = fr, sound = FireSound.Back)
                            HButton(onStart, label = "Start", kind = BtnKind.Primary)
                        }
                    }
                    is StillRunning.Saving -> {
                        // Cauldron doesn't know how far the save is: the kit's line with the moving light, no made-up fill
                        DialogTitle("Saving $old…", "$newTitle starts as soon as the save is done.")
                        FireLoadingLine(f, Modifier.padding(top = 8.dp))
                    }
                    is StillRunning.Failed -> {
                        val fr = rememberAutoFocus(state)
                        WindowPart { DialogTitle("$old couldn’t be saved", "It stays open as it was, nothing is lost. $newTitle wasn’t started.") }
                        Row {
                            Spacer(Modifier.weight(1f))
                            HButton(onBack, label = "OK", kind = BtnKind.Quiet, focusRequester = fr, sound = FireSound.Back)
                        }
                    }
                }
            }
        }
        if (alone && hints.isNotEmpty()) {
            androidx.compose.runtime.CompositionLocalProvider(LocalBack provides back) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) { HintBar(hints) }
            }
        }
    }
}

/**
 * The same window in Cauldron's library: another game is started there while one is open. Drawn over the library (see
 * [LibrarySwitchHost]); Cancel, B and OK leave the library as it was and the open game open.
 */
object LibrarySwitch {
    val state = androidx.compose.runtime.mutableStateOf<StillRunning?>(null)
    internal var newTitle = ""
    private var startNew: (() -> Unit)? = null

    fun ask(
        openTitle: String,
        title: String,
        start: () -> Unit,
    ) {
        newTitle = title
        startNew = start
        state.value = StillRunning.Ask(openTitle)
    }

    fun cancel() {
        if (state.value is StillRunning.Saving) return
        state.value = null
        startNew = null
    }

    /** Start: save the open game, close it once the save is written and it has closed, then start the new one. */
    internal suspend fun start(ctx: android.content.Context) {
        val q = state.value as? StillRunning.Ask ?: return
        state.value = StillRunning.Saving(q.title)
        if (com.swordfish.lemuroid.app.flint.SwitchGame.saveAndClose(ctx)) {
            state.value = null
            val go = startNew
            startNew = null
            go?.invoke()
        } else {
            state.value = StillRunning.Failed(q.title)
        }
    }
}

@Composable
fun LibrarySwitchHost() {
    val q = LibrarySwitch.state.value ?: return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    InWindow { StillRunningScreen(q, LibrarySwitch.newTitle, onStart = { scope.launch { LibrarySwitch.start(ctx.applicationContext) } }, onBack = { LibrarySwitch.cancel() }) }
}
