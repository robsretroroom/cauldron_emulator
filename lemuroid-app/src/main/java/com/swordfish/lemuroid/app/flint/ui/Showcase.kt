package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSidewaysVeil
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
    /** A game's own page held sideways: the picture in its own colours, toned down only behind the words (FireSidewaysVeil). */
    clear: Boolean = false,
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
                    val req = coil.request.ImageRequest.Builder(ctx).data(hero).allowHardware(false).size(coil.size.Size.ORIGINAL)
                    val model = if (blur <= 0) req.build() else req.transformations(BlurTransformation(blur)).build()
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // one even veil over the whole picture, so text reads on any artwork; stronger on Light
                    if (!clear) Box(Modifier.fillMaxSize().background(f.bg.copy(alpha = if (f.isDark) 0.42f else 0.72f)))
                }
            },
        clear = clear,
    )
}

/** Behind the whole library screen while Showcase is the style: follows the focused game after a short pause. */
@Composable
fun ShowcaseBackground(game: Game?) {
    val ctx = LocalContext.current
    Meta.artVersion
    var bgId by remember { mutableStateOf<Int?>(null) }
    var bgGame by remember { mutableStateOf<Game?>(null) }
    LaunchedEffect(game?.id) {
        // scrolling quickly does not flicker: the background changes once the focus rests
        delay(300)
        bgId = game?.id
        bgGame = game
    }
    val blur = FlintPrefs.showcaseBlur(ctx)
    Crossfade(bgId, label = "showcaseBg") { id ->
        val g = if (id == bgGame?.id) bgGame else null
        ShowcaseBackdrop(g?.let { fileOf(Meta.art(ctx, it).hero) }, blur)
    }
}

@Composable
private fun LastPlayedChip(modifier: Modifier = Modifier) {
    val f = LocalFire.current
    Box(modifier.clip(RoundedCornerShape(50)).background(f.accent).padding(horizontal = 10.dp, vertical = 3.dp)) {
        Label("Last played", size = 12, color = f.onAccent, weight = FontWeight.SemiBold)
    }
}

/** A favourite's star in its own gold, on a dark round so it reads on any cover. */
@Composable
private fun FavStar(modifier: Modifier = Modifier) {
    Box(modifier.size(28.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(0x99000000)), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(FlintIcons.favorite, contentDescription = "Favorite", tint = FavoriteGold, modifier = Modifier.size(16.dp))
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
        ).joinToString("  ·  ")

    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val input = androidx.compose.ui.platform.LocalInputModeManager.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boxH = maxHeight
        val rowH = (boxH * 0.5f).coerceIn(120.dp, 210.dp)
        Column(Modifier.fillMaxSize().padding(vertical = 6.dp), verticalArrangement = Arrangement.Bottom) {
            Column(Modifier.padding(horizontal = sidePad())) {
                // the name in words: the cover right below already carries the logo
                androidx.compose.foundation.text.BasicText(
                    g.displayName(),
                    Modifier.padding(bottom = 6.dp),
                    style = fireTitle(36.sp, f.text).copy(lineHeight = 36.sp),
                    maxLines = if (boxH > 290.dp) 2 else 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                SubLabel(info, Modifier.padding(bottom = 4.dp), 14, 1)
                val summary = details?.summary
                if (!summary.isNullOrBlank() && boxH > 330.dp) {
                    Label(summary, Modifier.fillMaxWidth(0.7f).padding(bottom = 8.dp), 14, p.text.copy(alpha = 0.85f), maxLines = 2)
                } else {
                    Spacer(Modifier.height(6.dp))
                }
            }
            Box(
                Modifier.fillMaxWidth()
                    .focusRequester(fr)
                    .onFocusChanged { rowFocused = it.hasFocus }
                    .onPreviewKeyEvent { e ->
                        val left = e.key == Key.DirectionLeft
                        val right = e.key == Key.DirectionRight
                        if (!left && !right) return@onPreviewKeyEvent false
                        if (e.type == KeyEventType.KeyDown) {
                            if (right && at < games.lastIndex) {
                                onAt(at + 1)
                                com.swordfish.lemuroid.app.flint.Sounds.move()
                            }
                            if (left && at > 0) {
                                onAt(at - 1)
                                com.swordfish.lemuroid.app.flint.Sounds.move()
                            }
                        }
                        true
                    }
                    .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                        com.swordfish.lemuroid.app.flint.Sounds.select()
                        st.openGame(g)
                    }
                    .focusable(),
            ) {
                LazyRow(
                    Modifier.fillMaxWidth().height(rowH + 2 * FireSpec.EDGE),
                    state = rowState,
                    contentPadding = PaddingValues(horizontal = sidePad(), vertical = FireSpec.EDGE),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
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
                            }.then(if (i == 0) Modifier.tourTarget("game") else Modifier)
                        if (x.id == lastId && i == 0) {
                            // the wide capsule of the game played last; without one the cover sits on its own blurred copy
                            val a = Meta.art(ctx, x)
                            val wide = fileOf(a.wide) ?: fileOf(a.hero)
                            Box(Modifier.height(rowH).aspectRatio(WIDE).then(ring).clip(shape).background(f.solid).then(tap)) {
                                if (wide != null) {
                                    AsyncImage(wide, x.displayName(), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                } else {
                                    val url = x.displayCoverUrl()
                                    if (url != null) {
                                        val req = coil.request.ImageRequest.Builder(ctx).data(url).allowHardware(false).transformations(BlurTransformation(20)).build()
                                        AsyncImage(req, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    }
                                    Cover(x, Modifier.fillMaxHeight().align(Alignment.Center))
                                }
                                LastPlayedChip(Modifier.align(Alignment.BottomStart).padding(10.dp))
                                if (x.isFavorite) FavStar(Modifier.align(Alignment.TopEnd).padding(10.dp))
                            }
                        } else {
                            Box(Modifier.height(rowH).then(ring).clip(shape).then(tap)) {
                                Box(Modifier.fillMaxHeight().aspectRatio(LocalCoverRatio.current)) { CoverArt(x, 34) }
                                if (x.isFavorite) FavStar(Modifier.align(Alignment.TopEnd).padding(8.dp))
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
        Column((if (tall) Modifier.fillMaxSize() else Modifier.fillMaxSize().verticalScroll(rememberScrollState())).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (tall) Spacer(Modifier.weight(1f))
            FocusBox(
                { st.play(g) },
                Modifier.fillMaxWidth().onPreviewKeyEvent { e ->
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
                    key = { games[it].id },
                ) { page ->
                    val x = games[page]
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
                        Box(Modifier.height(coverH).aspectRatio(ratio).clip(RoundedCornerShape(FireSpec.TILE_RADIUS))) { CoverArt(x, 34) }
                        if (x.id == lastId) LastPlayedChip(Modifier.align(Alignment.TopStart).padding(8.dp))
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
                HButton({ st.play(g) }, Modifier.weight(1f), icon = FlintIcons.play, label = "Play", kind = BtnKind.Primary, size = 50.dp)
                HButton({ st.games.onFavoriteToggle(g, !g.isFavorite) }, icon = if (g.isFavorite) FlintIcons.favorite else FlintIcons.favoriteOff, size = 50.dp)
                HButton({ st.dialog = Dlg.Options(g) }, icon = FlintIcons.more, size = 50.dp)
            }
        }
    }
}

@Composable
private fun systemName(g: Game): String? =
    runCatching { GameSystem.findById(g.systemId) }.getOrNull()?.let { stringResource(it.shortTitleResId) }

// ======================= game page =======================

/** The page of one game, as in Hearth's Showcase: hero picture sharp, logo, Continue / Start fresh, favorite, the game's sheet and its details. */
@Composable
fun GamePageScreen(
    st: FlintState,
    gameId: Int,
) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val compact = LocalCompact.current
    val all by remember { st.db.gameDao().flintAllFlow() }.collectAsState(initial = null)
    val g = all?.firstOrNull { it.id == gameId }
    if (all != null && g == null) {
        LaunchedEffect(gameId) { st.back() }
        return
    }
    if (g == null) return
    Meta.artVersion
    st.detailsVersion
    LaunchedEffect(g.id) { Meta.ensureArt(ctx, st.scope, g) }
    val art = Meta.art(ctx, g)
    val hero = fileOf(art.hero)
    val logo = fileOf(art.logo)
    val details = Meta.details(ctx, g)
    // the auto save decides between Continue and Play
    val autoSave by produceState<Long?>(null, g.id) { value = st.autoSaveAt(g) }
    val fr = rememberAutoFocus(g.id)
    var actionsPx by remember { mutableStateOf(0) }
    val actionsDp = with(LocalDensity.current) { if (actionsPx > 0) actionsPx.toDp().value else 300f }

    PadEffect(enabled = st.dialog == null) { pad ->
        when (pad) {
            Pad.X -> st.dialog = Dlg.Options(g)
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
    val info = listOfNotNull(systemName(g), FlintPrefs.gameCore(ctx, g.id).ifBlank { null }, shader.ifBlank { null }?.let { "$it shader" }).joinToString("  ·  ")
    val last =
        listOfNotNull(
            g.lastPlayedAt?.let { playedLine(ctx, g) } ?: "Not played yet",
            autoSave?.let { "Auto save " + agoText(it) },
        ).joinToString("  ·  ")
    val canContinue = autoSave != null

    val f = LocalFire.current
    val played = g.lastPlayedAt != null
    Box(Modifier.fillMaxSize()) {
        // held upright only a narrow strip of the wide picture would show, blown up to pixels: there it is the soft one of Showcase
        if (upright()) {
            ShowcaseBackdrop(hero, FlintPrefs.showcaseBlur(ctx))
        } else {
            // held sideways it is sharp and in its own colours, toned down only behind the words
            ShowcaseBackdrop(hero, 0, clear = true)
            if (hero != null) FireSidewaysVeil(f, wide = !details?.summary.isNullOrBlank())
        }
        Frame(
            "",
            listOf((if (canContinue) "A" to "Continue" else "A" to "Play"), "X" to "Game", "Y" to "Favorite", "B" to "Back"),
            headerCenter = { SubLabel(systemName(g) ?: "", size = 15, maxLines = 1) },
            status = !compact && !upright(),
        ) {
            @Composable
            fun Title() {
                if (logo != null) {
                    // logos come in every shape and often have empty margins: trim them, then size by area so a wide
                    // wordmark and a tall emblem look about equally big (Hearth's rule)
                    val ratio = remember(logo) { logoRatio(logo) }.coerceIn(0.4f, 8f)
                    val k = if (compact) 0.75f else 1f
                    val area = 30000f * (if (ratio > 1.5f) Math.pow((1.5f / ratio).toDouble(), 0.4).toFloat() else 1f)
                    val h = (kotlin.math.sqrt(area / ratio) * k).coerceIn(36f * k, 150f * k)
                    val edge = 7f
                    val w = (h * ratio).coerceAtMost(actionsDp + 2 * edge)
                    AsyncImage(
                        coil.request.ImageRequest.Builder(ctx).data(logo).transformations(TrimTransformation).build(),
                        g.displayName(),
                        Modifier.offset(x = (-edge).dp).height((w / ratio).dp).width(w.dp),
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.CenterStart,
                    )
                } else {
                    androidx.compose.foundation.text.BasicText(
                        g.displayName(),
                        style = fireTitle(if (compact) 28.sp else 44.sp, f.text),
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }

            @Composable
            fun FavButton(size: androidx.compose.ui.unit.Dp) {
                HButton({ st.games.onFavoriteToggle(g, !g.isFavorite) }, icon = if (g.isFavorite) FlintIcons.favorite else FlintIcons.favoriteOff, size = size)
            }

            @Composable
            fun Actions() {
                Row(Modifier.onSizeChanged { actionsPx = it.width }, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    HButton({ st.playNow(g, fresh = false) }, focusRequester = fr, icon = FlintIcons.play, label = if (canContinue) "Continue" else "Play", kind = BtnKind.Primary, size = 48.dp)
                    if (canContinue) HButton({ st.playNow(g, fresh = true) }, icon = FlintIcons.restart, label = if (compact) null else "Start fresh", size = 48.dp)
                    FavButton(48.dp)
                    HButton({ st.dialog = Dlg.Options(g) }, icon = FlintIcons.more, size = 48.dp)
                }
            }

            @Composable
            fun Status() {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FireEmberDot(played, f)
                    SubLabel(last, size = 13, maxLines = 1)
                }
            }

            @Composable
            fun Details(modifier: Modifier) {
                Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (meta.isNotEmpty()) {
                        if (compact) {
                            Column {
                                meta.forEach { (k, v) ->
                                    androidx.compose.foundation.text.BasicText(k.uppercase(), style = fireCaps(f.sub), maxLines = 1)
                                    Label(v, size = 15, maxLines = 2)
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                                meta.forEach { (k, v) ->
                                    Column {
                                        androidx.compose.foundation.text.BasicText(k.uppercase(), style = fireCaps(f.sub), maxLines = 1)
                                        Spacer(Modifier.height(2.dp))
                                        Label(v, size = 16, weight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    if (!details?.summary.isNullOrBlank()) Label(details?.summary ?: "", size = 15, color = f.text.copy(alpha = 0.92f), maxLines = if (compact) 6 else 3)
                    Status()
                    if (info.isNotBlank()) SubLabel(info, size = 13, maxLines = 1)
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
                    aspect = LocalCoverRatio.current,
                    bottom = if (compact && !LocalController.current) 96.dp else 14.dp,
                    cover = { mod -> Box(mod.clip(RoundedCornerShape(FireSpec.TILE_RADIUS))) { CoverArt(g, 34) } },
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
                    HButton({ st.playNow(g, fresh = false) }, Modifier.weight(1f), focusRequester = fr, icon = FlintIcons.play, label = if (canContinue) "Continue" else "Play", kind = BtnKind.Primary, size = 50.dp)
                    if (canContinue) HButton({ st.playNow(g, fresh = true) }, icon = FlintIcons.restart, size = 50.dp)
                    FavButton(50.dp)
                    HButton({ st.dialog = Dlg.Options(g) }, icon = FlintIcons.more, size = 50.dp)
                }
            } else if (compact) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (hero == null) Cover(g, Modifier.height(170.dp))
                    Title()
                    Actions()
                    Details(Modifier.fillMaxWidth())
                }
            } else {
                Row(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.Bottom) {
                    if (hero == null) {
                        Box(Modifier.fillMaxHeight(0.8f).aspectRatio(LocalCoverRatio.current).align(Alignment.Bottom).clip(RoundedCornerShape(20.dp))) { CoverArt(g, 34) }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Title()
                        Actions()
                        // no further than the picture is toned down
                        Details(Modifier.fillMaxWidth(if (hero != null) 0.62f else 0.8f))
                    }
                }
            }
        }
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
private fun logoRatio(f: File): Float =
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
private object TrimTransformation : coil.transform.Transformation {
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
