package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Looks for a newer Cauldron on GitHub, like Hearth's update check. Only releases with a Cauldron APK count (the repo also holds the old Cauldron builds). */
object Updates {
    class Release(val version: String, val apkUrl: String, val pageUrl: String)

    private const val API = "https://api.github.com/repos/paulghimboasa/Flint/releases?per_page=20"

    fun latest(): Release? =
        runCatching {
            val arr = org.json.JSONArray(Net.get(API, mapOf("Accept" to "application/vnd.github+json")))
            var best: Release? = null
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                val tag = r.optString("tag_name")
                if (!tag.startsWith("v")) continue
                val version = tag.removePrefix("v")
                val assets = r.optJSONArray("assets") ?: continue
                var apk: String? = null
                for (j in 0 until assets.length()) {
                    val a = assets.getJSONObject(j)
                    if (a.optString("name").startsWith("Cauldron") && a.optString("name").endsWith(".apk")) apk = a.optString("browser_download_url")
                }
                if (apk == null) continue
                if (best == null || isNewer(version, best.version)) best = Release(version, apk, r.optString("html_url"))
            }
            best
        }.getOrNull()

    /** True when [a] is a higher version number than [b] (0.3.0 > 0.2.10 > 0.2.9). */
    fun isNewer(
        a: String,
        b: String,
    ): Boolean {
        val x = a.split('.', '-').map { it.toIntOrNull() ?: 0 }
        val y = b.split('.', '-').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = (x.getOrElse(i) { 0 }) - (y.getOrElse(i) { 0 })
            if (d != 0) return d > 0
        }
        return false
    }

    /** Opens the APK download; Android takes it from there and asks before installing. */
    fun open(
        ctx: Context,
        r: Release,
    ) {
        runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.apkUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
