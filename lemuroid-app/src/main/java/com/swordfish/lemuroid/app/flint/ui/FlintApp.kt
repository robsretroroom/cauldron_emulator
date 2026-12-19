package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Meta
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor

@Composable
fun FlintApp(st: FlintState) {
    FlintTheme {
        val p = LocalPal.current
        val scanning by remember { PendingOperationsMonitor(st.context).isDirectoryScanInProgress() }.collectAsState(initial = false)
        // after a scan, new games get their artwork by themselves
        val wasScanning = remember { booleanArrayOf(false) }
        LaunchedEffect(scanning) {
            if (wasScanning[0] && !scanning && FlintPrefs.autoScrape(st.context) && Meta.usableScrapers(st.context).isNotEmpty()) {
                st.scrape(replace = false, quiet = true)
            }
            wasScanning[0] = scanning
        }
        BoxWithConstraints(Modifier.fillMaxSize().background(p.bg).displayCutoutPadding()) {
            val compact = maxWidth < 600.dp
            val back: (() -> Unit)? = if (st.canGoBack()) ({ st.back(); Unit }) else null
            CompositionLocalProvider(LocalCompact provides compact, LocalBack provides back) {
                Box(Modifier.fillMaxSize()) {
                    when (val s = st.current) {
                        Screen.Library -> LibraryScreen(st)
                        Screen.Search -> SearchScreen(st)
                        is Screen.Settings -> SettingsScreen(st, s.tab)
                        Screen.Cores -> CoresScreen(st)
                        Screen.Setup -> SetupScreen(st)
                        is Screen.GameSettings -> GameSettingsScreen(st, s.game)
                    }
                }
                DialogHost(st)
                ToastHost(st)
                if (st.setupAnimation) SetupAnimation { st.setupAnimation = false }
                if (st.splash && !st.setupAnimation) LaunchSplash { st.splash = false }
            }
        }
    }
}
