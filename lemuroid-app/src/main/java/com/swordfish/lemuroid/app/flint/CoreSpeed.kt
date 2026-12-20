package com.swordfish.lemuroid.app.flint

import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemCoreConfig
import com.swordfish.lemuroid.lib.library.SystemID

/**
 * Which core runs fastest on each system, and a line on what each core trades. Shown in Cores and BIOS, in the core picker
 * and by the speed warning in the pause menu. Fastest is not always best: the lighter cores are a little less accurate.
 */
object CoreSpeed {
    private val fastest: Map<SystemID, CoreID> =
        mapOf(
            SystemID.NES to CoreID.QUICKNES,
            SystemID.SNES to CoreID.SNES9X2010,
            SystemID.GBA to CoreID.GPSP,
            SystemID.NDS to CoreID.DESMUME,
            SystemID.GENESIS to CoreID.PICODRIVE,
            SystemID.SMS to CoreID.PICODRIVE,
            SystemID.PSX to CoreID.PCSX_REARMED,
            SystemID.SATURN to CoreID.YABASANSHIRO,
            SystemID.NGP to CoreID.RACE,
            SystemID.NGC to CoreID.RACE,
        )

    /** Cores new in Cauldron 0.2.1, marked in the picker. */
    val new = setOf(CoreID.QUICKNES, CoreID.SNES9X2010, CoreID.YABASANSHIRO, CoreID.RACE)

    /** The fastest core this system offers: the one named above, else its only (or first) core. */
    fun fastest(system: GameSystem): CoreID {
        val cores = system.systemCoreConfigs.map { it.coreID }
        return fastest[system.id]?.takeIf { it in cores } ?: cores.first()
    }

    /** What a core trades, in one line, for systems with more than one core. Null when there is nothing to say. */
    fun note(core: CoreID): String? =
        when (core) {
            CoreID.FCEUMM -> "Accurate and light. A good default."
            CoreID.NESTOPIA -> "Very accurate. Needs a little more power."
            CoreID.QUICKNES -> "The lightest NES core. A few games show small glitches."
            CoreID.SNES9X -> "Accurate and fast. A good default."
            CoreID.BSNES -> "The most accurate. Needs a strong device."
            CoreID.SNES9X2010 -> "The lightest SNES core. Some games look or sound a little less accurate."
            CoreID.MGBA -> "The most accurate Game Boy Advance core."
            CoreID.GPSP -> "The lightest Game Boy Advance core. A few games show small glitches."
            CoreID.DESMUME -> "Lighter on handhelds."
            CoreID.MELONDS -> "More accurate. Needs more power."
            CoreID.GENESIS_PLUS_GX -> "The most accurate Sega core."
            CoreID.PICODRIVE -> "Lighter and faster. A few games are less accurate."
            CoreID.PCSX_REARMED -> "Made for ARM devices. Fast, with good accuracy."
            CoreID.SWANSTATION -> "Accurate, with upscaling. Needs more power."
            CoreID.MEDNAFEN_PSX -> "The most accurate. Needs a strong device."
            CoreID.MEDNAFEN_SATURN -> "The most accurate. Needs a lot of power: many games run slowly on handhelds."
            CoreID.YABASANSHIRO -> "Runs most games at full speed on handhelds. A few games show small glitches."
            CoreID.MEDNAFEN_NGP -> "Accurate. A good default."
            CoreID.RACE -> "The lightest Neo Geo Pocket core. A few games are less accurate."
            else -> null
        }

    /**
     * True when a BIOS file this core needs is not found: one of its required files, or none of its regional ones.
     * Cores that run without a BIOS declare none, so they never count.
     */
    fun biosMissing(
        config: SystemCoreConfig,
        found: Set<String>,
    ): Boolean =
        config.requiredBIOSFiles.any { it !in found } ||
            (config.regionalBIOSFiles.isNotEmpty() && config.regionalBIOSFiles.values.none { it in found })
}
