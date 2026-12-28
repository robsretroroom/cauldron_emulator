package com.swordfish.lemuroid.app.flint.ui

import android.app.Activity
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.compositionContext
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import com.swordfish.lemuroid.app.flint.FlintPrefs

/**
 * With animations off everything stands still (the guide): also what Compose moves by itself, such as a list that glides to
 * the row with the focus, jumps to its place. Compose asks this scale before every movement, so the switch counts at once.
 * What follows a finger keeps moving: Compose gives a fling its own scale. Call it before setContent.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun Activity.standStillWithoutAnimations() {
    // the picture tests bring their own clock
    if (android.os.Build.FINGERPRINT == "robolectric") return
    val app = applicationContext
    val scale =
        object : MotionDurationScale {
            override val scaleFactor: Float
                get() =
                    if (!FlintPrefs.moves(app)) {
                        0f
                    } else {
                        runCatching { android.provider.Settings.Global.getFloat(app.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
                    }
        }
    val root = window.decorView
    root.compositionContext = root.createLifecycleAwareWindowRecomposer(scale, (this as androidx.lifecycle.LifecycleOwner).lifecycle)
}
