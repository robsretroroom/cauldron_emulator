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
    class Release(
        val version: String,
        val apkUrl: String,
        val shaUrl: String?,
        val pageUrl: String,
        val prerelease: Boolean,
        /** The text of the release on GitHub: the dialog shows its first three points. */
        val notes: String = "",
    )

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
            newest(Net.get("https://api.github.com/repos/$repo/releases?per_page=20", mapOf("Accept" to "application/vnd.github+json")), prereleases)
        }.getOrNull()

    /**
     * The highest version in GitHub's answer [list], never simply its first: GitHub puts rc9 before rc10 when both are from one
     * day. A release without a Cauldron APK is passed over, and pre-releases (rc, beta, alpha) count only with [prereleases].
     */
    fun newest(
        list: String,
        prereleases: Boolean,
    ): Release? {
        val arr = org.json.JSONArray(list)
        var best: Release? = null
        for (i in 0 until arr.length()) {
            val r = arr.getJSONObject(i)
            val tag = r.optString("tag_name")
            if (!tag.startsWith("v")) continue
            val version = tag.removePrefix("v")
            if (r.optBoolean("prerelease") && !prereleases) continue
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
            if (best == null || isNewer(version, best.version)) best = Release(version, apk, sha, r.optString("html_url"), r.optBoolean("prerelease"), r.optString("body"))
        }
        return best
    }

    /** [r] when it is an update of the version that runs, never the same or an older one. */
    fun offered(
        r: Release,
        installed: String = com.swordfish.lemuroid.BuildConfig.VERSION_NAME,
    ): Release? = r.takeIf { isNewer(it.version, installed) }

    /**
     * The new version found last, kept between two looks: with one look a day the row and the badge would otherwise be gone
     * after the next start. Null once it is installed, or no longer wanted (another repository, no pre-releases).
     */
    fun found(ctx: Context): Release? =
        runCatching {
            val o = org.json.JSONObject(FlintPrefs.updateFound(ctx).ifBlank { return null })
            val r = Release(o.getString("version"), o.getString("apk"), o.optString("sha").ifBlank { null }, o.optString("page"), o.optBoolean("pre"), o.optString("notes"))
            val wanted = o.optString("repo") == repo(ctx) && (!r.prerelease || FlintPrefs.includePrereleases(ctx))
            if (wanted) offered(r) else null
        }.getOrNull()

    fun keep(
        ctx: Context,
        r: Release?,
    ) = FlintPrefs.setUpdateFound(
        ctx,
        if (r == null) {
            ""
        } else {
            org.json.JSONObject().put("version", r.version).put("apk", r.apkUrl).put("sha", r.shaUrl ?: "").put("page", r.pageUrl)
                .put("pre", r.prerelease).put("notes", r.notes).put("repo", repo(ctx)).toString()
        },
    )

    /** Only for the picture tests: their build has a version of its own without a part in the changelog. */
    @Volatile var notesForPictures: String? = null

    /** What is new in the version that runs: every point of its part of the changelog, which is in the app. Null without one. */
    fun installedNotes(ctx: Context): com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateNotes? =
        runCatching {
            notesForPictures?.let { return com.swordfish.lemuroid.app.flint.ui.firelight.fireUpdateNotes(it, most = 20) }
            val all = ctx.assets.open("licences/CHANGELOG.md").bufferedReader().use { it.readText() }
            val v = com.swordfish.lemuroid.BuildConfig.VERSION_NAME.removeSuffix("-debug")
            all.substringAfter("## $v\n", "").substringBefore("\n## ").ifBlank { null }?.let { com.swordfish.lemuroid.app.flint.ui.firelight.fireUpdateNotes(it, most = 20) }
        }.getOrNull()

    /** True for a test version: rc, beta, alpha. */
    fun isPre(v: String) = Regex("(?i)rc|beta|alpha").containsMatchIn(v)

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
     * The one downloaded update, in Cauldron's own cache folder for it (the only folder its FileProvider shares), always
     * under this name, so there is never more than one.
     */
    fun apkFile(ctx: Context): File = File(File(ctx.cacheDir, "update"), APK_NAME)

    const val APK_NAME = "update.apk"

    /** Why an update was not installed: the download failed (no internet, the server), or the file is not the release's. */
    class DownloadFailed(message: String) : IOException(message)

    class NotChecked(message: String) : IOException(message)

    /**
     * Downloads the APK into [dest] (update.apk in the cache) and compares it with the release's SHA-256. [fetch] and [text]
     * are the network, given in tests. The file stays only when it matches: without a .sha256 file, with a broken one, with
     * another checksum or when the download fails, nothing is kept.
     */
    fun download(
        r: Release,
        dest: File,
        progress: ((Long, Long) -> Unit)? = null,
        text: (String) -> String = { Net.get(it) },
        fetch: (String, File, ((Long, Long) -> Unit)?) -> String = { url, f, p -> Net.download(url, f, progress = p) },
    ): File {
        dest.delete()
        val shaUrl = r.shaUrl ?: throw NotChecked("This release has no checksum file, so the download can't be checked. Nothing was installed.")
        val shaText =
            try {
                text(shaUrl)
            } catch (e: Exception) {
                throw DownloadFailed("The update could not be downloaded: " + plain(e))
            }
        val expected =
            Regex("[0-9a-fA-F]{64}").find(shaText)?.value?.lowercase()
                ?: throw NotChecked("The release's checksum file is not valid, so the download can't be checked. Nothing was installed.")
        val actual =
            try {
                fetch(r.apkUrl, dest, progress)
            } catch (e: Exception) {
                // an unfinished file is never kept
                dest.delete()
                throw DownloadFailed("The update could not be downloaded: " + plain(e))
            }
        if (actual != expected) {
            dest.delete()
            throw NotChecked("The download is not the release's file (its checksum differs), so it was deleted and nothing was installed.")
        }
        return dest
    }

    private fun plain(e: Exception): String =
        when (e) {
            is java.net.UnknownHostException, is java.net.ConnectException -> "no internet connection"
            is java.net.SocketTimeoutException -> "the connection timed out"
            else -> e.message?.ifBlank { null } ?: "the connection broke off"
        }

    /** True when Android lets Cauldron hand APKs to its installer ("Install unknown apps" for Cauldron). */
    fun canInstall(ctx: Context): Boolean = ctx.packageManager.canRequestPackageInstalls()

    /** Android's own setting where Cauldron may be allowed to install apps. */
    fun installSettings(ctx: Context) {
        ctx.startActivity(
            Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + ctx.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** Opens a release's page in the browser, when the download inside Cauldron did not work. */
    fun openPage(
        ctx: Context,
        url: String,
    ) {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Hands a checked APK to Android's installer, which asks before installing: nothing installs by itself. */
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

    /**
     * At start, in the background: the downloaded update.apk goes once its version is the same as or older than the running
     * one (it was installed, or is of no use), or when it can't be read. A newer one was not installed yet and stays. Only
     * this one file in Cauldron's own cache: never Downloads, games, saves, BIOS files or the Hearth folder.
     */
    fun cleanUp(ctx: Context) {
        val running =
            runCatching {
                androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0))
            }.getOrDefault(com.swordfish.lemuroid.BuildConfig.VERSION_CODE.toLong())
        cleanUp(apkFile(ctx), running) { f ->
            ctx.packageManager.getPackageArchiveInfo(f.path, 0)?.let { androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(it) }
        }
        cleanUpOld(apkFile(ctx).parentFile)
    }

    /** The name 0.3.0-rc1 downloaded its update under, in the same folder. Nothing installs from it any more. */
    const val OLD_APK_NAME = "Cauldron-update.apk"

    /** Deletes rc1's leftover download, whatever its version, and only that one file in [folder]. True when deleted. */
    fun cleanUpOld(folder: File?): Boolean {
        val f = File(folder ?: return false, OLD_APK_NAME)
        return f.isFile && f.delete()
    }

    /** The rule of [cleanUp], with how the file's version is read given ([versionOf] null: it can't be read). True when deleted. */
    fun cleanUp(
        apk: File,
        running: Long,
        versionOf: (File) -> Long?,
    ): Boolean {
        if (!apk.isFile) return false
        val v = runCatching { versionOf(apk) }.getOrNull()
        return if (v == null || v <= running) apk.delete() else false
    }
}
