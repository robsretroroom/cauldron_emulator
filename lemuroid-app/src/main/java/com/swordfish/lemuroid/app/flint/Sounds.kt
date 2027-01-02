package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSound
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSounds
import java.io.File

/**
 * Cauldron's menu sounds: the nine Firelight sounds of the kit (FireSounds), made in code and played on the media volume.
 * A goes up ([select]), B goes down ([back]); a favourite has its own; the app's own messages [notify]; a game started from
 * Cauldron's own library [launch]; Cauldron's part of Hearth's handover [answer]. The focus that jumps along when a screen,
 * menu or dialog appears is silent ([quiet]); only focus the player moves makes [move].
 */
object Sounds {
    private val main = Handler(Looper.getMainLooper())
    private var quietUntil = 0L
    private var lastEdge = 0L

    /** Goes up with every sound asked for, also one that stayed silent: a press after which it is the same led nowhere. */
    @Volatile var count = 0
        private set

    /** Sounds really played (not focus ticks): a press whose action played one makes no second sound. */
    @Volatile var played = 0
        private set

    /**
     * Hearth's "Sound volume" from its theme provider: 0 to 100, -1 when Hearth answers without the column (an older
     * Hearth), null when Hearth didn't answer. Set by HearthTheme.
     */
    @Volatile var hearthVolume: Int? = null

    /**
     * Hearth started the game on screen: its sounds (the answer to Hearth's launch, the pause menu) are as loud as Hearth's,
     * also with Match Hearth off. [handedVolume] is the "hearthVolume" Hearth sent along, 0 to 100 and 0 for silence, null
     * from an older Hearth: then the volume its theme provider says.
     */
    @Volatile private var hearthsGame = false

    @Volatile private var handedVolume: Int? = null

    /** On the screen Hearth starts a game through, before [init]: [sent] is what Hearth sent along as "hearthVolume". */
    fun forHearthsGame(sent: Int?) {
        hearthsGame = true
        handedVolume = sent
    }

    /** In the game's own part and after a crash, before [init]: as the start of the game on screen was ([FlintPrefs]). */
    fun forRunningGame(ctx: Context) {
        hearthsGame = FlintPrefs.fromHearth(ctx)
        handedVolume = if (hearthsGame) FlintPrefs.handedVolume(ctx) else null
    }

    /** In Cauldron's own library and for games started there: the usual volume. */
    fun forLibrary() {
        hearthsGame = false
        handedVolume = null
    }

    /** A text field has the focus: there left and right move the cursor, which is no end of a list. */
    @Volatile var typing = false

    fun init(ctx: Context) {
        FireSounds.init(ctx.applicationContext)
        reload(ctx)
        // the sound packs from before Firelight
        val old = listOf("sounds", "sounds2").map { File(ctx.cacheDir, it) }
        Thread { old.forEach { runCatching { it.deleteRecursively() } } }.apply { isDaemon = true }.start()
    }

    /**
     * As Hearth's: what a press asked for while it is dealt with ([tap]). The kit has one sound for several things, but how
     * much they say differs: a window that opens says more than the A that opened it, a closing window less than Save.
     */
    private class Ask(val sound: FireSound, val weight: Int, val quietMs: Long)

    private var asked: ArrayList<Ask>? = null

    /** When the last press was dealt with. */
    private var pressedAt = -PRESS

    /** A press is being dealt with, or was only just: what is said now is its answer, and it has made its own sound. */
    fun rightAfterPress() = asked != null || android.os.SystemClock.elapsedRealtime() - pressedAt < PRESS

    /** Only for the tests: what is really heard. */
    @Volatile var heard: ((FireSound) -> Unit)? = null

    // what says most wins; of two that say the same much, the one asked for last (Hearth's numbers)
    private const val CLOSED = 2

    /** So long an answer counts as the press's own. */
    private const val PRESS = 400L
    private const val OPENED = 4
    private const val SWITCHED = 5
    private const val FAILED = 6
    private const val NEWS = 7

    private fun weight(s: FireSound): Int =
        when (s) {
            FireSound.Move, FireSound.Edge -> 0
            FireSound.Select, FireSound.Back -> 1
            FireSound.Notify -> 3
            FireSound.Tab -> 5
            else -> 6
        }

    /** Plays [s]; afterwards the focus stays silent for [quietMs], so the focus that jumps along with it makes no tick. */
    fun play(
        s: FireSound,
        quietMs: Long = 250,
    ) = play(Ask(s, weight(s), quietMs))

    private fun play(a: Ask) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            main.post { play(a) }
            return
        }
        count++
        played++
        val now = System.currentTimeMillis()
        quietUntil = maxOf(quietUntil, now + a.quietMs)
        val list = asked
        if (list != null) {
            list += a
            return
        }
        heard?.invoke(a.sound)
        FireSounds.play(a.sound)
    }

    /**
     * One press, one sound, as Hearth's Sounds.tap: runs what the press does and collects every sound it asks for (a window
     * that opens or closes, a switch, a message); only what says most is heard, else [or]. A goes up also when it closes a
     * window (Save, Apply, an entry that opens a page); only what cancels or removes asks for Back itself.
     */
    fun <T> tap(
        or: FireSound?,
        act: () -> T,
    ): T {
        val outer = asked
        val mine = ArrayList<Ask>()
        asked = mine
        try {
            return act()
        } finally {
            if (outer == null) pressedAt = android.os.SystemClock.elapsedRealtime()
            asked = outer
            var best: Ask? = null
            for (a in mine) if (best == null || a.weight >= best.weight) best = a
            if (or == FireSound.Select && best?.weight == CLOSED) best = mine.lastOrNull { it.weight == 1 } ?: Ask(FireSound.Select, 1, 250)
            val own = best?.takeIf { it.weight > 0 }
            when {
                own != null -> play(own)
                or != null -> play(or)
                best != null -> play(best)
            }
        }
    }

    /** A menu or a dialog opens (however it was asked for: a row, a button, a hint, a key). */
    fun opened() = play(Ask(FireSound.Select, OPENED, 250))

    /** It closes again. Inside an A press the A's Select is heard instead. */
    fun closed() = play(Ask(FireSound.Back, CLOSED, 250))

    /** A switch, on or off. */
    fun switched() = play(Ask(FireSound.Select, SWITCHED, 250))

    /** Something did not work. */
    fun failed() = play(Ask(FireSound.Notify, FAILED, 0))

    /** One step of a value, or of a button moved in the layout editor: [moved] false at its end. */
    fun step(moved: Boolean) = if (moved) play(FireSound.Move, 0) else edge()

    /** The focus moved: the smallest tick. Silent right after a press, a page or a dialog that moved the focus by itself. */
    fun move() {
        count++
        if (System.currentTimeMillis() < quietUntil) return
        FireSounds.play(FireSound.Move)
        tick?.invoke()
    }

    /** "Vibration": the short tick with every move of the focus, null while it is off. Only menus move a focus, so a game never gets one. */
    @Volatile var tick: (() -> Unit)? = null

    /** The focus couldn't go further: once, also while the direction is held. */
    fun edge() {
        val now = System.currentTimeMillis()
        val again = now - lastEdge < 200
        lastEdge = now
        if (!again) play(FireSound.Edge, 0)
    }

    /** The focus that comes next is not the player's doing (a screen, a menu or a dialog opened). */
    fun quiet(ms: Long = 300) {
        quietUntil = maxOf(quietUntil, System.currentTimeMillis() + ms)
    }

    /** A: open, confirm, also when it closes a window; a switch on or off. */
    fun select() = play(FireSound.Select)

    /** B, Cancel, Close, Back; removing or hiding something. */
    fun back() = play(FireSound.Back)

    /** L1/R1: another tab or page. */
    fun tab() = play(FireSound.Tab)

    /** A game became a favourite. Removing it is [back]. */
    fun favorite(on: Boolean) = if (on) play(FireSound.Favorite) else back()

    /** News: something was found, is finished or didn't work. In place of the sound of a press it comes with, whatever that did. */
    fun message() = play(Ask(FireSound.Notify, NEWS, 0))

    /** A game starts from Cauldron's own library. Never when Hearth started it: then [answer]. */
    fun launch() = play(FireSound.Launch, 600)

    /** Cauldron's part of the handover from Hearth: three soft bubbles as its pot lands. */
    fun answer() = play(FireSound.AnswerCauldron, 0)

    /** Cauldron's short splash each time it opens. */
    fun opening() = play(FireSound.OpenCauldron, 0)

    /** The splash after the setup. */
    fun setupSplash() = play(FireSound.SplashCauldron, 0)

    /** Stops the splash sounds when a splash is skipped. */
    fun stopSplash() {
        FireSounds.stop(FireSound.SplashCauldron)
        FireSounds.stop(FireSound.OpenCauldron)
    }

    /** Sounds on or off from Cauldron's setting, and the volume ([volumeNow]). */
    fun reload(ctx: Context) {
        FireSounds.enabled = FlintPrefs.uiSounds(ctx)
        FireSounds.volume = volumeNow(ctx) / 100f
        tick = if (FlintPrefs.vibration(ctx)) ({ shake(ctx.applicationContext) }) else null
    }

    private fun shake(ctx: Context) {
        runCatching {
            ctx.getSystemService(android.os.VibratorManager::class.java)?.defaultVibrator?.takeIf { it.hasVibrator() }
                ?.vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_TICK))
        }
    }

    /**
     * The volume in use, 0 to 100: Hearth's while Match Hearth is on and Hearth answers, else Cauldron's own. In a game
     * that Hearth started always Hearth's: the one it sent along, else the one it answers with.
     */
    fun volumeNow(ctx: Context): Int =
        when {
            hearthsGame -> handedVolume ?: hearthAnswer()
            FlintPrefs.followHearth(ctx) -> hearthAnswer()
            else -> null
        } ?: FlintPrefs.soundVolume(ctx)

    /** Hearth's "Sound volume", the kit's own one when an older Hearth doesn't send it, null without an answer. */
    private fun hearthAnswer(): Int? = hearthVolume?.let { if (it < 0) (FireSounds.DEFAULT_VOLUME * 100).toInt() else it }

    /** Whether Hearth sets the volume right now (then Cauldron's own slider is not shown). */
    fun hearthSetsVolume(ctx: Context) = FlintPrefs.followHearth(ctx) && hearthVolume != null

    /** While the slider moves: the next sound has this volume, without saving it. The window plays that sound: with each step, or when a finger lets go. */
    fun tryVolume(v: Int) {
        FireSounds.volume = v.coerceIn(0, 100) / 100f
    }
}
