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
    Box(Modifier.fillMaxSize()) {
        // the dimmed layer takes no taps of its own: the question is answered with a button, not by tapping beside it
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {})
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
                        DialogTitle("$old is still running", "Save and close it, and start $newTitle?")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Spacer(Modifier.weight(1f))
                            HButton(onBack, label = "Cancel", focusRequester = fr, sound = FireSound.Back)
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
                        DialogTitle("$old couldn’t be saved", "It stays open as it was, nothing is lost. $newTitle wasn’t started.")
                        Row {
                            Spacer(Modifier.weight(1f))
                            HButton(onBack, label = "OK", focusRequester = fr, sound = FireSound.Back)
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
            when (state) {
                is StillRunning.Ask -> HintBar(listOf("A" to "Select", "B" to "Cancel"))
                is StillRunning.Failed -> HintBar(listOf("A" to "OK"))
                is StillRunning.Saving -> {}
            }
        }
    }
}
