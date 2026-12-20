# Changelog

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
