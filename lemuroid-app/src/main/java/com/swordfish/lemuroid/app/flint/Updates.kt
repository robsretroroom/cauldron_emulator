package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

/**
 * Looks for a newer Cauldron on GitHub and installs it, as Hearth's Updater: the APK is downloaded inside the app and only
 * offered to Android's installer when its SHA-256 matches the release's .sha256 file. Only releases with a Cauldron APK
 * count (the repo also holds the old Cauldron builds).
 */
object Updates {
    class Release(val version: String, val apkUrl: String, val shaUrl: String?, val pageUrl: String, val prerelease: Boolean)

    /** Cauldron's GitHub repository. Hearth's installer reads the same one. */
    const val REPO = "robsretroroom/cauldron_emulator"

    /** The repository updates come from: the one set under Settings, System, else Cauldron's own. */
    fun repo(ctx: Context): String = FlintPrefs.updateRepo(ctx).trim().ifBlank { REPO }

    /** For people to read: 0.2.0 "Kindling". The update check and file names only use the number. */
    val NAMED_VERSION =
        com.swordfish.lemuroid.BuildConfig.VERSION_NAME +
            com.swordfish.lemuroid.BuildConfig.UPDATE_NAME.let { if (it.isBlank()) "" else " \"$it\"" }

    /** The newest Cauldron release, or null when GitHub can't be reached or [repo] isn't owner/name. */
    fun latest(
        repo: String,
        prereleases: Boolean = false,
    ): Release? =
        // the Firelight alpha is its own app: the normal releases are not updates of it
        if (com.swordfish.lemuroid.BuildConfig.FIRELIGHT || !Regex("[\\w.-]+/[\\w.-]+").matches(repo)) null else runCatching {
            val arr = org.json.JSONArray(Net.get("https://api.github.com/repos/$repo/releases?per_page=20", mapOf("Accept" to "application/vnd.github+json")))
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
                var sha: String? = null
                for (j in 0 until assets.length()) {
                    val a = assets.getJSONObject(j)
                    val n = a.optString("name")
                    if (n.startsWith("Cauldron") && n.endsWith(".apk")) apk = a.optString("browser_download_url")
                    if (n.startsWith("Cauldron") && n.endsWith(".apk.sha256")) sha = a.optString("browser_download_url")
                }
                if (apk == null) continue
                if (best == null || isNewer(version, best.version)) best = Release(version, apk, sha, r.optString("html_url"), r.optBoolean("prerelease"))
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

    /**
     * Downloads the APK into the cache and compares it with the release's checksum. Throws, and keeps nothing, when the
     * release has no .sha256 file or the two differ.
     */
    fun download(
        ctx: Context,
        r: Release,
    ): File {
        val shaUrl = r.shaUrl ?: throw IOException("This release has no .sha256 file, so the download can't be checked. Nothing was installed.")
        val expected =
            Regex("[0-9a-fA-F]{64}").find(Net.get(shaUrl))?.value?.lowercase()
                ?: throw IOException("The release's .sha256 file is not valid. Nothing was installed.")
        val dest = File(File(ctx.cacheDir, "update"), "Cauldron-update.apk")
        dest.delete()
        val actual =
            try {
                Net.download(r.apkUrl, dest)
            } catch (e: Exception) {
                dest.delete()
                throw e
            }
        if (actual != expected) {
            dest.delete()
            throw IOException("The download doesn't match the release's checksum, so it was discarded.")
        }
        return dest
    }

    /** Hands a checked APK to Android's installer, which asks before installing (and for the right to, the first time). */
    fun install(
        ctx: Context,
        apk: File,
    ) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", apk)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
