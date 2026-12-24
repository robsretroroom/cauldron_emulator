package com.swordfish.lemuroid.app.flint.ui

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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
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

/**
 * The repository's NOTICE.md, the third-party licences and COPYING, which the build copies into the app
 * (see lemuroid-app/build.gradle.kts). [licenceParagraphs] joins their fixed lines, as in Hearth.
 */
private fun loadLicences(ctx: Context): List<String> =
    listOf("NOTICE.md", "Apache-2.0.txt", "MIT.txt", "COPYING").flatMap { name ->
        val raw = ctx.assets.open("licences/$name").bufferedReader().use { it.readText() }
        licenceParagraphs(if (name.endsWith(".md")) raw.replace(markdownLink, "$1").replace("`", "") else raw)
    }

/**
 * Settings, System, Licences: the notices and the whole licence in one popup. The title and Close stay in place while the
 * text between them scrolls, by finger or with the d-pad. Hearth and Ember have the same popup.
 */
@Composable
fun LicencesPopup(onClose: () -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val text by produceState(emptyList<String>()) { value = withContext(Dispatchers.IO) { loadLicences(ctx) } }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 64.dp.toPx() }
    val close = remember { FocusRequester() }
    val body = remember { FocusRequester() }
    // buttons can't hold the focus while the screen is being touched, so the text takes it: the d-pad then still works here
    val touch = LocalInputModeManager.current.inputMode == InputMode.Touch
    LaunchedEffect(touch) {
        delay(80)
        runCatching { (if (touch) body else close).requestFocus() }
    }
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    val card = RoundedCornerShape(com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.CARD_RADIUS)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // the dimmed layer that closes it is a box of its own, behind the card
        com.swordfish.lemuroid.app.flint.ui.firelight.FireScrim(
            f,
            Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
        )
        // overlays stop above the hint bar
        Column(
            Modifier
                .padding(bottom = com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.BAR)
                .padding(if (LocalCompact.current) 12.dp else 24.dp)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .clip(card)
                .fireSolid(f, card)
                .onPreviewKeyEvent { e ->
                    val dir =
                        when (e.key) {
                            Key.DirectionUp -> -1
                            Key.DirectionDown -> 1
                            Key.DirectionLeft, Key.DirectionRight -> 0
                            else -> return@onPreviewKeyEvent false
                        }
                    if (dir != 0 && e.type == KeyEventType.KeyDown) {
                        // one press glides one step; a held button keeps going
                        val held = e.nativeKeyEvent.repeatCount > 0
                        scope.launch { if (held) list.scrollBy(dir * step / 2) else list.animateScrollBy(dir * step, tween(120)) }
                    }
                    true
                }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .holdFocus(Dlg.Licences)
                .focusGroup()
                .padding(if (LocalCompact.current) 18.dp else 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            androidx.compose.foundation.text.BasicText("Licences", style = com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(22.sp, f.text), maxLines = 1)
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().focusRequester(body).focusable(),
                state = list,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(text) { t ->
                    if (t.startsWith("#")) {
                        Label(t.trimStart('#', ' '), size = 16, weight = FontWeight.SemiBold)
                    } else {
                        Text(t, color = p.sub, fontSize = 14.sp)
                    }
                }
            }
            // at the bottom right, as Firelight's dialogs; no main action, so no accent
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                HButton(onClose, label = "Close", focusRequester = close, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
            }
        }
    }
}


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
 * Settings, System, Licences as the board "Licences": the list at the left in glass, the focused one's licence at the
 * right on solid (its licence in caps, its name in the serif, who holds it, then the text). A or the d-pad right goes into
 * the text, where the d-pad scrolls; R1 scrolls it from anywhere; B goes back.
 */
@Composable
fun LicencesScreen(st: com.swordfish.lemuroid.app.flint.FlintState) {
    val ctx = LocalContext.current
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    val entries by produceState(emptyList<LicenceEntry>()) { value = withContext(Dispatchers.IO) { runCatching { licenceEntries(ctx) }.getOrDefault(emptyList()) } }
    var at by remember { mutableIntStateOf(0) }
    val text = rememberScrollState()
    val scope = rememberCoroutineScope()
    val page = with(LocalDensity.current) { 220.dp.toPx() }
    val step = with(LocalDensity.current) { 64.dp.toPx() }
    val textFocus = remember { FocusRequester() }
    val rows = remember { HashMap<Int, FocusRequester>() }
    val first = rememberAutoFocus(entries.isNotEmpty())
    LaunchedEffect(at) { text.scrollTo(0) }
    PadEffect {
        if (it == com.swordfish.lemuroid.app.flint.Pad.R1) scope.launch { text.animateScrollBy(page) }
    }
    val card = RoundedCornerShape(com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.TILE_RADIUS)
    Frame("Licences", listOf("A" to "Read", "R1" to "Scroll", "B" to "Back"), titleSub = "Cauldron") {
        Row(
            Modifier.fillMaxSize().padding(start = sidePad(), end = sidePad(), top = 6.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.GAP),
        ) {
            Column(
                Modifier.weight(0.42f).fillMaxHeight().fireGlass(f, card).padding(8.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                entries.forEachIndexed { i, e ->
                    val fr = if (i == 0) first else rows.getOrPut(i) { FocusRequester() }
                    SettingRow(e.name, e.short, focusRequester = fr, onFocus = { at = i }) {
                        at = i
                        runCatching { textFocus.requestFocus() }
                    }
                }
            }
            val e = entries.getOrNull(at)
            Column(
                Modifier.weight(0.58f).fillMaxHeight().fireSolid(f, card)
                    .focusRequester(textFocus)
                    .onPreviewKeyEvent { k ->
                        if (k.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (k.key) {
                            Key.DirectionUp -> scope.launch { text.animateScrollBy(-step, tween(120)) }
                            Key.DirectionDown -> scope.launch { text.animateScrollBy(step, tween(120)) }
                            // left goes back to the list, to the licence being read
                            Key.DirectionLeft -> runCatching { (if (at == 0) first else rows[at])?.requestFocus() }
                            else -> return@onPreviewKeyEvent false
                        }
                        true
                    }
                    .focusable()
                    .verticalScroll(text)
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (e != null) {
                    androidx.compose.foundation.text.BasicText(e.full.uppercase(), style = com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps(f.sub), maxLines = 1)
                    androidx.compose.foundation.text.BasicText(e.name, style = com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(22.sp, f.text), maxLines = 2)
                    Text(e.owner, color = f.sub, fontSize = 13.sp, lineHeight = 20.sp)
                    e.text.forEach { t ->
                        if (t.startsWith("#")) {
                            Label(t.trimStart('#', ' '), size = 15, weight = FontWeight.SemiBold)
                        } else {
                            Text(t, color = f.sub, fontSize = 13.sp, lineHeight = 20.sp)
                        }
                    }
                }
            }
        }
    }
}
