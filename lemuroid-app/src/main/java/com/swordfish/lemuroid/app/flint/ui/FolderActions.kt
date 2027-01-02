package com.swordfish.lemuroid.app.flint.ui

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Picking, creating and scanning the ROM folder. Cauldron uses the same layout as Hearth: Hearth/Roms with one folder per system. */
object FolderActions {
    private const val STORAGE = "com.android.externalstorage.documents"

    /** Hearth's system folder names, plus the systems only Cauldron has. */
    val hearthFolders =
        listOf(
            "nes", "snes", "n64", "gb", "gbc", "gba", "nds", "n3ds", "switch", "gc", "wii", "psx", "ps2", "psp",
            "megadrive", "mastersystem", "gamegear", "saturn", "dreamcast", "pcengine", "arcade", "atari2600", "atarilynx",
            "ngp", "wonderswan", "pc", "segacd", "sega32x", "atari7800", "dos",
        )

    private fun docUri(path: String): Uri = DocumentsContract.buildDocumentUri(STORAGE, "primary:$path")

    /** True when Hearth's ROM folder seems to exist on the internal storage. Without file access this can miss it. */
    fun hearthFolderExists(): Boolean =
        runCatching {
            @Suppress("DEPRECATION")
            val internal = File(android.os.Environment.getExternalStorageDirectory(), "Hearth/Roms").isDirectory
            internal || (File("/storage").listFiles().orEmpty().any { File(it, "Hearth/Roms").isDirectory })
        }.getOrDefault(false)

    /** Where Hearth/Roms is: the SD card first (as Hearth prefers it), else the internal storage. */
    fun hearthRomsDocId(): String =
        runCatching {
            File("/storage").listFiles().orEmpty()
                .filter { it.name != "emulated" && it.name != "self" && File(it, "Hearth/Roms").isDirectory }
                .map { it.name + ":Hearth/Roms" }.firstOrNull()
        }.getOrNull() ?: "primary:Hearth/Roms"

    fun currentFolder(st: FlintState): String? {
        val prefs = SharedPreferencesHelper.getLegacySharedPreferences(st.context)
        val key = st.context.getString(com.swordfish.lemuroid.lib.R.string.pref_key_extenral_folder)
        val v = prefs.getString(key, null) ?: return null
        return runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(v)).substringAfter(':') }.getOrNull()?.ifBlank { "Internal storage" } ?: v
    }

    private fun save(
        st: FlintState,
        uri: Uri,
    ) {
        val ctx = st.context
        val resolver = ctx.contentResolver
        // only an older games folder's access goes: never the Hearth folder's (the suite folder, or the old Documents/Hearth),
        // which Cauldron keeps for favorites, keys and save backups
        val keep = setOfNotNull(com.swordfish.lemuroid.app.flint.FlintPrefs.suiteFolder(ctx), com.swordfish.lemuroid.app.flint.FlintPrefs.hearthFolder(ctx))
        resolver.persistedUriPermissions
            .filter { it.isReadPermission && it.uri != uri && it.uri.toString() !in keep }
            .forEach { runCatching { resolver.releasePersistableUriPermission(it.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
        runCatching { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val prefs = SharedPreferencesHelper.getLegacySharedPreferences(ctx)
        val key = ctx.getString(com.swordfish.lemuroid.lib.R.string.pref_key_extenral_folder)
        prefs.edit().putString(key, uri.toString()).apply()
        LibraryIndexScheduler.scheduleLibrarySync(ctx.applicationContext)
        st.say("Looking for new games")
    }

    fun chooseFolder(
        st: FlintState,
        then: () -> Unit = {},
    ) {
        st.pickFolder(null) {
            save(st, it)
            then()
        }
    }

    /** Opens the folder picker right at Hearth/Roms, so one tap on "Use this folder" is enough. */
    /**
     * "Use Hearth's folders": one choice in Android's picker gives both. The Hearth folder is chosen (or is already
     * connected), and the games come from its Roms folder through the same access, so the Hearth step needs no second
     * pick. Where Android doesn't let the Roms folder be read that way, its picker opens at Hearth/Roms as before.
     */
    fun useHearthFolders(
        st: FlintState,
        then: () -> Unit = {},
    ) {
        val ctx = st.context
        fun romsAgain() =
            st.pickFolder(DocumentsContract.buildDocumentUri(STORAGE, hearthRomsDocId())) {
                save(st, it)
                then()
            }
        fun fromSuite(): Boolean {
            val roms = romsOfSuite(ctx) ?: return false
            save(st, roms)
            then()
            return true
        }
        if (com.swordfish.lemuroid.app.flint.SuiteFolder.dir(ctx) != null) {
            if (!fromSuite()) romsAgain()
            return
        }
        st.pickFolder(DocumentsContract.buildDocumentUri(STORAGE, hearthRomsDocId().substringBefore(':') + ":" + com.swordfish.lemuroid.app.flint.ui.firelight.HearthFolder.NAME)) { uri ->
            st.scope.launch {
                val took = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.swordfish.lemuroid.app.flint.SuiteFolder.take(ctx, uri) }
                if (took) {
                    st.hearthFolderTaken()
                    if (!fromSuite()) romsAgain()
                } else {
                    // a folder that isn't called Hearth (Roms itself, say) is taken as the games folder, as before
                    save(st, uri)
                    then()
                }
            }
        }
    }

    /** The Roms folder inside the connected Hearth folder, as a folder of its own, when Android lets it be read. */
    private fun romsOfSuite(ctx: android.content.Context): Uri? =
        runCatching {
            val suite = Uri.parse(com.swordfish.lemuroid.app.flint.FlintPrefs.suiteFolder(ctx) ?: return null)
            val dir = androidx.documentfile.provider.DocumentFile.fromTreeUri(ctx, suite) ?: return null
            val roms = dir.listFiles().firstOrNull { it.isDirectory && it.name.equals("Roms", true) } ?: return null
            val id = DocumentsContract.getDocumentId(roms.uri)
            val tree = DocumentsContract.buildTreeDocumentUri(suite.authority, id)
            // readable through the Hearth folder's access (Android grants it for the folders inside)
            androidx.documentfile.provider.DocumentFile.fromTreeUri(ctx, tree)?.takeIf { it.isDirectory && runCatching { it.listFiles() }.isSuccess }?.let { tree }
        }.getOrNull()

    /** Hearth's folder was just connected (the setup's first step): its Roms folder becomes the games folder, unless one is chosen. */
    suspend fun takeHearthGames(st: FlintState) {
        if (currentFolder(st) != null) return
        val roms = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { romsOfSuite(st.context) } ?: return
        save(st, roms)
    }

    /**
     * Creates Hearth/Roms with one folder per system where the person allows it (normally the internal storage),
     * then opens the picker at the new folder to give Cauldron access to it.
     */
    fun createHearthFolders(
        st: FlintState,
        then: () -> Unit = {},
    ) {
        val roots = storageRoots(st.context)
        if (roots.size > 1) {
            st.dialog =
                com.swordfish.lemuroid.app.flint.Dlg.Pick("Where should Hearth/Roms go?", roots.map { it.first }, 0) { i ->
                    createHearthFoldersOn(st, roots[i].second, then)
                }
        } else {
            createHearthFoldersOn(st, "primary", then)
        }
    }

    /** The places Hearth/Roms can go: the SD card (when there is one) and the internal storage, as picker volume ids. */
    fun storageRoots(ctx: android.content.Context): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        runCatching {
            val sm = ctx.getSystemService(android.os.storage.StorageManager::class.java)
            sm.storageVolumes.filter { it.isRemovable && it.uuid != null }.forEach { out.add("SD card" to it.uuid!!) }
        }
        out.add("Internal storage" to "primary")
        return out
    }

    /** Opens the picker right at a folder given as a picker document id (for example 9C33-6BBD:Hearth/Roms). */
    fun useFolderAt(
        st: FlintState,
        documentId: String,
        then: () -> Unit = {},
    ) {
        st.pickFolder(DocumentsContract.buildDocumentUri(STORAGE, documentId)) {
            save(st, it)
            then()
        }
    }

    private fun createHearthFoldersOn(
        st: FlintState,
        volume: String,
        then: () -> Unit,
    ) {
        st.say("Tap Use this folder, then Allow. Cauldron makes Hearth/Roms there")
        st.pickFolder(DocumentsContract.buildDocumentUri(STORAGE, "$volume:")) { parentUri ->
            st.scope.launch {
                val made =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val parent = DocumentFile.fromTreeUri(st.context, parentUri) ?: error("No access")
                            val hearth = parent.findFile("Hearth") ?: parent.createDirectory("Hearth") ?: error("Could not create Hearth")
                            val roms = hearth.findFile("Roms") ?: hearth.findFile("roms") ?: hearth.createDirectory("Roms") ?: error("Could not create roms")
                            var n = 0
                            // BIOS files go in Roms/bios; Hearth skips that folder when it scans
                            (hearthFolders + "bios").forEach { name ->
                                if (roms.findFile(name) == null && roms.createDirectory(name) != null) n++
                            }
                            n
                        }
                    }
                made.onSuccess { n ->
                    st.say("Created $n system folders. Now tap Use this folder", ok = true)
                    val base = runCatching { DocumentsContract.getTreeDocumentId(parentUri) }.getOrNull() ?: "primary:"
                    val path = (base.substringAfter(':').trim('/') + "/Hearth/Roms").trimStart('/')
                    val start = DocumentsContract.buildDocumentUri(STORAGE, base.substringBefore(':') + ":" + path)
                    st.pickFolder(start) {
                        save(st, it)
                        then()
                    }
                }.onFailure {
                    st.logged("Hearth/Roms and its folders", it)
                    st.say("The folders could not be made there. Choose another place", ok = false)
                }
            }
        }
    }

    fun rescan(st: FlintState) {
        LibraryIndexScheduler.scheduleLibrarySync(st.context.applicationContext)
        st.say("Looking for new games")
    }

    fun stopScan(st: FlintState) {
        LibraryIndexScheduler.cancelLibrarySync(st.context.applicationContext)
        st.say("Stopped looking for games")
    }
}
