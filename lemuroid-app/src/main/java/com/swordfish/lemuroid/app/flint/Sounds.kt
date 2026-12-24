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

    /** A text field has the focus: there left and right move the cursor, which is no end of a list. */
    @Volatile var typing = false

    fun init(ctx: Context) {
        FireSounds.init(ctx.applicationContext)
        reload(ctx)
        // the sound packs from before Firelight
        val old = listOf("sounds", "sounds2").map { File(ctx.cacheDir, it) }
        Thread { old.forEach { runCatching { it.deleteRecursively() } } }.apply { isDaemon = true }.start()
    }

    /** Plays [s]; afterwards the focus stays silent for [quietMs], so the focus that jumps along with it makes no tick. */
    fun play(
        s: FireSound,
        quietMs: Long = 250,
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            main.post { play(s, quietMs) }
            return
        }
        count++
        played++
        val now = System.currentTimeMillis()
        quietUntil = maxOf(quietUntil, now + quietMs)
        FireSounds.play(s)
    }

    /** The focus moved: the smallest tick. Silent right after a press, a page or a dialog that moved the focus by itself. */
    fun move() {
        count++
        if (System.currentTimeMillis() < quietUntil) return
        FireSounds.play(FireSound.Move)
    }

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

    /** Cauldron's own message, also when something didn't work. */
    /** A message appears (named so, not notify(), which every JVM object already has). */
    fun message() = play(FireSound.Notify, 0)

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

    /** Sounds on or off from Cauldron's setting, and the volume: Hearth's while Hearth answers, else Cauldron's own. */
    fun reload(ctx: Context) {
        FireSounds.enabled = FlintPrefs.uiSounds(ctx)
        FireSounds.volume = volumeNow(ctx) / 100f
    }

    /** The volume in use, 0 to 100. */
    fun volumeNow(ctx: Context): Int =
        when (val h = hearthVolume) {
            null -> FlintPrefs.soundVolume(ctx)
            -1 -> (FireSounds.DEFAULT_VOLUME * 100).toInt()
            else -> h
        }

    /** Whether Hearth sets the volume right now (then Cauldron's own slider is not shown). */
    fun hearthSetsVolume() = hearthVolume != null

    /** While the slider moves: the volume is heard at once, without saving it. */
    fun tryVolume(v: Int) {
        FireSounds.volume = v.coerceIn(0, 100) / 100f
        play(FireSound.Move, 0)
    }
}
