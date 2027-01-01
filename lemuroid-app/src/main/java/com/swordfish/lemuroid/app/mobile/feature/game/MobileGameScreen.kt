package com.swordfish.lemuroid.app.mobile.feature.game

import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import androidx.compose.ui.draw.clip
import android.graphics.RectF
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.swordfish.lemuroid.app.shared.game.BaseGameScreenViewModel
import com.swordfish.lemuroid.app.shared.game.viewmodel.GameViewModelTouchControls.Companion.MENU_LOADING_ANIMATION_MILLIS
import com.swordfish.lemuroid.app.shared.settings.HapticFeedbackMode
import com.swordfish.lemuroid.lib.controller.ControllerConfig
import com.swordfish.touchinput.controller.R
import com.swordfish.touchinput.radial.LemuroidPadTheme
import com.swordfish.touchinput.radial.LocalLemuroidPadTheme
import com.swordfish.touchinput.radial.sensors.TiltConfiguration
import com.swordfish.touchinput.radial.settings.TouchControllerSettingsManager
import com.swordfish.touchinput.radial.ui.GlassSurface
import com.swordfish.touchinput.radial.ui.LemuroidButtonPressFeedback
import gg.padkit.PadKit
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import com.swordfish.lemuroid.app.flint.ui.CauldronPad
import gg.padkit.config.HapticFeedbackType
import gg.padkit.inputstate.InputState

@Composable
fun MobileGameScreen(viewModel: BaseGameScreenViewModel) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = constraints.maxWidth > constraints.maxHeight

        LaunchedEffect(isLandscape) {
            val orientation =
                if (isLandscape) {
                    TouchControllerSettingsManager.Orientation.LANDSCAPE
                } else {
                    TouchControllerSettingsManager.Orientation.PORTRAIT
                }
            viewModel.onScreenOrientationChanged(orientation)
        }

        val controllerConfigState = viewModel.getTouchControllerConfig().collectAsState(null)
        val touchControlsVisibleState = viewModel.isTouchControllerVisible().collectAsState(false)
        val touchControllerSettingsState =
            viewModel
                .getTouchControlsSettings(LocalDensity.current, WindowInsets.displayCutout)
                .collectAsState(null)

        val touchControllerSettings = touchControllerSettingsState.value
        val currentControllerConfig = controllerConfigState.value

        val tiltConfiguration = viewModel.getTiltConfiguration().collectAsState(TiltConfiguration.Disabled)
        val tiltSimulatedStates = viewModel.getSimulatedTiltEvents().collectAsState(InputState())
        val tiltSimulatedControls = remember { derivedStateOf { tiltConfiguration.value.controlIds() } }

        // Cauldron: which pad shape, where its buttons are, and whether it shows
        val padId = currentControllerConfig?.touchControllerID ?: viewModel.cauldronDefaultPad
        val wDp = with(LocalDensity.current) { constraints.maxWidth.toDp().value }
        val hDp = with(LocalDensity.current) { constraints.maxHeight.toDp().value }
        val padCtx = androidx.compose.ui.platform.LocalContext.current
        val layout =
            remember(padId, isLandscape, wDp, hDp) {
                mutableStateOf(
                    if (padId == null) {
                        emptyList<com.swordfish.lemuroid.app.flint.PadLayouts.El>() to null
                    } else {
                        com.swordfish.lemuroid.app.flint.PadLayouts.load(padCtx, padId, viewModel.cauldronGameId, viewModel.cauldronSystemId, !isLandscape, wDp, hDp)
                    },
                )
            }
        val editing = viewModel.isEditControlShown().collectAsState(false).value
        val cauldronVisible = com.swordfish.lemuroid.app.flint.ui.rememberPadVisible()

        val hapticFeedbackMode =
            viewModel
                .getTouchHapticFeedbackMode()
                .collectAsState(HapticFeedbackMode.NONE)

        val padHapticFeedback =
            when (hapticFeedbackMode.value) {
                HapticFeedbackMode.NONE -> HapticFeedbackType.NONE
                HapticFeedbackMode.PRESS -> HapticFeedbackType.PRESS
                HapticFeedbackMode.PRESS_RELEASE -> HapticFeedbackType.PRESS_RELEASE
            }

        PadKit(
            modifier = Modifier.fillMaxSize(),
            onInputEvents = { viewModel.handleVirtualInputEvent(it) },
            hapticFeedbackType = padHapticFeedback,
            simulatedState = tiltSimulatedStates,
            simulatedControlIds = tiltSimulatedControls,
        ) {
            val localContext = LocalContext.current
            val lifecycle = LocalLifecycleOwner.current

            val fullScreenPosition = remember { mutableStateOf<Rect?>(null) }
            val viewportPosition = remember { mutableStateOf<Rect?>(null) }

            AndroidView(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { fullScreenPosition.value = it.boundsInRoot() },
                factory = {
                    viewModel.createRetroView(localContext, lifecycle)
                },
            )

            val fullPos = fullScreenPosition.value
            val viewPos = viewportPosition.value

            // Cauldron: the game's own rectangle (Fill or Whole pixels, per system), always set as the viewport, so the game
            // and the border's hole match exactly. It is worked out inside the area the on-screen controls leave, with the
            // screen position setting; systems Cauldron can't frame keep today's viewport (the whole area)
            val screenCtx = LocalContext.current
            val spec = remember { com.swordfish.lemuroid.app.flint.GameScreen.spec(viewModel.cauldronSystemId) }
            val border = remember { com.swordfish.lemuroid.app.flint.GameScreen.border(screenCtx, viewModel.cauldronSystemId) }
            val whole = remember { com.swordfish.lemuroid.app.flint.GameScreen.wholePixels(screenCtx, viewModel.cauldronSystemId) }
            val align =
                remember {
                    com.swordfish.lemuroid.app.flint.FlintPrefs.string(screenCtx, screenCtx.getString(com.swordfish.lemuroid.R.string.pref_key_viewport_alignment), "center")
                }
            // the region: from the file name, else from the frames of the first second (about 50 = PAL, 60 = NTSC); until
            // it is clear the game stands at Fill
            val pal =
                remember {
                    mutableStateOf(
                        if (spec?.ntsc == spec?.pal) false else com.swordfish.lemuroid.app.flint.GameScreen.palFromName(viewModel.cauldronGame.fileName),
                    )
                }
            if (whole && spec != null && pal.value == null) {
                LaunchedEffect(Unit) {
                    val view = viewModel.retroGameView.retroGameViewFlow()
                    val frames = java.util.concurrent.atomic.AtomicInteger(0)
                    kotlinx.coroutines.coroutineScope {
                        val count =
                            launch {
                                view.getGLRetroEvents()
                                    .filterIsInstance<com.swordfish.libretrodroid.GLRetroView.GLRetroEvents.FrameRendered>()
                                    .collect { frames.incrementAndGet() }
                            }
                        // wait for the first frames, then count one second
                        while (frames.get() == 0) kotlinx.coroutines.delay(50)
                        frames.set(0)
                        kotlinx.coroutines.delay(1000)
                        val n = frames.get()
                        count.cancel()
                        if (n in 40..70) pal.value = n < 55
                    }
                }
            }
            val hole = remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            // the bezel's lens around the game: a little smaller in Fill, room kept free all round in Whole pixels
            val bezelPx = with(LocalDensity.current) { border.marginDp.dp.toPx() }

            LaunchedEffect(fullPos, viewPos, pal.value) {
                val gameView = viewModel.retroGameView.retroGameViewFlow()
                if (fullPos == null || viewPos == null) return@LaunchedEffect
                val target =
                    if (spec == null) {
                        viewPos
                    } else {
                        val lines = if (!whole || pal.value == null) null else if (pal.value == true) spec.pal else spec.ntsc
                        com.swordfish.lemuroid.app.flint.GameScreen.gameRect(viewPos, spec.aspect, lines, align, border.inset, bezelPx)
                    }
                hole.value = if (spec == null) null else target.translate(-fullPos.left, -fullPos.top)
                val viewport =
                    RectF(
                        (target.left - fullPos.left) / fullPos.width,
                        (target.top - fullPos.top) / fullPos.height,
                        (target.right - fullPos.left) / fullPos.width,
                        (target.bottom - fullPos.top) / fullPos.height,
                    )
                gameView.viewport = viewport
            }

            // Cauldron: the border, in front of the game and behind the on-screen controls
            val holeRect = hole.value
            if (holeRect != null && border != com.swordfish.lemuroid.app.flint.GameScreen.Border.BLACK) {
                val fire = remember(com.swordfish.lemuroid.app.flint.ui.ThemeVersion.value) { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.fireOf(screenCtx) }
                com.swordfish.lemuroid.app.flint.ui.GameBorder(border, holeRect, fire)
            }

            ConstraintLayout(
                modifier = Modifier.fillMaxSize(),
                constraintSet =
                    GameScreenLayout.buildConstraintSet(
                        isLandscape,
                        currentControllerConfig?.allowTouchOverlay ?: true,
                    ),
            ) {
                Box(
                    modifier =
                        Modifier
                            .layoutId(GameScreenLayout.CONSTRAINTS_GAME_VIEW)
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
                            .onGloballyPositioned { viewportPosition.value = it.boundsInRoot() },
                )

                val isVisible = cauldronVisible && padId != null && !editing

                if (isVisible) {
                    CompositionLocalProvider(
                        LocalLemuroidPadTheme provides
                            LemuroidPadTheme(
                                com.swordfish.lemuroid.app.flint.ui.currentPalette(androidx.compose.ui.platform.LocalContext.current).accent,
                            ),
                    ) {
                        if (!isLandscape) {
                            PadContainer(
                                modifier = Modifier.layoutId(GameScreenLayout.CONSTRAINTS_BOTTOM_CONTAINER),
                            )
                        } else if (currentControllerConfig?.allowTouchOverlay == false) {
                            PadContainer(
                                modifier = Modifier.layoutId(GameScreenLayout.CONSTRAINTS_LEFT_CONTAINER),
                            )
                            PadContainer(
                                modifier = Modifier.layoutId(GameScreenLayout.CONSTRAINTS_RIGHT_CONTAINER),
                            )
                        }

                        GameScreenRunningCentralMenu(
                            modifier = Modifier.layoutId(GameScreenLayout.CONSTRAINTS_GAME_CONTAINER),
                            viewModel = viewModel,
                        )
                    }
                }
            }

            // Cauldron: every button at its own place, as set in the layout editor
            if (cauldronVisible && padId != null && !editing) {
                CompositionLocalProvider(
                    LocalLemuroidPadTheme provides
                        LemuroidPadTheme(
                            com.swordfish.lemuroid.app.flint.ui.currentPalette(androidx.compose.ui.platform.LocalContext.current).accent,
                        ),
                ) {
                    CauldronPad(layout.value.first, wDp, hDp)
                }
            }
        }

        // Cauldron: frames per second for the frame rate display and the speed warning (pause menu)
        val ctxSpeed = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(Unit) {
            val view = viewModel.retroGameView.retroGameViewFlow()
            com.swordfish.lemuroid.app.flint.SpeedWatch.watch(ctxSpeed, view) { view.frameSpeed == 1 }
        }
        if (com.swordfish.lemuroid.app.flint.SpeedWatch.showFps) {
            // over the game: a small solid pill in the theme's colours
            val fpsCtx = androidx.compose.ui.platform.LocalContext.current
            val fire = remember(com.swordfish.lemuroid.app.flint.ui.ThemeVersion.value) { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.fireOf(fpsCtx) }
            Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.TopStart) {
                Text(
                    "${com.swordfish.lemuroid.app.flint.SpeedWatch.fps} fps",
                    Modifier
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .fireSolid(fire, androidx.compose.foundation.shape.RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    color = fire.text,
                    fontSize = 13.sp,
                )
            }
        }

        // Cauldron: after loading a save slot, or saving over one, one press of Select takes it back
        val undo = com.swordfish.lemuroid.app.flint.UndoLoad.message
        if (undo != null) {
            LaunchedEffect(undo) {
                kotlinx.coroutines.delay(5000)
                com.swordfish.lemuroid.app.flint.UndoLoad.clear()
            }
            com.swordfish.lemuroid.app.flint.ui.FlintTheme { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire(surface = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.FireSurface.Solid) {
                Box(Modifier.fillMaxSize().padding(bottom = 28.dp), contentAlignment = Alignment.BottomCenter) {
                    com.swordfish.lemuroid.app.flint.ui.UndoNote(undo) {
                        com.swordfish.lemuroid.app.flint.UndoLoad.clear()
                        kotlinx.coroutines.GlobalScope.launch { viewModel.undo() }
                    }
                }
            } }
        }

        // the undo note comes first: only one at a time
        val said = com.swordfish.lemuroid.app.flint.GameNote.now
        if (said != null) {
            LaunchedEffect(said) {
                kotlinx.coroutines.delay(3000)
                if (com.swordfish.lemuroid.app.flint.GameNote.now === said) com.swordfish.lemuroid.app.flint.GameNote.now = null
            }
            if (undo == null) {
                com.swordfish.lemuroid.app.flint.ui.FlintTheme { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire(surface = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.FireSurface.Solid) {
                    Box(Modifier.fillMaxSize().padding(bottom = 28.dp, start = 16.dp, end = 16.dp), contentAlignment = Alignment.BottomCenter) {
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireMessage(said.text, com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current, ok = said.ok)
                    }
                } }
            }
        }

        if (editing && padId != null) {
            val ctxEdit = androidx.compose.ui.platform.LocalContext.current
            val systemName =
                remember(viewModel.cauldronSystemId) {
                    runCatching {
                        ctxEdit.getString(com.swordfish.lemuroid.lib.library.GameSystem.findById(viewModel.cauldronSystemId).shortTitleResId)
                    }.getOrDefault("these")
                }
            com.swordfish.lemuroid.app.flint.ui.PadEditor(
                start = layout.value.first,
                defaults = com.swordfish.lemuroid.app.flint.PadLayouts.defaults(padId, !isLandscape, wDp, hDp),
                savedFor = layout.value.second,
                systemName = systemName,
                wDp = wDp,
                hDp = hDp,
                onSave = { els, scope ->
                    if (scope == null) {
                        com.swordfish.lemuroid.app.flint.PadLayouts.reset(ctxEdit, padId, viewModel.cauldronGameId, viewModel.cauldronSystemId, !isLandscape)
                    } else {
                        com.swordfish.lemuroid.app.flint.PadLayouts.save(ctxEdit, scope, padId, viewModel.cauldronGameId, viewModel.cauldronSystemId, !isLandscape, els)
                    }
                    layout.value = els to scope
                    viewModel.showEditControls(false)
                },
                onCancel = { viewModel.showEditControls(false) },
            )
        }

        val isLoading =
            viewModel.loadingState
                .collectAsState(true)
                .value

        if (isLoading) {
            // the kit's line with the moving light: nobody knows how long it takes
            val ctxLoading = androidx.compose.ui.platform.LocalContext.current
            val fire = remember(com.swordfish.lemuroid.app.flint.ui.ThemeVersion.value) { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.fireOf(ctxLoading) }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                com.swordfish.lemuroid.app.flint.ui.firelight.FireLoadingLine(fire, animate = com.swordfish.lemuroid.app.flint.FlintPrefs.moves(ctxLoading))
            }
        }
    }
}

@Composable
private fun PadContainer(modifier: Modifier = Modifier) {
    val theme = LocalLemuroidPadTheme.current
    GlassSurface(
        modifier = modifier,
        cornerRadius = theme.level0CornerRadius,
        fillColor = theme.level0Fill,
        shadowColor = theme.level0Shadow,
        shadowWidth = theme.level0ShadowWidth,
    )
}

@Composable
private fun GameScreenRunningCentralMenu(
    modifier: Modifier = Modifier,
    viewModel: BaseGameScreenViewModel,
) {
    val menuPressed = viewModel.isMenuPressed().collectAsState(false)
    Box(
        modifier = modifier.wrapContentSize(),
        contentAlignment = Alignment.Center,
    ) {
        LemuroidButtonPressFeedback(
            pressed = menuPressed.value,
            animationDurationMillis = MENU_LOADING_ANIMATION_MILLIS,
            icon = R.drawable.button_menu,
        )
    }
}

@Composable
private fun MenuEditTouchControls(
    viewModel: BaseGameScreenViewModel,
    controllerConfig: ControllerConfig,
    touchControllerSettings: TouchControllerSettingsManager.Settings,
) {
    val showEditControls = viewModel.isEditControlShown().collectAsState(false)
    if (!showEditControls.value) return

    Dialog(onDismissRequest = { viewModel.showEditControls(false) }) {
        Card(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MenuEditTouchControlRow(Icons.Default.OpenInFull, "Scale", 0f) {
                    Slider(
                        value = touchControllerSettings.scale,
                        onValueChange = {
                            viewModel.updateTouchControllerSettings(
                                touchControllerSettings.copy(scale = it),
                            )
                        },
                    )
                }
                MenuEditTouchControlRow(Icons.Default.Height, "Horizontal Margin", 90f) {
                    Slider(
                        value = touchControllerSettings.marginX,
                        onValueChange = {
                            viewModel.updateTouchControllerSettings(
                                touchControllerSettings.copy(marginX = it),
                            )
                        },
                    )
                }
                MenuEditTouchControlRow(Icons.Default.Height, "Vertical Margin", 0f) {
                    Slider(
                        value = touchControllerSettings.marginY,
                        onValueChange = {
                            viewModel.updateTouchControllerSettings(
                                touchControllerSettings.copy(marginY = it),
                            )
                        },
                    )
                }
                if (controllerConfig.allowTouchRotation) {
                    MenuEditTouchControlRow(Icons.Default.RotateLeft, "Rotate", 0f) {
                        Slider(
                            value = touchControllerSettings.rotation,
                            onValueChange = {
                                viewModel.updateTouchControllerSettings(
                                    touchControllerSettings.copy(rotation = it),
                                )
                            },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    TextButton(
                        onClick = { viewModel.resetTouchControls() },
                        modifier = Modifier.padding(8.dp),
                    ) {
                        Text(text = stringResource(R.string.touch_customize_button_reset))
                    }
                    TextButton(
                        onClick = { viewModel.showEditControls(false) },
                        modifier = Modifier.padding(8.dp),
                    ) {
                        Text(text = stringResource(R.string.touch_customize_button_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuEditTouchControlRow(
    icon: ImageVector,
    label: String,
    rotation: Float,
    slider: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            modifier = Modifier.rotate(rotation),
            imageVector = icon,
            contentDescription = label,
        )
        slider()
    }
}
