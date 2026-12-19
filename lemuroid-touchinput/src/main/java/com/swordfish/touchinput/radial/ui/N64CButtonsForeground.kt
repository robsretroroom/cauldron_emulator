package com.swordfish.touchinput.radial.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.swordfish.touchinput.controller.R
import gg.padkit.ui.DefaultCrossForeground

/** Flint: the N64's C buttons as yellow round buttons with a darker arrow, like on the original controller. */
@Composable
fun N64CButtonsForeground(directionState: State<Offset>) {
    DefaultCrossForeground(
        modifier = Modifier.fillMaxSize(),
        directionState = directionState,
        allowDiagonals = false,
        leftDial = { CButton(it.value, R.drawable.direction_alt_foreground_left) },
        rightDial = { CButton(it.value, R.drawable.direction_alt_foreground_right) },
        topDial = { CButton(it.value, R.drawable.direction_alt_foreground_up) },
        bottomDial = { CButton(it.value, R.drawable.direction_alt_foreground_down) },
        foregroundComposite = { LemuroidCompositeForeground(it) },
    )
}

@Composable
private fun CButton(
    pressed: Boolean,
    icon: Int,
) {
    val fill = if (pressed) Color(0xFFC99700) else Color(0xFFF5C518)
    Box(
        Modifier.fillMaxSize().padding(6.dp())
            .shadow(if (pressed) 1f.dp() else 4f.dp(), CircleShape)
            .clip(CircleShape)
            .background(fill)
            .border(1.5f.dp(), Color(0x33000000), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = Color(0xFF6B4E00),
            modifier = Modifier.fillMaxWidth(0.5f),
        )
    }
}

private fun Int.dp() = androidx.compose.ui.unit.Dp(this.toFloat())

private fun Float.dp() = androidx.compose.ui.unit.Dp(this)
