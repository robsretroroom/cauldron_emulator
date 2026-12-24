package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.lib.library.MetaSystemID

/**
 * One system's own page, as Hearth's Platform settings: the cover shape of its games (Hearth's box art shape), then its
 * core and its BIOS files (Cauldron's Cores and BIOS for this system alone). Opened by holding its tab, or from the Start
 * menu's System settings while its tab is open.
 */
@Composable
fun SystemPageScreen(
    st: FlintState,
    metaName: String,
) {
    val ctx = LocalContext.current
    val meta = MetaSystemID.values().firstOrNull { it.name == metaName }
    val first = rememberAutoFocus()
    SettingsVersion.value
    val title = meta?.let { systemShortName(it) } ?: "System"
    Frame(title, listOf("A" to "Select", "X" to "Change core", "B" to "Back")) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = sidePad(), vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (meta == null) {
                item { SubLabel("This system has no games any more.", size = 14) }
                return@LazyColumn
            }
            item {
                SectionTitle("Covers")
                val shapes = FlintPrefs.coverRatios
                val cur = shapes.indexOf(FlintPrefs.systemCoverRatio(ctx, meta.name)).coerceAtLeast(0)
                SettingRow("Cover shape", "Used for this system's covers and the artwork Cauldron looks for", shapes[cur], focusRequester = first) {
                    st.dialog =
                        Dlg.Pick("Cover shape", shapes, cur) {
                            FlintPrefs.setSystemCoverRatio(ctx, meta.name, shapes[it])
                            SettingsVersion.value++
                        }
                }
            }
            item { CoresList(st, null, only = meta.systemIDs.map { it.dbname }.toSet()) }
        }
    }
}
