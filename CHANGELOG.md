# Changelog

## 0.2.1
Kindling: Hearth, Cauldron and Ember now share one look.
- **Faster cores for handhelds:** QuickNES (NES), Snes9x 2010 (Super Nintendo), Yaba Sanshiro (Sega Saturn, also without a BIOS) and RACE (Neo Geo Pocket). They are lighter and a little less accurate, so the usual cores stay the default.
- **Cores and BIOS** names the fastest core of every system: green when it is in use, amber with the way to switch when not. Choosing a core shows what each one trades, with Fastest and New marked. A system whose core needs a BIOS that wasn't found says BIOS missing.
- **Speed warning:** when a game keeps running slowly, the pause menu offers the system's fastest core for that game, or stops asking for it.
- **Frame rate:** a switch in the pause menu shows frames per second in a corner of the game.
- **Light theme:** the pause menu lies on a light layer instead of a dark one, so its text is easy to read again. The Ready, Download and other labels use deeper colours, and Showcase puts more light behind its text over a game's picture. Dark and Black look as before.
- The tiles on the first Settings page all have the same size, also when a description takes two lines.

## 0.2.0
Kindling: Hearth, Cauldron and Ember now share one look.
- **Match Hearth** (Settings, Look and sound): theme and accent come live from Hearth, also in games and the pause menu. Change them in Hearth and Cauldron follows at once, without a backup file or a connected folder. Needs Hearth 0.2.0 or newer. It replaces Use Hearth's look; if that was on, it stays on.
- **Use Hearth's button layout** (Settings, Controls) follows Hearth live too. It stays on only where Hearth's folder is connected.
- Your own theme, accent and button layout stay saved and come back when you turn the switches off.
- Sound pack, interface sounds and animations no longer come from Hearth. You choose them in Cauldron.
- The setup finds Hearth right after installing it, offers both switches, and makes connecting Hearth's folder optional.
- The settings name the confirm button by its place (bottom or right), because the letters differ between controllers.

## 0.0.5
- Entering a SteamGridDB key gets the missing covers of all systems, with backgrounds, logos and wide pictures, by itself, also when the key is taken over from Hearth. A key that does not work is reported right away.
- Get missing artwork and Get artwork after a scan also fetch the backgrounds, logos and wide pictures in Classic style, so Showcase is ready when you switch to it.
- Settings, System, Licences: the notices and the full licence text in a popup, also without internet. It scrolls by touch or with the d-pad.
- The notices name every library Cauldron contains and the game database, with their licences.
- The Screen line in Settings, System rounds the size instead of cutting off the decimals, the same as Hearth.

## 0.0.4
Phones and screens of every shape. **The new screen scaling is experimental:** if something looks wrong on your device, report it with the line from Settings, System, Screen.
- Cauldron sizes its interface like Hearth (scale spec 1, shared with Hearth): the same size in portrait and landscape and on phones and handhelds, and the phone's font size setting no longer enlarges it. On the Retroid Pocket G2 it is about 3% larger than before, the same as Hearth.
- Narrow screens (4:3 handhelds, Retroid Pocket Classic, phones held upright) get the touch layout. With a controller the button hints stay, and Search keeps its on-screen keys.
- Settings, Controls, Controller: Auto, On or Off decides the button hints and the wording. Auto finds built-in buttons and connected controllers.
- Settings, System: a Screen line (size, layout, controller) and Simulate screen (experimental) to try the layouts of other screens.
- The tour no longer crashes on a phone held upright.
- Windows and menus never go past the screen; what doesn't fit scrolls.
- Rows with a three-way switch put it under the title when the row is narrow; the pause menu's buttons and tiles wrap to fit.
- Search on narrow screens: smaller keys, and results under the keys on a screen held upright.

## 0.0.3
First build signed with Cauldron's permanent release key.
- **Uninstall the old Cauldron once before installing this one.** Earlier builds used temporary keys, and Android refuses to update an app signed with a different key. Uninstalling also removes the save states and settings of the old build. From this version on, updates install normally.
- A short first-time tour after the setup: your systems, a game, playing. With an empty library it runs on demo games that exist only on screen, and ends with where to put your games. Settings, System, Show the tour runs it again.
- One-time tips: an artwork key when none is set, and a BIOS file when a system in your library needs one.
- Pre-releases (versions with rc, beta or alpha) are only offered by the update check to someone already on a pre-release.
- The About screen shows the copyright, the license and where the source code is.
- Removed what was left of Lemuroid's Android TV programme rows, and its unused permission.
- New README with a BIOS table, notices, changelog, contribution and security guides, issue templates.

## 0.0.2
- Hearth's colours on the Starting screen when Hearth starts a game.
- Popups always take the controller.
- Hearth's picture window: cover, wide capsule, background and logo, a tab per source, your own picture.
- Showcase library style and a game page with background art and logo.
- Favorites and hidden games shared with Hearth through `Documents/Hearth` (format v1).
- BIOS files are found in `Roms/bios`.

## 0.0.1
- First build under the name Cauldron (formerly Flint).

Earlier builds were development versions under the name Flint and are no longer published.
