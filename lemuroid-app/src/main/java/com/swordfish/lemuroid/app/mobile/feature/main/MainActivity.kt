package com.swordfish.lemuroid.app.mobile.feature.main

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import com.swordfish.lemuroid.app.flint.ui.standStillWithoutAnimations
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fredporciuncula.flow.preferences.FlowSharedPreferences
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.mobile.feature.favorites.FavoritesScreen
import com.swordfish.lemuroid.app.mobile.feature.favorites.FavoritesViewModel
import com.swordfish.lemuroid.app.mobile.feature.games.GamesScreen
import com.swordfish.lemuroid.app.mobile.feature.games.GamesViewModel
import com.swordfish.lemuroid.app.mobile.feature.home.HomeScreen
import com.swordfish.lemuroid.app.mobile.feature.home.HomeViewModel
import com.swordfish.lemuroid.app.mobile.feature.search.SearchScreen
import com.swordfish.lemuroid.app.mobile.feature.search.SearchViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.advanced.AdvancedSettingsScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.advanced.AdvancedSettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.bios.BiosScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.bios.BiosSettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.coreselection.CoresSelectionScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.coreselection.CoresSelectionViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.general.SettingsScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.general.SettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.inputdevices.InputDevicesSettingsScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.inputdevices.InputDevicesSettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.settings.savesync.SaveSyncSettingsScreen
import com.swordfish.lemuroid.app.mobile.feature.settings.savesync.SaveSyncSettingsViewModel
import com.swordfish.lemuroid.app.mobile.feature.shortcuts.ShortcutsGenerator
import com.swordfish.lemuroid.app.mobile.feature.systems.MetaSystemsScreen
import com.swordfish.lemuroid.app.mobile.feature.systems.MetaSystemsViewModel
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.AppTheme
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.app.shared.game.BaseGameActivity
import com.swordfish.lemuroid.app.shared.game.GameLauncher
import com.swordfish.lemuroid.app.shared.input.InputDeviceManager
import com.swordfish.lemuroid.app.shared.main.BusyActivity
import com.swordfish.lemuroid.app.shared.main.GameLaunchTaskHandler
import com.swordfish.lemuroid.app.shared.settings.SettingsInteractor
import com.swordfish.lemuroid.common.coroutines.safeLaunch
import com.swordfish.lemuroid.ext.feature.review.ReviewManager
import com.swordfish.lemuroid.lib.android.RetrogradeComponentActivity
import com.swordfish.lemuroid.lib.bios.BiosManager
import com.swordfish.lemuroid.lib.core.CoresSelection
import com.swordfish.lemuroid.lib.injection.PerActivity
import com.swordfish.lemuroid.lib.library.covers.CustomCoverManager
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import com.swordfish.lemuroid.lib.savesync.SaveSyncManager
import com.swordfish.lemuroid.lib.storage.DirectoriesManager
import dagger.Provides
import de.charlex.compose.material3.HtmlText
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import javax.inject.Inject

@OptIn(DelicateCoroutinesApi::class)
class MainActivity : RetrogradeComponentActivity(), BusyActivity {
    // Cauldron: no Android status bar or navigation bar on any screen
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) com.swordfish.lemuroid.app.flint.Immersive.apply(this)
    }

    @Inject
    lateinit var gameLaunchTaskHandler: GameLaunchTaskHandler

    @Inject
    lateinit var saveSyncManager: SaveSyncManager

    @Inject
    lateinit var retrogradeDb: RetrogradeDatabase

    @Inject
    lateinit var gameInteractor: GameInteractor

    @Inject
    lateinit var biosManager: BiosManager

    @Inject
    lateinit var coresSelection: CoresSelection

    @Inject
    lateinit var settingsInteractor: SettingsInteractor

    @Inject
    lateinit var inputDeviceManager: InputDeviceManager

    @Inject
    lateinit var coreUpdater: com.swordfish.lemuroid.lib.core.CoreUpdater

    @Inject
    lateinit var directoriesManager: DirectoriesManager

    @Inject
    lateinit var statesManager: com.swordfish.lemuroid.lib.saves.StatesManager

    // Cauldron: the Hearth-style screens replace Lemuroid's
    private lateinit var flint: com.swordfish.lemuroid.app.flint.FlintState
    private val keyRouter by lazy {
        com.swordfish.lemuroid.app.flint.KeyRouter(this) { byController ->
            // B goes down, and a window it closes is heard once (Hearth's back)
            if (com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) { flint.backOrClose(byController) }) finish()
        }
    }

    private var folderCb: ((android.net.Uri) -> Unit)? = null
    private var imageCb: ((android.net.Uri) -> Unit)? = null
    private val folderLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) folderCb?.invoke(uri)
            folderCb = null
        }
    private var docCb: ((android.net.Uri) -> Unit)? = null
    private val docLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) docCb?.invoke(uri)
            docCb = null
        }
    private var createCb: ((android.net.Uri) -> Unit)? = null
    private val createLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) createCb?.invoke(uri)
            createCb = null
        }
    private val imageLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) imageCb?.invoke(uri)
            imageCb = null
        }

    private var skippedAt = 0L

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        // a button, not a key of Android's own keyboard (that one is no real device)
        if (event.action == android.view.KeyEvent.ACTION_DOWN && event.device?.isVirtual == false) com.swordfish.lemuroid.app.flint.LastInput.finger = false
        // a game is on its way and the library stays until it has drawn: no button does anything meanwhile
        if (com.swordfish.lemuroid.app.flint.GameStarting.active) return true
        // the window for a game that is still open: B cancels, A and the D-pad answer it, every other button waits
        com.swordfish.lemuroid.app.flint.ui.LibrarySwitch.state.value?.let { q ->
            if (q is com.swordfish.lemuroid.app.flint.ui.StillRunning.Saving) return true
            val nintendo = com.swordfish.lemuroid.app.flint.FlintPrefs.nintendoLayout(this)
            val backKey = if (nintendo) android.view.KeyEvent.KEYCODE_BUTTON_A else android.view.KeyEvent.KEYCODE_BUTTON_B
            when (event.keyCode) {
                backKey, android.view.KeyEvent.KEYCODE_BACK, android.view.KeyEvent.KEYCODE_ESCAPE -> {
                    if (if (event.keyCode == backKey) keyRouter.backPressed(event) else event.action == android.view.KeyEvent.ACTION_UP) {
                        com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) { com.swordfish.lemuroid.app.flint.ui.LibrarySwitch.cancel() }
                    }
                    return true
                }
                android.view.KeyEvent.KEYCODE_BUTTON_X, android.view.KeyEvent.KEYCODE_BUTTON_Y, android.view.KeyEvent.KEYCODE_BUTTON_L1,
                android.view.KeyEvent.KEYCODE_BUTTON_R1, android.view.KeyEvent.KEYCODE_BUTTON_L2, android.view.KeyEvent.KEYCODE_BUTTON_R2,
                android.view.KeyEvent.KEYCODE_BUTTON_START, android.view.KeyEvent.KEYCODE_BUTTON_SELECT,
                android.view.KeyEvent.KEYCODE_BUTTON_THUMBL, android.view.KeyEvent.KEYCODE_BUTTON_THUMBR,
                -> return true
            }
        }
        if (!::flint.isInitialized) return super.dispatchKeyEvent(event)
        // any button skips the splash and the setup animation
        if (flint.splash || flint.setupAnimation) {
            if (event.action == android.view.KeyEvent.ACTION_DOWN) {
                flint.splash = false
                flint.setupAnimation = false
                skippedAt = System.currentTimeMillis()
            }
            return true
        }
        // the release of the button that skipped is swallowed too, so B cannot also go back
        if (System.currentTimeMillis() - skippedAt < 500 && event.action == android.view.KeyEvent.ACTION_UP) return true
        // the close message goes with every press but another step back
        if (event.action == android.view.KeyEvent.ACTION_DOWN && flint.closeHint != null && !goesBack(event.keyCode)) flint.dropCloseHint()
        return keyRouter.handle(event) { super.dispatchKeyEvent(it) } ?: super.dispatchKeyEvent(event)
    }

    private fun goesBack(code: Int) =
        code == android.view.KeyEvent.KEYCODE_BACK || code == android.view.KeyEvent.KEYCODE_ESCAPE ||
            code == (if (com.swordfish.lemuroid.app.flint.FlintPrefs.nintendoLayout(this)) android.view.KeyEvent.KEYCODE_BUTTON_A else android.view.KeyEvent.KEYCODE_BUTTON_B)

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) com.swordfish.lemuroid.app.flint.LastInput.finger = true
        if (com.swordfish.lemuroid.app.flint.GameStarting.active) return true
        val hint = if (::flint.isInitialized && flint.closeHint != null) flint.closeHints else -1
        val used = super.dispatchTouchEvent(ev)
        // a tap takes the close message away, once the finger is up: Android's back gesture begins with a finger too, and then takes it over
        // (it never comes up here). A tap that brought a message of its own leaves that one
        if (ev.actionMasked == android.view.MotionEvent.ACTION_UP && hint >= 0 && flint.closeHints == hint) flint.dropCloseHint()
        return used
    }

    override fun dispatchGenericMotionEvent(ev: android.view.MotionEvent): Boolean =
        if (com.swordfish.lemuroid.app.flint.GameStarting.active) true else super.dispatchGenericMotionEvent(ev)

    override fun onStart() {
        super.onStart()
        flint.inFront = true
        // the library is in front again: its own volume, not that of a game Hearth started
        com.swordfish.lemuroid.app.flint.Sounds.forLibrary()
        com.swordfish.lemuroid.app.flint.Sounds.reload(applicationContext)
        // "Check automatically": at the start and back in front, at most once a day
        flint.autoCheckUpdate()
        flint.cameBack()
    }

    override fun onStop() {
        super.onStop()
        if (::flint.isInitialized) flint.inFront = false
        // the game has drawn over the library (or Cauldron went to the background): the library answers again when back
        com.swordfish.lemuroid.app.flint.GameStarting.end()
    }

    private val reviewManager = ReviewManager()

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModel.Factory(applicationContext, saveSyncManager)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            SystemBarStyle.dark(Color.TRANSPARENT),
            SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        com.swordfish.lemuroid.app.flint.Immersive.apply(this)

        GlobalScope.safeLaunch {
            reviewManager.initialize(applicationContext)
        }

        flint =
            com.swordfish.lemuroid.app.flint.FlintState(
                applicationContext, retrogradeDb, gameInteractor, coresSelection, coreUpdater, biosManager, directoriesManager, inputDeviceManager,
                statesManager,
            )
        com.swordfish.lemuroid.app.flint.Sounds.init(applicationContext)
        flint.createDocument = { name, cb ->
            createCb = cb
            createLauncher.launch(name)
        }
        if (com.swordfish.lemuroid.app.flint.SuiteFolder.connected(this)) flint.applyHearth()
        // a downloaded update that is installed, or of no use, goes: in the background, so the start isn't slower
        if (savedInstanceState == null) flint.cleanUpUpdate()
        flint.pickFolder = { initial, cb ->
            folderCb = cb
            folderLauncher.launch(initial)
        }
        flint.pickDocument = { cb ->
            docCb = cb
            docLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
        }
        flint.pickImage = { cb ->
            imageCb = cb
            imageLauncher.launch("image/*")
        }
        onBackPressedDispatcher.addCallback(
            this,
            object : androidx.activity.OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) { flint.backOrClose(byController = false) }) finish()
                }
            },
        )

        standStillWithoutAnimations()
        setContent {
            com.swordfish.lemuroid.app.flint.ui.FlintApp(flint)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun MainScreen(navController: NavHostController) {
        AppTheme {
            val navBackStackEntry = navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry.value?.destination
            val currentRoute =
                currentDestination?.route
                    ?.let { MainRoute.findByRoute(it) }
                    ?: MainRoute.HOME

            val infoDialogDisplayed =
                remember {
                    mutableStateOf(false)
                }

            LaunchedEffect(currentRoute) {
                mainViewModel.changeRoute(currentRoute)
            }

            val selectedGameState =
                remember {
                    mutableStateOf<Game?>(null)
                }

            val onGameLongClick = { game: Game ->
                selectedGameState.value = game
            }

            val onGameClick = { game: Game ->
                gameInteractor.onGamePlay(game)
            }

            val onGameFavoriteToggle = { game: Game, isFavorite: Boolean ->
                gameInteractor.onFavoriteToggle(game, isFavorite)
            }

            val onHelpPressed = {
                infoDialogDisplayed.value = true
            }

            val mainUIState =
                mainViewModel.state
                    .collectAsState(MainViewModel.UiState())
                    .value

            Scaffold(
                topBar = {
                    MainTopBar(
                        currentRoute = currentRoute,
                        navController = navController,
                        onHelpPressed = onHelpPressed,
                        mainUIState = mainUIState,
                        onUpdateQueryString = { mainViewModel.changeQueryString(it) },
                    )
                },
                bottomBar = { MainNavigationBar(currentRoute, navController) },
            ) { padding ->
                NavHost(
                    modifier = Modifier.fillMaxSize(),
                    navController = navController,
                    startDestination = MainRoute.HOME.route,
                ) {
                    composable(MainRoute.HOME) {
                        HomeScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        HomeViewModel.Factory(
                                            applicationContext,
                                            retrogradeDb,
                                            coresSelection,
                                        ),
                                ),
                            onGameClick = onGameClick,
                            onGameLongClick = onGameLongClick,
                            onOpenCoreSelection = { navController.navigateToRoute(MainRoute.SETTINGS_CORES_SELECTION) },
                        )
                    }
                    composable(MainRoute.FAVORITES) {
                        FavoritesScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory = FavoritesViewModel.Factory(retrogradeDb),
                                ),
                            onGameClick = onGameClick,
                            onGameLongClick = onGameLongClick,
                        )
                    }
                    composable(MainRoute.SEARCH) {
                        SearchScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory = SearchViewModel.Factory(retrogradeDb),
                                ),
                            searchQuery = mainUIState.searchQuery,
                            onGameClick = onGameClick,
                            onGameLongClick = onGameLongClick,
                            onGameFavoriteToggle = onGameFavoriteToggle,
                            onResetSearchQuery = { mainViewModel.changeQueryString("") },
                        )
                    }
                    composable(MainRoute.SYSTEMS) {
                        MetaSystemsScreen(
                            modifier = Modifier.padding(padding),
                            navController = navController,
                            viewModel =
                                viewModel(
                                    factory =
                                        MetaSystemsViewModel.Factory(
                                            retrogradeDb,
                                            applicationContext,
                                        ),
                                ),
                        )
                    }
                    composable(MainRoute.SYSTEM_GAMES) { entry ->
                        val metaSystemId = entry.arguments?.getString("metaSystemId")
                        GamesScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        GamesViewModel.Factory(
                                            retrogradeDb,
                                            MetaSystemID.valueOf(metaSystemId!!),
                                        ),
                                ),
                            onGameClick = onGameClick,
                            onGameLongClick = onGameLongClick,
                            onGameFavoriteToggle = onGameFavoriteToggle,
                        )
                    }
                    composable(MainRoute.SETTINGS) {
                        SettingsScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        SettingsViewModel.Factory(
                                            applicationContext,
                                            settingsInteractor,
                                            saveSyncManager,
                                            FlowSharedPreferences(
                                                SharedPreferencesHelper.getLegacySharedPreferences(
                                                    applicationContext,
                                                ),
                                            ),
                                        ),
                                ),
                            navController = navController,
                        )
                    }
                    composable(MainRoute.SETTINGS_ADVANCED) {
                        AdvancedSettingsScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        AdvancedSettingsViewModel.Factory(
                                            applicationContext,
                                            settingsInteractor,
                                        ),
                                ),
                            navController = navController,
                        )
                    }
                    composable(MainRoute.SETTINGS_BIOS) {
                        BiosScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory = BiosSettingsViewModel.Factory(biosManager),
                                ),
                        )
                    }
                    composable(MainRoute.SETTINGS_CORES_SELECTION) {
                        CoresSelectionScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        CoresSelectionViewModel.Factory(
                                            applicationContext,
                                            coresSelection,
                                        ),
                                ),
                        )
                    }
                    composable(MainRoute.SETTINGS_INPUT_DEVICES) {
                        InputDevicesSettingsScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        InputDevicesSettingsViewModel.Factory(
                                            applicationContext,
                                            inputDeviceManager,
                                        ),
                                ),
                        )
                    }
                    composable(MainRoute.SETTINGS_SAVE_SYNC) {
                        SaveSyncSettingsScreen(
                            modifier = Modifier.padding(padding),
                            viewModel =
                                viewModel(
                                    factory =
                                        SaveSyncSettingsViewModel.Factory(
                                            application,
                                            saveSyncManager,
                                        ),
                                ),
                        )
                    }
                }
            }

            MainGameContextActions(
                selectedGameState = selectedGameState,
                shortcutSupported = gameInteractor.supportShortcuts(),
                onGamePlay = { gameInteractor.onGamePlay(it) },
                onGameRestart = { gameInteractor.onGameRestart(it) },
                onFavoriteToggle = { game: Game, isFavorite: Boolean ->
                    gameInteractor.onFavoriteToggle(game, isFavorite)
                },
                onCreateShortcut = { gameInteractor.onCreateShortcut(it) },
                onSetCustomName = { game, name -> gameInteractor.onSetCustomName(game, name) },
                onClearCustomName = { game -> gameInteractor.onClearCustomName(game) },
                onSetCustomCoverUri = { game, uri -> gameInteractor.onSetCustomCoverUri(game, uri) },
                onClearCustomCoverUri = { game -> gameInteractor.onClearCustomCoverUri(game) },
            )

            if (infoDialogDisplayed.value) {
                val message =
                    remember {
                        val systemFolders =
                            SystemID.values()
                                .joinToString(", ") { "<i>${it.dbname}</i>" }

                        getString(R.string.lemuroid_help_content)
                            .replace("\$SYSTEMS", systemFolders)
                    }

                AlertDialog(
                    text = { HtmlText(text = message) },
                    onDismissRequest = { infoDialogDisplayed.value = false },
                    confirmButton = { },
                )
            }
        }
    }

    override fun activity(): Activity = this

    override fun isBusy(): Boolean = mainViewModel.state.value.operationInProgress ?: false

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        when (requestCode) {
            BaseGameActivity.REQUEST_PLAY_GAME -> {
                com.swordfish.lemuroid.app.flint.GameStarting.gameEnded()
                com.swordfish.lemuroid.app.flint.RunningGame.clear(applicationContext)
                val again = BaseGameActivity.gameToStartAgain(resultCode, data)
                if (again != null) {
                    lifecycleScope.safeLaunch {
                        gameLaunchTaskHandler.handleGameFinish(false, this@MainActivity, resultCode, data)
                        if (com.swordfish.lemuroid.app.flint.GameStarting.waitUntilClosed(applicationContext)) {
                            gameInteractor.startAgain(again)
                        } else {
                            flint.say("The game could not start again. Start it from the library", ok = false)
                        }
                    }
                    return
                }
                GlobalScope.safeLaunch {
                    gameLaunchTaskHandler.handleGameFinish(
                        true,
                        this@MainActivity,
                        resultCode,
                        data,
                    )
                }
            }
        }
    }

    @dagger.Module
    abstract class Module {
        @dagger.Module
        companion object {
            @Provides
            @PerActivity
            @JvmStatic
            fun settingsInteractor(
                activity: MainActivity,
                directoriesManager: DirectoriesManager,
            ) = SettingsInteractor(activity, directoriesManager)

            @Provides
            @PerActivity
            @JvmStatic
            fun gameInteractor(
                activity: MainActivity,
                retrogradeDb: RetrogradeDatabase,
                shortcutsGenerator: ShortcutsGenerator,
                gameLauncher: GameLauncher,
                customCoverManager: CustomCoverManager,
            ) = GameInteractor(activity, retrogradeDb, shortcutsGenerator, gameLauncher, customCoverManager)
        }
    }
}
