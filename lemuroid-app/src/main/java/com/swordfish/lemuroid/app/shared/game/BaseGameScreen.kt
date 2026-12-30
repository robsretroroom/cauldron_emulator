package com.swordfish.lemuroid.app.shared.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelRetroGameView

@Composable
fun BaseGameScreen(
    viewModel: BaseGameScreenViewModel,
    title: String = "",
    gameScreen: @Composable (BaseGameScreenViewModel) -> Unit,
) {
    val gameState =
        viewModel.getGameState()
            .collectAsState(GameViewModelRetroGameView.GameState.Uninitialized)
            .value

    val isGameReady =
        gameState is GameViewModelRetroGameView.GameState.Loaded ||
            gameState is GameViewModelRetroGameView.GameState.Ready

    val ctx = androidx.compose.ui.platform.LocalContext.current
    // a game started from Roost: the lockscreen's card, which fades away over the game once it shows
    val roost = androidx.compose.runtime.remember { com.swordfish.lemuroid.app.flint.RoostStart.last(ctx) }
    if (isGameReady) {
        gameScreen(viewModel)
    }
    if (isGameReady && roost == null) return
    run {
        // Cauldron: the same Starting screen as when Hearth hands a game over, with a bar while the core and game load
        val message = if (gameState is GameViewModelRetroGameView.GameState.Loading) gameState.message.ifBlank { null } else null
        // started by Hearth: keep the title Hearth showed, so the words don't change between the two screens
        val shown =
            androidx.compose.runtime.remember {
                if (com.swordfish.lemuroid.app.flint.FlintPrefs.fromHearth(ctx)) {
                    com.swordfish.lemuroid.app.flint.FlintPrefs.p(ctx).getString("cauldron_hearth_title", null)?.ifBlank { null } ?: title
                } else {
                    title
                }
            }
        com.swordfish.lemuroid.app.flint.ui.FlintTheme(hearth = true) {
            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire {
                if (roost == null) {
                    com.swordfish.lemuroid.app.flint.ui.HearthScale { com.swordfish.lemuroid.app.flint.ui.StartingScreen(shown, message, fromHearth = false, showBar = true) }
                } else {
                    com.swordfish.lemuroid.app.flint.ui.FadeOverGame(
                        isGameReady,
                        { viewModel.retroGameView.waitGLEvent<com.swordfish.libretrodroid.GLRetroView.GLRetroEvents.FrameRendered>() },
                    ) { com.swordfish.lemuroid.app.flint.ui.HearthScale { com.swordfish.lemuroid.app.flint.ui.RoostStartingScreen(roost, shown, message) } }
                }
            }
        }
    }
}
