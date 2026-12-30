package com.swordfish.lemuroid.app.shared.game

import com.swordfish.lemuroid.common.graphics.takeScreenshot
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.swordfish.lemuroid.app.mobile.feature.game.GameActivity
import com.swordfish.lemuroid.app.mobile.feature.game.GameService
import com.swordfish.lemuroid.app.mobile.feature.settings.SettingsManager
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.AppTheme
import com.swordfish.lemuroid.app.shared.GameMenuContract
import com.swordfish.lemuroid.app.shared.ImmersiveActivity
import com.swordfish.lemuroid.app.shared.coreoptions.CoreOption
import com.swordfish.lemuroid.app.shared.coreoptions.LemuroidCoreOption
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelSideEffects
import com.swordfish.lemuroid.app.shared.input.InputDeviceManager
import com.swordfish.lemuroid.app.shared.rumble.RumbleManager
import com.swordfish.lemuroid.app.shared.settings.ControllerConfigsManager
import com.swordfish.lemuroid.common.animationDuration
import com.swordfish.lemuroid.common.coroutines.launchOnState
import com.swordfish.lemuroid.common.displayToast
import com.swordfish.lemuroid.common.dump
import com.swordfish.lemuroid.common.kotlin.serializable
import com.swordfish.lemuroid.lib.core.CoreVariablesManager
import com.swordfish.lemuroid.lib.game.GameLoader
import com.swordfish.lemuroid.lib.library.ExposedSetting
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.saves.SavesManager
import com.swordfish.lemuroid.lib.saves.StatesManager
import com.swordfish.lemuroid.lib.saves.StatesPreviewManager
import com.swordfish.touchinput.radial.sensors.TiltConfiguration
import dagger.Lazy
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@OptIn(DelicateCoroutinesApi::class)
abstract class BaseGameActivity : ImmersiveActivity() {
    protected lateinit var game: Game
    private lateinit var system: GameSystem
    protected lateinit var systemCoreConfig: SystemCoreConfig

    @Inject
    lateinit var settingsManager: SettingsManager

    @Inject
    lateinit var statesManager: StatesManager

    @Inject
    lateinit var savesManager: SavesManager

    @Inject
    lateinit var statesPreviewManager: StatesPreviewManager

    @Inject
    lateinit var coreVariablesManager: CoreVariablesManager

    @Inject
    lateinit var inputDeviceManager: InputDeviceManager

    @Inject
    lateinit var gameLoader: GameLoader

    @Inject
    lateinit var controllerConfigsManager: ControllerConfigsManager

    @Inject
    lateinit var rumbleManager: RumbleManager

    @Inject
    lateinit var sharedPreferences: Lazy<SharedPreferences>

    private lateinit var baseGameScreenViewModel: BaseGameScreenViewModel

    private val startGameTime = System.currentTimeMillis()
    private var finishTriggered = false

    /** The pause menu's Restart now: once this game has saved and closed, the screen that started it starts it again. */
    private var startAgain = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setUpExceptionsHandler()
        GameService.startService(applicationContext, intent)
        // Hearth starts another game while this one is open, and the player chose Start: save, then close
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            switchReceiver,
            android.content.IntentFilter(com.swordfish.lemuroid.app.flint.SwitchGame.action(this)),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        game = intent.getSerializableExtra(EXTRA_GAME) as Game
        systemCoreConfig = intent.getSerializableExtra(EXTRA_SYSTEM_CORE_CONFIG) as SystemCoreConfig
        system = GameSystem.findById(game.systemId)

        val viewModel by viewModels<BaseGameScreenViewModel> {
            BaseGameScreenViewModel.Factory(
                applicationContext,
                game,
                settingsManager,
                inputDeviceManager,
                controllerConfigsManager,
                system,
                systemCoreConfig,
                sharedPreferences.get(),
                savesManager,
                statesManager,
                statesPreviewManager,
                coreVariablesManager,
                rumbleManager,
            )
        }

        baseGameScreenViewModel = viewModel

        lifecycle.addObserver(baseGameScreenViewModel)

        setContent {
            AppTheme {
                BaseGameScreen(viewModel = baseGameScreenViewModel, title = game.customName ?: game.title, entered = { entered.await() }) {
                    GameScreen(viewModel)
                }
            }
        }

        lifecycleScope.launch {
            baseGameScreenViewModel.loadGame(
                applicationContext,
                game,
                systemCoreConfig,
                gameLoader,
                intent.getBooleanExtra(EXTRA_LOAD_SAVE, false),
            )
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    baseGameScreenViewModel.requestFinish()
                }
            },
        )

        initialiseFlows()
    }

    @Composable
    abstract fun GameScreen(viewModel: BaseGameScreenViewModel)

    private fun initialiseFlows() {
        launchOnState(Lifecycle.State.CREATED) {
            initializeViewModelsEffectsFlow()
        }
    }

    private fun setUpExceptionsHandler() {
        Thread.setDefaultUncaughtExceptionHandler { thread, exception ->
            performUnexpectedErrorFinish(exception)
        }
    }

    private fun transformExposedSetting(
        exposedSetting: ExposedSetting,
        coreOptions: List<CoreOption>,
    ): LemuroidCoreOption? {
        return coreOptions
            .firstOrNull { it.variable.key == exposedSetting.key }
            ?.let { LemuroidCoreOption(exposedSetting, it) }
    }

    private fun displayOptionsDialog(
        currentTiltConfiguration: TiltConfiguration,
        tiltConfigurations: List<TiltConfiguration>,
    ) {
        if (baseGameScreenViewModel.loadingState.value) {
            return
        }

        val coreOptions = getCoreOptions()

        val options =
            systemCoreConfig.exposedSettings
                .mapNotNull { transformExposedSetting(it, coreOptions) }

        val advancedOptions =
            systemCoreConfig.exposedAdvancedSettings
                .mapNotNull { transformExposedSetting(it, coreOptions) }

        val intent =
            Intent(this, getDialogClass()).apply {
                this.putExtra(GameMenuContract.EXTRA_CORE_OPTIONS, options.toTypedArray())
                this.putExtra(GameMenuContract.EXTRA_ADVANCED_CORE_OPTIONS, advancedOptions.toTypedArray())
                this.putExtra(
                    GameMenuContract.EXTRA_CURRENT_DISK,
                    baseGameScreenViewModel.retroGameView.retroGameView?.getCurrentDisk() ?: 0,
                )
                this.putExtra(
                    GameMenuContract.EXTRA_DISKS,
                    baseGameScreenViewModel.retroGameView.retroGameView?.getAvailableDisks() ?: 0,
                )
                this.putExtra(GameMenuContract.EXTRA_GAME, game)
                // Cauldron: the game menu runs in its own process and gets the screen simulation and controller setting here
                this.putExtra("cauldron_sim", com.swordfish.lemuroid.app.flint.FlintPrefs.simScreen(this@BaseGameActivity))
                this.putExtra("cauldron_controller", com.swordfish.lemuroid.app.flint.FlintPrefs.controllerMode(this@BaseGameActivity))
                this.putExtra(GameMenuContract.EXTRA_SYSTEM_CORE_CONFIG, systemCoreConfig)
                this.putExtra(
                    GameMenuContract.EXTRA_AUDIO_ENABLED,
                    baseGameScreenViewModel.retroGameView.retroGameView?.audioEnabled,
                )
                this.putExtra(GameMenuContract.EXTRA_FAST_FORWARD_SUPPORTED, system.fastForwardSupport)
                this.putExtra(
                    GameMenuContract.EXTRA_FAST_FORWARD,
                    (baseGameScreenViewModel.retroGameView.retroGameView?.frameSpeed ?: 1) > 1,
                )
                this.putExtra(GameMenuContract.EXTRA_CURRENT_TILT_CONFIG, currentTiltConfiguration)
                // TODO PADS... Make sure to avoid passing this if a physical pad is connected.
                this.putExtra(GameMenuContract.EXTRA_TILT_ALL_CONFIGS, tiltConfigurations.toTypedArray())
            }
        // Cauldron: a small still of the game for the pause menu to blur behind it (the live game is never blurred). It is
        // taken as the menu opens; the menu shows a dark layer until the file is there.
        val still = java.io.File(cacheDir, "cauldron_pause_still.jpg")
        still.delete()
        intent.putExtra("cauldron_still", still.path)
        GlobalScope.launch {
            val bmp = runCatching { baseGameScreenViewModel.retroGameView.retroGameView?.takeScreenshot(640, 1) }.getOrNull() ?: return@launch
            runCatching {
                val tmp = java.io.File(cacheDir, "cauldron_pause_still.tmp")
                tmp.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) }
                tmp.renameTo(still)
            }
        }
        startActivityForResult(intent, DIALOG_REQUEST)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    protected abstract fun getDialogClass(): Class<out Activity>

    private fun getCoreOptions(): List<CoreOption> {
        return baseGameScreenViewModel.retroGameView.retroGameView?.getVariables()
            ?.mapNotNull {
                val coreOptionResult =
                    runCatching {
                        CoreOption.fromLibretroDroidVariable(it)
                    }
                coreOptionResult.getOrNull()
            } ?: listOf()
    }

    private suspend fun initializeViewModelsEffectsFlow() {
        baseGameScreenViewModel.getSideEffects()
            .collect {
                when (it) {
                    is GameViewModelSideEffects.UiEffect.ShowMenu ->
                        displayOptionsDialog(
                            it.currentTiltConfiguration,
                            it.tiltConfigurations,
                        )
                    is GameViewModelSideEffects.UiEffect.ShowToast -> displayToast(it.message)
                    is GameViewModelSideEffects.UiEffect.SuccessfulFinish -> performSuccessfulActivityFinish()
                    is GameViewModelSideEffects.UiEffect.FailureFinish -> performErrorFinish(it.message)
                    is GameViewModelSideEffects.UiEffect.SaveQuickSave -> performSaveQuickSave()
                    is GameViewModelSideEffects.UiEffect.LoadQuickSave -> performLoadQuickSave()
                    is GameViewModelSideEffects.UiEffect.ToggleFastForward -> performToggleFastForward()
                    is GameViewModelSideEffects.UiEffect.Shortcut -> performShortcut(it.type)
                }
            }
    }

    private fun performSaveQuickSave() {
        baseGameScreenViewModel.saveQuickSave()
    }

    private fun performLoadQuickSave() {
        baseGameScreenViewModel.loadQuickSave()
    }

    /** Cauldron: after a save over a used slot the note offers to take it back, as after a load. False when there is nothing to take back. */
    private fun offerUndo(
        how: com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelSaves.Saved,
        slot: Int,
    ): Boolean {
        if (how != com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelSaves.Saved.REPLACED) return false
        com.swordfish.lemuroid.app.flint.UndoLoad.show("Saved in slot ${slot + 1}")
        return true
    }

    /** Cauldron: the actions a button combination starts besides the menu, quick save and fast forward. */
    private fun performShortcut(type: com.swordfish.lemuroid.app.shared.settings.GameShortcutType) {
        val slot = com.swordfish.lemuroid.app.flint.FlintPrefs.quickSlot(this)
        fun say(text: String) = android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_SHORT).show()
        when (type) {
            com.swordfish.lemuroid.app.shared.settings.GameShortcutType.SAVE_SLOT ->
                GlobalScope.launch {
                    val how = baseGameScreenViewModel.saveSlot(slot)
                    if (!offerUndo(how, slot)) runOnUiThread { say(if (how == com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelSaves.Saved.FAILED) "Could not save" else "Saved in slot ${slot + 1}") }
                }
            com.swordfish.lemuroid.app.shared.settings.GameShortcutType.LOAD_SLOT ->
                GlobalScope.launch {
                    baseGameScreenViewModel.loadSlot(slot)
                    com.swordfish.lemuroid.app.flint.UndoLoad.show("Loaded slot ${slot + 1}")
                }
            com.swordfish.lemuroid.app.shared.settings.GameShortcutType.NEXT_SLOT,
            com.swordfish.lemuroid.app.shared.settings.GameShortcutType.PREVIOUS_SLOT -> {
                val d = if (type == com.swordfish.lemuroid.app.shared.settings.GameShortcutType.NEXT_SLOT) 1 else 3
                val now = (slot + d) % 4
                com.swordfish.lemuroid.app.flint.FlintPrefs.setQuickSlot(this, now)
                say("Save slot ${now + 1}")
            }
            com.swordfish.lemuroid.app.shared.settings.GameShortcutType.SCREENSHOT ->
                GlobalScope.launch {
                    val bmp = baseGameScreenViewModel.retroGameView.retroGameView?.takeScreenshot(1920, 3)
                    val ok = bmp != null && com.swordfish.lemuroid.app.flint.Screenshots.save(applicationContext, bmp, game.title)
                    runOnUiThread { say(if (ok) "Screenshot saved in Pictures/Cauldron" else "Could not take a screenshot") }
                }
            com.swordfish.lemuroid.app.shared.settings.GameShortcutType.MUTE ->
                baseGameScreenViewModel.retroGameView.retroGameView?.apply {
                    audioEnabled = !audioEnabled
                    say(if (audioEnabled) "Sound on" else "Sound off")
                }
            else -> {}
        }
    }

    private fun performToggleFastForward() {
        baseGameScreenViewModel.toggleFastForward()
    }

    // Cauldron: the D-pad of most handhelds comes as motion (the hat axes), not as key presses. While the layout editor is
    // open, a press of it becomes the editor's Up, Down, Left or Right, once per press, and doesn't reach the game
    private var editorHatX = 0
    private var editorHatY = 0

    private fun editorHat(event: MotionEvent): Boolean {
        val h = com.swordfish.lemuroid.app.flint.ui.PadEditorKeys.handler ?: return false
        if (event.source and android.view.InputDevice.SOURCE_JOYSTICK != android.view.InputDevice.SOURCE_JOYSTICK) return false
        fun dir(v: Float) = if (v > 0.5f) 1 else if (v < -0.5f) -1 else 0
        val x = dir(event.getAxisValue(MotionEvent.AXIS_HAT_X))
        val y = dir(event.getAxisValue(MotionEvent.AXIS_HAT_Y))
        if (x != editorHatX && x != 0) h(if (x > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT)
        if (y != editorHatY && y != 0) h(if (y > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP)
        editorHatX = x
        editorHatY = y
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (editorHat(event)) return true
        val handled = baseGameScreenViewModel.sendMotionEvent(event)
        if (handled) {
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    // Cauldron: the layout editor gets the controller before the screen's own focus handling
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val h = com.swordfish.lemuroid.app.flint.ui.PadEditorKeys.handler
        if (h != null) {
            if (event.action == KeyEvent.ACTION_DOWN && h(event.keyCode)) return true
            if (event.action == KeyEvent.ACTION_UP && event.keyCode != KeyEvent.KEYCODE_BACK) return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        // Cauldron: the layout editor takes the controller while it is open
        com.swordfish.lemuroid.app.flint.ui.PadEditorKeys.handler?.let { h -> if (h(keyCode)) return true }
        if (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT && com.swordfish.lemuroid.app.flint.UndoLoad.active()) {
            com.swordfish.lemuroid.app.flint.UndoLoad.clear()
            GlobalScope.launch { baseGameScreenViewModel.undo() }
            return true
        }
        val handled = baseGameScreenViewModel.sendKeyEvent(keyCode, event)
        if (handled) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean {
        if (com.swordfish.lemuroid.app.flint.ui.PadEditorKeys.handler != null) return true
        val handled = baseGameScreenViewModel.sendKeyEvent(keyCode, event)
        if (handled) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun performSuccessfulActivityFinish() {
        val resultIntent =
            Intent().apply {
                putExtra(PLAY_GAME_RESULT_SESSION_DURATION, System.currentTimeMillis() - startGameTime)
                putExtra(PLAY_GAME_RESULT_GAME, intent.getSerializableExtra(EXTRA_GAME))
                putExtra(PLAY_GAME_RESULT_START_AGAIN, startAgain)
            }

        setResult(RESULT_OK, resultIntent)
        finishAndExitProcess()
    }

    private fun performUnexpectedErrorFinish(exception: Throwable) {
        Timber.e(exception, "Handling java exception in BaseGameActivity")
        val resultIntent =
            Intent().apply {
                putExtra(PLAY_GAME_RESULT_ERROR, exception.message)
                crashNames()
            }

        setResult(RESULT_UNEXPECTED_ERROR, resultIntent)
        finishAndExitProcess()
    }

    /** Cauldron's crash screen names the game and its core. */
    private fun Intent.crashNames() {
        runCatching { putExtra(PLAY_GAME_RESULT_GAME_TITLE, (intent.getSerializableExtra(EXTRA_GAME) as? Game)?.let { it.customName ?: it.title }) }
        runCatching { putExtra(PLAY_GAME_RESULT_CORE_NAME, (intent.getSerializableExtra(EXTRA_SYSTEM_CORE_CONFIG) as? SystemCoreConfig)?.coreID?.coreDisplayName) }
    }

    private fun performErrorFinish(message: String) {
        val resultIntent =
            Intent().apply {
                putExtra(PLAY_GAME_RESULT_ERROR, message)
                crashNames()
            }

        setResult(RESULT_ERROR, resultIntent)
        finishAndExitProcess()
    }

    private fun finishAndExitProcess() {
        onFinishTriggered()
        GlobalScope.launch {
            delay(animationDuration().toLong())
            GameService.requestTermination()
        }
        finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    open fun onFinishTriggered() {
        finishTriggered = true
    }

    override fun onStop() {
        if (!finishTriggered && !isFinishing && !isChangingConfigurations && com.swordfish.lemuroid.app.flint.FlintPrefs.backgroundSave(this)) {
            baseGameScreenViewModel.requestBackgroundSave()
        }
        super.onStop()
    }

    private val switchReceiver =
        object : android.content.BroadcastReceiver() {
            override fun onReceive(
                context: android.content.Context,
                intent: Intent,
            ) {
                val id = intent.getStringExtra(com.swordfish.lemuroid.app.flint.SwitchGame.EXTRA_ID) ?: return
                if (!::baseGameScreenViewModel.isInitialized) {
                    com.swordfish.lemuroid.app.flint.SwitchGame.report(applicationContext, id, false)
                    return
                }
                baseGameScreenViewModel.requestSaveAndClose { ok ->
                    com.swordfish.lemuroid.app.flint.SwitchGame.report(applicationContext, id, ok)
                }
            }
        }

    override fun onDestroy() {
        runCatching { unregisterReceiver(switchReceiver) }
        if (!isChangingConfigurations) {
            GameService.requestTermination()
        }
        super.onDestroy()
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == DIALOG_REQUEST) {
            Timber.i("Game menu dialog response: ${data?.extras.dump()}")
            val restart = data?.getBooleanExtra(GameMenuContract.RESULT_RESET, false) == true
            if (data?.hasExtra(GameMenuContract.RESULT_SAVE) == true) {
                val slot = data.getIntExtra(GameMenuContract.RESULT_SAVE, 0)
                GlobalScope.launch {
                    val how = baseGameScreenViewModel.saveSlot(slot)
                    if (how == com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelSaves.Saved.FAILED) {
                        // "Save and restart" without a save would lose what was to be kept: then the game goes on
                        runOnUiThread { android.widget.Toast.makeText(this@BaseGameActivity, if (restart) "Could not save, so the game goes on" else "Could not save", android.widget.Toast.LENGTH_SHORT).show() }
                    } else {
                        if (restart) baseGameScreenViewModel.reset()
                        // after the restart, so the note has its whole time on the screen
                        offerUndo(how, slot)
                    }
                }
            } else if (restart) {
                GlobalScope.launch {
                    baseGameScreenViewModel.reset()
                }
            }
            if (data?.hasExtra(GameMenuContract.RESULT_LOAD) == true) {
                val slot = data.getIntExtra(GameMenuContract.RESULT_LOAD, 0)
                GlobalScope.launch {
                    baseGameScreenViewModel.loadSlot(slot)
                    com.swordfish.lemuroid.app.flint.UndoLoad.show("Loaded slot ${slot + 1}")
                }
            }
            if (data?.getBooleanExtra(GameMenuContract.RESULT_QUIT, false) == true) {
                baseGameScreenViewModel.requestFinish()
            }
            if (data?.getBooleanExtra(GameMenuContract.RESULT_START_AGAIN, false) == true && !baseGameScreenViewModel.loadingState.value) {
                // the same way out as Back to library: the save is written first
                startAgain = true
                baseGameScreenViewModel.requestFinish()
            }
            if (data?.hasExtra(GameMenuContract.RESULT_CHANGE_DISK) == true) {
                val index = data.getIntExtra(GameMenuContract.RESULT_CHANGE_DISK, 0)
                baseGameScreenViewModel.retroGameView.retroGameView?.changeDisk(index)
            }
            if (data?.hasExtra(GameMenuContract.RESULT_ENABLE_AUDIO) == true) {
                baseGameScreenViewModel.retroGameView.retroGameView?.apply {
                    this.audioEnabled =
                        data.getBooleanExtra(
                            GameMenuContract.RESULT_ENABLE_AUDIO,
                            true,
                        )
                }
            }
            if (data?.hasExtra(GameMenuContract.RESULT_ENABLE_FAST_FORWARD) == true) {
                baseGameScreenViewModel.retroGameView.retroGameView?.apply {
                    val fastForwardEnabled =
                        data.getBooleanExtra(
                            GameMenuContract.RESULT_ENABLE_FAST_FORWARD,
                            false,
                        )
                    this.frameSpeed = if (fastForwardEnabled) com.swordfish.lemuroid.app.flint.FlintPrefs.int(this@BaseGameActivity, "flint_ff_speed", 3).coerceIn(2, 8) else 1
                }
            }
            if (data?.getBooleanExtra(GameMenuContract.RESULT_SCREENSHOT, false) == true) {
                // Cauldron: a full-size picture of the game, saved in Pictures/Cauldron
                GlobalScope.launch {
                    kotlinx.coroutines.delay(350)
                    val view = baseGameScreenViewModel.retroGameView.retroGameView
                    val bmp = view?.takeScreenshot(1920, 3)
                    val ok = bmp != null && com.swordfish.lemuroid.app.flint.Screenshots.save(applicationContext, bmp, game.title)
                    runOnUiThread {
                        android.widget.Toast.makeText(
                            this@BaseGameActivity,
                            if (ok) "Screenshot saved in Pictures/Cauldron" else "Could not take a screenshot",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
            if (data?.getBooleanExtra(GameMenuContract.RESULT_EDIT_TOUCH_CONTROLS, false) == true) {
                baseGameScreenViewModel.showEditControls(true)
            }
            if (data?.hasExtra(GameMenuContract.RESULT_CHANGE_TILT_CONFIG) == true) {
                val tiltConfig = data.serializable<TiltConfiguration>(GameMenuContract.RESULT_CHANGE_TILT_CONFIG)
                baseGameScreenViewModel.changeTiltConfiguration(tiltConfig!!)
            }
        }
    }

    companion object {
        const val DIALOG_REQUEST = 100

        private const val EXTRA_GAME = "GAME"
        private const val EXTRA_LOAD_SAVE = "LOAD_SAVE"
        private const val EXTRA_SYSTEM_CORE_CONFIG = "EXTRA_SYSTEM_CORE_CONFIG"

        const val REQUEST_PLAY_GAME = 1001
        const val PLAY_GAME_RESULT_SESSION_DURATION = "PLAY_GAME_RESULT_SESSION_DURATION"
        const val PLAY_GAME_RESULT_GAME = "PLAY_GAME_RESULT_GAME"
        const val PLAY_GAME_RESULT_START_AGAIN = "PLAY_GAME_RESULT_START_AGAIN"

        /** The game to start again, when the one that just ended asks for it ("Restart now"); null after every other end. */
        fun gameToStartAgain(
            resultCode: Int,
            data: Intent?,
        ): Game? {
            if (resultCode != Activity.RESULT_OK || data?.getBooleanExtra(PLAY_GAME_RESULT_START_AGAIN, false) != true) return null
            @Suppress("DEPRECATION")
            return data.getSerializableExtra(PLAY_GAME_RESULT_GAME) as? Game
        }

        const val PLAY_GAME_RESULT_ERROR = "PLAY_GAME_RESULT_ERROR"
        const val PLAY_GAME_RESULT_GAME_TITLE = "PLAY_GAME_RESULT_GAME_TITLE"
        const val PLAY_GAME_RESULT_CORE_NAME = "PLAY_GAME_RESULT_CORE_NAME"

        const val RESULT_ERROR = Activity.RESULT_FIRST_USER + 2
        const val RESULT_UNEXPECTED_ERROR = Activity.RESULT_FIRST_USER + 3

        fun launchGame(
            activity: Activity,
            systemCoreConfig: SystemCoreConfig,
            game: Game,
            loadSave: Boolean,
        ) {
            val gameActivity = GameActivity::class.java
            // Android takes the animation only on the main thread, straight after the start (this is called from a
            // coroutine elsewhere, where it was ignored and the device's own slide played)
            activity.runOnUiThread {
                activity.startActivityForResult(
                    Intent(activity, gameActivity).apply {
                        putExtra(EXTRA_GAME, game)
                        putExtra(EXTRA_LOAD_SAVE, loadSave)
                        putExtra(EXTRA_SYSTEM_CORE_CONFIG, systemCoreConfig)
                    },
                    REQUEST_PLAY_GAME,
                )
                // from Hearth, Cauldron's Starting screen and the game's first picture are the same: no movement between them
                if (activity is ExternalGameLauncherActivity && com.swordfish.lemuroid.app.flint.FlintPrefs.fromHearth(activity)) {
                    activity.overridePendingTransition(0, 0)
                } else {
                    activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                }
            }
        }
    }
}
