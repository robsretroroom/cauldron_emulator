package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.db.entity.Game

/** Settings for one game, from X Options in the library. Rows on "System default" follow Settings, Emulation. */
@Composable
fun GameSettingsScreen(
    st: FlintState,
    game: Game,
) {
    val ctx = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    val system = remember(game.systemId) { GameSystem.findById(game.systemId) }
    val cores = system.systemCoreConfigs.map { it.coreID }
    val shaderValues = ctx.resources.getStringArray(R.array.pref_key_shader_filter_values).toList()
    val shaderNames = ctx.resources.getStringArray(R.array.pref_key_shader_filter_display_names).toList()
    val first = rememberAutoFocus()
    val systemName = stringResource(system.shortTitleResId)
    PadEffect(enabled = st.dialog == null) {
        if (it == Pad.X) {
            FlintPrefs.setGameCore(ctx, game.id, "")
            FlintPrefs.setGameShader(ctx, game.id, "")
            version++
            st.say("Back to the $systemName defaults")
        }
    }
    Frame(
        "Game settings",
        listOf("A" to "Change", "X" to "All to default", "B" to "Back"),
        headerCenter = {
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Label("Game settings", size = 24, weight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Label("  " + game.displayName() + " · " + systemName, size = 14, color = LocalPal.current.sub)
            }
        },
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = sidePad(), vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SubLabel("Rows on System default follow Settings, Emulation for $systemName. Changes apply the next time you start the game.", Modifier.padding(4.dp), 13, 2) }
            item {
                version
                val cur = FlintPrefs.gameCore(ctx, game.id)
                val names = listOf("System default") + cores.map { it.coreDisplayName }
                val idx = (cores.indexOfFirst { it.name == cur } + 1).coerceAtLeast(0)
                SettingRow("Core", if (cores.size < 2) "This system has one core" else null, names[idx], icon = FlintIcons.chip, focusRequester = first) {
                    if (cores.size < 2) return@SettingRow
                    st.dialog =
                        Dlg.Pick("Core for " + game.displayName(), names, idx) { i ->
                            FlintPrefs.setGameCore(ctx, game.id, if (i == 0) "" else cores[i - 1].name)
                            version++
                        }
                }
            }
            item {
                version
                val cur = FlintPrefs.gameShader(ctx, game.id)
                val names = listOf("System default") + shaderNames
                val idx = (shaderValues.indexOf(cur) + 1).coerceAtLeast(0)
                SettingRow("Shader", null, names.getOrElse(idx) { "System default" }, icon = FlintIcons.display) {
                    st.dialog =
                        Dlg.Pick("Shader for " + game.displayName(), names, idx) { i ->
                            FlintPrefs.setGameShader(ctx, game.id, if (i == 0) "" else shaderValues[i - 1])
                            version++
                        }
                }
            }
            item {
                SettingRow("Saves", "Delete the auto save and the four save slots", icon = FlintIcons.delete) {
                    st.dialog =
                        Dlg.Confirm("Delete the saves of " + game.displayName() + "?", "The auto save and the four save slots go.", "Delete", danger = true) {
                            st.deleteSaves(game)
                        }
                }
            }
        }
    }
}
