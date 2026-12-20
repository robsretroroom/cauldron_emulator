package com.swordfish.lemuroid.app.flint

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.swordfish.libretrodroid.GLRetroView
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

/**
 * Counts the frames the game draws each second, for the frame rate display and the speed warning. It lives in the game's
 * process, which the pause menu shares, so the menu reads it directly. One game at a time.
 */
object SpeedWatch {
    /** Frames drawn in the last full second while the game ran. */
    var fps by mutableIntStateOf(0)
        private set

    /** The frame rate display in a corner of the game (pause menu, Quick). */
    var showFps by mutableStateOf(false)

    /** The game kept running clearly below its speed. The pause menu then suggests a faster core. */
    var slow by mutableStateOf(false)
        private set

    private const val WARMUP = 15 // seconds of loading and intros that don't count
    private const val WINDOW = 20 // seconds looked at
    private const val NEEDED = 15 // of those, this many slow ones make the game slow

    /** Runs while the game screen is shown. Seconds without any frame (paused, menu open) are skipped. */
    suspend fun watch(
        ctx: Context,
        view: GLRetroView,
        normalSpeed: () -> Boolean,
    ) = coroutineScope {
        showFps = FlintPrefs.showFps(ctx)
        slow = false
        fps = 0
        val frames = AtomicInteger(0)
        var counted = 0
        var peak = 0
        val recent = ArrayDeque<Boolean>()
        launch { view.getGLRetroEvents().filterIsInstance<GLRetroView.GLRetroEvents.FrameRendered>().collect { frames.incrementAndGet() } }
        while (true) {
            delay(1000)
            val n = frames.getAndSet(0)
            if (n == 0) continue
            fps = n
            // fast forward draws as many frames as usual while the core runs several each, so those seconds say nothing
            if (!normalSpeed()) continue
            counted++
            peak = maxOf(peak, n)
            if (counted <= WARMUP || slow) continue
            // games run at 60 or 50 frames a second; the best second so far tells which
            val target = if (peak >= 55) 60 else 50
            recent.addLast(n < target * 0.9)
            if (recent.size > WINDOW) recent.removeFirst()
            if (recent.size == WINDOW && recent.count { it } >= NEEDED) slow = true
        }
    }
}
