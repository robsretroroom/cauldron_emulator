package com.swordfish.lemuroid.app.flint.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMode
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire

/** The style of Android's start screen for a theme (material-themes.xml). */
fun startScreenStyle(mode: FireMode): Int =
    when (mode) {
        FireMode.Light -> R.style.CauldronStart_Light
        FireMode.Amoled -> R.style.CauldronStart_Amoled
        FireMode.Dark -> R.style.CauldronStart
    }

/**
 * Android's start screen in the theme Cauldron shows right now (its own, or Hearth's while Match Hearth is on). Android
 * keeps it for the next start, so it is told again each time the theme changes.
 */
@Composable
fun StartScreenFollowsTheme() {
    val activity = LocalContext.current as? Activity ?: return
    val style = startScreenStyle(LocalFire.current.mode)
    LaunchedEffect(style) {
        // what lies behind the first frame of this start, too
        runCatching { activity.window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(activity.getColor(startScreenColor(style)))) }
        // some devices' Android answers this with an error; the start screen then stays as it was
        runCatching { activity.splashScreen.setSplashScreenTheme(style) }
    }
}

private fun startScreenColor(style: Int): Int =
    when (style) {
        R.style.CauldronStart_Light -> R.color.cauldron_start_light
        R.style.CauldronStart_Amoled -> R.color.cauldron_start_amoled
        else -> R.color.cauldron_start_dark
    }
