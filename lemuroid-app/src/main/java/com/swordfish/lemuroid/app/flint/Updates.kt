package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Looks for a newer Cauldron on GitHub, like Hearth's update check. Only releases with a Cauldron APK count (the repo also holds the old Cauldron builds). */
object Updates {
    class Release(val version: String, val apkUrl: String, val pageUrl: String)

    /** Cauldron's GitHub repository. Hearth's installer reads the same one. */
    const val REPO = "robsretroroom/cauldron_emulator"

    /** For people to read: 0.2.0 "Kindling". The update check and file names only use the number. */
    val NAMED_VERSION =
        com.swordfish.lemuroid.BuildConfig.VERSION_NAME +
            com.swordfish.lemuroid.BuildConfig.UPDATE_NAME.let { if (it.isBlank()) "" else " \"$it\"" }

    private const val API = "https://api.github.com/repos/$REPO/releases?per_page=20"

    fun latest(prereleases: Boolean = false): Release? =
        // the Firelight alpha is its own app: the normal releases are not updates of it
        if (com.swordfish.lemuroid.BuildConfig.FIRELIGHT) null else runCatching {
            val arr = org.json.JSONArray(Net.get(API, mapOf("Accept" to "application/vnd.github+json")))
            var best: Release? = null
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                val tag = r.optString("tag_name")
                if (!tag.startsWith("v")) continue
                val version = tag.removePrefix("v")
                // pre-releases (rc, beta, alpha) are offered with "Include pre-releases" on, or to someone already on one
                if (r.optBoolean("prerelease") && !prereleases && !isPre(com.swordfish.lemuroid.BuildConfig.VERSION_NAME)) continue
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

    private fun isPre(v: String) = Regex("(?i)rc|beta|alpha").containsMatchIn(v)

    /**
     * True when [a] is a higher version than [b] (0.3.0 > 0.2.10 > 0.2.9). A pre-release comes before its release and after
     * the one before it: 0.2.1 < 0.3.0-rc1 < 0.3.0-rc2 < 0.3.0, as in Hearth's updater.
     */
    fun isNewer(
        a: String,
        b: String,
    ): Boolean {
        fun base(v: String) = v.removePrefix("v").substringBefore('-').split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        // the number of the pre-release (rc2: 2); a release has none and comes after all of them
        fun pre(v: String) = v.substringAfter('-', "").removeSuffix("-debug").let { s -> if (s.isEmpty() || s == "debug") Int.MAX_VALUE else s.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val x = base(a)
        val y = base(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = (x.getOrElse(i) { 0 }) - (y.getOrElse(i) { 0 })
            if (d != 0) return d > 0
        }
        return pre(a) > pre(b)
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
