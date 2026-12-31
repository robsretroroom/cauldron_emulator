# Guide check: Cauldron 0.3.0-rc27

31 December 2026. Commit `2198b7b1`, kit 42 (`cbb11ad`), compared with `FIRELIGHT.md` on the main branch of `firelight_kit` at `b8d76d1`. A report only: nothing in the app was changed.

**A: 18, B: 58, C: 14, D: 18 points.**

- Looked at: all 225 pictures of the full check of this commit, and the code in `flint/ui`, the crash screen and the start screens, searched rule by rule.
- "All shapes" means 16:9, 4:3, square and a phone, upright and sideways. The pictures named are in `docs/firelight-pictures`. The shapes that a picture doesn't show were judged from the code; part D lists them.
- Code paths start at `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/`.
- "Don't know" means: neither this chat, `CLAUDE.md` nor `docs/STATUS.md` says who decided it.

## A. DIFFERENT ON PURPOSE

**A1. Tour, card "A game", on 4:3, square and the Classic; controller and touch**
- Guide: Tours: the card is 400 wide and stands beside the item; the hole takes the whole element ("Screens", Tours).
- App: The card is narrower than 400, has a shorter text, and points at the cover beside "Continue" instead of "Continue" itself.
- Why: Paul decided it, 31 December. A card of 400 fits nowhere around the game there and covered it.
- Picture: `real_tour_3_43`, `real_tour_3_square`, `real_tour_3_classic`, `real_tour_3_square_demo`, `real_tour_3_square_finger`
- Code: `flint/ui/Tour.kt`: `TourOverlay`, `TourCard`; `flint/ui/Library.kt`: `GameGrid`
- Suggestion: Keep it, and add the rule to the guide.

**A2. Tour, the same narrow card, by touch**
- Guide: The buttons stand in the order "Back", "Skip tour", "Next" at the far right ("Screens", Tours).
- App: "Skip tour" has a row of its own below "Back" and "Next".
- Why: My own decision: three buttons don't fit in one row there, "Next" was cut to "…".
- Picture: `real_tour_3_square_finger`
- Code: `flint/ui/Tour.kt`: `TourCard`
- Suggestion: Keep it.

**A3. Tour, last card without games, upright and on the Classic; controller and touch**
- Guide: One row of buttons, the main one at the right ("Screens", Tours).
- App: The two long buttons go below each other where one row is too narrow. By touch "Skip tour" stands below them on every screen.
- Why: My own decision for the two rows ("Look for new games" was cut). "Skip tour" below: don't know, it was so before.
- Picture: `real_tour_5_classic_demo`, `real_tour_5_demo_finger`
- Code: `flint/ui/Tour.kt`: `TourCard`
- Suggestion: Keep it.

**A4. Window "Artwork for …", low screens (16:9 handheld); controller and touch**
- Guide: Overlays stop above the hint bar; an open window shows its own hints, never the page's old ones dimmed behind it ("The same everywhere" 1, "Screen layout" 3).
- App: The window may cover the bar, and the page's old hints stand dimmed behind it.
- Why: Paul decided it, 31 December, so its buttons stay in view. The dimmed hints follow from it.
- Picture: `real_artwork_in_use`, `real_artwork_covers`, `real_artwork_covers_finger`
- Code: `flint/ui/Dialogs.kt`: `CoversDialog`, `DialogCard`
- Suggestion: Keep it, and name the exception in the guide.

**A5. Library: B and Android's back while artwork is searched; all shapes**
- Guide: B and back go back one step, and on the first screen the message for closing comes ("Shared parts", Closing an app).
- App: The first press stops the search (hint "Stop (B)"), only the next one shows the message.
- Why: `docs/STATUS.md` lists it under "Decisions that stand neither in the guide nor in the code", without a day.
- Picture: no picture
- Code: `flint/FlintState.kt`: `canGoBack`, `back`
- Suggestion: Keep it, or decide it for all apps.

**A6. A game's menu: "Description" and "Delete saves"; all shapes**
- Guide: After everything opened from a small window you are back in it ("Shared parts", X on a game). For rows of the menu itself the guide says nothing.
- App: "Description" goes back to the menu when it closes. "Delete saves" closes to the page.
- Why: Own decision of the chat before this one, not Paul's.
- Picture: `real_game_sheet`, `real_confirm`
- Code: `flint/ui/Dialogs.kt`: `GameSheet`
- Suggestion: Keep it.

**A7. Library, tabs Favorites and Recent without a game; all shapes**
- Guide: Hearth and Skewer say "No favorites yet" and "Nothing played yet" ("Shared parts", Empty screens). Cauldron isn't named.
- App: The tab isn't there while it is empty, so there is no empty page.
- Why: Don't know.
- Picture: `real_library_classic` shows both tabs with games; no picture without them
- Code: `flint/ui/Library.kt`: `LibraryScreen`
- Suggestion: Keep it, and say so in the guide.

**A8. Text fields (keys, names, collections): held sideways a page, held upright a window**
- Guide: "Shared keys" for text; a page or a window isn't said ("Shared parts", Text).
- App: Sideways a full page with the keys at the left, upright a window over the page.
- Why: Don't know who decided it. The reason in the code: on a low screen keys and field don't fit in one window.
- Picture: `real_text_page`, `real_text_page_classic`, `real_text_dialog_upright`
- Code: `flint/ui/Dialogs.kt`: `TextHost`; `flint/ui/TextPage.kt`: `TextPage`
- Suggestion: Keep it, and add it to the guide.

**A9. Setup, first step below Hearth's rows, and the step "Games"; all shapes**
- Guide: "Confirm button" is a row below Hearth's rows, otherwise a card ("Screens", The confirm button). For "Choose a folder" the guide only knows cards.
- App: Below Hearth's rows "Choose a folder" is a row too.
- Why: `docs/STATUS.md` lists it under "Decisions that stand neither in the guide nor in the code", without a day.
- Picture: `real_setup_games_hearth`, `real_setup_welcome_hearth`
- Code: `flint/ui/Setup.kt`: `Welcome`, `Games`
- Suggestion: Keep it.

**A10. Setup, down from a step; controller, all shapes**
- Guide: Nothing said about the way of the focus.
- App: Down always leads to the main button ("Next", "Skip"), never to "Back".
- Why: `docs/STATUS.md` lists it under "Decisions that stand neither in the guide nor in the code", without a day.
- Picture: `real_setup_games_controller`
- Code: `flint/ui/Setup.kt`: `Buttons`
- Suggestion: Keep it.

**A11. Cores: "Fastest" and "New"; all shapes and accents**
- Guide: A part never writes a colour of its own; it takes it from the palette ("Colours, type and logos").
- App: Yellow and green in every accent, also with Flare.
- Why: `docs/STATUS.md` lists it under "Decisions that stand neither in the guide nor in the code", without a day.
- Picture: `real_core_pick`, `real_core_pick_light`
- Code: `flint/ui/Kit.kt`: `LabelFastest`, `LabelNew`
- Suggestion: Keep it, and list it under "What keeps its own colour".

**A12. Backup before an update**
- Guide: By the rules of the weekly backup ("Shared parts", A backup before every update).
- App: It is also made when "Weekly backup" is off.
- Why: `docs/STATUS.md` lists it under "Decisions that stand neither in the guide nor in the code", without a day.
- Picture: `real_update_without_backup`
- Code: `flint/FlintState.kt`: `installUpdate`
- Suggestion: Keep it, and say it in the guide.

**A13. Look and sound: "Match Hearth" and the switches**
- Guide: Match Hearth: which values an app takes ("Further decisions", Match Hearth; "Sounds").
- App: It takes look, sound volume and blur, never Hearth's switch for sounds or animations.
- Why: `docs/STATUS.md` lists it under "Decisions that stand neither in the guide nor in the code", without a day.
- Picture: `real_settings_hearth`, `real_settings_blur_hearth`
- Code: `flint/HearthTheme.kt`: `refresh`
- Suggestion: Keep it.

**A14. Library by touch and Showcase; phone and handheld**
- Guide: First tap selects, second starts; Showcase held upright: a tap on the cover in the middle starts ("Lessons from Hearth", Taps on touch).
- App: As the guide says for the grid and the list. In Showcase one tap on the cover in the middle starts, `docs/STATUS.md` says so for both ways of holding it. Held sideways the guide says one tap selects and opens.
- Why: `docs/STATUS.md` lists it under "Decisions that stand neither in the guide nor in the code", without a day.
- Picture: `real_showcase`, `real_showcase_upright`
- Code: `flint/ui/Showcase.kt`: `ShowcaseRow`, `ShowcasePortrait`; `flint/ui/Library.kt`: `rememberTapToPlay`
- Suggestion: Compare the two sentences and keep one.

**A15. Window "Choose platforms" (replace artwork); all shapes**
- Guide: Where several can be chosen: "Cancel" and "Done", also Start, and the number selected beside them ("Shared parts", Pickers).
- App: "Back" and "Replace (3)", the number in the button. No Start.
- Why: Don't know. "Back" leads to the window before it, which "Cancel" would not say.
- Picture: `real_replace_platforms`
- Code: `flint/ui/Dialogs.kt`: `ReplacePlatformsDialog`
- Suggestion: Keep the buttons; decide about Start.

**A16. Setup: Android's notifications**
- Guide: Notifications belong to the step "Extras" ("Screens", What a setup asks).
- App: Asked in a window after the last button.
- Why: Don't know. Cauldron has no step "Extras".
- Picture: no picture
- Code: `flint/ui/Setup.kt`: `Done`; `flint/ui/Dialogs.kt`: `NotificationsDialog`
- Suggestion: Keep it: a step for one question would be longer.

**A17. Whole screens while a big game folder is read the first time; all shapes**
- Guide: A whole-screen load shows the logo in `markDim` with "Loading…" ("Shared parts", Loading).
- App: Logo, "Looking for games", a sentence, the line with the moving light, the number of games, and the systems found so far.
- Why: Don't know. It can take minutes, so it says more.
- Picture: no picture
- Code: `flint/ui/Library.kt`: `Scanning`
- Suggestion: Keep it, but see B for its words.

**A18. A game asked for while another one is open; from Hearth, Roost and the library**
- Guide: Windows show "B Back"; no spinner ("Screen layout" 3, "Shared parts", Loading).
- App: A window with "Save and close it", then "Saving …" with the moving line; the window stands on a dimmed still, without a bar of the app.
- Why: Don't know. Roost is told when it shows instead of the card: `docs/STATUS.md` lists it under "Decisions that stand neither in the guide nor in the code", without a day, confirmed by Paul.
- Picture: `real_still_running_ask`, `real_still_running_saving`, `real_still_running_failed`
- Code: `flint/ui/StillRunning.kt`: `StillRunningScreen`
- Suggestion: Keep it.

## B. STILL TO CORRECT

**B1. Tips over the library ("Better covers …", "… needs a BIOS file"); all shapes**
- Guide: On a window, a tour's card or a tip no button has the glass look; every other button is quiet ("Shared parts", Dialogs).
- App: "Later" is glass.
- Why: Don't know. That sentence is newer than kit 42.
- Picture: no picture
- Code: `flint/ui/Tour.kt`: `TipBar`
- Suggestion: Change it to quiet.

**B2. Tour, last card without games; all shapes**
- Guide: The same rule.
- App: "Make Hearth's folders" is glass.
- Why: Don't know.
- Picture: `real_tour_5_classic_demo`, `real_tour_5_demo_finger`
- Code: `flint/ui/Tour.kt`: `TourCard`
- Suggestion: Change it to quiet.

**B3. Window "Artwork for …"; all shapes**
- Guide: The same rule.
- App: "Load more" is glass.
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/Dialogs.kt`: `CoversDialog`
- Suggestion: Change it to quiet.

**B4. Pause menu, tip about a slow game; all shapes**
- Guide: The same rule.
- App: "Not for this game" is glass. The tip lies on `Pal.surface`, not on the kit's solid card.
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/GameMenu.kt`: `SpeedTip`
- Suggestion: Change it to quiet, on `fireSolid`.

**B5. Tour, last card without games; controller and touch**
- Guide: The buttons are "Back", "Skip tour", "Next" ("Screens", Tours).
- App: The card has no "Back", though the bar says "B Back".
- Why: Don't know.
- Picture: `real_tour_5_classic_demo`, `real_tour_5_demo_finger`
- Code: `flint/ui/Tour.kt`: `TourCard`
- Suggestion: Ask: a quiet "Back", or leave it to B.

**B6. Pause menu, "Resume" without the focus; all shapes**
- Guide: A main button, Resume is named, is in the accent without the focus ("Focus").
- App: It looks like the buttons beside it.
- Why: Don't know. Paul wrote on 31 December "The pause menu stays as it is", but about the icons of the menus, so I don't count it.
- Picture: `real_pause_restart` (dimmed); `real_pause` has the focus on it
- Code: `flint/ui/GameMenu.kt`: `HomePage`
- Suggestion: Change it to the accent.

**B7. Pause menu, tiles under "This game"; all shapes**
- Guide: Icons in rows have the colour of the row's words, never the accent without the focus ("Shared parts", Icons in rows).
- App: The icon has the accent while its tile is on.
- Why: Don't know.
- Picture: `real_pause`, `real_flare_pause_dark`
- Code: `flint/ui/GameMenu.kt`: `QuickTile`
- Suggestion: Change it; the ember says "on" already.

**B8. Pause menu, "Core options" without options; all shapes**
- Guide: Empty screens: icon or logo, title, a sentence, one button that fixes it ("Shared parts", Empty screens).
- App: Only title and sentence, no logo.
- Why: Don't know.
- Picture: `real_ingame_core`
- Code: `flint/ui/GameMenu.kt`: `SettingsPanel`
- Suggestion: Add the dim logo; no button, as nothing can be fixed.

**B9. Touch controls style; settings and pause menu**
- Guide: The styles are Glass, Hint keys, Outlined ("Shared parts", Touch controls).
- App: They are called "Dark", "Light" and "Outline".
- Why: Don't know. A comment in the code says "named by what they look like".
- Picture: `real_button_style`, `real_settings_controls_finger`, `real_ingame_controls`, `real_ingame_button_style`
- Code: `flint/ui/firelight/cauldron/CauldronFire.kt`: `CauldronPadStyle`; `flint/ui/Settings.kt`: `ButtonStyleTiles`
- Suggestion: Change the names, or the guide.

**B10. Settings, Look and sound; all shapes**
- Guide: "Sound and feel" has Interface sounds, Sound volume, Vibration, Animations; vibration is always there ("Further decisions", Same order everywhere; "Screens", Settings).
- App: No "Vibration". "Rumble", "Rumble on this device" and "Touch vibration" stand under Controls.
- Why: Don't know.
- Picture: `real_settings_look`, `real_settings_controls`
- Code: `flint/ui/Settings.kt`: `LookPage`, `ControlsPage`
- Suggestion: Ask, see C.

**B11. Settings, Controls, group "Buttons"; all shapes**
- Guide: Controller, Button layout, Learn the confirm button, Letter on the button; the app's own groups follow ("Further decisions", Same order everywhere).
- App: "Game buttons" stands in the same group, as the fifth row.
- Why: Don't know.
- Picture: `real_settings_controls`, `real_settings_controls_finger`
- Code: `flint/ui/Settings.kt`: `ControlsPage`
- Suggestion: Keep it, or give it a group of its own.

**B12. Crash screen; all shapes**
- Guide: First button, then "Copy details" ("Shared parts", Crash).
- App: The second button says "Copy the details".
- Why: Don't know.
- Picture: `real_crash`
- Code: `shared/gamecrash/GameCrashActivity.kt`: `CrashScreen`
- Suggestion: Change the word.

**B13. Crash screen; all shapes**
- Guide: The raw error only behind a Details button ("Shared parts", Errors).
- App: The error stands open in a box.
- Why: Don't know.
- Picture: `real_crash`
- Code: `shared/gamecrash/GameCrashActivity.kt`: `CrashScreen`
- Suggestion: Put it behind "Details".

**B14. Crash screen; all shapes**
- Guide: Text sizes come from `FireType`; the header is 56 ("Colours, type and logos", "Screen layout" 1).
- App: Sizes 26, 30, 15 and 12 written by hand, a header of 64 with 8 above it.
- Why: Don't know.
- Picture: `real_crash`
- Code: `shared/gamecrash/GameCrashActivity.kt`: `CrashScreen`
- Suggestion: Use `FireStateScreen`.

**B15. Crash screen; controller**
- Guide: "Back to library" has the focus ("Shared parts", Crash).
- App: The code asks for the focus, but the picture shows none.
- Why: Don't know: probably the picture is taken too early.
- Picture: `real_crash`
- Code: `shared/gamecrash/GameCrashActivity.kt`: `CrashScreen`
- Suggestion: Take the picture with the focus, then look again.

**B16. Messages when something failed (cores, folders, updates, artwork)**
- Guide: The raw error only behind a Details button ("Shared parts", Errors).
- App: Messages and windows end with the error's own words, for example "Could not download …: " and what Android or the network said.
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/Cores.kt`: `CoresList`; `flint/ui/FolderActions.kt`: `createHearthFolders`; `flint/ui/Settings.kt`: `updateCores`; `flint/FlintState.kt`: `installUpdate`; `flint/ui/Dialogs.kt`: `CoversDialog`
- Suggestion: Say what to do instead, in plain words.

**B17. Window "Continue …?"; all shapes**
- Guide: Words that lead to the right place; texts for reading aren't in small capitals' size (`FireType`).
- App: The last line says "Settings, System, Continue where you left off: Ask". The setting is Settings, Playing, "Starting a saved game".
- Why: A fault: the row was moved and renamed, the sentence wasn't.
- Picture: no picture
- Code: `flint/ui/Dialogs.kt`: `ResumeDialog`
- Suggestion: Correct the sentence.

**B18. Window "Continue …?"; all shapes**
- Guide: No signs in a button's text; the filled play sign is for the game page ("Shared parts", Dialogs, The game page).
- App: "Continue" has an unfilled play sign.
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/Dialogs.kt`: `ResumeDialog`
- Suggestion: Take the sign away.

**B19. Words for looking for games; all shapes**
- Guide: "Look for new games" is the one name, in every button, row and text ("Shared parts").
- App: "Scanning your games", "Scan stopped", "A scan is running", "after the scan".
- Why: Don't know; I left them out in rc27 because only "Rescan" and "scan again" were named.
- Picture: no picture
- Code: `flint/ui/FolderActions.kt`: `rescan`, `stopScan`; `flint/ui/Library.kt`: `LibraryScreen`, `Scanning`; `flint/ui/Settings.kt`: `LibraryPage`
- Suggestion: Change them: "Looking for new games", "Stopped looking".

**B20. First look for games, whole screen; all shapes**
- Guide: One name for one thing ("Further decisions", Same setting, same name).
- App: It says "your ROM folder", everywhere else it is "Games folder". One title is "Looking for games", the other "Looking for your games".
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/Library.kt`: `Scanning`, `EmptyLibrary`
- Suggestion: Use "games folder" and one title.

**B21. The word "sheet" for a game's menu: tour, Settings Playing and Library; all shapes**
- Guide: It is the game's menu ("Shared parts", X on a game).
- App: "X opens its sheet", "Each game can have its own from its sheet", "Hide a game from its sheet".
- Why: Don't know.
- Picture: `real_tour_3`, `real_tour_3_upright`, `real_settings_playing`
- Code: `flint/ui/Tour.kt`: `TourCard`; `flint/ui/Settings.kt`: `PlayingPage`, `LibraryPage`
- Suggestion: Say "menu".

**B22. Tour, card "A game", on wide screens and upright**
- Guide: The menu has "How it plays" and "Artwork and name" ("Shared parts", X on a game).
- App: The text says "core, shader, pictures, hide, delete saves", as if core and shader stood in the menu itself.
- Why: A leftover: rc27 changed the menu, not this text.
- Picture: `real_tour_3`, `real_tour_3_upright`, `real_tour_3_sideways`
- Code: `flint/ui/Tour.kt`: `TourCard`
- Suggestion: "X opens its menu: how it plays, artwork, hide, delete saves."

**B23. Message about a new version; all shapes**
- Guide: "Version 0.3.0 is available"; the number never stands in the name ("Shared parts", A download looks the same).
- App: "Cauldron 0.3.0 is available".
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/FlintApp.kt`: `FlintApp`
- Suggestion: Ask: the guide's words are for the row; a message may need the app's name.

**B24. Licences, Cauldron's own text; all shapes**
- Guide: "Touch controls" in every text, never "On-screen" ("Shared parts", Touch controls).
- App: It says "the on-screen controller editor".
- Why: Don't know. It comes from `NOTICE.md`.
- Picture: `real_licences`
- Code: `NOTICE.md`; `flint/ui/Licences.kt`: `licenceEntries`
- Suggestion: Say "the touch layout editor".

**B25. Empty library; all shapes**
- Guide: One button that fixes it, optionally a second one ("Shared parts", Empty screens).
- App: Three: "Look for new games", "Use Hearth's folders", "Choose another folder".
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/Library.kt`: `EmptyLibrary`
- Suggestion: Two buttons, see the next point.

**B26. Empty library without a games folder; all shapes**
- Guide: The button fixes it and says so ("Shared parts", Empty screens).
- App: The sentence says "Choose the folder that holds your games.", but the button says "Choose another folder", and the main one is "Look for new games", which can't find anything yet.
- Why: A fault.
- Picture: no picture
- Code: `flint/ui/Library.kt`: `EmptyLibrary`
- Suggestion: Without a folder: "Choose a folder" as the main button, "Use Hearth's folders" as the second.

**B27. Searches on the Classic and square screens; controller**
- Guide: The row with the focus stands clear of the fade, 26 of room ("The same everywhere" 5).
- App: One result is visible below the keys, before rc27 about five. The fade darkens the lower edge of the row with the focus.
- Why: It follows from `fireSearchBelow` in kit 42. Paul saw it and released rc27 as it is, 31 December; he hasn't decided what it should become.
- Picture: `real_search_classic`, `real_search_square`
- Code: `flint/ui/Search.kt`: `SearchPage`; in the kit `FireSearchScreen`
- Suggestion: A question for the kit: lower keys, or the keys beside the results from about 480 wide.

**B28. Tour without games, on square screens and the Classic**
- Guide: Nothing covers the content; covers have their gaps ("Lessons from Hearth", "Focus").
- App: The made-up covers lie over each other, two "DEMO" labels on one cover.
- Why: A fault, there before rc27. I haven't looked for the cause.
- Picture: `real_tour_3_square_demo`, `real_tour_5_classic_demo`
- Code: `flint/ui/Tour.kt`: `DemoLibrary`
- Suggestion: Draw them in the library's own grid.

**B29. Tour without games; all shapes**
- Guide: The active tab is a quiet grey pill while the focus is elsewhere ("Active tab").
- App: The active tab has the accent, L1 and R1 are large keys instead of the quiet badges, and the tabs have no pill around them.
- Why: Don't know.
- Picture: `real_tour_3_square_demo`, `real_tour_5_demo_finger`
- Code: `flint/ui/Tour.kt`: `DemoLibrary`
- Suggestion: Use `FireScrollTabs`.

**B30. Tour without games; all shapes and accents**
- Guide: No colour of the app's own; `pal.tint` for the rest ("Colours, type and logos").
- App: The covers and the white label "DEMO" have colours written by hand, also with Flare.
- Why: Don't know.
- Picture: `real_tour_5_demo_finger`
- Code: `flint/ui/Tour.kt`: `DemoLibrary`, `demoGames`
- Suggestion: The covers may count as cover art; change the label.

**B31. Library, list view; controller, held sideways and upright**
- Guide: The focus stays where it was, or on the first row ("Lessons from Hearth").
- App: Rarely it opens on the game played last instead of the first row: while the old tab's games are still there, two rows share one place for the focus.
- Why: A fault, found by a new test on 31 December. Not corrected, because Paul's rule is to leave the focus alone unless he agrees.
- Picture: no picture
- Code: `flint/ui/Library.kt`: `GameList`
- Suggestion: Correct it.

**B32. Game page on 4:3**
- Guide: The words stand low; clock and battery sit on a label ("Screens", Game page).
- App: The words stand at the top, right below the back button, and the lower half is empty. No clock, no battery and no hints.
- Why: Don't know: the page takes the layout for compact screens there.
- Picture: `real_game_page_43`
- Code: `flint/ui/Showcase.kt`: `GamePageScreen`
- Suggestion: Change it to the layout of 16:9, with a narrower name.

**B33. Game page on 4:3 and other compact screens**
- Guide: The names of the facts over their values, as on wide screens ("Shared parts", The game page).
- App: The four facts stand below each other without gaps.
- Why: Don't know.
- Picture: `real_game_page_43`
- Code: `flint/ui/Showcase.kt`: `GamePageScreen`
- Suggestion: Two by two, as held upright.

**B34. Game page held sideways**
- Guide: The logo sits in a fixed box, bottom left, as wide as the Play row ("Screens", Game logos).
- App: The logo starts about 4 left of the Play button.
- Why: Don't know. The code moves it by 7 to make up for an empty edge that this logo doesn't have.
- Picture: `real_game_page`, `real_game_page_43`
- Code: `flint/ui/Showcase.kt`: `GamePageScreen`
- Suggestion: Line it up.

**B35. Game page held sideways, a game with its own shader**
- Guide: Words begin with a capital like every other line.
- App: The line says "crt shader".
- Why: Don't know.
- Picture: `real_game_page_shader`
- Code: `flint/ui/Showcase.kt`: `GamePageScreen`
- Suggestion: "Shader: CRT".

**B36. Setup, first step with Hearth; all shapes**
- Guide: A "Connect Hearth" row shows Hearth's real logo ("Colours, type and logos", Logos).
- App: "Connect Hearth's folder" has no logo, and neither have the rows above it.
- Why: Don't know.
- Picture: `real_setup_welcome_hearth`
- Code: `flint/ui/Setup.kt`: `Welcome`
- Suggestion: Ask: a logo in one row clashes with "icons in every row or in none".

**B37. Header held sideways, every page but the library**
- Guide: The header is 56 high ("Screen layout" 1).
- App: It is 64 held sideways and 56 held upright.
- Why: Don't know; upright was changed with rc25.
- Picture: `real_settings_look`, `real_system_page`
- Code: `flint/ui/Kit.kt`: `Frame`
- Suggestion: Change it to 56.

**B38. Library, grid below 700 wide; phone upright, square**
- Guide: Tiles and covers need 24 between each other ("Focus", Grow).
- App: 16 side by side, 24 below each other.
- Why: Don't know. Three covers are wider that way.
- Picture: `real_library_touch_upright`
- Code: `flint/ui/Library.kt`: `GameGrid`
- Suggestion: Ask Hearth's chat what it does, then the same.

**B39. Battery at 15 % or less, old icon**
- Guide: Red is only for switching the device off ("Colours, type and logos", Red).
- App: `BatteryIcon` fills in red. Nothing seems to use it any more; `StatusBar` draws the kit's `FireStatus`.
- Why: A leftover.
- Picture: no picture
- Code: `flint/ui/Kit.kt`: `BatteryIcon`
- Suggestion: Delete it.

**B40. Jump by letter (L2, R2), "Press any button", Showcase without a cover**
- Guide: Text sizes come from `FireType` ("Colours, type and logos").
- App: 88, 20, 18 and 20 written by hand.
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/Library.kt`: `LetterBubble`; `flint/ui/Settings.kt`: `ButtonTest`; `flint/ui/Showcase.kt`: `WidePicture`
- Suggestion: Take sizes from the kit; the large letter needs a new one.

**B41. Colours written by hand**
- Guide: A part never writes a warm colour of its own ("Colours, type and logos").
- App: The old palette, the bezel around a game and the small preview of the touch controls have their own.
- Why: Don't know. The bezel passes most of them through its own tint, the preview shows a game.
- Picture: `border_bezel_whole`, `real_button_style`
- Code: `flint/ui/Kit.kt`: `palette`; `flint/ui/GameBorder.kt`; `flint/ui/Settings.kt`: `ButtonStylePreview`
- Suggestion: Move the palette to `FirePal`; keep bezel and preview.

**B42. Window "Artwork for …"**
- Guide: Buttons of one row look alike and have one height ("Shared parts", Dialogs).
- App: "Remove" is 44 high, the ones beside it 40.
- Why: Don't know.
- Picture: `real_artwork_covers`
- Code: `flint/ui/Dialogs.kt`: `CoversDialog`
- Suggestion: 40.

**B43. Settings, Cores and BIOS; held sideways**
- Guide: Texts line up with the rows (`FireSettingRow`).
- App: The long sentence under "Update cores" starts further left than the rows.
- Why: Don't know.
- Picture: `real_cores_update_row`
- Code: `flint/ui/Cores.kt`: `CoresList`
- Suggestion: Line it up; better, move the text to "About this setting".

**B44. Settings, System, "Notifications"; phone upright**
- Guide: A line under a row has to fit; texts are shortened ("Screens", Settings).
- App: "Off. A running game shows a notification, so Android keeps it …" is cut.
- Why: Don't know.
- Picture: `real_settings_system_finger`, `real_settings_backup`
- Code: `flint/ui/Settings.kt`: `SystemPage`
- Suggestion: Shorten it.

**B45. Settings, System, "Updates from"; held sideways**
- Guide: Values stay short so rows aren't squeezed ("Screens", Settings).
- App: The value is cut: "robsretroroom/cauldron_emulat…".
- Why: Don't know; the address is as long as it is.
- Picture: `real_update_none`
- Code: `flint/ui/Settings.kt`: `SystemPage`
- Suggestion: Put the address in the second line.

**B46. Settings, Hearth; all shapes**
- Guide: Two rows never do the same (said for the setup: "Two buttons never do the same").
- App: "Use Hearth's games folder" and "Systems in Hearth" open the same page.
- Why: Don't know.
- Picture: `real_settings_hearth` shows the first
- Code: `flint/ui/Settings.kt`: `HearthPage`
- Suggestion: One row.

**B47. Text window held upright with a controller**
- Guide: L1 is Shift on every page for typing; the hints say what the buttons do ("Shared parts", Search; "Screen layout" 3).
- App: The bar says "A Select, B Back" while the focus is on the keys. The page held sideways has all the hints.
- Why: Don't know.
- Picture: `real_text_dialog_upright`, beside `real_text_page`
- Code: `flint/ui/Dialogs.kt`: `TextHost`, `DialogCard`
- Suggestion: The same hints as on the page.

**B48. Text window and text page**
- Guide: The same thing has the same name; Start is "Done" ("Shared parts", Text).
- App: The window's button says "Save", the page's says "Done".
- Why: Don't know.
- Picture: `real_text_dialog_upright`, `real_text_page`
- Code: `flint/ui/Dialogs.kt`; `flint/ui/TextPage.kt`: `TextPage`
- Suggestion: "Done" in both.

**B49. Window "… is still running"; all shapes**
- Guide: A window shows "A Select" and "B Back" ("Screen layout" 3).
- App: "B Cancel", and "A OK" when saving failed.
- Why: Don't know.
- Picture: `real_still_running_ask`, `real_still_running_failed`
- Code: `flint/ui/StillRunning.kt`: `StillRunningScreen`
- Suggestion: "B Back"; "A Close" for the second.

**B50. A running game while its core loads something**
- Guide: No spinners ("Shared parts", Loading).
- App: Lemuroid's round spinner in the middle. How often a player sees it I don't know.
- Why: A leftover from Lemuroid.
- Picture: no picture
- Code: `mobile/feature/game/MobileGameScreen.kt`: `MobileGameScreen`
- Suggestion: Use the kit's loading line.

**B51. Touch layout editor, its window and bar**
- Guide: Buttons are the kit's: accent for the main one, quiet for the others ("Shared parts", Dialogs).
- App: `EditorChip` draws its own buttons, 34 or 40 high, and grows by 6 with the focus.
- Why: Don't know. The editor has its own keys and no focus of Android.
- Picture: `real_layout_editor`, `real_layout_editor_window`
- Code: `flint/ui/PadEditor.kt`: `EditorChip`
- Suggestion: Draw them with `FireButton`.

**B52. Way back to Hearth from a game**
- Guide: Nothing goes dark or grey between the apps ("Screens", handover).
- App: A grey screen (#4E515A) for a moment.
- Why: Known, probably Android's own. `docs/STATUS.md`: leave it alone unless Paul asks.
- Picture: no picture
- Code: no place in the code known
- Suggestion: Keep it.

**B53. Backups from before rc18**
- Guide: No screen.
- App: They know games only by numbers of that install, so playtime can land on the wrong game on another one. Backups up to rc18 also hold the API keys.
- Why: Known; `docs/STATUS.md` says Paul knows both.
- Picture: no picture
- Code: `flint/Backup.kt`
- Suggestion: Keep it.

**B54. Lost pictures**
- Guide: What is really gone is fetched by itself ("Shared parts", Pictures are never lost).
- App: A picture comes back only when the Hearth folder is within reach at that start.
- Why: Known, in `docs/STATUS.md`.
- Picture: no picture
- Code: `flint/Pictures.kt`
- Suggestion: Correct it later.

**B55. Picture test `real_library_43`**
- Guide: Steady pictures ("A new or changed screen").
- App: Once, in a check of rc25, it had only its first game. Not since.
- Why: Cause not proven.
- Picture: `real_library_43`
- Code: the test `realLibrary43` in `LibraryShotsTest`
- Suggestion: Watch it.

**B56. First start after an update from a version before rc12**
- Guide: Android's start screen follows the theme ("Colours, type and logos").
- App: Dark brown in every theme, once.
- Why: Expected, in `docs/STATUS.md`.
- Picture: no picture
- Code: `flint/HearthTheme.kt`
- Suggestion: Keep it.

**B57. Showcase with a screen reader**
- Guide: Every icon and tile has a spoken label ("Further decisions", TalkBack).
- App: The covers don't say the game's name.
- Why: On the list of ideas in `docs/STATUS.md`.
- Picture: no picture
- Code: `flint/ui/Showcase.kt`: `ShowcaseRow`, `ShowcasePortrait`
- Suggestion: Add it.

**B58. The second copy of backups and shared files in Documents/Hearth**
- Guide: One Hearth folder ("The Hearth folder").
- App: Cauldron still reads and writes the old place too.
- Why: `docs/STATUS.md`: it stops in the same round as in Hearth, on Paul's word.
- Picture: no picture
- Code: `flint/SuiteFolder.kt`
- Suggestion: Change it together with Hearth.

## C. UNCLEAR IN THE GUIDE

**C1. Start menu; controller and touch**
- Guide: A window shows its own hints, never the old ones dimmed; but "Menus that open from the bar keep it as it is" ("Screen layout" 3).
- App: The page's hints stay, dimmed, only "Start Menu" is lit. A tap on the dimmed "A" closes the menu.
- Why: I read the second sentence as the rule for this menu.
- Picture: `real_start_menu`, `real_start_menu_43`, `real_start_menu_upright`
- Code: `flint/ui/Dialogs.kt`: `StartMenuDialog`
- Suggestion: Change the guide: say what a tap on a dimmed hint does.

**C2. Tips over the library and in the pause menu**
- Guide: "On a window, a tour's card or a tip, no button has the glass look." What a tip is isn't defined ("Shared parts", Dialogs).
- App: I count both as tips, see the first and fourth point of B.
- Why: My own reading.
- Picture: no picture
- Code: `flint/ui/Tour.kt`: `TipBar`; `flint/ui/GameMenu.kt`: `SpeedTip`
- Suggestion: Change the guide: name them.

**C3. Searches on low screens under 600 wide**
- Guide: Results stand below the keys under 600 wide, and the row with the focus keeps 26 from the fade. On the Classic both can't be true ("Shared parts", Search; "The same everywhere" 5).
- App: The first rule is kept, the second isn't.
- Why: The kit decides it (`fireSearchBelow`).
- Picture: `real_search_classic`, `real_search_square`
- Code: `flint/ui/Search.kt`: `SearchPage`
- Suggestion: Change the guide and the kit.

**C4. Tour, card "A game"**
- Guide: 400 wide, beside the item, never covering it ("Screens", Tours). What gives way when it doesn't fit isn't said.
- App: Width first, then the text, then another item.
- Why: Paul agreed to it on 31 December for Cauldron.
- Picture: `real_tour_3_43`, `real_tour_3_square`
- Code: `flint/ui/Tour.kt`: `TourOverlay`
- Suggestion: Change the guide: this order for all apps.

**C5. Tour, three buttons on a narrow card**
- Guide: The order in one row is given, but not what happens without room for three. The setup has a rule for that, the tour doesn't ("Screens", Tours, Setup).
- App: The one in the middle goes below. In the setup it goes above.
- Why: My own decision.
- Picture: `real_tour_3_square_finger`
- Code: `flint/ui/Tour.kt`: `TourCard`
- Suggestion: Change the guide: one rule for both.

**C6. "Vibration" and "Rumble"**
- Guide: "Vibration" is always under Look and sound ("Further decisions"). Cauldron's three are about playing: the controller, the device, the touch controls.
- App: They stand under Controls.
- Why: Don't know.
- Picture: `real_settings_controls`
- Code: `flint/ui/Settings.kt`: `ControlsPage`
- Suggestion: Change the guide: say whether a game's rumble counts.

**C7. Settings, cards by touch; phone upright**
- Guide: Search is a round button "at the right end" of the large row; what it is without a row isn't said ("Screen layout" 3).
- App: A round button alone at the bottom right.
- Why: Don't know.
- Picture: `real_settings_finger`
- Code: `flint/ui/Settings.kt`: `SettingsHome`
- Suggestion: Keep it, and add it to the guide.

**C8. Update window**
- Guide: The focus starts on the main action, but on Cancel when the text comes from the internet and has to be read first ("Shared parts", Dialogs). The update's points come from the internet.
- App: The focus is on "Update".
- Why: The kit draws the window; I took its order.
- Picture: `real_update_dialog`
- Code: `flint/ui/Dialogs.kt`: `UpdateHost`
- Suggestion: Change the guide: say which one counts here.

**C9. Text for a new version in a message**
- Guide: "Version 0.3.0 is available" is written for the row; for the message only its time is given ("Shared parts", Update).
- App: "Cauldron 0.3.0 is available".
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/FlintApp.kt`: `FlintApp`
- Suggestion: Change the guide: give the message's words.

**C10. Rows that name Hearth**
- Guide: A row that names another app shows its logo, but icons stand in every row or in none ("Colours, type and logos"; "The same everywhere" 3).
- App: No logo in the setup's rows and on the Hearth page.
- Why: Don't know.
- Picture: `real_setup_welcome_hearth`, `real_settings_hearth`
- Code: `flint/ui/Setup.kt`: `Welcome`; `flint/ui/Settings.kt`: `HearthPage`
- Suggestion: Change the guide: which one wins.

**C11. Search and settings search by finger, phone upright**
- Guide: Without a controller no hints; with one they show ("Screen layout" 3). With a finger on a device that has a controller Android's keyboard comes, but the bar still says "B Back".
- App: "B Back" alone.
- Why: I read it as: the controller counts, not the finger.
- Picture: `real_search_upright_finger`, `real_settings_search_upright_finger`
- Code: `flint/ui/Search.kt`: `SearchPage`
- Suggestion: Keep it.

**C12. Favorites and Recent without a game**
- Guide: The words are given for Hearth and Skewer only ("Shared parts", Empty screens).
- App: The tabs aren't there.
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/Library.kt`: `LibraryScreen`
- Suggestion: Change the guide: name Cauldron.

**C13. Clearing up errors in messages**
- Guide: "Raw error only behind Details" is written for error pages; a message has no button ("Shared parts", Errors, Messages at the bottom).
- App: Messages carry the raw words.
- Why: Don't know.
- Picture: no picture
- Code: `flint/ui/Cores.kt`: `CoresList`
- Suggestion: Change the guide: say it for messages too.

**C14. Header of the library on the Classic and square screens**
- Guide: The header is one row of 56 ("Screen layout" 1).
- App: Two rows: logo, name, search and clock, below them the tabs.
- Why: Don't know; the tabs don't fit beside the rest.
- Picture: `real_library_classic`
- Code: `flint/ui/Library.kt`: `LibraryScreen`
- Suggestion: Keep it, and add it to the guide.

## D. NOT CHECKED

For these there is no "guide says" and "app does": nobody has seen them yet, so there is no picture to name either. The suggestion is the same for all: draw the missing pictures before the full 0.3.0, and Paul tries the rest.

**D1. 4:3, square, the Classic and a phone sideways: every settings page, the cards, the platform page**
- Why not: no picture in these shapes.
- Who can: a picture can show it.

**D2. 4:3, square, the Classic, upright and sideways on a phone: pause menu, its pages, slots, restart window**
- Why not: pictures only in 16:9.
- Who can: a picture can show it.

**D3. Showcase on 4:3, square and the Classic; list view in every shape but 16:9**
- Why not: no picture.
- Who can: a picture can show it.

**D4. Crash screen, licences on 4:3 and square, update windows, "What changed", About, core list, "Get again", replace windows, "… is still running": every shape but the one drawn**
- Why not: no picture.
- Who can: a picture can show it.

**D5. Setup, steps "Artwork", "Look" and "Done" on 4:3, square and upright; "More sources"**
- Why not: no picture; only "Welcome", "Games" and the messages have some.
- Who can: a picture can show it.

**D6. Tour, cards 1 and 4 in every shape, card 2 on 4:3, square and upright**
- Why not: no picture.
- Who can: a picture can show it.

**D7. Never drawn at all: the empty library with and without a folder, the first look for games, both tips, the tip about a slow game, "Continue …?", the question about notifications, sliders, the shader list, "Collections", "Import from Hearth", "Controllers and shortcuts", the button test, the letter while jumping, the disc page**
- Why not: no picture; I only read the code.
- Who can: a picture can show it.

**D8. Light and AMOLED: everything but library, game page, menus, core list, Look and sound, pause menu**
- Why not: no picture.
- Who can: a picture can show it.

**D9. Touch: windows, cores, platform page, game page and Showcase by finger with no controller**
- Why not: no picture; the tests press them, but nobody looked.
- Who can: a picture can show it.

**D10. Large letters: only the menus have a test. Cauldron doesn't follow Android's size**
- Why not: no picture.
- Who can: a picture can show it.

**D11. Sounds: which one plays for what. I read the places in the code, but heard nothing**
- Why not: not checked by ear.
- Who can: only Paul.

**D12. Movement: focus, page changes, the splash after the setup, the handover from Hearth, the breathing ember**
- Why not: pictures stand still.
- Who can: only Paul.

**D13. A start from Roost, with another game open, with the same one open, and one that fails**
- Why not: needs both apps.
- Who can: only Paul.

**D14. Phone: Random, Search and Menu by finger, Android's own bar and keyboard, a real camera hole, TalkBack**
- Why not: needs a device.
- Who can: only Paul.

**D15. Controller: L1 and R1 in both searches, swapped letters, learning the confirm button, the artwork window**
- Why not: needs a device.
- Who can: only Paul.

**D16. Data: back up and restore with pictures, the weekly backup, the SD card out and in, an update with the card out**
- Why not: needs a device.
- Who can: only Paul.

**D17. In a game: touch controls, undo a save, "Restart now", "Save and restart", volume in a game started from Hearth**
- Why not: needs a core.
- Who can: only Paul.

**D18. rc27: closing with B and Android's back gesture, the new menus, L1 and R1 by finger, the tour on the Classic, a look for games that goes on after closing**
- Why not: needs a device.
- Who can: only Paul.
