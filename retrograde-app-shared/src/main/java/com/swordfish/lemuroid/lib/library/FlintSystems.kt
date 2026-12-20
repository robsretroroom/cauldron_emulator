package com.swordfish.lemuroid.lib.library

import com.swordfish.lemuroid.lib.R
import com.swordfish.lemuroid.lib.controller.ControllerConfig

/**
 * Flint's additions to Lemuroid's systems: alternative cores for systems Lemuroid already has,
 * and three new systems (Sega 32X, Sega Saturn, Dreamcast). Lighter cores for handhelds came in 0.2.1. All of these cores come from the libretro buildbot.
 */
object FlintSystems {
    /** Alternative cores per system. The controller setup is copied from the system's first core. */
    private val alternatives: Map<SystemID, List<CoreID>> =
        mapOf(
            SystemID.NES to listOf(CoreID.NESTOPIA, CoreID.QUICKNES),
            SystemID.SNES to listOf(CoreID.BSNES, CoreID.SNES9X2010),
            SystemID.GBA to listOf(CoreID.GPSP),
            SystemID.PSX to listOf(CoreID.SWANSTATION, CoreID.MEDNAFEN_PSX),
            SystemID.GENESIS to listOf(CoreID.PICODRIVE),
            SystemID.SMS to listOf(CoreID.PICODRIVE),
            SystemID.NGP to listOf(CoreID.RACE),
            SystemID.NGC to listOf(CoreID.RACE),
        )

    fun extend(base: List<GameSystem>): List<GameSystem> {
        val withAlternatives =
            base.map { system ->
                val extra = alternatives[system.id] ?: return@map system
                val first = system.systemCoreConfigs.first()
                val added =
                    extra.map { coreID ->
                        SystemCoreConfig(
                            coreID = coreID,
                            controllerConfigs = first.controllerConfigs,
                            requiredBIOSFiles = first.requiredBIOSFiles,
                            regionalBIOSFiles = first.regionalBIOSFiles,
                            supportedOnlyArchitectures = setOf("arm64-v8a"),
                        )
                    }
                system.copy(systemCoreConfigs = system.systemCoreConfigs + added)
            }
        return withAlternatives + newSystems()
    }

    private val DREAMCAST_PAD =
        ControllerConfig(
            "flint_dreamcast",
            R.string.controller_flint_dreamcast,
            com.swordfish.touchinput.radial.settings.TouchControllerID.PSX_DUALSHOCK,
            allowTouchRotation = true,
        )

    private val SATURN_PAD =
        ControllerConfig(
            "flint_saturn",
            R.string.controller_flint_saturn,
            com.swordfish.touchinput.radial.settings.TouchControllerID.GENESIS_6,
        )

    private fun genesisPads() =
        hashMapOf(
            0 to arrayListOf(ControllerConfigs.GENESIS_6, ControllerConfigs.GENESIS_3),
            1 to arrayListOf(ControllerConfigs.GENESIS_6, ControllerConfigs.GENESIS_3),
        )

    private fun newSystems(): List<GameSystem> =
        listOf(
            GameSystem(
                SystemID.SEGA32X,
                "Sega - 32X",
                R.string.game_system_title_32x,
                R.string.game_system_abbr_32x,
                listOf(
                    SystemCoreConfig(
                        coreID = CoreID.PICODRIVE,
                        controllerConfigs = genesisPads(),
                        supportedOnlyArchitectures = setOf("arm64-v8a"),
                    ),
                ),
                uniqueExtensions = listOf("32x"),
                supportedExtensions = listOf("32x", "bin", "md", "zip"),
            ),
            GameSystem(
                SystemID.SATURN,
                "Sega - Saturn",
                R.string.game_system_title_saturn,
                R.string.game_system_abbr_saturn,
                listOf(
                    SystemCoreConfig(
                        coreID = CoreID.MEDNAFEN_SATURN,
                        controllerConfigs = hashMapOf(0 to arrayListOf(SATURN_PAD), 1 to arrayListOf(SATURN_PAD)),
                        regionalBIOSFiles =
                            mapOf(
                                "Japan" to "sega_101.bin",
                                "USA" to "mpr-17933.bin",
                                "Europe" to "mpr-17933.bin",
                            ),
                        supportedOnlyArchitectures = setOf("arm64-v8a"),
                    ),
                    // much lighter than Beetle Saturn, and it runs without a BIOS (its own replacement steps in)
                    SystemCoreConfig(
                        coreID = CoreID.YABASANSHIRO,
                        controllerConfigs = hashMapOf(0 to arrayListOf(SATURN_PAD), 1 to arrayListOf(SATURN_PAD)),
                        supportedOnlyArchitectures = setOf("arm64-v8a"),
                    ),
                ),
                scanOptions =
                    GameSystem.Companion.ScanOptions(
                        scanByFilename = false,
                        scanByUniqueExtension = false,
                        scanByPathAndSupportedExtensions = true,
                    ),
                uniqueExtensions = listOf(),
                supportedExtensions = listOf("cue", "chd", "ccd", "m3u", "iso"),
                hasMultiDiskSupport = true,
            ),
            GameSystem(
                SystemID.DREAMCAST,
                "Sega - Dreamcast",
                R.string.game_system_title_dc,
                R.string.game_system_abbr_dc,
                listOf(
                    SystemCoreConfig(
                        coreID = CoreID.FLYCAST,
                        controllerConfigs =
                            hashMapOf(
                                0 to arrayListOf(DREAMCAST_PAD),
                                1 to arrayListOf(DREAMCAST_PAD),
                            ),
                        supportedOnlyArchitectures = setOf("arm64-v8a"),
                    ),
                ),
                scanOptions =
                    GameSystem.Companion.ScanOptions(
                        scanByFilename = false,
                        scanByUniqueExtension = true,
                        scanByPathAndSupportedExtensions = true,
                    ),
                uniqueExtensions = listOf("cdi", "gdi"),
                supportedExtensions = listOf("cdi", "gdi", "chd", "cue", "m3u"),
                hasMultiDiskSupport = true,
            ),
        )

    /**
     * Folder names Hearth and other frontends use for each system. The scanner matches a game's folder
     * against these, so a Hearth ROM folder works without renaming anything.
     */
    val folderAliases: Map<SystemID, List<String>> =
        mapOf(
            SystemID.NES to listOf("nes", "famicom"),
            SystemID.SNES to listOf("snes", "sfc", "superfamicom"),
            SystemID.GENESIS to listOf("megadrive", "genesis", "md"),
            SystemID.SEGACD to listOf("segacd", "megacd", "scd"),
            SystemID.SMS to listOf("mastersystem", "sms"),
            SystemID.GG to listOf("gamegear", "gg"),
            SystemID.PC_ENGINE to listOf("pcengine", "tg16", "pce"),
            SystemID.FBNEO to listOf("arcade", "fbneo"),
            SystemID.MAME2003PLUS to listOf("mame", "mame2003plus"),
            SystemID.LYNX to listOf("atarilynx", "lynx"),
            SystemID.WS to listOf("wonderswan", "ws"),
            SystemID.WSC to listOf("wonderswancolor", "wsc"),
            SystemID.NGP to listOf("ngp"),
            SystemID.NGC to listOf("ngpc", "ngc"),
            SystemID.NINTENDO_3DS to listOf("n3ds", "3ds"),
            SystemID.ATARI2600 to listOf("atari2600", "a2600"),
            SystemID.ATARI7800 to listOf("atari7800", "a7800"),
            SystemID.PSX to listOf("psx", "ps1"),
            SystemID.SEGA32X to listOf("sega32x", "32x"),
            SystemID.SATURN to listOf("saturn"),
            SystemID.DREAMCAST to listOf("dreamcast", "dc"),
        )

    /** The system whose folder name is one of the parent folders of [path], or null. */
    fun systemForPath(path: String?): SystemID? {
        if (path == null) return null
        val segments = path.lowercase().split('/', ':').filter { it.isNotBlank() }
        for (segment in segments.asReversed()) {
            for ((id, names) in folderAliases) {
                if (segment in names) return id
            }
            SystemID.values().firstOrNull { it.dbname == segment }?.let { return it }
        }
        return null
    }
}
