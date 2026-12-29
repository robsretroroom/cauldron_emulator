package com.swordfish.lemuroid.app.flint.ui

import android.content.Context
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.ui.firelight.FireView

/**
 * How the games are shown, the same in Hearth, Cauldron and Skewer (words and icons from the kit's [FireView]). It is saved as ever,
 * so a choice made before and one from an older backup stay: the switch between classic and Showcase, and grid or list for classic.
 */
object LibraryView {
    val ALL = listOf(FireView.Grid, FireView.List, FireView.Showcase)

    fun of(ctx: Context): FireView = if (FlintPrefs.libraryStyle(ctx) == 1) FireView.Showcase else if (FlintPrefs.gridView(ctx)) FireView.Grid else FireView.List

    fun choose(
        ctx: Context,
        v: FireView,
    ) {
        FlintPrefs.setLibraryStyle(ctx, if (v == FireView.Showcase) 1 else 0)
        // Showcase leaves grid or list as it was
        if (v != FireView.Showcase) FlintPrefs.setGridView(ctx, v == FireView.Grid)
        SettingsVersion.value++
    }
}
