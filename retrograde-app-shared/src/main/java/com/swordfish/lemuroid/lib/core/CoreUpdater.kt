package com.swordfish.lemuroid.lib.core

import android.content.Context
import com.swordfish.lemuroid.lib.library.CoreID
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Streaming
import retrofit2.http.Url
import java.io.InputStream
import java.util.zip.ZipInputStream

interface CoreUpdater {
    suspend fun downloadCores(
        context: Context,
        coreIDs: List<CoreID>,
        /** How far the core that downloads is, 0 to 1. Not called while its size is not known. Comes from any thread. */
        onProgress: (Float) -> Unit = {},
    )

    interface CoreManagerApi {
        @GET
        @Streaming
        suspend fun downloadFile(
            @Url url: String,
        ): Response<InputStream>

        @GET
        @Streaming
        suspend fun downloadZip(
            @Url url: String,
        ): Response<ZipInputStream>
    }
}
