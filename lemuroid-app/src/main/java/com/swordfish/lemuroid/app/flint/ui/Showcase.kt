package com.swordfish.lemuroid.app.flint.ui

import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGameTitle
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSideFade
import com.swordfish.lemuroid.app.flint.ui.firelight.onArt
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Meta
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.delay
import java.io.File
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.combinedClickable
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBackdrop
import com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFact
import com.swordfish.lemuroid.app.flint.ui.firelight.FireGameUpright
import com.swordfish.lemuroid.app.flint.ui.firelight.FireGameWords
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLogoBox
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLogoSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBanner
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBannerSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlow
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocus
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate

// Hearth's Showcase style and game page, rebuilt for Cauldron's library.

private const val WIDE = 460f / 215f

private fun fileOf(path: String?): File? = path?.let { File(it) }?.takeIf { it.exists() }

/**
 * The picture behind the Showcase row: the focused game's hero at its own resolution, softened by a real blur
 * (three box passes, see [BlurTransformation]), with one even veil so text stays readable. Plain without a hero.
 */
@Composable
fun ShowcaseBackdrop(
    hero: File?,
    blur: Int,
) {
    val f = LocalFire.current
    val ctx = LocalContext.current
    // without a picture this is the plain warm room
    FireBackdrop(
        f,
        art =
            if (hero == null) {
                null
            } else {
                {
                    // the same request as long as the picture and the blur are the same: a new one would load the picture again
                    val model =
                        remember(hero, blur) {
                            val req = coil.request.ImageRequest.Builder(ctx).data(hero).allowHardware(false).size(coil.size.Size.ORIGINAL)
                            if (blur <= 0) req.build() else req.transformations(BlurTransformation(blur)).build()
                        }
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // one even veil over the whole picture, so text reads on any artwork; stronger on Light
                    Box(Modifier.fillMaxSize().background(f.bg.copy(alpha = if (f.isDark) 0.42f else 0.72f)))
                }
            },
    )
}

/** Behind the whole library screen while Showcase is the style: follows the focused game after a short pause. */
@Composable
fun ShowcaseBackground(game: Game?) {
    val ctx = LocalContext.current
    var bgId by remember { mutableStateOf<Int?>(null) }
    var bgGame by remember { mutableStateOf<Game?>(null) }
    LaunchedEffect(game?.id) {
        // scrolling quickly does not flicker: the background changes once the focus rests
        delay(300)
        // the game before its number: the new page looks it up as soon as the number changes
        bgGame = game
        bgId = game?.id
    }
    val blur = FlintPrefs.showcaseBlur(ctx)
    Crossfade(bgId, animationSpec = tween(if (LocalFireAnimate.current) 300 else 0), label = "showcaseBg") { id ->
        // each page keeps its own game as long as it is there, so the old picture stays while the new one fades in over it
        val g = remember(id) { bgGame }
        // read here, so new artwork for the game shown appears at once
        val hero = remember(g, Meta.artVersion) { g?.let { fileOf(Meta.art(ctx, it).hero) } }
        ShowcaseBackdrop(hero, blur)
    }
}

@Composable
internal fun LastPlayedChip(modifier: Modifier = Modifier) {
    val f = LocalFire.current
    // as Hearth's own chip: the accent, its words 12 semibold with 10 and 3 around them, so they sit in the middle
    Box(modifier.clip(RoundedCornerShape(50)).background(f.accent).padding(horizontal = 10.dp, vertical = 3.dp), contentAlignment = Alignment.Center) {
        Label("Last played", size = FireType.CAPS, color = f.onAccent, weight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * A game's wide picture, as Hearth's WidePicture: its wide picture, else its background, else the cover sharp in the middle over
 * a blurred copy of itself, else its name.
 */
@Composable
fun WidePicture(
    g: Game,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    Meta.artVersion
    val art = remember(g.fileUri, Meta.artVersion) { Meta.art(ctx, g) }
    val picture = remember(art) { listOfNotNull(art.wide, art.hero).map { java.io.File(it) }.firstOrNull { it.exists() } }
    val cover = g.displayCoverUrl()
    Box(modifier.clipToBounds()) {
        when {
            picture != null -> AsyncImage(picture, g.displayName(), Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            cover != null -> {
                BlurredCover(cover, Modifier.matchParentSize())
                Box(Modifier.fillMaxHeight().aspectRatio(coverRatioOf(g)).align(Alignment.Center)) { CoverArt(g, 34) }
            }
            else -> Label(g.displayName(), Modifier.align(Alignment.Center).padding(16.dp), size = FireType.MENU_TITLE, color = LocalPal.current.sub, maxLines = 3)
        }
    }
}

/**
 * Showcase in landscape: title, a details line and the description of the focused game over one row that scrolls sideways.
 * The game played last comes first as a wide capsule, then the covers. The row is one focus target: left and right move along it.
 */
@Composable
fun ShowcaseRow(
    st: FlintState,
    games: List<Game>,
    at: Int,
    onAt: (Int) -> Unit,
    lastId: Int?,
    fr: FocusRequester,
    /** Favorites and Recent: covers of every system in one shape, by Hearth's rule (CoverArt). */
    uniform: Boolean = false,
) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val g = games[at]
    Meta.artVersion
    st.detailsVersion
    val rowState = rememberLazyListState()
    var rowFocused by remember { mutableStateOf(false) }
    LaunchedEffect(at) { runCatching { rowState.animateScrollToItem(at) } }
    LaunchedEffect(g.id) { Meta.ensureArt(ctx, st.scope, g) }
    val details = Meta.details(ctx, g)
    val info =
        listOfNotNull(
            (at + 1).toString() + " / " + games.size,
            systemName(g),
            g.lastPlayedAt?.let { playedLine(ctx, g) },
        ).joinToString(" \u00B7 ")

    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val input = androidx.compose.ui.platform.LocalInputModeManager.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boxH = maxHeight
        // the board: the words just under the header, the covers (160 high on the test screen) under them
        val rowH = (boxH * 0.46f).coerceIn(120.dp, 210.dp)
        Column(Modifier.fillMaxSize().padding(top = 14.dp, bottom = 6.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.padding(horizontal = sidePad()).fillMaxWidth(0.78f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // the name in words: the cover right below already carries the logo
                androidx.compose.foundation.text.BasicText(
                    g.displayName(),
                    style = fireTitle(FireType.SHOWCASE_TITLE, f.text).copy(lineHeight = FireType.SHOWCASE_TITLE * 1.09f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                SubLabel(info, size = FireType.BODY, maxLines = 1)
                val summary = details?.summary
                if (!summary.isNullOrBlank() && boxH > 300.dp) Label(summary, size = FireType.BODY, color = p.text, maxLines = 1)
            }
            Box(
                Modifier.fillMaxWidth()
                    .focusRequester(fr)
                    .onFocusChanged {
                        rowFocused = it.hasFocus
                        // a window that opens here (the Start menu) gives the focus back to the row
                        if (it.hasFocus) LastFocus.focused = fr
                    }
                    .onPreviewKeyEvent { e ->
                        val left = e.key == Key.DirectionLeft
                        val right = e.key == Key.DirectionRight
                        if (!left && !right) return@onPreviewKeyEvent false
                        if (e.type == KeyEventType.KeyDown) {
                            val next = at + if (right) 1 else -1
                            if (next in games.indices) {
                                onAt(next)
                                com.swordfish.lemuroid.app.flint.Sounds.move()
                            } else {
                                com.swordfish.lemuroid.app.flint.Sounds.edge()
                            }
                        }
                        true
                    }
                    .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                        // one press, one sound: a game that starts sounds like a start, a page that opens like A
                        val before = com.swordfish.lemuroid.app.flint.Sounds.count
                        st.openGame(g)
                        if (com.swordfish.lemuroid.app.flint.Sounds.count == before) com.swordfish.lemuroid.app.flint.Sounds.select()
                    }
                    .semantics { contentDescription = g.displayName() }
                    .focusable(),
            ) {
                LazyRow(
                    // as wide as the margin, so the game in front is never dimmed
                    Modifier.fillMaxWidth().height(rowH + FireSpec.EDGE * 2).fireSideFade({ if (rowState.canScrollBackward) 1f else 0f }, { if (rowState.canScrollForward) 1f else 0f }, sidePad()),
                    state = rowState,
                    contentPadding = PaddingValues(horizontal = sidePad(), vertical = FireSpec.EDGE),
                    horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP),
                ) {
                    itemsIndexed(games, key = { _, x -> x.id }) { i, x ->
                        val on = i == at
                        val shape = RoundedCornerShape(14.dp)
                        val ring = Modifier.fireFocus(on && rowFocused, FireFocusKind.Grow, 14.dp, f, anim)
                        // a finger selects and opens a game in one tap
                        val tap =
                            Modifier.clickable {
                                val touch = input.inputMode == androidx.compose.ui.input.InputMode.Touch
                                if (!on) onAt(i)
                                if (on || touch) st.openGame(x)
                            }.semantics { contentDescription = x.displayName() }.then(if (i == 0) Modifier.tourTarget("game") else Modifier)
                        // as Hearth: the game played last is the wide card (its wide picture, about two covers wide), the others
                        // their covers. One rule for the marks: the star at the top right (18, 8 from the edge), "Last played"
                        // at the bottom left (8 from the edge), never in one corner
                        if (x.id == lastId && i == 0) {
                            Box(Modifier.height(rowH).aspectRatio(WIDE).then(ring).clip(shape).background(p.surface2).then(tap)) {
                                WidePicture(x, Modifier.fillMaxSize())
                                CoverMarks(x, lastId)
                            }
                        } else {
                            Box(Modifier.height(rowH).then(ring).clip(shape).then(tap)) {
                                Box(Modifier.fillMaxHeight().aspectRatio(LocalCoverRatio.current)) {
                                    CoverArt(x, 34, uniform = uniform)
                                    CoverMarks(x, lastId)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

/**
 * Showcase held upright: a carousel of covers and the game's page in one. The selected cover is large in the middle, the
 * next ones peek out dimmed, and below it stands all there is about the game (FireGameWords). So A, or a tap on the cover in
 * the middle, starts it; held, it opens the game's menu. A tap on a cover at the side only brings it to the middle.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ShowcasePortrait(
    st: FlintState,
    games: List<Game>,
    at: Int,
    onAt: (Int) -> Unit,
    lastId: Int?,
    fr: FocusRequester,
    /** Favorites and Recent: covers of every system in one shape, by Hearth's rule (CoverArt). */
    uniform: Boolean = false,
) {
    val ctx = LocalContext.current
    val f = LocalFire.current
    val g = games[at]
    st.detailsVersion
    LaunchedEffect(g.id) { Meta.ensureArt(ctx, st.scope, g) }
    val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = at) { games.size }
    // On its way to another game the row passes the ones between. They must not count as selected: that stopped the row
    // halfway, on the wrong game. Only a finger's swipe selects what comes to the middle (Hearth's fix).
    var jumping by remember { mutableStateOf(false) }
    LaunchedEffect(pager.currentPage, jumping) { if (!jumping && pager.currentPage != at) onAt(pager.currentPage) }
    LaunchedEffect(at) {
        if (pager.currentPage != at) {
            jumping = true
            try {
                if (kotlin.math.abs(pager.currentPage - at) > 2) pager.scrollToPage(at) else pager.animateScrollToPage(at)
            } finally {
                jumping = false
            }
        }
    }
    val ratio = LocalCoverRatio.current
    val details = Meta.details(ctx, g)
    val facts = listOfNotNull(details?.released, details?.genre, details?.developer).filter { it.isNotBlank() }.joinToString("  ·  ")
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boxW = maxWidth
        // the cover takes the room there is, the words below it always the same: so the cover keeps its size from game to game
        val tall = maxHeight >= 560.dp
        val coverH =
            if (tall) {
                minOf(maxHeight - FireLogoSpec.WORDS - 126.dp, boxW * FireLogoSpec.SHOWCASE_COVER / ratio)
            } else {
                (maxHeight * 0.40f).coerceIn(190.dp, 340.dp)
            }
        val coverW = coverH * ratio
        Column((if (tall) Modifier.fillMaxSize() else Modifier.fillMaxSize().panelScroll()).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (tall) Spacer(Modifier.weight(1f))
            FocusBox(
                { st.play(g) },
                Modifier.fillMaxWidth().semantics { contentDescription = g.displayName() }.onPreviewKeyEvent { e ->
                    val left = e.key == Key.DirectionLeft
                    val right = e.key == Key.DirectionRight
                    if (!left && !right) return@onPreviewKeyEvent false
                    if (e.type == KeyEventType.KeyDown) {
                        if (right && at < games.lastIndex) onAt(at + 1)
                        if (left && at > 0) onAt(at - 1)
                    }
                    true
                },
                RoundedCornerShape(0.dp),
                focusRequester = fr,
                onLongClick = { st.dialog = Dlg.Options(g) },
                plain = true,
            ) {
                androidx.compose.foundation.pager.HorizontalPager(
                    pager,
                    Modifier.fillMaxWidth().height(coverH + 24.dp),
                    contentPadding = PaddingValues(horizontal = (boxW - coverW) / 2),
                    pageSize = androidx.compose.foundation.pager.PageSize.Fixed(coverW),
                    pageSpacing = 14.dp,
                    verticalAlignment = Alignment.CenterVertically,
                    // the row can ask for a game a moment before the longer or shorter list is here
                    key = { games.getOrNull(it)?.id ?: -1 - it },
                ) { page ->
                    val x = games.getOrNull(page) ?: return@HorizontalPager
                    val off = kotlin.math.abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                    Box(
                        (if (page == 0) Modifier.tourTarget("game") else Modifier).graphicsLayer {
                            val sc = 1f - 0.14f * off
                            scaleX = sc
                            scaleY = sc
                            alpha = 1f - 0.45f * off
                        }.combinedClickable(onLongClick = { if (page == at) st.dialog = Dlg.Options(x) else onAt(page) }) {
                            if (page != at) {
                                onAt(page)
                            } else if (pager.currentPage == page && !pager.isScrollInProgress) {
                                st.play(x)
                            }
                        },
                    ) {
                        Box(Modifier.height(coverH).aspectRatio(ratio).clip(RoundedCornerShape(FireSpec.TILE_RADIUS))) {
                            CoverArt(x, 34, uniform = uniform)
                            CoverMarks(x, lastId)
                        }
                    }
                }
            }
            if (tall) Spacer(Modifier.weight(1f))
            FireGameWords(
                g.displayName(),
                at,
                games.size,
                if (g.lastPlayedAt != null) playedLine(ctx, g) else "Not played yet",
                facts,
                details?.summary,
                f,
                Modifier.padding(horizontal = 28.dp),
                lit = g.lastPlayedAt != null,
            )
            Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                HButton({ st.play(g) }, Modifier.weight(1f), icon = KitIcons.playFilled, label = "Play", kind = BtnKind.Page, size = 50.dp)
                HButton({ st.games.onFavoriteToggle(g, !g.isFavorite) }, icon = KitIcons.star, size = 50.dp)
                HButton({ st.dialog = Dlg.Options(g) }, icon = KitIcons.more, size = 50.dp)
            }
        }
    }
}

@Composable
private fun systemName(g: Game): String? =
    runCatching { GameSystem.findById(g.systemId) }.getOrNull()?.let { stringResource(it.shortTitleResId) }

// ======================= game page =======================

/** A shader by the name the lists have for it. */
private fun shaderName(
    ctx: android.content.Context,
    value: String,
): String {
    val at = ctx.resources.getStringArray(com.swordfish.lemuroid.R.array.pref_key_shader_filter_values).indexOf(value)
    return ctx.resources.getStringArray(com.swordfish.lemuroid.R.array.pref_key_shader_filter_display_names).getOrNull(at) ?: value
}

/** The facts of a game, each a quiet name over its value: beside each other, two by two where they don't fit. */
@Composable
private fun Facts(
    facts: List<Pair<String, String>>,
    sub: androidx.compose.ui.graphics.Color,
) = androidx.compose.ui.layout.Layout({
    facts.forEach { (k, v) ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Label(k, size = FireType.CAPS, color = sub, maxLines = 1)
            Label(v, size = FireType.BODY, weight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}) { parts, c ->
    val gap = 26.dp.roundToPx()
    val between = 8.dp.roundToPx()
    val wanted = parts.map { it.maxIntrinsicWidth(androidx.compose.ui.unit.Constraints.Infinity) }
    val inRow = wanted.sum() + gap * (parts.size - 1) <= c.maxWidth
    val half = ((c.maxWidth - gap) / 2).coerceAtLeast(0)
    val all = parts.map { it.measure(androidx.compose.ui.unit.Constraints(maxWidth = if (inRow) c.maxWidth else half)) }
    if (inRow) {
        layout(c.maxWidth, all.maxOfOrNull { it.height } ?: 0) {
            var x = 0
            all.forEach { it.placeRelative(x, 0); x += it.width + gap }
        }
    } else {
        val rows = all.chunked(2)
        val second = (rows.maxOfOrNull { it[0].width } ?: 0) + gap
        layout(c.maxWidth, rows.sumOf { r -> r.maxOf { it.height } } + between * (rows.size - 1)) {
            var y = 0
            rows.forEach { r ->
                r[0].placeRelative(0, y)
                r.getOrNull(1)?.placeRelative(second, y)
                y += r.maxOf { it.height } + between
            }
        }
    }
}

/**
 * The words of a game's page held sideways, standing at its bottom: the name or logo, the buttons, the facts, the description, the line when
 * it was last played and the game's own core and shader. The buttons and the last line are always whole. Where not all of it fits, the
 * lowest line goes above the hints when it has no room beside them, and the
 * description gives way first (three lines, then two), then the logo (down to two thirds), then the rest of the description, a whole line
 * at a time; at the very last the core and the shader go into the last line.
 */
@Composable
private fun PageWords(
    modifier: Modifier,
    /** Between the name, the buttons and the details. */
    gap: androidx.compose.ui.unit.Dp,
    /** How far below its own room the last line stands, beside the hints. */
    down: androidx.compose.ui.unit.Dp,
    /** How much of the width the details take. */
    share: Float,
    /** The logo's size, null for a written name. */
    logo: androidx.compose.ui.unit.DpSize?,
    title: @Composable (androidx.compose.ui.unit.DpSize?) -> Unit,
    actions: @Composable () -> Unit,
    onWide: (Int) -> Unit,
    facts: (@Composable () -> Unit)?,
    about: String,
    lines: Int,
    /** The last line; true: with the core and the shader in it. */
    last: @Composable (Boolean) -> Unit,
    /** The game's own core and shader; true: each on a line of its own, where one line is too long for the page. */
    info: (@Composable (Boolean) -> Unit)?,
    /** Where the hints begin, when the last line stands beside them. */
    hints: TopOf?,
) {
    val words = androidx.compose.ui.text.rememberTextMeasurer()
    val style = com.swordfish.lemuroid.app.flint.ui.firelight.fireText(FireType.BODY, LocalFire.current.text.copy(alpha = 0.88f), FontWeight.Medium)
        .let { if (lines > 2) it.copy(lineHeight = FireType.BODY * 1.45f) else it }
    var left by remember { mutableStateOf(0f) }
    androidx.compose.ui.layout.SubcomposeLayout(modifier.onGloballyPositioned { left = it.positionInWindow().x }) { c ->
        val all = androidx.compose.ui.unit.Constraints(maxWidth = c.maxWidth)
        val wide = (c.maxWidth * share).roundToInt()
        val part = androidx.compose.ui.unit.Constraints(maxWidth = wide)
        // the lowest line stands beside the hints and ends before them, where it fits there whole. Else all the words end above the hints
        val beside = if (hints == null) wide else minOf(wide, hints.top?.let { (it - left).toInt() - 20.dp.roundToPx() } ?: (c.maxWidth - 290.dp.roundToPx())).coerceAtLeast(0)
        val g = gap.roundToPx()
        val between = 12.dp.roundToPx()

        // how wide they are when nothing is in their way: a cover beside them leaves them that much
        val buttons = subcompose("actions", actions).map { onWide(it.maxIntrinsicWidth(androidx.compose.ui.unit.Constraints.Infinity)); it.measure(all) }
        val own = facts?.let { subcompose("facts", it) }.orEmpty().map { it.measure(part) }
        val endless = androidx.compose.ui.unit.Constraints.Infinity
        val one = info?.let { subcompose("info") { it(false) } }.orEmpty()
        val under = if (one.any { it.maxIntrinsicWidth(endless) > c.maxWidth }) subcompose("info on two lines") { info?.invoke(true) } else one
        val underWide = under.maxOfOrNull { it.maxIntrinsicWidth(endless) } ?: 0
        val name = if (logo == null) subcompose("title") { title(null) }.map { it.measure(all) } else emptyList()
        // only for its height, which is the same with the core and the shader in it: never placed, never read
        val alone = subcompose("high") { Box(Modifier.clearAndSetSemantics { }) { last(false) } }
        val aloneWide = alone.maxOfOrNull { it.maxIntrinsicWidth(endless) } ?: 0
        val line = alone.maxOfOrNull { it.measure(all).height } ?: 0
        val togetherWide = if (under.isEmpty()) 0 else subcompose("together") { Box(Modifier.clearAndSetSemantics { }) { last(true) } }.maxOfOrNull { it.maxIntrinsicWidth(endless) } ?: 0
        // a line has the whole width where nothing stands beside it
        val extra = under.map { it.measure(all) }

        fun high(p: List<androidx.compose.ui.layout.Placeable>) = p.maxOfOrNull { it.height } ?: 0
        val top = logo?.height?.roundToPx() ?: high(name)

        // how high the description is with that many lines at most, and how many it has
        fun text(n: Int) = words.measure(about, style, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, maxLines = n, constraints = part)

        fun rest(
            n: Int,
            merged: Boolean,
        ): Int {
            val d = listOfNotNull(high(own).takeIf { own.isNotEmpty() }, if (n > 0) text(n).size.height else null, line, high(extra).takeIf { extra.isNotEmpty() && !merged })
            return g + high(buttons) + g + d.sum() + between * (d.size - 1)
        }
        var n = 0
        var size = 1f
        var merged = false

        fun fit(room: Int) {
            n = if (about.isBlank()) 0 else text(lines).lineCount
            size = 1f
            merged = false
            if (top + rest(n, false) <= room) return
            n = minOf(n, 2)
            if (logo != null) size = ((room - rest(n, false)).toFloat() / top).coerceIn(LOGO_LEAST, 1f)
            while (n > 0 && top * size + rest(n, false) > room + 1) n--
            merged = extra.isNotEmpty() && top * size + rest(n, false) > room + 1
            // a screen lower than any we know: the buttons and the last line stay, the logo gets as small as it must
            if (logo != null && top * size + rest(n, merged) > room + 1) size = ((room - rest(n, merged)).toFloat() / top).coerceIn(0.3f, size)
        }
        var low = down > 0.dp && (if (under.isEmpty()) aloneWide else underWide) <= beside
        fit(c.maxHeight + if (low) down.roundToPx() else 0)
        // the core and the shader went into the last line, which is too long now
        if (low && merged && togetherWide > beside) {
            low = false
            fit(c.maxHeight)
        }
        val room = c.maxHeight + if (low) down.roundToPx() else 0
        val head = if (logo != null) subcompose("title") { title(if (size < 1f) androidx.compose.ui.unit.DpSize(logo.width * size, logo.height * size) else logo) }.map { it.measure(all) } else name
        val said = if (n == 0) emptyList() else subcompose("about") {
            androidx.compose.foundation.text.BasicText(about, style = style, maxLines = n, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }.map { it.measure(part) }
        val end = subcompose("last") { last(merged) }.map { it.measure(all) }
        val details = listOf(own, said, end, if (merged) emptyList() else extra).filter { it.isNotEmpty() }
        val sum = high(head) + g + high(buttons) + g + details.sumOf { high(it) } + between * (details.size - 1)
        layout(c.maxWidth, c.maxHeight) {
            var y = room - sum
            head.forEach { it.placeRelative(0, y) }
            y += high(head) + g
            buttons.forEach { it.placeRelative(0, y) }
            y += high(buttons) + g
            details.forEach { d ->
                d.forEach { it.placeRelative(0, y) }
                y += high(d) + between
            }
        }
    }
}

/** The smallest a logo gets on a game's page, before the description goes. */
private const val LOGO_LEAST = 2f / 3f

/** The page of one game, as in Hearth's Showcase: hero picture sharp, logo, Continue / Start fresh, favorite, the game's sheet and its details. */
@Composable
fun GamePageScreen(
    st: FlintState,
    gameId: Int,
) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val compact = LocalCompact.current
    val all by remember { st.db.gameDao().flintAllFlow() }.collectAsState(initial = null, context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val g = all?.firstOrNull { it.id == gameId }
    if (all != null && g == null) {
        LaunchedEffect(gameId) { st.back() }
        return
    }
    if (g == null) return
    val lastId = remember(all) { all?.filter { it.lastPlayedAt != null }?.maxByOrNull { it.lastPlayedAt ?: 0L }?.id }
    Meta.artVersion
    st.detailsVersion
    LaunchedEffect(g.id) { Meta.ensureArt(ctx, st.scope, g) }
    val art = Meta.art(ctx, g)
    val hero = fileOf(art.hero)
    val logo = fileOf(art.logo)
    val details = Meta.details(ctx, g)
    // the auto save decides between Continue and Play
    // (taken on the main thread, as everything else that was read: in the tests it would stay on the thread it was read on)
    val autoSave by produceState<Long?>(null, g.id) { withContext(kotlinx.coroutines.Dispatchers.Main.immediate) { value = st.autoSaveAt(g) } }
    val fr = rememberAutoFocus(g.id)
    var actionsPx by remember { mutableStateOf(0) }
    val actionsDp = with(LocalDensity.current) { if (actionsPx > 0) actionsPx.toDp().value else 300f }

    PadEffect(enabled = st.dialog == null) { pad ->
        when (pad) {
            Pad.X -> st.optionsByX(g)
            Pad.Y -> st.games.onFavoriteToggle(g, !g.isFavorite)
            else -> {}
        }
    }

    val meta =
        listOfNotNull(
            details?.released?.let { "Release date" to it },
            details?.genre?.let { "Genre" to it },
            details?.developer?.let { "Developer" to it },
            details?.publisher?.let { "Publisher" to it },
        )
    val shader = FlintPrefs.gameShader(ctx, g.id)
    // the system stands in the header already: here only what this game has of its own (a core, a shader)
    val info = listOfNotNull(
            FlintPrefs.gameCore(ctx, g.id).ifBlank { null }?.let { id -> "Core: " + (com.swordfish.lemuroid.lib.library.CoreID.values().firstOrNull { it.name == id }?.coreDisplayName ?: id) },
            shader.ifBlank { null }?.let { "Shader: " + shaderName(ctx, it) },
        ).joinToString("  ·  ")
    val last =
        listOfNotNull(
            g.lastPlayedAt?.let { playedLine(ctx, g) } ?: "Not played yet",
            autoSave?.let { "Auto save " + agoText(it) },
        ).joinToString("  ·  ")
    val canContinue = autoSave != null

    val played = g.lastPlayedAt != null
    // as Hearth's game page held sideways: the words lie right on the sharp picture, in the kit's palette for that (onArt)
    val onArt = hero != null && !upright()
    val room = LocalPal.current
    val f = if (onArt) LocalFire.current.onArt() else LocalFire.current
    val artPal = if (onArt) Pal(room.bg, f.glass, room.surface2, room.text, f.sub, room.line, room.accent, room.onAccent, room.dark, f.glass) else room
    val hintsAt = remember { TopOf() }
    var buttonsWide by remember { mutableIntStateOf(0) }
    // where the name or the logo begins, as a share of the height: the fade over the picture starts just above it
    var nameTop by remember(g.id) { mutableStateOf(0.46f) }
    val atName = Modifier.onGloballyPositioned { nameTop = it.positionInRoot().y / it.findRootCoordinates().size.height.coerceAtLeast(1) }
    androidx.compose.runtime.CompositionLocalProvider(LocalPal provides artPal, LocalFire provides f, LocalHintsAt provides hintsAt) {
    Box(Modifier.fillMaxSize()) {
        // held upright only a narrow strip of the wide picture would show, blown up to pixels: there it is the soft one of Showcase
        if (upright()) {
            ShowcaseBackdrop(hero, FlintPrefs.showcaseBlur(ctx))
        } else {
            // held sideways, as Hearth's game page: the kit's banner. The picture sharp and in its own colours at the top, more
            // transparent on its way down from just above the name or logo, its colours shining on behind the words (the glow);
            // the plain room behind it. A game without a wide picture keeps the plain room
            ShowcaseBackdrop(null, 0)
            if (hero != null) {
                val dark = room.dark
                FireBanner(
                    nameTop = { nameTop },
                    glow = {
                        AsyncImage(
                            remember(hero, dark) { coil.request.ImageRequest.Builder(ctx).data(hero).allowHardware(false).size(640).transformations(GlowTransformation(dark)).build() },
                            null,
                            Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds,
                            filterQuality = FilterQuality.High,
                        )
                    },
                ) {
                    AsyncImage(
                        remember(hero) { coil.request.ImageRequest.Builder(ctx).data(hero).allowHardware(false).size(coil.size.Size.ORIGINAL).build() },
                        null,
                        Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alignment = FireBannerSpec.ALIGN,
                        filterQuality = FilterQuality.High,
                    )
                }
            }
        }
        Frame(
            "",
            // X opens the game's menu, as the more button does
            listOf((if (canContinue) "A" to "Continue" else "A" to "Play"), "X" to "Options", "Y" to "Favorite", "B" to "Back"),
            // on the picture the system's name and the clock each sit on a label of their own (FireArtLabel)
            headerCenter = {
                Row {
                    if (onArt) com.swordfish.lemuroid.app.flint.ui.firelight.FireArtLabel(f) { Label(systemName(g) ?: "", size = FireType.BODY, maxLines = 1) } else Label(systemName(g) ?: "", size = FireType.BODY, maxLines = 1)
                }
            },
            onArt = onArt,
            // the sign for running work only in the strip, held upright: the page never scrolls, and its words stand in that corner, on a wide screen beside the hints
            pill = null,
            signInBar = false,
        ) {
            // logos come in every shape and often have empty margins: trim them, then the kit says how big (fireLogoSize); it starts
            // where the Play button does
            val logoSize = logo?.let { l -> com.swordfish.lemuroid.app.flint.ui.firelight.fireLogoSize(remember(l) { logoRatio(l) }, actionsDp.dp, compact) }

            @Composable
            fun Title(sized: androidx.compose.ui.unit.DpSize?) {
                if (logo != null && sized != null) {
                    Box(atName.size(sized), contentAlignment = Alignment.Center) {
                        // the same soft halo as behind a written name, in the logo's own shape (Hearth's HaloTransformation)
                        if (onArt) {
                            val lh = sized.height.value
                            val tint = f.bg.toArgb()
                            AsyncImage(
                                remember(logo, tint) { coil.request.ImageRequest.Builder(ctx).data(logo).transformations(TrimTransformation, HaloTransformation(tint)).build() },
                                null,
                                Modifier.requiredSize((sized.width.value + 2 * HaloTransformation.PAD * lh).dp, (lh * (1 + 2 * HaloTransformation.PAD)).dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                        AsyncImage(
                            coil.request.ImageRequest.Builder(ctx).data(logo).transformations(TrimTransformation).build(),
                            g.displayName(),
                            Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                        )
                    }
                } else {
                    // the name with the kit's soft halo on the picture, drawn twice: first only for its wide halo (fireHalos)
                    val halos = if (onArt) com.swordfish.lemuroid.app.flint.ui.firelight.fireHalos(f) else null
                    val style = fireTitle(fireGameTitle(g.displayName(), compact), f.text)
                    Box(atName) {
                        if (halos != null) {
                            androidx.compose.foundation.text.BasicText(
                                g.displayName(),
                                Modifier.clearAndSetSemantics { },
                                style = style.copy(shadow = halos.first),
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        androidx.compose.foundation.text.BasicText(
                            g.displayName(),
                            style = style.copy(shadow = halos?.second),
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            @Composable
            fun FavButton(size: androidx.compose.ui.unit.Dp) {
                HButton({ st.games.onFavoriteToggle(g, !g.isFavorite) }, icon = KitIcons.star, size = size)
            }

            @Composable
            fun Actions() {
                Row(Modifier.onSizeChanged { actionsPx = it.width }, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    // as Hearth's game page: buttons 48 high, Play as a cream pill, the star and more as round buttons
                    HButton({ st.playNow(g, fresh = false) }, focusRequester = fr, icon = KitIcons.playFilled, label = if (canContinue) "Continue" else "Play", kind = BtnKind.Page, size = 48.dp)
                    if (canContinue) HButton({ st.playNow(g, fresh = true) }, icon = KitIcons.restart, label = if (compact) null else "Start fresh", size = 48.dp)
                    FavButton(48.dp)
                    HButton({ st.dialog = Dlg.Options(g) }, icon = KitIcons.more, size = 48.dp)
                }
            }

            @Composable
            fun Status(all: Boolean) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FireEmberDot(played, f)
                    SubLabel(if (all && info.isNotBlank()) "$last  \u00B7  $info" else last, size = FireType.SMALL, maxLines = 1)
                }
            }

            if (upright()) {
                // a way in from another screen (the search): the cover at the same size for every game, then all about it
                FireGameUpright(
                    g.displayName(),
                    meta.map { (k, v) -> FireFact(k, v) },
                    details?.summary,
                    last,
                    f,
                    lit = played,
                    aspect = coverRatioOf(g),
                    bottom = if (compact && !LocalController.current) 96.dp else 14.dp,
                    cover = { mod -> Box(mod.clip(RoundedCornerShape(FireSpec.TILE_RADIUS))) { CoverArt(g, 34); CoverMarks(g, lastId) } },
                    logoBox = { w, h ->
                        FireLogoBox(g.displayName(), f, w, h, titleSize = 46f, logoAspect = if (logo == null) null else 1f, center = true) {
                            AsyncImage(
                                coil.request.ImageRequest.Builder(ctx).data(logo).transformations(TrimTransformation).build(),
                                g.displayName(),
                                Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.Center,
                            )
                        }
                    },
                ) {
                    HButton({ st.playNow(g, fresh = false) }, Modifier.weight(1f), focusRequester = fr, icon = KitIcons.playFilled, label = if (canContinue) "Continue" else "Play", kind = BtnKind.Page, size = 50.dp)
                    if (canContinue) HButton({ st.playNow(g, fresh = true) }, icon = KitIcons.restart, size = 50.dp)
                    FavButton(50.dp)
                    HButton({ st.dialog = Dlg.Options(g) }, icon = KitIcons.more, size = 50.dp)
                }
            } else {
                Row(Modifier.fillMaxSize().padding(horizontal = sidePad(), vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(if (compact) 20.dp else 28.dp), verticalAlignment = Alignment.Bottom) {
                    if (hero == null) {
                        // the game's own system shape; a 4:3 cover a little lower than the others (0.62 of the height, as Hearth),
                        // so the words beside it keep their room
                        val pageRatio = coverRatioOf(g)
                        // and on a narrow screen no wider than a third of it
                        val most = LocalScreenSize.current.let { it.width.value / 3f / pageRatio / (it.height.value - 136f).coerceAtLeast(1f) }
                        val high = (if (kotlin.math.abs(pageRatio - 4f / 3f) < 0.01f) 0.62f else 0.8f).let { if (compact) minOf(it, most) else it }
                        // nor so wide that a button beside it is cut (Continue on a square screen)
                        val left = LocalScreenSize.current.width - sidePad() * 2 - (if (compact) 20.dp else 28.dp) - with(LocalDensity.current) { buttonsWide.toDp() }
                        val beside = left.value / pageRatio / (LocalScreenSize.current.height.value - if (showHints()) 136f else 80f).coerceAtLeast(1f)
                        Box(Modifier.fillMaxHeight(minOf(high, beside).coerceAtLeast(0.2f)).aspectRatio(pageRatio).align(Alignment.Bottom).clip(RoundedCornerShape(20.dp))) { CoverArt(g, 34); CoverMarks(g, lastId) }
                    }
                    // on a picture the words stand lower, down to the height of the hints, so more of it stays free (Hearth)
                    // (a narrow screen's hints take the whole width, so there the words end above them)
                    val beside = onArt && !compact
                    PageWords(
                        Modifier.weight(1f).fillMaxHeight(),
                        gap = if (compact) 12.dp else 16.dp,
                        down = if (beside) 36.dp else 0.dp,
                        // no further than the picture is toned down
                        share = if (compact) 1f else if (hero != null) 0.62f else 0.8f,
                        logo = logoSize,
                        title = { Title(it) },
                        actions = { Actions() },
                        onWide = { buttonsWide = it },
                        facts = if (meta.isEmpty()) null else ({ Facts(meta, f.sub) }),
                        about = details?.summary.orEmpty(),
                        lines = if (LocalScreenSize.current.height < 440.dp) 2 else 3,
                        last = { Status(it) },
                        info = if (info.isBlank()) null else ({ two -> SubLabel(if (two) info.replace("  \u00B7  ", "\n") else info, size = FireType.SMALL, maxLines = if (two) 2 else 1) }),
                        hints = hintsAt.takeIf { beside },
                    )
                }
            }
        }
    }
    }
}

/** A soft halo in the shape of a logo (Hearth's code): a wide one and a close one in [tint], around the picture. [lightOnly]: a dark logo gets none. */
internal class HaloTransformation(private val tint: Int, private val lightOnly: Boolean = false) : coil.transform.Transformation {
    override val cacheKey: String = "halo-v1-$tint-$lightOnly"

    /** Most of what one sees of [b] is light. */
    private fun light(b: android.graphics.Bitmap): Boolean {
        var sum = 0.0
        var all = 0.0
        val step = maxOf(1, minOf(b.width, b.height) / 40)
        for (y in 0 until b.height step step) for (x in 0 until b.width step step) {
            val p = b.getPixel(x, y)
            val a = (p ushr 24) / 255.0
            sum += a * (0.2126 * ((p shr 16) and 255) + 0.7152 * ((p shr 8) and 255) + 0.0722 * (p and 255)) / 255
            all += a
        }
        return all > 0 && sum / all > 0.6
    }

    override suspend fun transform(
        input: android.graphics.Bitmap,
        size: coil.size.Size,
    ): android.graphics.Bitmap {
        val pad = Math.round(input.height * PAD)
        val out = android.graphics.Bitmap.createBitmap(input.width + 2 * pad, input.height + 2 * pad, android.graphics.Bitmap.Config.ARGB_8888)
        if (lightOnly && !light(input)) return out
        val c = android.graphics.Canvas(out)
        val shape = input.extractAlpha()
        // the wide one, then the close one
        for ((share, strength) in listOf(0.55f to 0.75f, 0.18f to 0.45f)) {
            c.drawBitmap(
                shape, pad.toFloat(), pad.toFloat(),
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = tint
                    alpha = (strength * 255).toInt()
                    maskFilter = android.graphics.BlurMaskFilter(pad * share, android.graphics.BlurMaskFilter.Blur.NORMAL)
                },
            )
        }
        return out
    }

    companion object {
        const val PAD = 0.3f
    }
}

/** "4 min ago", "yesterday", "3 days ago". */
fun agoText(at: Long): String {
    val min = ((System.currentTimeMillis() - at) / 60_000L).coerceAtLeast(0)
    return when {
        min < 1 -> "just now"
        min < 60 -> "$min min ago"
        min < 24 * 60 -> (min / 60).toString() + " h ago"
        min < 48 * 60 -> "yesterday"
        else -> (min / (24 * 60)).toString() + " days ago"
    }
}

// ---------- pictures: a real blur and trimmed logos (Hearth's code) ----------

/**
 * A real blur at the picture's own size: shrunk a little, blurred with three box passes (close to a Gaussian) and stretched
 * back to its original width and height. The blur is smooth, so the stretch shows no blocks; edges are clamped, so no dark bands.
 * [level] is the Background blur setting (0 to 30).
 */
/**
 * A cover blurred behind itself where a game has no wide picture: as the guide says, with Coil's [BlurTransformation] and
 * the Background blur setting (0 to 30), never with Compose's own blur.
 */
@Composable
fun BlurredCover(
    cover: Any?,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val blur = FlintPrefs.showcaseBlur(ctx)
    val req = coil.request.ImageRequest.Builder(ctx).data(cover).allowHardware(false)
    AsyncImage(if (blur <= 0) req.build() else req.transformations(BlurTransformation(blur)).build(), null, modifier, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
}

class BlurTransformation(private val level: Int) : coil.transform.Transformation {
    override val cacheKey: String = "blur-v1-$level"

    override suspend fun transform(
        input: android.graphics.Bitmap,
        size: coil.size.Size,
    ): android.graphics.Bitmap {
        val w = input.width
        val h = input.height
        // the spread in pixels of the full-size picture: about 2% of its width at the default of 12
        val sigma = level * w / 600f
        val f = if (sigma >= 16f) 4 else if (sigma >= 6f) 2 else 1
        var small = input
        // shrink in halving steps so no detail is skipped, then to the exact working size
        while (small.width / 2 >= w / f && f > 1) small = android.graphics.Bitmap.createScaledBitmap(small, small.width / 2, (small.height / 2).coerceAtLeast(1), true)
        val sw = (w / f).coerceAtLeast(1)
        val sh = (h / f).coerceAtLeast(1)
        if (small.width != sw || small.height != sh) small = android.graphics.Bitmap.createScaledBitmap(small, sw, sh, true)
        val px = IntArray(sw * sh)
        small.getPixels(px, 0, sw, 0, 0, sw, sh)
        val r = Math.round(sigma / f).coerceAtLeast(1)
        repeat(3) { boxBlur(px, sw, sh, r) }
        val blurred = android.graphics.Bitmap.createBitmap(sw, sh, android.graphics.Bitmap.Config.ARGB_8888)
        blurred.setPixels(px, 0, sw, 0, 0, sw, sh)
        return if (f == 1) blurred else android.graphics.Bitmap.createScaledBitmap(blurred, w, h, true)
    }
}

/** One box blur of radius [r] over ARGB pixels: along each row, then down each column, with the edge pixels repeated. */
private fun boxBlur(
    px: IntArray,
    w: Int,
    h: Int,
    r: Int,
) {
    val tmp = IntArray(px.size)
    boxPass(px, tmp, w, h, r, true)
    boxPass(tmp, px, w, h, r, false)
}

private fun boxPass(
    src: IntArray,
    dst: IntArray,
    w: Int,
    h: Int,
    r: Int,
    horizontal: Boolean,
) {
    val lines = if (horizontal) h else w
    val len = if (horizontal) w else h
    val step = if (horizontal) 1 else w
    val div = 2 * r + 1
    for (l in 0 until lines) {
        val base = if (horizontal) l * w else l
        var a = 0
        var rr = 0
        var g = 0
        var b = 0
        for (i in -r..r) {
            val c = src[base + step * i.coerceIn(0, len - 1)]
            a += c ushr 24
            rr += (c shr 16) and 255
            g += (c shr 8) and 255
            b += c and 255
        }
        for (i in 0 until len) {
            dst[base + step * i] = ((a / div) shl 24) or ((rr / div) shl 16) or ((g / div) shl 8) or (b / div)
            val add = src[base + step * (i + r + 1).coerceAtMost(len - 1)]
            val rem = src[base + step * (i - r).coerceAtLeast(0)]
            a += (add ushr 24) - (rem ushr 24)
            rr += ((add shr 16) and 255) - ((rem shr 16) and 255)
            g += ((add shr 8) and 255) - ((rem shr 8) and 255)
            b += (add and 255) - (rem and 255)
        }
    }
}

/** The box around the visible (not transparent) part of a picture: left, top, right, bottom. */
private fun visibleBounds(bmp: android.graphics.Bitmap): IntArray {
    val w = bmp.width
    val h = bmp.height
    var l = w
    var t = h
    var r = -1
    var b = -1
    val row = IntArray(w)
    for (y in 0 until h) {
        bmp.getPixels(row, 0, w, 0, y, w, 1)
        for (x in 0 until w) {
            if ((row[x] ushr 24) > 12) {
                if (x < l) l = x
                if (x > r) r = x
                if (y < t) t = y
                b = y
            }
        }
    }
    return if (r < l || b < t) intArrayOf(0, 0, w, h) else intArrayOf(l, t, r + 1, b + 1)
}

/** Width over height of the visible part of a logo file. */
internal fun logoRatio(f: File): Float =
    runCatching {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(f.path, o)
        var sample = 1
        while (maxOf(o.outWidth, o.outHeight) / sample > 400) sample *= 2
        val bmp = android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })!!
        val v = visibleBounds(bmp)
        (v[2] - v[0]).toFloat() / (v[3] - v[1]).coerceAtLeast(1)
    }.getOrDefault(3f)

/** Cuts the empty margins off a logo. */
internal object TrimTransformation : coil.transform.Transformation {
    override val cacheKey: String = "trim-v1"

    override suspend fun transform(
        input: android.graphics.Bitmap,
        size: coil.size.Size,
    ): android.graphics.Bitmap {
        val v = visibleBounds(input)
        if (v[0] == 0 && v[1] == 0 && v[2] == input.width && v[3] == input.height) return input
        return android.graphics.Bitmap.createBitmap(input, v[0], v[1], v[2] - v[0], v[3] - v[1])
    }
}

/** A picture's own colours without its shapes, see the kit's fireGlow (as Hearth's GlowTransformation). */
private class GlowTransformation(private val dark: Boolean) : coil.transform.Transformation {
    override val cacheKey: String = "glow-v1-$dark"

    override suspend fun transform(
        input: android.graphics.Bitmap,
        size: coil.size.Size,
    ): android.graphics.Bitmap = fireGlow(input, dark)
}
