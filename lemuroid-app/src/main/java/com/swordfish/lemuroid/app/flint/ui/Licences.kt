package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.focus.onFocusChanged
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import androidx.compose.foundation.layout.Row
import android.content.Context
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.Dlg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The notices are Markdown: links show as their words. */
private val markdownLink = Regex("""\[([^\]]+)]\([^)]+\)""")

/** One entry of the Licences screen: its name, its licence in short and in full, who holds it, and the text. */
private class LicenceEntry(val name: String, val short: String, val full: String, val owner: String, val text: String)

/** A line of the notices, "Coil, Coil Contributors": the part's name and its owner. "Square, Inc." is one name. */
internal fun noticeOf(line: String): Pair<String, String> {
    val at = Regex(", (?!Inc\\.)").findAll(line).lastOrNull()?.range?.first ?: return line to ""
    return line.substring(0, at) to line.substring(at + 2)
}

/**
 * The entries from the repository's NOTICE.md and licence texts, in the guide's order: Cauldron, what it is based on, then every other
 * part the app contains, each with its whole licence.
 */
private fun licenceEntries(ctx: Context): List<LicenceEntry> {
    fun read(name: String) = ctx.assets.open("licences/$name").bufferedReader().use { it.readText() }
    fun md(t: String) = t.replace(markdownLink, "$1").replace("`", "")
    val gpl = plain(read("COPYING"))
    val notice = md(read("NOTICE.md"))
    // the parts listed under a licence in the notices
    fun listed(
        under: String,
        short: String,
        text: String,
    ): List<LicenceEntry> {
        val lines = notice.substringAfter("Under the $under:", "").substringBefore("\n\n").lines()
        // where the part comes from, for the ones the notices link
        val source = lines.firstOrNull { it.startsWith("https://") }?.let { "\n" + it }.orEmpty()
        return lines.filter { it.startsWith("- ") }.map { l ->
            val (name, owner) = noticeOf(l.removePrefix("- "))
            LicenceEntry(name, short, under, owner.replaceFirstChar { it.uppercase() } + source, text)
        }
    }
    val gplName = "GNU General Public License v3"
    return listOf(
        LicenceEntry(
            "Cauldron", "GPL 3.0", gplName, com.swordfish.lemuroid.app.flint.ui.firelight.FireAboutWords.COPYRIGHT + ". Based on Lemuroid by Filippo Scognamiglio and contributors.",
            plain(notice.substringBefore("## ").substringAfter("# Notices").trim()) + "\n\n" + gpl,
        ),
        LicenceEntry("Lemuroid", "GPL 3.0", gplName, "Copyright (C) Filippo Scognamiglio and the Lemuroid contributors", gpl),
        LicenceEntry("Retrograde", "GPL 3.0", gplName, "Copyright (C) 2017 Retrograde Project. Parts of Lemuroid come from it.", gpl),
        LicenceEntry("LibretroDroid", "GPL 3.0", gplName, "Copyright (C) Filippo Scognamiglio", gpl),
    ) +
        listed("SIL Open Font License 1.1", "SIL Open Font License 1.1", plain(read("FRAUNCES-OFL.txt"))) +
        listed("Apache License 2.0", "Apache License 2.0", plain(read("Apache-2.0.txt"))) +
        listed("MIT License", "MIT License", plain(read("MIT.txt"))) +
        listed("Mozilla Public License 2.0", "Mozilla Public License 2.0", plain(read("MPL-2.0.txt"))) +
        listed("Creative Commons Attribution-ShareAlike 4.0 International License", "CC BY-SA 4.0", plain(read("CC-BY-SA-4.0.txt"))) +
        coreEntries(ctx)
}

/** A licence file without the marks of Markdown's headings. The kit joins its lines and leaves out the drawn ones (fireLicenceText). */
internal fun plain(text: String) = text.trimEnd().replace(Regex("(?m)^#+ +"), "")

/**
 * One entry for each core Cauldron can download, with the licence its own repository has (licences/cores, listed in
 * cores.json): the name, the licence in short ("non-commercial" where it only allows that) and the full text.
 */
private fun coreEntries(ctx: Context): List<LicenceEntry> =
    runCatching {
        val arr = org.json.JSONArray(ctx.assets.open("licences/cores/cores.json").bufferedReader().use { it.readText() })
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val licence = o.getString("licence")
            val nonCommercial = o.optBoolean("noncommercial")
            val text = runCatching { ctx.assets.open("licences/cores/" + o.getString("core") + ".txt").bufferedReader().use { it.readText() } }.getOrDefault("")
            LicenceEntry(
                o.getString("name"),
                if (nonCommercial) "Non-commercial" else licence.substringBefore(" (").replace("GPL-", "GPL "),
                licence,
                "Emulator core, downloaded when needed. Source: github.com/" + o.getString("repo"),
                plain(text.replace(markdownLink, "$1")),
            )
        }.sortedBy { it.name.lowercase() }
    }.getOrDefault(emptyList())

/**
 * Settings, System, Licences: the kit's FireLicences, as in every app. The list at the left (Cauldron's own focus on its
 * rows), the focused one's text at the right; L1 and R1 scroll the text, B goes back. The back button is a focus stop, as on
 * the settings pages. On a narrow screen only the list stands here, and a row opens its text on a page of its own.
 */
@Composable
fun LicencesScreen(st: com.swordfish.lemuroid.app.flint.FlintState) {
    val ctx = LocalContext.current
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    val anim = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current
    val entries by produceState(emptyList<LicenceEntry>()) { value = withContext(Dispatchers.IO) { runCatching { licenceEntries(ctx) }.getOrDefault(emptyList()) } }
    val licences =
        remember(entries) {
            entries.map { e -> com.swordfish.lemuroid.app.flint.ui.firelight.FireLicence(e.name, e.short, e.full + "\n" + e.owner, e.text) }
        }
    var at by remember { mutableIntStateOf(0) }
    // on a narrow screen: the text of the row [at] is open
    var reading by remember { mutableStateOf(false) }
    val narrow = com.swordfish.lemuroid.app.flint.ui.firelight.fireScreenWidth() < com.swordfish.lemuroid.app.flint.ui.firelight.FIRE_LICENCES_WIDE
    val text = rememberScrollState()
    val scope = rememberCoroutineScope()
    val page = with(LocalDensity.current) { 220.dp.toPx() }
    LaunchedEffect(at, reading) { text.scrollTo(0) }
    // B on the text goes back to the list
    androidx.compose.runtime.DisposableEffect(narrow && reading) {
        st.backHandler = if (narrow && reading) ({ reading = false; true }) else null
        onDispose { st.backHandler = null }
    }
    if (narrow && reading && at in licences.indices) {
        LicenceText(licences[at], text) { reading = false }
        return
    }
    // back from a text the focus is on its row again
    val start = remember { at }
    val first = rememberAutoFocus(licences.isNotEmpty())
    val rows = remember { HashMap<Int, FocusRequester>() }
    PadEffect {
        when (it) {
            com.swordfish.lemuroid.app.flint.Pad.L1 -> scope.launch { text.animateScrollBy(-page) }
            com.swordfish.lemuroid.app.flint.Pad.R1 -> scope.launch { text.animateScrollBy(page) }
            else -> {}
        }
    }
    val back: () -> Unit = LocalBack.current ?: { st.back() }
    // the back button as on Settings' cards and pages (SettingsHome, TabPage). While the list is still being read the button is
    // the only thing on the screen: it stays shut until then, so the focus never stops on it on the way in
    var backFocused by remember { mutableStateOf(false) }
    val backMod =
        Modifier.focusProperties { canFocus = licences.isNotEmpty() && !FocusPark.headerShut }
            .then(focusStop(back, { backFocused = it }, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back))
    val endRoom = pillRoom()
    // held upright the kit's strip beside the camera comes first, as on Cauldron's other screens
    Box(Modifier.fillMaxSize()) {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
    if (upright()) StatusStrip()
    Box(Modifier.fillMaxWidth().weight(1f)) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireLicences(
            com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron,
            licences,
            at,
            f,
            side = sidePad(),
            animate = anim,
            // the clock and battery in the header held sideways; held upright the strip above has them
            headerRight = { if (!upright()) StatusBar() },
            rowModifier = { i ->
                Modifier
                    .padding(bottom = if (i == licences.lastIndex) endRoom else 0.dp)
                    .focusRequester(if (i == start) first else rows.getOrPut(i) { FocusRequester() })
                    .onFocusChanged { s ->
                        if (s.isFocused && at != i) {
                            at = i
                            com.swordfish.lemuroid.app.flint.Sounds.move()
                        }
                    }
                    .focusable()
                    .clickable(interactionSource = MutableInteractionSource(), indication = null) {
                        at = i
                        if (narrow) com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select) { reading = true }
                    }
            },
            hints = emptyList(),
            narrow = narrow,
            // the kit's bar has no sign for running work: Cauldron's stands below
            bar = false,
            // "Settings" beside the title, as on the settings pages
            sub = "Settings",
            textScroll = text,
            onBack = { com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) { back() } },
            backFocused = backFocused,
            backModifier = backMod,
        )
    }
    if (showHints()) KitBar(kitHints(if (narrow) listOf("A" to "Open", "B" to "Back") else listOf("L1/R1" to "Scroll", "B" to "Back")))
    }
    WorkPill()
    }
}

/** One licence on a page of its own, on a narrow screen: the kit's. The D-pad, L1 and R1 scroll; the back button is the only focus stop. */
@Composable
private fun LicenceText(
    licence: com.swordfish.lemuroid.app.flint.ui.firelight.FireLicence,
    text: androidx.compose.foundation.ScrollState,
    back: () -> Unit,
) {
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val step = with(density) { 96.dp.toPx() }
    val page = with(density) { 220.dp.toPx() }
    val fr = rememberAutoFocus()
    var backFocused by remember { mutableStateOf(false) }
    PadEffect {
        when (it) {
            com.swordfish.lemuroid.app.flint.Pad.L1 -> scope.launch { text.animateScrollBy(-page) }
            com.swordfish.lemuroid.app.flint.Pad.R1 -> scope.launch { text.animateScrollBy(page) }
            else -> {}
        }
    }
    val sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().onPreviewKeyEvent { e ->
            val by = if (e.key == Key.DirectionDown) step else if (e.key == Key.DirectionUp) -step else return@onPreviewKeyEvent false
            if (e.type == KeyEventType.KeyDown) scope.launch { text.animateScrollBy(by) }
            true
        },
    ) {
        if (upright()) StatusStrip()
        com.swordfish.lemuroid.app.flint.ui.firelight.FireLicencePage(
            licence,
            f,
            // the kit's text takes no room at its end, so the whole page ends above the corner of the sign for running work
            Modifier.weight(1f).padding(bottom = pillRoom()),
            side = sidePad(),
            animate = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current,
            headerRight = { if (!upright()) StatusBar() },
            hints = emptyList(),
            textScroll = text,
            onBack = { com.swordfish.lemuroid.app.flint.Sounds.tap(sound) { back() } },
            backFocused = backFocused,
            backModifier = focusStop(back, { backFocused = it }, fr, sound = sound),
            bar = false,
        )
        if (showHints()) KitBar(kitHints(listOf("L1/R1" to "Scroll", "B" to "Back")))
    }
    WorkPill()
    }
}
