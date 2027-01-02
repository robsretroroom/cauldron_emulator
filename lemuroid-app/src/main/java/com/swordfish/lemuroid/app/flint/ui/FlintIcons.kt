package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Cauldron's own line icons, drawn like Hearth's (1.8 stroke, round ends). Only Hearth's arch is left: every other icon
 * comes from the kit (KitIcons, below).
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

}

/**
 * The kit's icons (FireIcons), the ones Hearth uses, as image vectors for Cauldron's buttons and rows: the same paths, the same
 * 1.8 stroke and round ends as FireIcon draws them. Every screen takes its icons from here; a row whose meaning has no icon in the
 * kit has none. Hearth's rows show Hearth's real logo (FireMark, kit 19).
 */
object KitIcons {
    private val cache = HashMap<String, ImageVector>()

    private fun kit(
        name: String,
        paths: List<String>,
        filled: Boolean = false,
    ): ImageVector =
        cache.getOrPut(name) {
            val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            paths.forEach {
                b.addPath(
                    addPathNodes(it),
                    fill = if (filled) SolidColor(Color.Black) else null,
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
    val library get() = kit("library", fire.library)
    val settings get() = kit("settings", fire.settings)
    val grid get() = kit("grid", fire.grid)
    val list get() = kit("list", fire.list)

    /** A view of the library, the kit's icon for it. */
    fun view(v: com.swordfish.lemuroid.app.flint.ui.firelight.FireView) = kit("view" + v.name, v.icon)
    val play get() = kit("play", fire.play)
    val stop get() = kit("stop", fire.stop)

    /** The sign of "Play" and "Continue" on a game's page and in Showcase. */
    val playFilled get() = kit("playFilled", fire.play, filled = true)
    val sortBy get() = kit("sortBy", fire.sortBy)
    val lookForGames get() = kit("lookForGames", fire.lookForGames)
    val sliders get() = kit("sliders", fire.sliders)
    val document get() = kit("document", fire.document)
    val trash get() = kit("trash", fire.trash)
    val rename get() = kit("rename", fire.rename)
    val home get() = kit("home", fire.home)
    val download get() = kit("download", fire.download)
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
