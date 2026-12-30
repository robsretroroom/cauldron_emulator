# Notices

Cauldron
Copyright (C) 2026 Paul Ghimboasa (Rob's Retro Room)

Cauldron is a modified version of Lemuroid. The changes made for Cauldron (the Hearth-style interface,
the Hearth integration, shared favorites and hidden games, the Showcase view, the on-screen controller
editor, the extra systems and cores, and everything under `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/flint`)
were made from December 2026 on.

Lemuroid
Copyright (C) Filippo Scognamiglio and the Lemuroid contributors
https://github.com/Swordfish90/Lemuroid

Parts of Lemuroid come from Retrograde
Copyright (C) 2017 Retrograde Project

Cauldron, like Lemuroid, is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, version 3 of the License.
The full text is in [COPYING](COPYING). It is distributed WITHOUT ANY WARRANTY; without even the implied
warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.

## Third-party software

Cauldron contains these parts, which keep their own licenses. The full texts are in [COPYING](COPYING), in the [licences](licences) folder, the font's in [docs/FRAUNCES-OFL.txt](docs/FRAUNCES-OFL.txt), and all of them in the app under Settings, System, Licences.

Under the GNU General Public License 3.0:
- LibretroDroid, Filippo Scognamiglio

Under the SIL Open Font License 1.1:
- Fraunces, Copyright 2020 The Fraunces Project Authors (github.com/undercasetype/Fraunces)

Under the Apache License 2.0:
- PadKit, Filippo Scognamiglio
- AndroidX and Jetpack Compose, The Android Open Source Project
- Material icons, The Android Open Source Project
- Material Components, Google
- Accompanist, Google
- Dagger, Google
- Oboe, Google
- Guava, The Guava Authors
- Kotlin, JetBrains s.r.o. and contributors
- kotlinx.coroutines, JetBrains s.r.o. and contributors
- kotlinx.serialization, JetBrains s.r.o. and contributors
- kotlinx.collections.immutable, JetBrains s.r.o. and contributors
- OkHttp, Square, Inc.
- Okio, Square, Inc.
- Retrofit, Square, Inc.
- Coil, Coil Contributors
- Timber, Jake Wharton
- Harmony, Pablo Baxter
- Flow Preferences, Fred Porciuncula
- HtmlText, Alexander Karkossa
- Multiplatform Settings, Russell Wolf

Under the MIT License:
- Compose Settings, Bernat Borrás Paronella
- libretro-common and the libretro API, The RetroArch team (part of LibretroDroid)
- Checker Framework qualifiers, the Checker Framework developers (used by Guava)

Under the Mozilla Public License 2.0:
- Public Suffix List, included in OkHttp
https://publicsuffix.org/list/public_suffix_list.dat
https://mozilla.org/MPL/2.0/

Under the Creative Commons Attribution-ShareAlike 4.0 International License:
- Game database, the libretro contributors (made from the libretro database and converted to SQLite for Lemuroid)
https://github.com/libretro/libretro-database
https://creativecommons.org/licenses/by-sa/4.0/

## Emulator cores

The libretro emulator cores are not part of this repository or the APK. Cauldron downloads them when needed, from
Lemuroid's core packages (github.com/Swordfish90/LemuroidCores, taken from the libretro buildbot) or straight from the
libretro buildbot, which builds each from the source below. Each keeps its own license.
The full text of each, as its own repository has it, is in [licences/cores](licences/cores) and in the app under
Settings, System, Licences. **Six allow non-commercial use only**, marked below: Snes9x, Snes9x 2010, Genesis Plus GX,
PicoDrive, FinalBurn Neo and MAME 2003-Plus.

| Core | Source | License |
|---|---|---|
| Stella | https://github.com/stella-emu/stella | GPL-2.0 |
| FCEUmm | https://github.com/libretro/libretro-fceumm | GPL-2.0 |
| Nestopia UE | https://github.com/libretro/nestopia | GPL-2.0 |
| QuickNES | https://github.com/libretro/QuickNES_Core | GPL-2.0 |
| Snes9x | https://github.com/libretro/snes9x | Snes9x licence, non-commercial |
| Snes9x 2010 | https://github.com/libretro/snes9x2010 | Snes9x licence, non-commercial |
| bsnes | https://github.com/libretro/bsnes | GPL-3.0 only (its libraries ISC) |
| Genesis Plus GX | https://github.com/libretro/Genesis-Plus-GX | Genesis Plus GX licence, non-commercial |
| PicoDrive | https://github.com/libretro/picodrive | PicoDrive licence, non-commercial |
| Gambatte | https://github.com/libretro/gambatte-libretro | GPL-2.0 |
| mGBA | https://github.com/libretro/mgba | MPL-2.0 |
| gpSP | https://github.com/libretro/gpsp | GPL-2.0 |
| Mupen64Plus-Next | https://github.com/libretro/mupen64plus-libretro-nx | GPL-2.0 |
| PCSX ReARMed | https://github.com/libretro/pcsx_rearmed | GPL-2.0 |
| SwanStation | https://github.com/libretro/swanstation | GPL-3.0 |
| Beetle PSX | https://github.com/libretro/beetle-psx-libretro | GPL-2.0 |
| PPSSPP | https://github.com/hrydgard/ppsspp | GPL-2.0 (parts of the PSPSDK under a BSD-style licence) |
| FinalBurn Neo | https://github.com/libretro/FBNeo | FinalBurn Neo licence, non-commercial (also bound by the MAME licence) |
| MAME 2003-Plus | https://github.com/libretro/mame2003-plus-libretro | MAME 0.78 licence, non-commercial |
| DeSmuME | https://github.com/libretro/desmume | GPL-2.0 |
| melonDS | https://github.com/libretro/melonDS | GPL-3.0 |
| Citra | https://github.com/libretro/citra | GPL-2.0 |
| Handy | https://github.com/libretro/libretro-handy | zlib-style licence (K. Wilkins) |
| Beetle PCE Fast | https://github.com/libretro/beetle-pce-fast-libretro | GPL-2.0 |
| ProSystem | https://github.com/libretro/prosystem-libretro | GPL-2.0 |
| Beetle NeoPop | https://github.com/libretro/beetle-ngp-libretro | GPL-2.0 |
| RACE | https://github.com/libretro/RACE | GPL-2.0 |
| Beetle Cygne | https://github.com/libretro/beetle-wswan-libretro | GPL-2.0 |
| Flycast | https://github.com/flyinghead/flycast | GPL-2.0 |
| Beetle Saturn | https://github.com/libretro/beetle-saturn-libretro | GPL-2.0 |
| Yaba Sanshiro | https://github.com/libretro/yabause | GPL-2.0 |
| DOSBox Pure | https://github.com/schellingb/dosbox-pure | GPL-2.0 |
