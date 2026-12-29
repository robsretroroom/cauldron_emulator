package com.swordfish.lemuroid.app.flint.ui

import android.content.Context
import androidx.compose.ui.graphics.vector.ImageVector
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs

/**
 * How the games are shown, the same three in Hearth, Cauldron and Skewer, in the order of the window "View". It is saved as ever,
 * so a choice made before and one from an older backup stay: the switch between classic and Showcase, and grid or list for classic.
 */
enum class LibraryView(val title: String, val sub: String) {
    GRID("Grid", "Covers with their names"),
    LIST("List", "Names, state and play time"),
    SHOWCASE("Showcase", "One row of covers over the game's picture"),
    ;

    val icon: ImageVector
        get() =
            when (this) {
                GRID -> KitIcons.grid
                LIST -> KitIcons.viewList
                SHOWCASE -> KitIcons.viewShowcase
            }

    companion object {
        fun of(ctx: Context): LibraryView = if (FlintPrefs.libraryStyle(ctx) == 1) SHOWCASE else if (FlintPrefs.gridView(ctx)) GRID else LIST

        fun choose(
            ctx: Context,
            v: LibraryView,
        ) {
            FlintPrefs.setLibraryStyle(ctx, if (v == SHOWCASE) 1 else 0)
            // Showcase leaves grid or list as it was
            if (v != SHOWCASE) FlintPrefs.setGridView(ctx, v == GRID)
            SettingsVersion.value++
        }

        /** The window "View", opened from the Start menu and from Settings, Library. */
        fun window(ctx: Context): Dlg.Pick = Dlg.Pick("View", entries.map { it.title }, of(ctx).ordinal, subs = entries.map { it.sub }) { choose(ctx, entries[it]) }
    }
}
