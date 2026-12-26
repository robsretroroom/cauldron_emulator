/*
 * CoreManager.kt
 *
 * Copyright (C) 2017 Retrograde Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.swordfish.lemuroid.ext.feature.core

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import com.swordfish.lemuroid.common.files.safeDelete
import com.swordfish.lemuroid.common.kotlin.ProgressInputStream
import com.swordfish.lemuroid.common.kotlin.writeToFile
import com.swordfish.lemuroid.lib.core.CoreUpdater
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import com.swordfish.lemuroid.lib.storage.DirectoriesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import retrofit2.Response
import retrofit2.Retrofit
import timber.log.Timber
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

class CoreUpdaterImpl(
    private val directoriesManager: DirectoriesManager,
    retrofit: Retrofit,
) : CoreUpdater {
    // This is the last tagged versions of cores.
    companion object {
        private const val CORES_VERSION = "1.17.0"
    }

    private val baseUri = Uri.parse("https://github.com/Swordfish90/LemuroidCores/")

    private val api = retrofit.create(CoreUpdater.CoreManagerApi::class.java)

    override suspend fun downloadCores(
        context: Context,
        coreIDs: List<CoreID>,
        onProgress: (Float) -> Unit,
    ) {
        val sharedPreferences = SharedPreferencesHelper.getSharedPreferences(context.applicationContext)
        coreIDs.asFlow()
            .onEach { retrieveAssets(it, sharedPreferences) }
            .onEach { retrieveFile(context, it, onProgress) }
            .collect()
    }

    private suspend fun retrieveFile(
        context: Context,
        coreID: CoreID,
        onProgress: (Float) -> Unit,
    ) {
        findBundledLibrary(context, coreID)
            ?: if (coreID.buildbotName != null) downloadCoreFromBuildbot(coreID, onProgress) else downloadCoreFromGithub(coreID, onProgress)
    }

    private suspend fun retrieveAssets(
        coreID: CoreID,
        sharedPreferences: SharedPreferences,
    ) {
        CoreID.getAssetManager(coreID)
            .retrieveAssetsIfNeeded(api, directoriesManager, sharedPreferences)
    }

    private suspend fun downloadCoreFromGithub(
        coreID: CoreID,
        onProgress: (Float) -> Unit,
    ): File {
        Timber.i("Downloading core $coreID from github")

        val mainCoresDirectory = directoriesManager.getCoresDirectory()
        val coresDirectory =
            File(mainCoresDirectory, CORES_VERSION).apply {
                mkdirs()
            }

        val libFileName = coreID.libretroFileName
        val destFile = File(coresDirectory, libFileName)

        if (destFile.exists()) {
            return destFile
        }

        runCatching {
            deleteOutdatedCores(mainCoresDirectory, CORES_VERSION)
        }

        val uri =
            baseUri.buildUpon()
                .appendEncodedPath("raw/$CORES_VERSION/lemuroid_core_${coreID.coreName}/src/main/jniLibs/")
                .appendPath(Build.SUPPORTED_ABIS.first())
                .appendPath(libFileName)
                .build()

        try {
            downloadFile(uri, destFile, onProgress)
            return destFile
        } catch (e: Throwable) {
            destFile.safeDelete()
            throw e
        }
    }

    /**
     * Flint: cores that Lemuroid does not ship come from the libretro buildbot as a zip with one .so inside.
     * They are kept next to Lemuroid's cores, so the game loader finds them by file name.
     */
    private suspend fun downloadCoreFromBuildbot(
        coreID: CoreID,
        onProgress: (Float) -> Unit,
    ): File {
        Timber.i("Downloading core $coreID from the libretro buildbot")
        val mainCoresDirectory = directoriesManager.getCoresDirectory()
        val coresDirectory = File(mainCoresDirectory, CORES_VERSION).apply { mkdirs() }
        val destFile = File(coresDirectory, coreID.libretroFileName)
        if (destFile.exists()) return destFile

        val abi = Build.SUPPORTED_ABIS.first()
        val url = "https://buildbot.libretro.com/nightly/android/latest/$abi/${coreID.buildbotName}_libretro_android.so.zip"
        // the plain file, unzipped here: so what has come of it can be counted
        val response = api.downloadFile(url)
        if (!response.isSuccessful) {
            throw Exception("Download error ${response.code()} for ${coreID.coreDisplayName}")
        }
        val tmp = File(coresDirectory, coreID.libretroFileName + ".part")
        try {
            withContext(Dispatchers.IO) {
                response.body()?.let { ZipInputStream(counted(it, response, onProgress)) }?.use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (entry.name.endsWith(".so")) {
                            tmp.outputStream().use { out -> zip.copyTo(out) }
                            break
                        }
                    }
                }
            }
            if (!tmp.exists() || tmp.length() == 0L) throw Exception("The download of ${coreID.coreDisplayName} was empty")
            tmp.renameTo(destFile)
            return destFile
        } catch (e: Throwable) {
            tmp.safeDelete()
            destFile.safeDelete()
            throw e
        }
    }

    private suspend fun downloadFile(
        uri: Uri,
        destFile: File,
        onProgress: (Float) -> Unit,
    ) {
        val response = api.downloadFile(uri.toString())

        if (!response.isSuccessful) {
            Timber.e("Download core response was unsuccessful")
            throw Exception(response.errorBody()?.string() ?: "Download error")
        }

        response.body()?.let { counted(it, response, onProgress) }?.writeToFile(destFile)
    }

    /** Tells [onProgress] how much of the answer has come, when the server says how big it is. */
    private fun counted(
        stream: InputStream,
        response: Response<*>,
        onProgress: (Float) -> Unit,
    ): InputStream = ProgressInputStream(stream, response.headers()["Content-Length"]?.toLongOrNull() ?: -1L, onProgress)

    private suspend fun findBundledLibrary(
        context: Context,
        coreID: CoreID,
    ): File? =
        withContext(Dispatchers.IO) {
            File(context.applicationInfo.nativeLibraryDir)
                .walkBottomUp()
                .firstOrNull { it.name == coreID.libretroFileName }
        }

    private fun deleteOutdatedCores(
        mainCoresDirectory: File,
        applicationVersion: String,
    ) {
        mainCoresDirectory.listFiles()
            ?.filter { it.name != applicationVersion }
            ?.forEach { it.deleteRecursively() }
    }
}
