# Flint

Flint is the emulator for [Hearth](https://github.com/paulghimboasa/cairn): pick a game in Hearth, Flint lights it.
It also works on its own, with a library in Hearth's style.

Flint is a fork of [Lemuroid](https://github.com/Swordfish90/Lemuroid) by Filippo Scognamiglio and its contributors,
built on [LibretroDroid](https://github.com/Swordfish90/LibretroDroid) and the libretro cores.
Like Lemuroid, it is licensed under the GNU GPL v3 (see `COPYING`). Each emulator core keeps its own license.

## Download

The newest APK is on the [Latest build](../../releases/tag/latest) release. arm64 devices only.

## What Flint changes

- Hearth's design everywhere: library with system tabs (L1/R1), grid and list with 2:3 covers, search, settings, setup, and the in-game menu.
- Hearth's ROM layout: `Hearth/roms` with one folder per system. Flint can use it or create it.
- Hearth's scrapers (SteamGridDB, TheGamesDB, IGDB, ScreenScraper, libretro) with the same fallback order.
- A Cores screen: download cores ahead of time, pick another core per system, check BIOS files.
- More systems and cores from the libretro buildbot: Dreamcast (Flycast), Sega 32X (PicoDrive), Sega Saturn (Beetle Saturn),
  and alternative cores (Nestopia, bsnes, gpSP, SwanStation, Beetle PSX, PicoDrive).
- arm64 only; cores download on demand.

## For Hearth

Hearth can share its scraper keys with Flint through a content provider at `content://app.hearth.home.flint/settings`
(columns `name`, `value`; names are the scraper names, `order` and `romRoot`).
