# Cauldron

[![Latest release](https://img.shields.io/github/v/release/robsretroroom/cauldron_emulator?include_prereleases&label=release)](../../releases)
[![Build](https://img.shields.io/github/actions/workflow/status/robsretroroom/cauldron_emulator/build.yml?branch=master&label=build)](../../actions)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue.svg)](COPYING)
![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84)

A controller-first emulator for classic game systems on Android handhelds, made to go with [Hearth](https://github.com/robsretroroom/hearth_frontend) and just as usable on its own.
Cauldron is based on [Lemuroid](https://github.com/Swordfish90/Lemuroid) and the libretro cores. It contains no games or BIOS files.

> **Test versions.** 0.3.0 "Firelight" is out as test versions, and this page describes them. They install over 0.2.1, the last full version, and keep your games, saves and settings. Going back means uninstalling Cauldron, which deletes the saves kept inside the app. Please report what works and what does not.

## What it does

- **Made for Hearth.** Hearth starts a game in Cauldron without a break: Hearth's Starting screen turns into Cauldron's, in Hearth's colours.
- **One look.** With Match Hearth on, Cauldron follows Hearth's theme and accent live.
- **Shared favorites and hidden games.** Mark a game in either app and the other one follows, through small files in the Hearth folder (`Hearth/Shared`).
- **Hearth's design.** A controller-first library with system tabs, grid, list and a Showcase view with background art, Hearth's search keyboard, sounds and themes, a game page with logo and details.
- **Artwork.** Covers, backgrounds, logos and wide capsules from SteamGridDB, TheGamesDB, IGDB, ScreenScraper and libretro, or your own pictures.
- **Playing.** Auto save and four save slots with pictures, undo a load, fast forward, shaders, a core per system or per game.
- **On-screen controls.** Move, resize, fade and hide every button, link buttons into groups, save a layout per game, per system or per controller shape.
- **Hearth's folders.** Use Hearth's `Roms` folder or let Cauldron create the layout.

## Supported systems

| System | Cores |
| --- | --- |
| NES | FCEUmm, Nestopia UE |
| SNES | Snes9x, bsnes |
| Game Boy, Game Boy Color | Gambatte |
| Game Boy Advance | mGBA, gpSP |
| Nintendo 64 | Mupen64Plus-Next |
| Nintendo DS | DeSmuME, melonDS |
| Nintendo 3DS | Citra |
| PlayStation | PCSX ReARMed, SwanStation, Beetle PSX |
| PlayStation Portable | PPSSPP |
| Mega Drive / Genesis, Mega-CD, Master System, Game Gear | Genesis Plus GX, PicoDrive |
| Sega 32X | PicoDrive |
| Sega Saturn | Beetle Saturn |
| Dreamcast | Flycast |
| Atari 2600, 7800, Lynx | Stella, ProSystem, Handy |
| PC Engine / TurboGrafx-16 | Beetle PCE Fast |
| Neo Geo Pocket (Color), WonderSwan (Color) | Beetle NeoPop, Beetle Cygne |
| Arcade | FinalBurn Neo, MAME 2003-Plus |
| DOS | DOSBox Pure |

Cores are downloaded when a system needs one. Cauldron runs on arm64 devices only.

## Install

1. Open the [Releases page](../../releases) and download `Cauldron-<version>.apk`.
2. Check the download against the `.sha256` file next to it.
3. Allow installs from your browser or file manager when Android asks, then install.
4. Follow the setup: pick your games folder (one folder per system inside it, like `Hearth/Roms/snes`) or let Cauldron create Hearth's layout.

Cauldron needs **Android 12 or newer** (0.2.1: Android 6) on a 64-bit ARM device (arm64). With Hearth installed, Hearth can install and update Cauldron for you. Coming from a build older than 0.0.3? Uninstall it once first; see the [changelog](CHANGELOG.md).

## First steps

1. Pick your games folder, or let Cauldron create Hearth's layout (`Hearth/Roms` with one folder per system).
2. Settings, Artwork: add a free API key for SteamGridDB or TheGamesDB for covers, backgrounds and logos.
3. Using Hearth? Settings, Hearth: Match Hearth takes over its theme and accent, and Use Hearth's button layout its confirm button (both live, with Hearth 0.2.0 or newer). Connect the Hearth folder to share favorites and hidden games too.

## BIOS files

A few systems need BIOS files from the original console. Copy them into `Roms/bios` inside your games folder and look for games again (Settings, Library). Cauldron recognises each file by its content and lists the ones it found under Settings, Cores and BIOS. Cauldron contains no BIOS files.

| System | Files | Needed? |
| --- | --- | --- |
| Sega Mega-CD / Sega CD | `bios_CD_U.bin` (USA), `bios_CD_E.bin` (Europe), `bios_CD_J.bin` (Japan) | Yes, the one for the game's region |
| Sega Saturn | `mpr-17933.bin` (USA and Europe), `sega_101.bin` (Japan) | Yes, the one for the game's region |
| Atari Lynx | `lynxboot.img` | Yes |
| PlayStation | `scph5501.bin`, `scph1001.bin`, `scph7001.bin` or `scph101.bin` | No, but games are more compatible with one |
| Nintendo DS | `bios7.bin`, `bios9.bin`, `firmware.bin` | No |
| Dreamcast and all other systems | none | No |

When a game's file name has no region in brackets, like `(USA)`, Cauldron asks for every regional file of that system.

## Privacy and permissions

- No account, analytics, ads or tracking.
- Network use: downloading cores, cover pictures and artwork from the sources you set up, and an optional daily update check on GitHub.
- Cauldron only reads the folders you choose in Android's folder picker. It does not ask for all-files access.
- Permissions: internet and network state (downloads), notifications and a foreground service (scans and downloads in the background), vibration (on-screen controls), and the microphone only when a core asks for it (for example the Nintendo DS microphone).

## The Firelight family

Cauldron is one of six Android apps that share one design, Firelight, and all work with a controller. Each one also works without the others.

| App | What it is |
| --- | --- |
| [Hearth](https://github.com/robsretroroom/hearth_frontend) | Launcher and library for retro games |
| **Cauldron** | Emulator for classic systems |
| [Skewer](https://github.com/robsretroroom/skewer_native) | Runs Switch games you dumped yourself, a fork of Peanuts Native |
| [Ember](https://github.com/robsretroroom/ember_keyboard) | On-screen keyboard |
| [Wildfire](https://github.com/robsretroroom/wildfire_browser) | Web browser |
| [Woodpile](https://github.com/robsretroroom/woodpile_files) | File app |

The design guide and the shared building blocks have their own repository, [firelight_kit](https://github.com/robsretroroom/firelight_kit).

## Build

`master` still holds the last full version. The code of 0.3.0 is on the branch [`release-0.3.0`](../../tree/release-0.3.0). After cloning that branch, fetch the Firelight kit with `git submodule update --init firelight_kit`: the build needs it, and GitHub's ZIP files don't contain it. Then run `./gradlew assembleFreeDynamicDebug` with JDK 17 and Android SDK 35.

## Credits

Cauldron is a fork of [Lemuroid](https://github.com/Swordfish90/Lemuroid) by Filippo Scognamiglio and its contributors, built on [LibretroDroid](https://github.com/Swordfish90/LibretroDroid) and the [libretro](https://www.libretro.com/) cores. Thank you to everyone who made them.

## Contributing

Bug reports, compatibility reports and feature requests are welcome; please use the [issue templates](../../issues/new/choose). See [CONTRIBUTING.md](CONTRIBUTING.md) before sending code, and [SECURITY.md](SECURITY.md) for security problems.

## Licence

Cauldron is free software under the [GNU General Public License v3](COPYING), like Lemuroid. See [NOTICE.md](NOTICE.md) for copyright notices.
Emulator cores are not part of Cauldron and keep their own licenses; some allow non-commercial use only.
