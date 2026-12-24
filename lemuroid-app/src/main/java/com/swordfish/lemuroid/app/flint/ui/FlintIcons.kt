package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Line icons on a 24 by 24 grid, drawn like Hearth's (1.8 stroke, round ends).
 * Where Hearth has an icon with the same meaning, it is Hearth's own path. Every icon here means one thing only,
 * in Cauldron and in Hearth: an icon Hearth uses for something unrelated is never reused for something else.
 */
object FlintIcons {
    private fun icon(
        name: String,
        vararg paths: String,
    ): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach {
            b.addPath(
                addPathNodes(it),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    // ---- Hearth's icons, same meaning ----
    val back = icon("back", "M15 5l-7 7 7 7")
    val search = icon("search", "M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0", "M20 20l-4-4")
    val settings = icon("settings", "M4 7h9M17 7h3M4 17h3M11 17h9", "M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val grid = icon("grid", "M4 4h6.5v6.5H4z", "M13.5 4H20v6.5h-6.5z", "M4 13.5h6.5V20H4z", "M13.5 13.5H20V20h-6.5z")
    val list = icon("list", "M4 6h16M4 12h16M4 18h16")
    val play = icon("play", "M8 5l11 7-11 7z")
    val close = icon("close", "M6 6l12 12M18 6L6 18")
    val rescan = icon("rescan", "M3 6h6l2 2h10v11H3z", "M12 13.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0", "M16.5 16l2 2")
    val theme = icon("theme", "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18", "M12 3v18")
    val hide = icon("hide", "M3 3l18 18", "M10.6 6.2A9.6 9.6 0 0 1 12 6c6 0 10 6 10 6a17 17 0 0 1-3 3.6M6.5 7.6A16 16 0 0 0 2 12s4 7 10 7a9.7 9.7 0 0 0 4-.8")
    val favorite = icon("favorite", "M12 3l2.7 5.6 6.1.8-4.5 4.3 1.1 6.1L12 16.8l-5.4 3 1.1-6.1L3.2 9.4l6.1-.8z")
    val hearth = icon("hearth", "M5 21V11a7 7 0 0 1 14 0v10", "M12 8c.8 2.4 3 3.4 3 6.2a3 3 0 0 1-6 0c0-1.6.8-2.5 1.3-3.4.4.6.7.9.7 1.6.6-1.3.8-2.6 1-4.4z")
    val more = icon("more", "M5 12h.01M12 12h.01M19 12h.01")
    val check = icon("check", "M5 12.5l4.5 4.5L19 7.5")

    // ---- Cauldron's own: Hearth has none with this meaning ----
    val flint = icon("cauldron", "M4.5 9h15", "M5.5 9c0 5.5 2.9 8.5 6.5 8.5s6.5-3 6.5-8.5", "M8 17l-1.5 3M16 17l1.5 3", "M10 5.5h.01M13.5 4h.01")
    val save = icon("save", "M5 4h11l3 3v13H5z", "M8 4v5h7V4", "M8 20v-6h8v6")
    val load = icon("load", "M12 4v10", "M8 10l4 4 4-4", "M4 15v4h16v-4")
    val states = icon("states", "M8.5 8h8.5l3 3v9H8.5z", "M11.5 8v3.5h5V8", "M11.5 20v-4.5h5.5V20", "M5.5 16.5V4.5h9")
    val display = icon("display", "M4 4.5h16a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-10a1 1 0 0 1 1-1z", "M6.5 8.5h11M6.5 12.5h11", "M9 20.5l3-4 3 4")
    val pad = icon("pad", "M9 3h6v6h6v6h-6v6H9v-6H3V9h6z")
    val chip = icon("chip", "M8.5 7h7a1.5 1.5 0 0 1 1.5 1.5v7a1.5 1.5 0 0 1-1.5 1.5h-7A1.5 1.5 0 0 1 7 15.5v-7A1.5 1.5 0 0 1 8.5 7z", "M10 3v4M14 3v4M10 17v4M14 17v4M3 10h4M3 14h4M17 10h4M17 14h4")
    val restart = icon("restart", "M5 12a7 7 0 1 0 2.05-4.95", "M4 4v4.5h4.5", "M10.5 9.5l4 2.5-4 2.5z")
    val disk = icon("disk", "M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0 -16", "M12 10a2 2 0 1 0 0 4a2 2 0 1 0 0 -4")
    val camera = icon("camera", "M4 8h3l2-3h6l2 3h3v11H4z", "M12 9.5a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0 -7")
    val quit = icon("quit", "M14 4h5v16h-5", "M10 8l-4 4 4 4M6 12h10")
    val sort = icon("sort", "M4 6h9M4 12h6M4 18h3", "M17 5v14M14 16l3 3 3-3")
    val filter = icon("filter", "M4 5h16l-6 7.5V18l-4 2v-7.5z")
    val clock = icon("clock", "M5 13a7 7 0 1 0 14 0a7 7 0 1 0 -14 0", "M12 9v4l2.5 1.5", "M10 3h4M12 3v3")
    val drop = icon("drop", "M12 3.5c3 4 6 7.3 6 10.7a6 6 0 0 1-12 0c0-3.4 3-6.7 6-10.7z")
    val cover = icon("cover", "M7 3.5h10a1 1 0 0 1 1 1v15a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1v-15a1 1 0 0 1 1-1z", "M9 16.5h6")
    val label = icon("label", "M5 6h14M12 6v13")
    val folder = icon("folder", "M3 6h6l2 2h10v11H3z")
    val newFolder = icon("newFolder", "M3 6h6l2 2h10v11H3z", "M12 11v5M9.5 13.5h5")
    val key = icon("key", "M4 14a4 4 0 1 0 8 0a4 4 0 1 0 -8 0", "M11 11.5l9-6", "M17 7.5l2 3")
    val order = icon("order", "M10 6h10M10 12h10M10 18h10", "M4 5l1.5-1v5", "M4 15.5a1.5 1.5 0 0 1 3 0c0 1.5-3 2.5-3 3.5h3")
    val art = icon("art", "M4 5h16v14H4z", "M4 16l5-5 4 4 3-3 4 4", "M15 9h.01")
    val bios = icon("bios", "M7 3h7l4 4v14H7z", "M14 3v4h4", "M10 12h5M10 16h5")
    val confirm = icon("confirm", "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18", "M9.5 15.5l2.5-7 2.5 7M10.3 13.3h3.4")
    val learn = icon("learn", "M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0 -16", "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0 -6")
    val touch = icon("touch", "M9 11V5.5a1.5 1.5 0 0 1 3 0V11M12 10.5V9a1.5 1.5 0 0 1 3 0v2M15 10.5a1.5 1.5 0 0 1 3 0V15a6 6 0 0 1-6 6h-1a6 6 0 0 1-5-2.7L4 15.5a1.5 1.5 0 0 1 2.4-1.8L9 16")
    val edit = icon("edit", "M4 20h4l11-11-4-4L4 16z", "M13 7l4 4")
    val rumble = icon("rumble", "M7 9h10a3 3 0 0 1 3 3v1a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3v-1a3 3 0 0 1 3-3z", "M1.5 9v6M22.5 9v6")
    val shortcuts = icon("shortcuts", "M3 7h18v10H3z", "M7 11h.01M11 11h.01M15 11h.01M8 14h8")
    val saveFolder = icon("saveFolder", "M3 6h6l2 2h10v11H3z", "M10.5 11.5h5l1.5 1.5v4h-6.5z")
    val autosave = icon("autosave", "M5 4h11l3 3v13H5z", "M12 10.5v3.5l2.2 1.3")
    val bgPause = icon("bgPause", "M3 5h18v12H3z", "M10 9v4M14 9v4", "M8 21h8")
    val backup = icon("backup", "M3 4h18v4H3z", "M5 8v12h14V8", "M12 17v-6M9.5 13.5L12 11l2.5 2.5")
    val restore = icon("restore", "M3 4h18v4H3z", "M5 8v12h14V8", "M12 11v6M9.5 14.5L12 17l2.5-2.5")
    val sync = icon("sync", "M20 11a8 8 0 0 0-14-5l-2 2", "M4 13a8 8 0 0 0 14 5l2-2", "M4 4v4h4", "M20 20v-4h-4")
    val motion = icon("motion", "M4 12h10", "M4 7h6", "M4 17h6", "M14 7l6 5-6 5")
    /** A bell, as Hearth's quick menu draws notifications. */
    val bell = icon("bell", "M6 9a6 6 0 0 1 12 0c0 6 2.5 7.5 2.5 7.5h-17S6 15 6 9", "M10 20a2 2 0 0 0 4 0")
    val sound = icon("sound", "M4 9.5h3.5L12 6v12l-4.5-3.5H4z", "M16 9.5a3.5 3.5 0 0 1 0 5")
    val soundStyle = icon("soundStyle", "M9 18V6l10-2v12", "M5 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0")
    val mute = icon("mute", "M4 9.5h3.5L12 6v12l-4.5-3.5H4z", "M16 9.5l5 5M21 9.5l-5 5")
    val fastForward = icon("fastForward", "M3 6l8 6-8 6z", "M12 6l8 6-8 6z")
    val delete = icon("delete", "M5 7h14M10 7V4h4v3", "M7 7l1 13h8l1-13")
    val download = icon("download", "M12 3v12", "M7 10l5 5 5-5", "M5 20h14")
    val stop = icon("stop", "M7 7h10v10H7z")
    val info = flint
    val recent = clock
    val image = art
    val tune = settings
    val palette = drop
    val favoriteOff = favorite

    val size = icon("size", "M4 9V4h5", "M20 15v5h-5", "M4 4l6 6", "M20 20l-6-6")
    val opacity = icon("opacity", "M12 4a8 8 0 1 0 0 16z", "M12 4a8 8 0 0 1 0 16")
    val link = icon("link", "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1", "M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1")
    val unlink = icon("unlink", "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1", "M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1", "M4 4l16 16")
    val snap = icon("snap", "M4 4h16v16H4z", "M9.33 4v16M14.67 4v16M4 9.33h16M4 14.67h16")
    val undo = icon("undo", "M9 14L4 9l5-5", "M4 9h10a6 6 0 0 1 0 12h-3")
    val layers = icon("layers", "M12 4l8 4-8 4-8-4z", "M4 12l8 4 8-4", "M4 16l8 4 8-4")
    val test = icon("test", "M3 12h4l2.5-6 5 12 2.5-6h4")

    // ---- Showcase and details, each with its own meaning ----
    /** Game details (release date, genre, description): an "i" on a card. */
    val details = icon("details", "M5.5 4h13a1.5 1.5 0 0 1 1.5 1.5v13a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 18.5v-13A1.5 1.5 0 0 1 5.5 4z", "M12 11v5.5", "M12 7.8h.01")

    /** The game page: a picture band over a play mark. */
    val page = icon("page", "M4 4.5h16v15H4z", "M4 11h16", "M10 13.8v3.4l3-1.7z")

    /** The first-time tour: a signpost. */
    val tour = icon("tour", "M12 3v18", "M12 5h6.5l2 2.25-2 2.25H12", "M12 11H5.5l-2 2.25 2 2.25H12", "M9 21h6")

    /** Fastest core: a lightning bolt. */
    val bolt = icon("bolt", "M13 2L4 14h7l-1 8 9-12h-7z")

    /** Licences: a pair of scales. */
    val licences = icon("licences", "M12 4v16", "M8 20h8", "M5 7h14", "M5 7l-2.5 6.5a2.8 2.8 0 0 0 5 0z", "M19 7l-2.5 6.5a2.8 2.8 0 0 0 5 0z")

    /** Background blur: a grid of soft dots. */
    val blur = icon("blur", "M6 6h.01M12 6h.01M18 6h.01", "M6 12h.01M12 12h.01M18 12h.01", "M6 18h.01M12 18h.01M18 18h.01", "M9 9h.01M15 9h.01M9 15h.01M15 15h.01")
}

/**
 * The kit's icons (FireIcons), the ones Hearth uses, as image vectors for Cauldron's buttons and rows: the same paths, the same
 * 1.8 stroke and round ends as FireIcon draws them. Every screen takes its icons from here; a row whose meaning has no icon in the
 * kit has none. Hearth's own mark (FlintIcons.hearth) stays for Hearth's rows, as on the boards.
 */
object KitIcons {
    private val cache = HashMap<String, ImageVector>()

    private fun kit(
        name: String,
        paths: List<String>,
    ): ImageVector =
        cache.getOrPut(name) {
            val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            paths.forEach {
                b.addPath(
                    addPathNodes(it),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.8f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
            b.build()
        }

    private val fire = com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons
    val back get() = kit("back", fire.back)
    val search get() = kit("search", fire.search)
    val settings get() = kit("settings", fire.settings)
    val grid get() = kit("grid", fire.grid)
    val list get() = kit("list", fire.list)
    val play get() = kit("play", fire.play)
    val close get() = kit("close", fire.close)
    val more get() = kit("more", fire.more)
    val star get() = kit("star", fire.star)
    val restart get() = kit("restart", fire.restart)
    val camera get() = kit("camera", fire.camera)
    val fastForward get() = kit("fastForward", fire.fastForward)
    val mute get() = kit("mute", fire.mute)
    val volume get() = kit("volume", fire.volume)
    val bolt get() = kit("bolt", fire.bolt)
    val touch get() = kit("touch", fire.touch)
    val display get() = kit("display", fire.display)
    val pad get() = kit("pad", fire.pad)
    val chip get() = kit("chip", fire.chip)
    val folder get() = kit("folder", fire.folder)
    val image get() = kit("image", fire.image)
    val theme get() = kit("theme", fire.theme)
    val system get() = kit("system", fire.system)
    val hide get() = kit("hide", fire.hide)
    val layers get() = kit("layers", fire.layers)
    val bell get() = kit("bell", fire.bell)
    val keys get() = kit("keys", fire.keys)
    val platform get() = kit("platform", fire.platform)
}
