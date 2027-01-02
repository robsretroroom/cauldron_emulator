package com.swordfish.lemuroid.app.flint

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.swordfish.lemuroid.app.flint.ui.firelight.FireGameCardSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMode
import com.swordfish.lemuroid.app.flint.ui.firelight.FirePal
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlow
import com.swordfish.lemuroid.app.flint.ui.firelight.firePal

/**
 * A game that Hearth starts for Roost, the lockscreen ("hearthStart" = "roost", kit 38): what Hearth sent along for the kit's
 * Starting card. [mode] and [accent] are Hearth's look, [cover] and [art] addresses to read ("content" only), each empty when
 * Hearth sent none. The game's own process reads the same from [last].
 */
data class RoostStart(
    val mode: String,
    val accent: String,
    val cover: String,
    val art: String,
) {
    /** The two pictures of the card, small; each null when there is none or it can't be read. */
    class Pictures(val cover: Bitmap?, val glow: Bitmap?)

    /** For the game's process: one value a line. */
    fun text() = listOf(mode, accent, cover, art).joinToString("\n")

    /** Hearth's colours, from what it sent; [other] when that can't be read. */
    fun pal(other: FirePal): FirePal {
        val m =
            when (mode.lowercase()) {
                "dark" -> FireMode.Dark
                "light" -> FireMode.Light
                "amoled" -> FireMode.Amoled
                else -> return other
            }
        val a = runCatching { Color(android.graphics.Color.parseColor(accent)) }.getOrNull() ?: return other
        return firePal(m, a)
    }

    /** Reads the pictures small. Not on the main thread. The glow is the artwork's, else the cover's. */
    fun pictures(
        ctx: Context,
        dark: Boolean,
    ): Pictures {
        val c = read(ctx, cover, COVER_PX)
        val from = read(ctx, art, ART_PX) ?: c
        return Pictures(c, from?.let { runCatching { fireGlow(it, dark) }.getOrNull() })
    }

    private fun read(
        ctx: Context,
        address: String,
        wide: Int,
    ): Bitmap? {
        if (address.isEmpty()) return null
        return runCatching {
            val uri = Uri.parse(address)
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            if (o.outWidth <= 0 || o.outHeight <= 0) return null
            var n = 1
            while (o.outWidth / (n * 2) >= wide) n *= 2
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = n }) }
        }.getOrNull()
    }

    companion object {
        const val KEY = "cauldron_roost_start"
        private const val COVER_PX = 320
        private const val ART_PX = 640

        /** What Hearth's start says, or null when it doesn't come from Roost. */
        fun of(intent: Intent): RoostStart? =
            runCatching {
                @Suppress("DEPRECATION")
                fun word(k: String) = intent.extras?.get(k)?.toString()?.replace("\n", "")?.trim().orEmpty()
                // only what another app hands out to read, never a file or the web
                fun address(k: String) = word(k).takeIf { Uri.parse(it).scheme == ContentResolver.SCHEME_CONTENT }.orEmpty()
                if (word("hearthStart") != "roost") null else RoostStart(word("hearthMode"), word("hearthAccentBase"), address("hearthCover"), address("hearthArt"))
            }.getOrNull()

        // Which start has been answered is a file, because the start and the game run in two processes: making it works only once
        private fun answer(ctx: Context) = java.io.File(ctx.noBackupFilesDir, "roost_told")

        /** A new start from Roost: its answer is still to come. */
        fun begin(ctx: Context) {
            runCatching { answer(ctx).delete() }
        }

        /** Whether this start has had its answer. */
        fun told(ctx: Context) = answer(ctx).exists()

        /**
         * Tells Roost, and nobody else, that its card may go (kit 39): Cauldron's own card stands on the game's screen, or there is
         * something the player has to see instead (the start failed, another game is still open). Once for each start.
         */
        fun tell(ctx: Context) {
            if (!runCatching { answer(ctx).createNewFile() }.getOrDefault(true)) return
            ctx.sendBroadcast(Intent(FireGameCardSpec.SHOWS).setPackage(FireGameCardSpec.ROOST).addFlags(Intent.FLAG_RECEIVER_FOREGROUND))
        }

        /** The start that runs now, for the game's own process; null when the game wasn't started from Roost. */
        fun last(ctx: Context): RoostStart? {
            if (!FlintPrefs.fromHearth(ctx)) return null
            val v = FlintPrefs.p(ctx).getString(KEY, null)?.split("\n") ?: return null
            return if (v.size == 4) RoostStart(v[0], v[1], v[2], v[3]) else null
        }
    }
}
