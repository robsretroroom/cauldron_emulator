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

/** One entry of the Licences screen: its name, its licence in short and in full (caps), who holds it, and the text. */
private class LicenceEntry(val name: String, val short: String, val full: String, val owner: String, val text: List<String>)

/** The entries from the repository's NOTICE.md and licence texts, in the order of the notices. */
private fun licenceEntries(ctx: Context): List<LicenceEntry> {
    fun read(name: String) = ctx.assets.open("licences/$name").bufferedReader().use { it.readText() }
    fun md(t: String) = t.replace(markdownLink, "$1").replace("`", "")
    val gpl = licenceParagraphs(read("COPYING"))
    val apache = licenceParagraphs(read("Apache-2.0.txt"))
    val mit = licenceParagraphs(read("MIT.txt"))
    val notice = md(read("NOTICE.md"))
    // the lines of a section of the notices (between its heading and the next), and the names listed under a licence
    fun section(head: String) = notice.substringAfter("## $head", "").substringBefore("\n## ").trim()
    fun listed(after: String) = section("Third-party software").substringAfter(after, "").substringBefore("\n\n").lines().filter { it.startsWith("- ") }.map { it.removePrefix("- ") }
    val gplName = "GNU General Public License v3"
    return listOf(
        LicenceEntry(
            "Cauldron", "GPL-3.0", gplName, "Copyright (C) 2026 Paul Ghimboasa (Rob's Retro Room). Based on Lemuroid by Filippo Scognamiglio and contributors.",
            licenceParagraphs(notice.substringBefore("## ").substringAfter("# Notices").trim()) + gpl,
        ),
        LicenceEntry("Lemuroid", "GPL-3.0", gplName, "Copyright (C) Filippo Scognamiglio and the Lemuroid contributors. Parts come from Retrograde, copyright (C) 2017 Retrograde Project.", gpl),
        LicenceEntry("LibretroDroid", "GPL-3.0", gplName, "Copyright (C) Filippo Scognamiglio", gpl),
        LicenceEntry("Apache-licensed parts", "Apache-2.0", "Apache License 2.0", listed("Under the Apache License 2.0:").joinToString("\n"), apache),
        LicenceEntry("MIT-licensed parts", "MIT", "MIT License", listed("Under the MIT License:").joinToString("\n"), mit),
        LicenceEntry(
            "Public Suffix List", "MPL-2.0", "Mozilla Public License 2.0", "Included in OkHttp",
            listOf("https://publicsuffix.org/list/public_suffix_list.dat", "The licence: https://mozilla.org/MPL/2.0/"),
        ),
        LicenceEntry(
            "Game database", "CC BY-SA 4.0", "Creative Commons Attribution-ShareAlike 4.0", "Made from the libretro database by the libretro contributors and converted to SQLite for Lemuroid",
            listOf("https://github.com/libretro/libretro-database", "The licence: https://creativecommons.org/licenses/by-sa/4.0/"),
        ),
    ) + coreEntries(ctx)
}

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
                if (nonCommercial) "Non-commercial" else licence.substringBefore(" ("),
                licence,
                "Emulator core, downloaded when needed. Source: github.com/" + o.getString("repo"),
                licenceParagraphs(text.replace(markdownLink, "$1")),
            )
        }.sortedBy { it.name.lowercase() }
    }.getOrDefault(emptyList())

/**
 * Settings, System, Licences: the kit's FireLicences, as in every app. The list at the left (Cauldron's own focus on its
 * rows), the focused one's text at the right; L1 and R1 scroll the text, B goes back. The back button is a focus stop, as on
 * the settings pages.
 */
@Composable
fun LicencesScreen(st: com.swordfish.lemuroid.app.flint.FlintState) {
    val ctx = LocalContext.current
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    val anim = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current
    val entries by produceState(emptyList<LicenceEntry>()) { value = withContext(Dispatchers.IO) { runCatching { licenceEntries(ctx) }.getOrDefault(emptyList()) } }
    val licences =
        remember(entries) {
            entries.map { e -> com.swordfish.lemuroid.app.flint.ui.firelight.FireLicence(e.name, e.short, e.full + "\n" + e.owner, e.text.joinToString("\n\n") { it.trimStart('#', ' ') }) }
        }
    var at by remember { mutableIntStateOf(0) }
    val text = rememberScrollState()
    val scope = rememberCoroutineScope()
    val page = with(LocalDensity.current) { 220.dp.toPx() }
    val first = rememberAutoFocus(licences.isNotEmpty())
    val rows = remember { HashMap<Int, FocusRequester>() }
    LaunchedEffect(at) { text.scrollTo(0) }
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
    // held upright the kit's strip beside the camera comes first, as on Cauldron's other screens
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
                    .focusRequester(if (i == 0) first else rows.getOrPut(i) { FocusRequester() })
                    .onFocusChanged { s ->
                        if (s.isFocused && at != i) {
                            at = i
                            com.swordfish.lemuroid.app.flint.Sounds.move()
                        }
                    }
                    .focusable()
                    .clickable(interactionSource = MutableInteractionSource(), indication = null) { at = i }
            },
            hints = kitHints(listOf("L1" to "", "R1" to "Scroll", "B" to "Back")),
            bar = showHints(),
            // "Settings" beside the title, as on the settings pages
            sub = "Settings",
            textScroll = text,
            onBack = { com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) { back() } },
            backFocused = backFocused,
            backModifier = backMod,
        )
    }
    }
}
