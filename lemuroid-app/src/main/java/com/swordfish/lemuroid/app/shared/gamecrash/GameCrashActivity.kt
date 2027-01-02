package com.swordfish.lemuroid.app.shared.gamecrash

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.flint.KeyRouter
import com.swordfish.lemuroid.app.flint.Sounds
import com.swordfish.lemuroid.app.flint.ui.BtnKind
import com.swordfish.lemuroid.app.flint.ui.FlintTheme
import com.swordfish.lemuroid.app.flint.ui.HButton
import com.swordfish.lemuroid.app.flint.ui.HearthScale
import com.swordfish.lemuroid.app.flint.ui.HintBar
import com.swordfish.lemuroid.app.flint.ui.LocalBack
import com.swordfish.lemuroid.app.flint.ui.StatusBar
import com.swordfish.lemuroid.app.flint.ui.firelight.FireApp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBackdrop
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBrand
import com.swordfish.lemuroid.app.flint.ui.firelight.FireDimMark
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHeader
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMessage
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireStateScreen
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire
import com.swordfish.lemuroid.app.flint.ui.sidePad
import kotlinx.coroutines.delay

/**
 * When a game stops on its own, as the board "Crash screen": Cauldron's header, the pot faint, "The game stopped" in the
 * serif, which core stopped with which game and that the saves are safe, then Back to library (with the focus) and Copy details. B goes back to the library.
 */
class GameCrashActivity : ComponentActivity() {
    private val keyRouter by lazy {
        KeyRouter(this) {
            Sounds.back()
            finish()
        }
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean = keyRouter.handle(event) { super.dispatchKeyEvent(it) } ?: super.dispatchKeyEvent(event)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sounds.forRunningGame(applicationContext)
        Sounds.init(applicationContext)
        val details = intent.getStringExtra(EXTRA_DETAILS) ?: "The game stopped"
        val game = intent.getStringExtra(EXTRA_GAME)
        val core = intent.getStringExtra(EXTRA_CORE)
        val why = plainReason(details)
        setContent {
            FlintTheme {
                ProvideFire {
                    CompositionLocalProvider(LocalBack provides { finish() }) {
                        CrashScreen(game, core, why, onBack = { finish() }, onCopy = { copy(details, game, core) })
                    }
                }
            }
        }
    }

    /** What the player can do something about has a sentence of its own on the page; everything else only says which core stopped. */
    private fun plainReason(details: String): String? {
        val bios = getString(R.string.game_loader_error_missing_bios, "\u0000").substringBefore('\u0000')
        val files = if (details.startsWith(bios)) details.removePrefix(bios).trim() else ""
        return when {
            files.isNotEmpty() -> "It needs BIOS files that are missing. Copy them into Roms/bios: $files"
            details == getString(R.string.game_loader_error_gl_incompatible) -> "Its core needs graphics that this device doesn't have."
            details == getString(R.string.game_loader_error_unsupported_architecture) -> "Its core does not run on this device."
            details == getString(R.string.game_loader_error_load_game) -> "Its file could not be opened. Look for new games, then try again."
            details == getString(R.string.game_loader_error_save) -> "Its auto save could not be opened. Try Start fresh in the game's menu."
            else -> null
        }
    }

    private fun copy(
        details: String,
        game: String?,
        core: String?,
    ) {
        val text =
            listOfNotNull(
                "Cauldron " + com.swordfish.lemuroid.app.flint.Updates.NAMED_VERSION,
                game?.let { "Game: $it" },
                core?.let { "Core: $it" },
                details,
            ).joinToString("\n")
        runCatching {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Cauldron", text))
        }
    }

    companion object {
        private const val EXTRA_DETAILS = "EXTRA_MESSAGE"
        private const val EXTRA_GAME = "EXTRA_GAME_TITLE"
        private const val EXTRA_CORE = "EXTRA_CORE_NAME"

        fun launch(
            activity: Activity,
            details: String,
            game: String?,
            core: String?,
        ) {
            activity.startActivity(
                Intent(activity, GameCrashActivity::class.java).apply {
                    putExtra(EXTRA_DETAILS, details)
                    putExtra(EXTRA_GAME, game)
                    putExtra(EXTRA_CORE, core)
                },
            )
        }
    }
}

/** The crash screen itself; also drawn by the picture test. What went wrong is only in what "Copy details" copies. */
@Composable
fun CrashScreen(
    game: String?,
    core: String?,
    /** A plain sentence about what can be done, in place of the general one. */
    why: String? = null,
    onBack: () -> Unit,
    onCopy: () -> Unit,
) {
    val f = LocalFire.current
    val first = remember { FocusRequester() }
    var had by remember { mutableStateOf(false) }
    // asked again and again (for about four seconds) until the button really has it: right after a crash the page is often not ready yet
    LaunchedEffect(Unit) {
        var tries = 0
        while (!had && tries++ < 30) {
            delay(if (tries < 8) 80 else 200)
            if (had) break
            Sounds.quiet()
            runCatching { first.requestFocus() }
        }
    }
    var copied by remember { mutableIntStateOf(0) }
    LaunchedEffect(copied) {
        if (copied > 0) {
            delay(3000)
            copied = 0
        }
    }
    val what =
        when {
            core != null && game != null -> "The $core core could not go on with $game"
            game != null -> "$game could not go on"
            else -> "The game could not go on"
        }
    Box(Modifier.fillMaxSize()) {
        FireBackdrop(f)
        HearthScale {
            Column(Modifier.fillMaxSize()) {
                val upright = com.swordfish.lemuroid.app.flint.ui.upright()
                if (upright) com.swordfish.lemuroid.app.flint.ui.StatusStrip()
                FireHeader(side = sidePad(), right = { if (!upright) StatusBar() }) { FireBrand(FireApp.Cauldron, "Cauldron", f) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    FireStateScreen(
                        "The game stopped",
                        why ?: "$what, but your saves are safe.",
                        f,
                        mark = { if (com.swordfish.lemuroid.app.flint.ui.LocalScreenSize.current.height > 400.dp) FireDimMark(FireApp.Cauldron, f) },
                    ) {
                        HButton(onBack, Modifier.onFocusChanged { if (it.hasFocus) had = true }, label = "Back to library", focusRequester = first, kind = BtnKind.Page, size = 44.dp, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
                        HButton({
                            onCopy()
                            copied++
                        }, label = "Copy details", size = 44.dp)
                    }
                    if (copied > 0) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = FireSpec.EDGE)) { FireMessage("Details copied", f, ok = true) }
                }
                HintBar(listOf("A" to "Select", "B" to "Back to library"))
            }
        }
    }
}
