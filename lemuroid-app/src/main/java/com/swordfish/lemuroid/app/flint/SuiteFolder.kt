package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.swordfish.lemuroid.app.flint.ui.firelight.HearthFolder
import com.swordfish.lemuroid.lib.library.FlintSystems
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.storage.DirectoriesManager
import java.io.File

/**
 * The one Hearth folder of the suite, as docs/FIRELIGHT.md "The Hearth folder" has it, reached through the folder access
 * Android gave Cauldron (no new permission): Cauldron asks once, opening the picker where Hearth says its folder is.
 *
 * - Cauldron writes only its own files: Saves/ (its save backups), Shared/cauldron-shared.json, Backups/cauldron-backup-*.json,
 *   and suite.json only when a Hearth folder has none yet. It never moves, renames or deletes another app's files, nor any folder.
 * - Documents/Hearth, the old place, is still read and written for a few versions where Cauldron may use it.
 *
 * Everything here works on files: call it off the main thread.
 */
object SuiteFolder {
    private const val DOCS = "com.android.externalstorage.documents"

    /** A folder Android gave access to. Only the tests have a plain one ("file:"): Android's picker never gives that. */
    private fun open(
        ctx: Context,
        uri: String?,
    ): DocumentFile? =
        runCatching {
            uri?.let { Uri.parse(it) }?.let { if (it.scheme == "file") DocumentFile.fromFile(File(it.path!!)) else DocumentFile.fromTreeUri(ctx, it) }?.takeIf { it.isDirectory }
        }.getOrNull()

    /** The Hearth folder Cauldron may use, or null. */
    fun dir(ctx: Context): DocumentFile? = open(ctx, FlintPrefs.suiteFolder(ctx))

    /**
     * A Hearth folder was chosen, but it isn't there now: its SD card is out, or Android took the access back. Nothing is
     * written anywhere else then, not even in the old place (the guide, "The SD card is out"); reading there stays allowed.
     */
    fun away(ctx: Context): Boolean = FlintPrefs.suiteFolder(ctx) != null && dir(ctx) == null

    /** The old place, Documents/Hearth, where Cauldron was allowed to it. */
    fun oldDir(ctx: Context): DocumentFile? = open(ctx, FlintPrefs.hearthFolder(ctx))

    /** Cauldron can share with Hearth: the Hearth folder or the old place is there. */
    fun connected(ctx: Context): Boolean = FlintPrefs.suiteFolder(ctx) != null || FlintPrefs.hearthFolder(ctx) != null

    /** For a row: where the Hearth folder is, or null. */
    fun shown(ctx: Context): String? =
        FlintPrefs.suiteFolder(ctx)?.let { u ->
            val id = runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(u)) }.getOrNull() ?: return@let null
            val vol = id.substringBefore(':')
            (if (vol == HearthFolder.PRIMARY) "Internal storage" else "SD card") + "/" + id.substringAfter(':')
        }

    /** Where the picker opens: the folder Hearth reports in its theme row, else the top of internal storage to make one. */
    fun pickerStart(ctx: Context): Uri {
        val path = HearthTheme.last(ctx)?.folder.orEmpty()
        val m = Regex("^/storage/(emulated/0|[^/]+)/(.+)$").find(path)
        val id =
            if (m == null) {
                HearthFolder.PRIMARY + ":"
            } else {
                (if (m.groupValues[1] == "emulated/0") HearthFolder.PRIMARY else m.groupValues[1]) + ":" + m.groupValues[2]
            }
        return DocumentsContract.buildDocumentUri(DOCS, id)
    }

    /**
     * After the picker: only a folder called Hearth counts. Cauldron keeps the access and adds suite.json when the folder
     * has none (the first app to find it does). True when it is Cauldron's Hearth folder now.
     */
    fun take(
        ctx: Context,
        tree: Uri,
    ): Boolean {
        val d = runCatching { DocumentFile.fromTreeUri(ctx, tree) }.getOrNull() ?: return false
        if (!(d.name ?: "").equals(HearthFolder.NAME, true)) return false
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(tree, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        FlintPrefs.setSuiteFolder(ctx, tree.toString())
        runCatching {
            if (child(d, HearthFolder.MARKER) == null) {
                d.createFile("application/json", HearthFolder.MARKER)?.let { f -> write(ctx, f, HearthFolder.write(null)) }
            }
        }
        return true
    }

    private fun child(
        d: DocumentFile,
        name: String,
    ): DocumentFile? = d.findFile(name) ?: d.listFiles().firstOrNull { (it.name ?: "").equals(name, true) }

    /** A folder inside [d], made when missing ([create]). */
    fun sub(
        d: DocumentFile?,
        name: String,
        create: Boolean,
    ): DocumentFile? {
        d ?: return null
        child(d, name)?.takeIf { it.isDirectory }?.let { return it }
        return if (create) runCatching { d.createDirectory(name) }.getOrNull() else null
    }

    fun read(
        ctx: Context,
        f: DocumentFile?,
    ): String? = runCatching { f?.uri?.let { u -> ctx.contentResolver.openInputStream(u)?.use { it.bufferedReader().readText() } } }.getOrNull()

    fun write(
        ctx: Context,
        f: DocumentFile,
        text: String,
    ) = ctx.contentResolver.openOutputStream(f.uri, "wt")?.use { it.write(text.toByteArray()) } != null

    /** Writes Cauldron's own file [name] into [d], emptied first; made when missing. */
    fun writeFile(
        ctx: Context,
        d: DocumentFile?,
        name: String,
        text: String,
    ): Boolean =
        runCatching {
            d ?: return false
            val f = child(d, name) ?: d.createFile("application/json", name) ?: return false
            write(ctx, f, text)
        }.getOrDefault(false)

    /** Where a shared file is read: Hearth/Shared, then the old place. For writing [sharedTargets]. */
    fun sharedPlaces(
        ctx: Context,
        create: Boolean,
    ): List<DocumentFile> = listOfNotNull(sub(dir(ctx), HearthFolder.SHARED, create), oldDir(ctx))

    /** Where the shared file is written: nowhere while the Hearth folder is [away]. */
    fun sharedTargets(ctx: Context): List<DocumentFile> = if (away(ctx)) emptyList() else sharedPlaces(ctx, create = true)

    /** Where backups are read: Hearth/Backups, then the old place. For writing [backupTargets]. */
    fun backupPlaces(
        ctx: Context,
        create: Boolean,
    ): List<DocumentFile> = listOfNotNull(sub(dir(ctx), HearthFolder.BACKUPS, create), oldDir(ctx))

    /** Where a backup is written: nowhere while the Hearth folder is [away]. */
    fun backupTargets(ctx: Context): List<DocumentFile> = if (away(ctx)) emptyList() else backupPlaces(ctx, create = true)

    // ------------------------------------------------------------------------------------------------- save backups

    /** The folder of a system in Saves: the name Hearth gives its folder of games (snes, gba, ...). */
    fun systemFolder(game: Game): String {
        val id = SystemID.values().firstOrNull { it.dbname == game.systemId }
        return id?.let { FlintSystems.folderAliases[it]?.firstOrNull() } ?: game.systemId
    }

    /** A game's own save files on this device, with the path each has under Saves/<system>/. */
    private fun localFiles(
        ctx: Context,
        game: Game,
    ): List<Pair<File, List<String>>> {
        val dm = DirectoriesManager(ctx)
        val out = ArrayList<Pair<File, List<String>>>()
        val srm = File(dm.getSavesDirectory(), game.fileName.substringBeforeLast(".") + ".srm")
        out += srm to listOf(srm.name)
        // save states and their notes, one folder per core
        dm.getStatesDirectory().listFiles()?.filter { it.isDirectory }?.forEach { core ->
            core.listFiles()?.filter { f ->
                f.name.startsWith(game.fileName + ".state") || f.name.startsWith(game.fileName + ".slot")
            }?.forEach { f -> out += f to listOf("states", core.name, f.name) }
        }
        return out
    }

    private fun backupFolder(
        ctx: Context,
        game: Game,
        create: Boolean,
    ): DocumentFile? = sub(sub(dir(ctx), HearthFolder.SAVES, create), systemFolder(game), create)

    private fun walk(
        d: DocumentFile?,
        path: List<String>,
        create: Boolean,
    ): DocumentFile? {
        var cur = d ?: return null
        for (p in path) cur = sub(cur, p, create) ?: return null
        return cur
    }

    /**
     * Copies a game's saves into Hearth/Saves/<system>/, each file only when it is new or changed. Returns how many were
     * written; -1 when there is no Hearth folder.
     */
    fun backUp(
        ctx: Context,
        game: Game,
    ): Int {
        if (dir(ctx) == null) return -1
        val files = localFiles(ctx, game).filter { it.first.isFile && it.first.length() > 0 }
        if (files.isEmpty()) return 0
        val base = backupFolder(ctx, game, true) ?: return -1
        var n = 0
        for ((f, path) in files) {
            runCatching {
                val folder = walk(base, path.dropLast(1), true) ?: return@runCatching
                val old = child(folder, path.last())
                if (old != null && old.length() == f.length() && old.lastModified() >= f.lastModified()) return@runCatching
                val target = old ?: folder.createFile("application/octet-stream", path.last()) ?: return@runCatching
                ctx.contentResolver.openOutputStream(target.uri, "wt")?.use { out -> f.inputStream().use { it.copyTo(out) } }
                n++
            }
        }
        return n
    }

    /** Backs up the saves of every game; how many files were written, -1 without a Hearth folder. */
    suspend fun backUpAll(
        ctx: Context,
        db: RetrogradeDatabase,
    ): Int {
        if (dir(ctx) == null) return -1
        return db.gameDao().flintAll().sumOf { backUp(ctx, it).coerceAtLeast(0) }
    }

    /** One file a restore would bring back: the backup, the file on this device, and whether that one differs now. */
    class Restore(val from: DocumentFile, val to: File, val conflict: Boolean)

    /** What restoring [game] would do: every backed-up file, marked where a different file is on this device already. */
    fun plan(
        ctx: Context,
        game: Game,
    ): List<Restore> {
        val base = backupFolder(ctx, game, false) ?: return emptyList()
        val dm = DirectoriesManager(ctx)
        val out = ArrayList<Restore>()
        val srmName = game.fileName.substringBeforeLast(".") + ".srm"
        child(base, srmName)?.takeIf { it.isFile }?.let { b ->
            val to = File(dm.getSavesDirectory(), srmName)
            out += Restore(b, to, to.exists() && differs(ctx, b, to))
        }
        sub(base, "states", false)?.listFiles()?.filter { it.isDirectory }?.forEach { core ->
            core.listFiles().filter { f ->
                val n = f.name ?: ""
                f.isFile && (n.startsWith(game.fileName + ".state") || n.startsWith(game.fileName + ".slot"))
            }.forEach { b ->
                val to = File(File(dm.getStatesDirectory(), core.name ?: ""), b.name ?: "")
                out += Restore(b, to, to.exists() && differs(ctx, b, to))
            }
        }
        return out.filter { !it.to.exists() || it.conflict }
    }

    private fun differs(
        ctx: Context,
        b: DocumentFile,
        f: File,
    ): Boolean {
        if (b.length() != f.length()) return true
        return runCatching {
            val x = ctx.contentResolver.openInputStream(b.uri)?.use { it.readBytes() } ?: return true
            !x.contentEquals(f.readBytes())
        }.getOrDefault(true)
    }

    /** Brings the planned files back; how many. */
    fun restore(
        ctx: Context,
        files: List<Restore>,
    ): Int =
        files.count { r ->
            runCatching {
                r.to.parentFile?.mkdirs()
                val tmp = File(r.to.path + ".restoring")
                ctx.contentResolver.openInputStream(r.from.uri)?.use { input -> tmp.outputStream().use { input.copyTo(it) } } ?: return@runCatching false
                if (r.to.exists()) r.to.delete()
                tmp.renameTo(r.to)
            }.getOrDefault(false)
        }

    /** The games whose saves are in the Hearth folder. */
    suspend fun gamesWithBackups(
        ctx: Context,
        db: RetrogradeDatabase,
    ): List<Game> {
        val saves = sub(dir(ctx), HearthFolder.SAVES, false) ?: return emptyList()
        val names = HashSet<String>()
        fun collect(d: DocumentFile) {
            d.listFiles().forEach { f -> if (f.isDirectory) collect(f) else f.name?.let { names += it } }
        }
        collect(saves)
        return db.gameDao().flintAll().filter { g ->
            (g.fileName.substringBeforeLast(".") + ".srm") in names || names.any { it.startsWith(g.fileName + ".state") || it.startsWith(g.fileName + ".slot") }
        }.sortedBy { it.displayName().lowercase() }
    }
}
