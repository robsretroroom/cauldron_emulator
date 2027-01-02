package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.GameScreen
import com.swordfish.lemuroid.app.flint.ui.firelight.FireAboutPanel
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.fireBarFade
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import com.swordfish.lemuroid.lib.library.MetaSystemID

/**
 * One system's own page, as Hearth's Platform settings and the board "System page": the system's name in the serif with
 * "Platform settings" beside it (Hearth's word), the rows in a glass panel in groups (Covers, Screen, then the Cores and BIOS list for this
 * system alone), "About this setting" at the right. Opened by holding its tab, or from the Start menu's Platform settings
 * while its tab is open.
 */
@Composable
fun SystemPageScreen(
    st: FlintState,
    metaName: String,
) {
    val ctx = LocalContext.current
    val f = LocalFire.current
    val meta = MetaSystemID.values().firstOrNull { it.name == metaName }
    val first = rememberAutoFocus()
    SettingsVersion.value
    // read here, so a new answer from Hearth (its shapes) shows at once
    ReadHearth()
    val title = meta?.let { systemShortName(it) } ?: "System"
    val intro = "The cover shape, the screen and the core of this system's games."
    var aboutTitle by remember(metaName) { mutableStateOf(title) }
    var aboutText by remember(metaName) { mutableStateOf(intro) }
    val sink = remember(metaName) { AboutSink({ null }) { t, d -> aboutTitle = t; aboutText = d.ifBlank { intro } } }
    val wide = LocalScreenSize.current.width >= 700.dp
    // X changes the core of a page's one system from anywhere; with several it needs one of their rows, and so does its hint.
    // A system with a single core has nothing to choose: no hint
    var onCore by remember(metaName) { mutableStateOf(false) }
    val coreHint = if (meta != null && (onCore || meta.systemIDs.singleOrNull()?.let { com.swordfish.lemuroid.lib.library.GameSystem.findById(it.dbname).systemCoreConfigs.size > 1 } == true)) listOf("X" to "Change core") else emptyList()
    Frame(title, whileItWorks(listOf("A" to "Select") + coreHint + listOf("B" to "Back")), titleSub = "Platform settings") {
        Row(Modifier.fillMaxSize().padding(start = sidePad(), end = sidePad(), top = 6.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
            Box(Modifier.weight(1f).fillMaxHeight().fireGlass(f, shape).clip(shape)) {
                CompositionLocalProvider(LocalAbout provides if (wide) sink else null) {
                    Column(
                        Modifier.fillMaxSize().panelScroll().padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (meta == null) {
                            SubLabel("This system has no games any more.", Modifier.padding(12.dp), FireType.BODY)
                        } else {
                            Rows(st, meta, first) { onCore = it }
                        }
                        Spacer(Modifier.size(12.dp + pillRoom()))
                    }
                }
            }
            if (wide) FireAboutPanel(aboutTitle, aboutText, f, Modifier.width(244.dp))
        }
    }
}

/** Reads Hearth's last answer in composition, so the page is drawn again when Hearth sends new shapes. */
@Composable
private fun ReadHearth() {
    com.swordfish.lemuroid.app.flint.HearthTheme.last(LocalContext.current)
}

@Composable
private fun Rows(
    st: FlintState,
    meta: MetaSystemID,
    first: androidx.compose.ui.focus.FocusRequester,
    onCoreRow: (Boolean) -> Unit,
) {
    // read here too: the rows are drawn again as soon as Cover shape, Border or Screen size changes
    SettingsVersion.value
    val ctx = LocalContext.current
    val f = LocalFire.current
    val ids = meta.systemIDs.map { it.dbname }
    GroupTitle("Covers")
    val shapes = FlintPrefs.coverRatios
    val fromHearth = FlintPrefs.hearthCoverRatio(ctx, meta.name)
    if (fromHearth != null) {
        // while Cauldron follows Hearth, Hearth's shape counts; Cauldron's own stays saved for later
        SetInHearthRow("Cover shape", fromHearth, "Set in Hearth: Match Hearth is on, so Cauldron takes Hearth's cover shapes. Turn Match Hearth off in Settings, Hearth, to choose here.", line = "For this system's covers") {
            st.say(HEARTH_SETS)
        }
    } else {
        val cur = shapes.indexOf(FlintPrefs.ownSystemCoverRatio(ctx, meta.name)).coerceAtLeast(0)
        SettingRow(
            "Cover shape",
            "The shape of this system's covers in the library, and of the artwork Cauldron looks for. 4:3 fits the US and European SNES and N64 boxes",
            shapes[cur],
            line = "For this system's covers",
            opens = true,
            focusRequester = first,
        ) {
            st.dialog =
                Dlg.Pick("Cover shape", shapes, cur) {
                    FlintPrefs.setSystemCoverRatio(ctx, meta.name, shapes[it])
                    SettingsVersion.value++
                }
        }
    }
    // this platform's games: "Change artwork" is only in a game's menu
    GroupTitle("Artwork and details")
    val name = ctx.getString(meta.titleResId)

    fun withGames(act: (List<com.swordfish.lemuroid.lib.library.db.entity.Game>) -> Unit) {
        st.scope.launch { act(st.db.gameDao().flintAll().filter { it.systemId in ids }) }
    }
    SettingRow("Get missing artwork", "Covers, wide covers, backgrounds and logos for this platform's games", "Start", line = "For this platform's games") { withGames { st.getMissingArtwork(it) } }
    SettingRow("Get missing details", "Release date, genre, developer, publisher and description for this platform's games", "Start", line = "For this platform's games") { withGames { st.getMissingDetails(it) } }
    SettingRow(DOWNLOAD_AGAIN, "Artwork you chose yourself stays", "Artwork & details", opens = true) {
        st.askAgain(name) { what -> withGames { st.getAgain(it, what, keepMine = true) } }
    }
    // Cauldron's own, per system (not shared with Hearth): the border around the game and the screen size
    val borders = GameScreen.borders(ids)
    if (borders.isNotEmpty()) {
        GroupTitle("Screen")
        val curB = GameScreen.border(ctx, ids.first())
        SettingRow(
            "Border",
            "What is around the game where it doesn't fill the screen: black, or a lens with a power light",
            curB.label,
            line = "Around the game",
            opens = true,
            focusRequester = if (fromHearth != null) first else null,
        ) {
            st.dialog =
                Dlg.Pick("Border", borders.map { it.label }, borders.indexOf(curB).coerceAtLeast(0)) {
                    GameScreen.setBorder(ctx, meta.name, borders[it])
                    SettingsVersion.value++
                }
        }
        if (GameScreen.wholeOffered(ids)) {
            val sizes = listOf("Fill", "Whole pixels")
            val curS = if (GameScreen.wholePixels(ctx, ids.first())) 1 else 0
            SettingRow(
                "Screen size",
                "Fill: the game as big as it fits. Whole pixels: a whole multiple of the game's lines, so every pixel is the same size; sharper, with wider borders",
                sizes[curS],
                line = "Whole pixels are sharper",
                opens = true,
            ) {
                st.dialog =
                    Dlg.Pick("Screen size", sizes, curS) {
                        GameScreen.setWholePixels(ctx, meta.name, it == 1)
                        SettingsVersion.value++
                    }
            }
        }
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        CoresList(st, if (fromHearth != null && borders.isEmpty()) first else null, only = ids.toSet(), onCoreRow = onCoreRow)
    }
}
