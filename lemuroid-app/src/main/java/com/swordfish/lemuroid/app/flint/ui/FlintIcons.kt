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

    // Hearth's mark: the arch with the flame, for what leads to Hearth
    val hearth = icon("hearth", "M5 21V11a7 7 0 0 1 14 0v10", "M12 8c.8 2.4 3 3.4 3 6.2a3 3 0 0 1-6 0c0-1.6.8-2.5 1.3-3.4.4.6.7.9.7 1.6.6-1.3.8-2.6 1-4.4z")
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
