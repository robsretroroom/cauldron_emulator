package com.swordfish.lemuroid.app.shared

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.shortcuts.ShortcutsGenerator
import com.swordfish.lemuroid.app.shared.game.GameLauncher
import com.swordfish.lemuroid.app.shared.main.BusyActivity
import com.swordfish.lemuroid.common.displayToast
import com.swordfish.lemuroid.lib.library.covers.CustomCoverManager
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class GameInteractor(
    private val activity: BusyActivity,
    private val retrogradeDb: RetrogradeDatabase,
    private val shortcutsGenerator: ShortcutsGenerator,
    private val gameLauncher: GameLauncher,
    private val customCoverManager: CustomCoverManager,
) {
    /**
     * Cauldron: asks about the notification in its own dialog first (the Firelight guide's Permissions rule) and runs
     * the given start when the question is answered, either way. Null: the game starts without asking.
     */
    var askNotifications: ((start: () -> Unit) -> Unit)? = null

    /** Shows a message the Firelight way (set by Cauldron's screens). */
    var tell: ((String) -> Unit)? = null

    fun onGamePlay(game: Game) {
        if (!ensureNotBusy()) {
            return
        }
        if (!ensureNotificationsPermissionAvailable { onGamePlay(game) }) {
            return
        }
        // started from Cauldron's own library: Cauldron plays the launch (never when Hearth started the game)
        com.swordfish.lemuroid.app.flint.Sounds.launch()
        gameLauncher.launchGameAsync(activity.activity(), game, true)
    }

    /** "Restart now" in the pause menu: the game has saved and closed; it starts again where it was. False if it can't start. */
    fun startAgain(game: Game): Boolean = gameLauncher.launchGameAsync(activity.activity(), game, true)

    fun onGameRestart(game: Game) {
        if (!ensureNotBusy()) {
            return
        }
        if (!ensureNotificationsPermissionAvailable { onGameRestart(game) }) {
            return
        }
        com.swordfish.lemuroid.app.flint.Sounds.launch()
        gameLauncher.launchGameAsync(activity.activity(), game, false)
    }

    fun onFavoriteToggle(
        game: Game,
        isFavorite: Boolean,
    ) {
        // a new favourite has its own sound; taking it away sounds like removing something
        com.swordfish.lemuroid.app.flint.Sounds.favorite(isFavorite)
        GlobalScope.launch {
            retrogradeDb.gameDao().update(game.copy(isFavorite = isFavorite))
        }
    }

    fun onCreateShortcut(game: Game) {
        GlobalScope.launch {
            shortcutsGenerator.pinShortcutForGame(game)
        }
    }

    fun supportShortcuts(): Boolean {
        return shortcutsGenerator.supportShortcuts()
    }

    fun onSetCustomName(game: Game, customName: String) {
        GlobalScope.launch {
            retrogradeDb.gameDao().update(game.copy(customName = customName))
        }
    }

    fun onClearCustomName(game: Game) {
        GlobalScope.launch {
            retrogradeDb.gameDao().update(game.copy(customName = null))
        }
    }

    /**
     * Copies the image at [sourceUri] into app-private storage, then stores
     * the local file URI in the database.  This ensures the cover survives
     * app restarts regardless of where the user picked the file from.
     */
    fun onSetCustomCoverUri(game: Game, sourceUri: String) {
        GlobalScope.launch {
            val localUri = customCoverManager.importCover(game.id, Uri.parse(sourceUri))
            retrogradeDb.gameDao().update(game.copy(customCoverUri = localUri))
        }
    }

    /**
     * Removes the custom cover: deletes the file from private storage and
     * clears the database field.
     */
    fun onClearCustomCoverUri(game: Game) {
        GlobalScope.launch {
            customCoverManager.deleteCover(game.id)
            retrogradeDb.gameDao().update(game.copy(customCoverUri = null))
        }
    }

    /**
     * True when the game may start now. Without the permission Cauldron asks once in its own dialog and then starts the
     * game (again) whatever the answer: the notification is only shown when allowed, the game runs either way.
     */
    private fun ensureNotificationsPermissionAvailable(start: () -> Unit): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }

        val permissionResult =
            ContextCompat.checkSelfPermission(
                activity.activity(),
                Manifest.permission.POST_NOTIFICATIONS,
            )

        if (permissionResult == PackageManager.PERMISSION_GRANTED) {
            return true
        }

        val ctx = activity.activity()
        val ask = askNotifications
        if (ask == null || com.swordfish.lemuroid.app.flint.FlintPrefs.notificationsAsked(ctx)) return true
        com.swordfish.lemuroid.app.flint.FlintPrefs.setNotificationsAsked(ctx, true)
        ask(start)
        return false
    }

    private fun ensureNotBusy(): Boolean {
        if (activity.isBusy()) {
            val words = activity.activity().getString(R.string.game_interactory_busy)
            tell?.invoke(words) ?: activity.activity().displayToast(words)
            return false
        }
        return true
    }
}
