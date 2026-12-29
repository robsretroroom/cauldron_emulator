# Moving Cauldron to Firelight

The list of Cauldron's real screens, the board each one should look like, and the layout or parts of the kit that
draw it, in the order to move them. It belongs to Cauldron only; docs/FIRELIGHT.md is the guide for all four apps.

## How to move a screen

1. Read docs/FIRELIGHT.md first: the kit, the rules, and the table that says which layout draws which board.
2. Open the board on the canvas "Kindling UI rework", page "Firelight — all four apps", and the picture of the layout
   (one of the four `…ShotsTest` classes writes it to `build/screens/`; the build prints each picture in its log as `FIREPIC name`).
3. Change only what the screen **draws**. Every focus requester, `onFocus`, `focusProperties`, key handler, long press,
   scroll-into-view and the order of focusable items stay exactly as they are. Where a layout of the kit takes
   `itemModifier` / `rowModifier` / `tabModifier` / `cardModifier` / `keyModifier` / `modifierOf`, pass the app's own
   focus and click modifiers through it, unchanged.
4. If a board seems to need a change in behaviour (another focus order, another button), stop and ask first.
5. Check the screen: its picture in the build next to its board. The `real_…` pictures show the real app.
   Then read the step "Compare the Firelight pictures": only this screen's pictures may have changed. Make them the new
   references in the same commit (docs/FIRELIGHT.md, "Picture comparison").
6. Add the moved screen to the `…ShotsTest` class it belongs to (see `FirelightShots`) as `real_<screen>`, drawn by the app's own code with sample data, and
   save its picture as a reference (docs/FIRELIGHT.md, "Moving a real screen").
7. A part with no board of its own follows the closest board named in the table below, built only from kit parts and
   `FirePal`. If nothing fits, or it needs a new part, stop and ask first.
8. One screen per commit, so a screen that looks wrong can be undone alone.

## Step 0: the bridge (do this first)

`ui/firelight/cauldron/CauldronBridge.kt` turns Cauldron's palette into the Firelight palette and draws an item the Firelight way:

- Wrap the root once in `ProvideFire { … }`: `FlintApp` (inside `FlintTheme`).
- In ui/Kit.kt (`FocusBox`, `HButton`, `SettingRow`, `Switch`, `ToggleRow`, `Segmented`, `Pill`, `HintKey`, `HintBar`, `StatusBar`), replace only the drawing (background, border, shadow, focus ring) with `Modifier.fireItem(focused, …)` and
  the text colours with `onItem(focused)` / `onItemSub(focused)`. Keep every focus and click modifier, in its order.
  After this step every screen already has Firelight's colours, focus and surfaces; the steps below give each screen
  its Firelight layout.

## The screens, in order

| # | Screen | Code today | Board | Layout and parts |
|---|---|---|---|---|
| 1 | Library | Library.kt `LibraryScreen`, `Tabs`, `ContinueRow`, `GameGrid`, `GameList`, `GameDetailPane`, `Cover`, `LetterBubble`, `Scanning`, `EmptyLibrary` | Cauldron — Library (Dark, Light, AMOLED) | `FireCauldronLibrary` with `CauldronRecent`; `FireCover`, `FireMissingCover` |
| 2 | Game page | Showcase.kt `GamePageScreen`, `ShowcaseBackdrop`, `LastPlayedChip`, `FavStar` | Cauldron — Game page; held upright: Hearth's real_phone_game_page | sideways `FireGamePage`, `FireLogoBox`, `FireBigCover`, `FireFact`; held upright `FireGameUpright` (see below) |
| 3 | Showcase | Showcase.kt `ShowcaseRow`, `ShowcasePortrait` | Hearth — Showcase view (same look); held upright: Hearth's real_phone_showcase | the parts of `FireHearthShowcase`: `FireTabs(focused = false)`, `FireCover`; held upright `FireGameWords` under the cover (see below) |
| 4 | Pause menu | GameMenu.kt `FlintGameMenu`, `HomePage`, `SlotCard`, `TileRows`, `QuickToggle`, `QuickChoice`, `NavCard`, `SidePanel` | Cauldron — Pause menu | `FireCauldronPause` with `CauldronSlot`, `CauldronQuick` |
| 5 | In-game pages | GameMenu.kt `PicturePage`, `ControlsPage`, `CorePage`, `SettingsPanel`, `DiskPanel`; GameSettings.kt | Cauldron — Controls, Core options | `FireCauldronMenuPage` with `FireSettingGroup`, `FireSettingRow` |
| 6 | On-screen controls | PadLayer.kt `CauldronPad`, `PadEditor`, `Chip`, `ButtonPanel`, `LinkPanel`, `SavePanel`, `UndoNote` | On-screen controls | `FireTouchControl` (the hint-key style); the editor's panels are `FireCard` + `FireRow` |
| 7 | Search | Search.kt `SearchScreen`, `SearchField`, `HearthKeyboard`, `KeyButton` | Search | `FireSearchScreen` with `FireKeyGrid` |
| 8 | Dialogs, Start menu | Dialogs.kt `DialogHost`, `DialogTitle`, `GameSheet`, `StartMenuDialog`, `ResumeDialog`, `CoversDialog`, `TextDialog`, `PickDialog`, `SliderDialog`, `ConfirmDialog`, `InfoDialog`, `ToastHost` | Dialog, Picker, Start menu, Long-press menu | `FireScrim`, `FireDialogCard`, `FireMenuPanel`, `FirePopupMenu`, `FireRow` |
| 9 | Settings | Settings.kt `SettingsScreen`, `SettingsHome`, `TileBox`, `Page` and its pages, `SettingsSearch`, `ButtonTest` | Settings — Cauldron, settings pages | `FireSettingsHome` with `CauldronSettingsCards`; `FireSettingsPage` |
| 10 | Cores | Cores.kt `CoresScreen`, `CoresList` | Settings pages | `FireSettingsPage` + `FireSettingRow` with `ember` |
| 11 | Licences | Licences.kt | Licences | `FireLicences` |
| 12 | Setup | Setup.kt `SetupScreen`, `StepText`, `Buttons`, `Welcome`, `Games`, `Artwork`, `KeyRows`, `HearthStep`, `Done` | Setup — Cauldron, step 3 | `FireSetupFrame`, `FireOptionCard`, `CauldronSetupSteps` |
| 13 | Splash, handover | Splash.kt `LaunchSplash`, `SetupAnimation`, `StartingScreen`; Mark.kt | Splash — Cauldron; Handover | `FireSplashFrame`; `FireStarting(progress = …)` |
| 14 | Tour | Tour.kt `TourOverlay`, `TourCard`, `DemoLibrary`, `TipBar` | Tour — Cauldron | `FireTourVeil` around the **whole** element, `FireTourCard` |

## Notes

- Never blur the live game: the pause menu blurs a still taken when it pauses.
- The menus over the game are solid, never glass.
- Colours written into Kit.kt and PadLayer.kt move into `LocalFire`.
- A tour step lights the **whole** element it names: measure the outermost element (`onGloballyPositioned` of the
  focusable item, with its grow), never a part inside it. The hole is 12 larger on every side.

## Decided with Hearth's setup (Paul)

These were settled while Hearth's setup was finished. Build them the same way in Cauldron; the guide has them under
"Embers" ("Something the player entered") and "Screens", Setup ("What the setup does with a choice").

**At step 12, Setup (`Artwork`, `KeyRows`, `Done`):**
- A key that is set shows a lit ember right before "Set" (`FireSettingValue(..., ember = true)`), whether it was typed in
  or came from a backup. "Not set" has no ember. A rejected key has no ember and says "Not accepted".
- Artwork is fetched at the end of the setup, with its last button: not when a key is entered and not on the way.
- The line under the key says "Missing artwork is fetched after the setup", with "From your backup" before it when the
  key came with one.
- Restoring a backup, if the setup offers it, never ends the setup: it goes on with the next step, and the game folder
  chosen in the setup stays. (Hearth's backup also held "setup is done" and the old game folder; see the guide's lessons.)
- A picture whose file is gone counts as missing: covers, backgrounds, logos and wide capsules. Pictures that are there
  are not replaced.

**At step 9, Settings (the Artwork page and restoring a backup):**
- The same embers as in the setup: a lit ember before "Set", none for "Not set", "Not accepted" for a rejected key.
- Restoring a backup later in the settings starts the same search for missing pictures as the end of the setup.

**Later, with the Hearth folder step (not part of the redesign):** after choosing between two Hearth folders the card says
"Hearth folder chosen" and where it is, and the focus goes to Next. After "Not now" it keeps asking. Check that the
question doesn't come back once it was answered just because the other folder still exists.

## Decided with Hearth's Showcase and game page held upright (Paul)

Build these the same way in Cauldron, at steps 2 and 3. The guide has them under "Screens" (Game page held upright,
Showcase held upright, Game logos) and "Lessons from Hearth" (Taps on touch). Hearth's pictures: real_phone_showcase,
real_phone_showcase_long, real_phone_game_page and real_phone_game_page_no_cover.

**At step 3, Showcase (`ShowcasePortrait`):**
- Held upright, Showcase and the game page are one screen: below the covers stands everything about the game in the
  middle (`FireGameWords`). Held sideways they stay two screens.
- The cover in the middle has one size, with the corners of the tiles. Swiping moves neither the cover nor the name,
  whatever a game has: the words under the cover always have the same height, so a longer name or more details never
  push the cover around.
- A or a tap on the cover in the middle starts the game. A tap at the side only brings that cover to the middle. Holding
  the cover opens the game's menu and must never start the game: with `combinedClickable`, holding needs its own action
  on the same item, or letting go starts the game. Cauldron's library keeps its two taps.

**At step 2, Game page (`GamePageScreen`):**
- Held upright, the game page (`FireGameUpright`) stays only for the ways in from another screen, such as the search: the
  soft background of Showcase, the cover at the same size for every game, the name, the details. The logo only when
  there is no cover.
- A wide artwork on an upright screen would show only a narrow strip, blown up to pixels: there it is the blurred
  background instead.
- Held sideways, the game page stays as it is.

The earlier note not to build the game page held upright yet no longer applies.
