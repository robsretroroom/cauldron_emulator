package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Meta
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor

@Composable
fun FlintApp(st: FlintState) {
    FlintTheme { ProvideFire {
        StartScreenFollowsTheme()
        val p = LocalPal.current
        val scanning by remember { PendingOperationsMonitor(st.context).isDirectoryScanInProgress() }.collectAsState(initial = false, context = kotlinx.coroutines.Dispatchers.Main.immediate)
        // after a scan, the new games get their artwork and details by themselves, as the switches say
        val wasScanning = remember { booleanArrayOf(false) }
        LaunchedEffect(scanning) {
            if (wasScanning[0] && !scanning) st.getForNewGames()
            wasScanning[0] = scanning
        }
        // favorites or hidden games changed here: share them with Hearth a moment later
        val favs by remember { st.db.gameDao().flintFavorites() }.collectAsState(initial = null, context = kotlinx.coroutines.Dispatchers.Main.immediate)
        LaunchedEffect(favs?.map { it.id }?.toSet(), st.hiddenVersion) {
            if (favs == null) return@LaunchedEffect
            kotlinx.coroutines.delay(1200)
            st.syncShared()
        }
        // and when Cauldron comes back to the front, Hearth's changes are read
        val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
        androidx.compose.runtime.DisposableEffect(owner) {
            val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) st.syncShared() }
            owner.lifecycle.addObserver(obs)
            onDispose { owner.lifecycle.removeObserver(obs) }
        }
        // the background reaches every edge; only what is on it keeps clear of the camera
        // Firelight's room: the background with the warm light from below, to every edge of the screen
        Box(Modifier.fillMaxSize()) {
         com.swordfish.lemuroid.app.flint.ui.firelight.FireBackdrop(com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current)
         Box(Modifier.fillMaxSize().clearOfCamera()) {
          HearthScale {
            // a turned phone lays the screen out again: forget where the tour's parts were before (they are set again while drawing)
            val compactNow = LocalCompact.current
            remember(compactNow) { TourTargets.map.clear() }
            val back: (() -> Unit)? = if (st.canGoBack()) ({ st.back(); Unit }) else null
            val windowHints = remember { WindowHintsHolder() }
            readsSettings()
            val seeThrough = FlintPrefs.seeThrough(st.context)
            // the setup has no hints, so its windows have none either and dim all of it
            CompositionLocalProvider(LocalBack provides back, LocalPicker provides { st.dialog = it }, LocalWindowHints provides windowHints.takeIf { st.current != Screen.Setup }, com.swordfish.lemuroid.app.flint.ui.firelight.LocalFireSeeThrough provides seeThrough) {
             WithRunningWork(st, scanning) {
                Box(Modifier.fillMaxSize()) {
                    when (val s = st.current) {
                        Screen.Library -> LibraryScreen(st)
                        Screen.Search -> SearchScreen(st)
                        is Screen.Settings -> SettingsScreen(st, s.tab)
                        Screen.Cores -> CoresScreen(st)
                        is Screen.SystemPage -> SystemPageScreen(st, s.meta)
                        Screen.Setup -> SetupScreen(st)
                        Screen.Licences -> LicencesScreen(st)
                        is Screen.GamePage -> GamePageScreen(st, s.gameId)
                    }
                }
                // the first-time tour: once after the setup (and its animation), over the library
                LaunchedEffect(st.setupAnimation, st.splash, st.current) {
                    if (!st.setupAnimation && !st.splash && st.current == Screen.Library && st.tour == null &&
                        FlintPrefs.setupDone(st.context) && !FlintPrefs.tourDone(st.context)
                    ) {
                        kotlinx.coroutines.delay(400)
                        if (st.current == Screen.Library && st.dialog == null) st.tour = 0
                    }
                }
                // a new version is told once, when nothing is in the way
                val free = !st.splash && !st.setupAnimation && st.tour == null && st.dialog == null && st.current != Screen.Setup
                LaunchedEffect(st.updateNews, free) {
                    val new = st.updateNews
                    if (new == null || !free || !FlintPrefs.setupDone(st.context) || !FlintPrefs.tourDone(st.context)) return@LaunchedEffect
                    kotlinx.coroutines.delay(600)
                    st.updateNews = null
                    FlintPrefs.setUpdateTold(st.context, new)
                    st.say("Cauldron $new is available", 5000, news = true)
                }
                val step = st.tour
                if (step != null && st.current == Screen.Library) TourOverlay(st, step, st.tourDemo)
                DialogHost(st)
                // another game started in the library while one is open: the window over the dimmed library
                LibrarySwitchHost()
                // the hints of whichever window is open, over its dimmed layer
                WindowBar()
                ToastHost(st)
                CloseHintHost(st)
                FocusParkSpot()
                if (st.setupAnimation) SetupAnimation { st.setupAnimation = false }
                if (st.splash && !st.setupAnimation) LaunchSplash { st.splash = false }
             }
            }
          }
         }
        }
    } }
}
