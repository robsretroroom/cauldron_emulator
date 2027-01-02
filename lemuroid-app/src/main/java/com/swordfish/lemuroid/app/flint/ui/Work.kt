package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.GameStarting
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLoadingLine
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSound
import com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkNow
import com.swordfish.lemuroid.app.flint.ui.firelight.LocalFireWork
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.fireDownloadPercent
import kotlinx.coroutines.delay

/**
 * What goes on behind the screen. [words] and [longest] are for the small sign in the header; [title] and [text] for the window behind it.
 * [stop] only where it can really be stopped.
 */
internal class Running(
    val words: String,
    val share: Float?,
    val longest: String,
    val title: String,
    val text: String,
    val stop: (() -> Unit)? = null,
)

/** What runs right now, for the window behind the sign, also while no sign is drawn. */
internal val LocalRunning = compositionLocalOf<Running?> { null }

private fun downloading(
    share: Float?,
    title: String,
): Running {
    val percent = fireDownloadPercent(share)
    val words = if (percent.isEmpty()) "Downloading" else "Downloading $percent"
    return Running(words, share, if (percent.isEmpty()) words else "Downloading 100%", title, words)
}

/** One sign at a time: first what was asked for, then the search for new games. */
internal fun running(
    st: FlintState,
    scanning: Boolean,
): Running? {
    val search = st.activity
    if (search != null) {
        // "Artwork and details 48 of 112": the sign has the first word, the window all of them
        val m = Regex("^(.+) (\\d+) of (\\d+)$").find(search) ?: return Running(search, null, search, search, "", st::stopScrape)
        val (what, at, all) = m.destructured
        val word = what.substringBefore(" and ")
        val share = (at.toFloatOrNull() ?: 0f) / (all.toFloatOrNull() ?: 1f).coerceAtLeast(1f)
        return Running("$word $at of $all", share, "$word $all of $all", what, "$at of $all games", st::stopScrape)
    }
    if (st.updatingCores) return Running("Updating cores", null, "Updating cores", "Updating cores", "The newest build of every core you have.")
    val core = st.coreLoading
    // while its own row is on the page, that one shows it
    if (core != null && !st.coreRowSeen) return downloading(st.coreShare, core.coreDisplayName)
    if (st.updating && !st.updateSeen) return downloading(st.updateProgress, "Cauldron " + st.update?.version.orEmpty())
    if (scanning) return Running("Looking for new games", null, "Looking for new games", "Looking for new games", "They show up in the library by themselves.")
    return null
}

/**
 * Around all of Cauldron's screens: names the running work once, and every header shows the kit's sign for it. Not in the setup, not while a
 * game starts or the window behind it is open, and not for work that is over within 0.3 seconds.
 */
@Composable
internal fun WithRunningWork(
    st: FlintState,
    scanning: Boolean,
    content: @Composable () -> Unit,
) {
    val now = running(st, scanning)
    var lasts by remember { mutableStateOf(false) }
    LaunchedEffect(now != null) {
        if (now != null) delay(300)
        lasts = now != null
    }
    val hidden = !lasts || st.current == Screen.Setup || st.dialog == Dlg.Work || GameStarting.seen.value && GameStarting.active
    val sign =
        if (now == null || hidden) {
            null
        } else {
            FireWorkNow(now.words, LocalFire.current, now.share, now.longest, LocalFireAnimate.current) { st.dialog = Dlg.Work }
        }
    CompositionLocalProvider(LocalRunning provides now, LocalFireWork provides sign, content = content)
}

/** The window behind the sign. It closes by itself when the work is done. */
@Composable
internal fun ColumnScope.WorkDialog(st: FlintState) {
    val now = LocalRunning.current
    // what it was last, for the moment in which it closes
    val last = remember { arrayOf(now) }
    if (now != null) last[0] = now
    LaunchedEffect(now == null) { if (now == null && st.dialog == Dlg.Work) st.dialog = null }
    val w = last[0] ?: return
    val fr = rememberAutoFocus()
    WindowPart {
        DialogTitle(w.title, w.text.ifEmpty { null })
        FireLoadingLine(LocalFire.current, Modifier.padding(vertical = 4.dp), progress = w.share, animate = LocalFireAnimate.current)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
        HButton({ st.dialog = null }, label = "Close", kind = BtnKind.Quiet, focusRequester = fr, sound = FireSound.Back)
        if (w.stop != null) {
            HButton({
                st.dialog = null
                w.stop.invoke()
            }, label = "Stop", kind = BtnKind.Quiet)
        }
    }
}
