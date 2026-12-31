package com.swordfish.lemuroid.app.shared.gamecrash

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.ui.firelight.fireListFade
import com.swordfish.lemuroid.app.flint.KeyRouter
import com.swordfish.lemuroid.app.flint.Sounds
import com.swordfish.lemuroid.app.flint.ui.BtnKind
import com.swordfish.lemuroid.app.flint.ui.CauldronMark
import com.swordfish.lemuroid.app.flint.ui.FlintTheme
import com.swordfish.lemuroid.app.flint.ui.HButton
import com.swordfish.lemuroid.app.flint.ui.HearthScale
import com.swordfish.lemuroid.app.flint.ui.HintBar
import com.swordfish.lemuroid.app.flint.ui.LocalBack
import com.swordfish.lemuroid.app.flint.ui.StatusBar
import com.swordfish.lemuroid.app.flint.ui.firelight.FireApp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBackdrop
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMark
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.fireText
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import com.swordfish.lemuroid.app.flint.ui.rememberAutoFocus
import com.swordfish.lemuroid.app.flint.ui.sidePad

/**
 * When a game stops on its own, as the board "Crash screen": Cauldron's header, the pot faint, "The game stopped" in the
 * serif, which core stopped with which game and that the saves are safe, what went wrong in a small box, then Back to
 * library (with the focus) and Copy the details. B goes back to the library.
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
        setContent {
            FlintTheme {
                ProvideFire {
                    CompositionLocalProvider(LocalBack provides { finish() }) {
                        CrashScreen(game, core, details, onBack = { finish() }, onCopy = { copy(details, game, core) })
                    }
                }
            }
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
            android.widget.Toast.makeText(this, "Copied", android.widget.Toast.LENGTH_SHORT).show()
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

/** The crash screen itself; also drawn by the picture test. */
@Composable
fun CrashScreen(
    game: String?,
    core: String?,
    details: String,
    onBack: () -> Unit,
    onCopy: () -> Unit,
) {
    val f = LocalFire.current
    val first = rememberAutoFocus()
    val what =
        when {
            core != null && game != null -> "The $core core could not go on with $game."
            game != null -> "$game could not go on."
            else -> "The game could not go on."
        }
    Box(Modifier.fillMaxSize()) {
        FireBackdrop(f)
        HearthScale {
            Column(Modifier.fillMaxSize()) {
                val upright = com.swordfish.lemuroid.app.flint.ui.upright()
                if (upright) com.swordfish.lemuroid.app.flint.ui.StatusStrip()
                // Cauldron's header: the mark, the name in the serif, the clock and the battery
                Row(Modifier.fillMaxWidth().height(if (upright) 56.dp else 64.dp).padding(start = sidePad(), end = sidePad(), top = if (upright) 0.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FireMark(FireApp.Cauldron, f, 30.dp, label = null)
                    Spacer(Modifier.width(12.dp))
                    BasicText("Cauldron", Modifier.weight(1f), style = fireTitle(26.sp, f.text), maxLines = 1)
                    if (!upright) StatusBar()
                }
                val at = rememberScrollState()
                Column(
                    Modifier.weight(1f).fillMaxWidth().fireListFade(at).verticalScroll(at).padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CauldronMark(56.dp, Modifier.alpha(0.35f))
                    BasicText("The game stopped", style = fireTitle(30.sp, f.text).copy(textAlign = TextAlign.Center))
                    BasicText(
                        "$what Your saves are safe; the auto save is from when you last left the game.",
                        Modifier.widthIn(max = 520.dp),
                        style = fireText(15.sp, f.sub).copy(textAlign = TextAlign.Center, lineHeight = 22.sp),
                    )
                    // what went wrong, as it was reported, in a small solid box
                    Box(Modifier.padding(top = 4.dp).widthIn(max = 520.dp).fillMaxWidth().fireSolid(f, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                        BasicText(details, style = fireText(12.sp, f.sub).copy(fontFamily = FontFamily.Monospace, lineHeight = 18.sp), maxLines = 6)
                    }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HButton(onBack, label = "Back to library", focusRequester = first, kind = BtnKind.Normal)
                        HButton(onCopy, label = "Copy the details")
                    }
                }
                HintBar(listOf("A" to "Select", "B" to "Back to library"))
            }
        }
    }
}
