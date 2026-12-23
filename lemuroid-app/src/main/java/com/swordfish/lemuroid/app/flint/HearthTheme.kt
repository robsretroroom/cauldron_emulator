package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.content.res.Configuration
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Match Hearth: Hearth (0.2.0 or newer) sets the theme and the confirm button, Cauldron only reads them. The last answer is
 * saved and used at once, also in the game's process; a newer one replaces it when it arrives. Nothing ever waits for Hearth.
 */
object HearthTheme {
    private val uri: Uri = Uri.parse("content://${com.swordfish.lemuroid.BuildConfig.HEARTH_PACKAGE}.theme/current")
    private const val SAVED = "cauldron_hearth_theme"

    enum class Answer { UNKNOWN, FOUND, MISSING }

    /** Whether Hearth answered the last time it was asked. */
    var answer by mutableStateOf(Answer.UNKNOWN)
        private set

    private var row: HearthRow? = null

    /** Read by [last], so whatever draws with the theme is drawn again when a new one arrives. */
    private var version by mutableIntStateOf(0)
    private var loaded = false
    private var asked = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** The last theme received, or null when there never was one. */
    fun last(ctx: Context): HearthRow? {
        if (!loaded) {
            loaded = true
            row = FlintPrefs.p(ctx).getString(SAVED, null)?.let { HearthRow.parse(it) }
            // until Hearth answers again, the volume it sent last
            row?.let {
                Sounds.hearthVolume = it.soundVolume ?: -1
                Sounds.reload(ctx)
            }
        }
        return if (version >= 0) row else null
    }

    /** Asks Hearth in the background. No answer keeps the last theme. Call it on the main thread. */
    fun refresh(ctx: Context) {
        last(ctx)
        val app = ctx.applicationContext
        val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val turn = ++asked
        scope.launch {
            val new = withContext(Dispatchers.IO) { ask(app, night) }
            // a later question (for example after a change to dark mode) has the newer answer
            if (turn != asked) return@launch
            answer = if (new == null) Answer.MISSING else Answer.FOUND
            // the sound volume follows Hearth's whenever Hearth answers, also without Match Hearth
            if (new != null) Sounds.hearthVolume = new.soundVolume ?: -1 else Sounds.hearthVolume = null
            Sounds.reload(app)
            if (new != null && new.text() != row?.text()) {
                row = new
                version++
                FlintPrefs.p(app).edit().putString(SAVED, new.text()).apply()
            }
        }
    }

    private fun ask(
        ctx: Context,
        night: Boolean,
    ): HearthRow? =
        runCatching {
            val q = uri.buildUpon().appendQueryParameter("dark", if (night) "1" else "0").build()
            ctx.contentResolver.query(q, null, null, null, null)?.use { c ->
                if (!c.moveToFirst()) null else HearthRow.of(c.columnNames.indices.associate { c.getColumnName(it) to c.getString(it) })
            }
        }.getOrNull()

    /** Reads the theme when the screen comes to the front, when Android turns dark or light, and when Hearth reports a change. */
    @Composable
    fun Follow(on: Boolean) {
        val ctx = LocalContext.current
        val night = LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
        LaunchedEffect(on, night) { if (on) refresh(ctx) }
        // again once Hearth is found: before that there was no provider to watch
        val found = answer == Answer.FOUND
        DisposableEffect(owner, on, found) {
            val resolver = ctx.applicationContext.contentResolver
            val changes =
                object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) = refresh(ctx)
                }
            var away = false
            val front =
                LifecycleEventObserver { _, e ->
                    if (e == Lifecycle.Event.ON_STOP) away = true
                    if (e == Lifecycle.Event.ON_START && away) {
                        away = false
                        refresh(ctx)
                    }
                }
            if (on) {
                // Android 8 and newer throw here when Hearth isn't installed
                runCatching { resolver.registerContentObserver(uri, true, changes) }
                owner.lifecycle.addObserver(front)
            }
            onDispose {
                runCatching { resolver.unregisterContentObserver(changes) }
                owner.lifecycle.removeObserver(front)
            }
        }
    }
}
