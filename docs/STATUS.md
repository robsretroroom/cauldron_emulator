# Status

Up to date on 31 December 2026. How we work is in `CLAUDE.md`.

## Handover (31 December 2026, 14:50)

Another chat finishes **0.3.0-rc27** (version code 34, kit 42 `cbb11addca156a04a7f6a6b69c6b6142d56122ce`). Paul has said "start" for it; his whole message stands at the end of this section.
Nothing is released or being released: the newest test version is still rc26. Take this section out when rc27 is out.

**Done**
- `WindowsTest` and `SetupShotsTest` are split (point 12): `WindowsUseTest`, `SetupStepsTest`, shared helpers in `FirelightShots.kt`. Same 115 tests, same picture names. So "A faster full check" below is done.
- `ActionsTest` (point 1): 7 of 7 on the menus before kit 42, and 7 of 7 again on the new ones.
- The code for points 2 to 11 is written and compiles, the kit stands at kit 42: `FlintState.kt`, `Input.kt`, `MainActivity.kt` and in `flint/ui` `Kit`, `FlintIcons`, `Dialogs`, `Library`, `Search`, `Cores`, `Showcase`, `Licences`, `StillRunning`, `Tour`, `Setup`, `Settings`.
  Apart from `ActionsTest` nothing proves it yet, and nobody has looked at a picture of it.

**Half done**
- `MenusTest.kt` (points 2, 3, 4, 7, the menu pictures) and `WaysTest.kt` (points 5, 6, 8, 9, 10, the searches) are new, **never compiled and never run**. They are in `PICTURES` now.
- Written on 31 December in a chat that could neither compile nor push, so **not compiled and not run** either: `licencesWithoutDrawnLines` through the kit's `fireLicenceText`,
  the three `tapOnL1R1In…` in `WindowsTest` (the first key goes back or up), version 34 / 0.3.0-rc27, `CHANGELOG.md`.

**Tests**
- Passed: `ActionsTest`, 7 of 7.
- Failed: `SettingsShotsTest.licencesWithoutDrawnLines` (reason above) and `SettingsShotsTest.licencesOnASimulatedScreen` (line 230: the licence's text stands beside the list, though the simulated screen is narrow. That has nothing to do with drawn lines; look for the cause).
- The run of the seven other picture classes on the new code was stopped for this handover, so there is no result for the rest. No full check on GitHub has run on this code.

**Left**
1. Compile and run the two new classes, fix what they find, add them to `PICTURES`. Adapt old tests to the new words and behaviour (`tapOnL1R1In…` in `WindowsTest`: the first key goes back or up now).
2. Still without a test: the ember and coal of the letter question, "Choose a folder" with its coal, card distances of 12 and 24, the confirm card once the letter is learned.
3. Look at the changed screens in 16:9, 4:3, square, phone upright and sideways. Cauldron's letters don't follow Android's size; `MenusTest.largeLettersFit` is there to show it.
4. `versionCode` 34 and `versionName` 0.3.0-rc27, `CHANGELOG.md` (three short points first, the kit's commit at the end), the full check, then the release as in `CLAUDE.md`.

**Pictures expected to change** (none has been compared yet): `real_game_sheet`, `real_start_menu` and the `real_flare_start_menu_*`, `real_close_hint_touch`, the `real_tour_*`, `real_setup_*`, a game's page and Showcase (play sign, names of the facts, "X Options"), the licences,
and windows with a quiet button beside the main one. New ones come from `MenusTest`, `WaysTest`.

**Good to know**
- No clash was found between Paul's message and the guide. No new saved setting was needed. The code that deletes saves is unchanged, only its row moved.
- Choices of the chat, for the report: "Description" goes back to the menu when it closes; "Delete saves" closes to the page as before; the tour's last card without games has the button "Look for new games" (look whether it fits).
- In the library B and Android's back first stop a running artwork search ("Stop (B)") before the message for closing comes. It was decided earlier and left as it is; mention it in the report.
- Already there before this version: ember and coal in the letter question; L1 and R1 on the settings' cards open the last page; "Open the library" in the accent; windows end above the bar with their own hints; holding a system's tab opens its page.
- With kit 42 the point under "Questions for Paul" about "L1/R1" and `FireWideRow` is settled.

**Paul's words that stood nowhere yet**
- A test that failed only at random isn't proven by one green run: run it about ten times in the workspace before pushing and say how many passed.
- Run the whole class of a changed test in the workspace before pushing.
- Paul's message for this version, word for word:

> Start: the next test version of Cauldron, with kit 42.
>
> BEFORE YOU BEGIN
> - Set the submodule firelight_kit to commit cbb11addca156a04a7f6a6b69c6b6142d56122ce (kit 42). Read the part "Kit 42" in its CHANGES.md.
> - Read the guide, FIRELIGHT.md, in its newest version on the main branch of firelight_kit. It is newer than the kit's commit. Look up every point below there. Where this message and the guide differ, stop and ask me.
> - Go through the points one by one. If the app already does one of them, leave it and say so in the report. Do nothing that isn't in this message or on your own list from me.
> - Nothing here needs a new saved setting. If you find that one is needed, stop and ask me.
>
> 1. FIRST, ON TODAY'S MENUS
> Before you move a single row, build the test "every action can be reached". It lists every action of today's menus by name and passes only if each one can be reached sideways, held upright and on 4:3, with a controller and by touch. It has to pass on today's menus. Then change the menus. Then the same test has to pass again: no action may be missing, only its place may be new. For a row in the settings it is enough that the row is there.
>
> 2. X, OR HOLDING, ON A GAME
> The same menu from the library, the search, Showcase and a game's page. Rows in this order, each with an icon and with the condition it has today:
> Play / Start fresh / Favorite (ember or coal, On or Off) / Collections (value: how many hold the game) / How it plays (value: the core) / Artwork and name / Description / Delete saves / Hide this game, or Show again.
> - "How it plays" opens a small window: Core, Shader, All to default, Add to the home screen. "Core" is only there when the system has more than one; with one core "How it plays" shows no value. If only one row would be in the window, that row stands in the menu itself.
> - "Artwork and name" opens a small window: Choose artwork, Get again, Rename.
> - "Start fresh" and "Core" keep the line under their name. The other lines under a row go, except where one says something the name doesn't.
> - B in a small window goes back to the menu, on the row it came from, and so do the lists for Shader and Collections. After everything that is opened from a small window you are back in it, on the same row, except after what starts a game or another app.
> - Favorite leaves the menu open. If the game is gone from the list when the menu closes, the focus goes to the game that took its place, else to the one before it, else to the tab.
> - "Delete saves" keeps its question and what it does. Only its place in the menu changes: don't touch the code that deletes.
> - While the menu is open the bar shows "A Select" and "B Back", never the page's old hints. The menu ends above the bar and scrolls with the soft fade.
>
> 3. START MENU
> - Order as today: Settings, View, Sort by, Look for new games, Platform settings, then Rename collection and Delete collection where they apply, both with an icon.
> - "Sort" becomes "Sort by" (icon FireIcons.sortBy), also in the title of its list, with the names "A to Z", "Last played", "Most played". It isn't there on the tab Recent. The saved choice stays.
> - "Look for new games" has the icon FireIcons.lookForGames. The pause menu stays as it is, and holding a system's tab still opens its page at once.
>
> 4. A GAME'S PAGE
> - The bar also shows "X Options", in the order A, X, Y, B.
> - The play sign on "Play" and "Continue" is filled, as in Hearth, also in Showcase.
> - The names of the facts are written "Release date", "Genre" and so on, never in capitals, also on 4:3.
>
> 5. WORDS
> - "Look for new games" is the one name for scanning, never "Rescan" or "scan again": the button and the sentence of the empty library, and the text about BIOS files.
> - Search for games without a result: "Nothing found", "No game has "zz" in its name." (zz is what was typed). The search in the settings keeps its own words.
> - Cauldron's own licence names the owner as in FireAboutWords.COPYRIGHT, "Copyright © 2026 Paul Ghimboasa (Rob's Retro Room)", then its words about Lemuroid as today.
>
> 6. SETTINGS
> - They open with the focus on the card of the page that was open last, also when L1, R1 or a tap on a tab led there, and B from a page goes back to that same card. After a new start of the app it is the first card. Your code seems to start on the first card: check it and test it. Coming back from a window or a page inside a page, the focus is on the row that was left.
> - A result of the search in the settings opens the page with the focus on the row that was found, scrolled into view.
>
> 7. WINDOWS
> - Every button beside the main one in a window is quiet (FireButtonStyle.Quiet), whatever it says ("Cancel", "Not now", "Later"), and so is a "Close" that stands alone.
>
> 8. CLOSING CAULDRON
> - The rule is in the guide under "Closing an app". The message after Android's back says "Go back again to close Cauldron", not "Swipe back again". After B it stays "Press B again to close Cauldron", with the printed letter. A second press of either kind within 3 seconds closes. Any other press or tap takes the message away.
> - Closing never stops a scan or anything that is still being written. Test it with B and with a real back gesture (press and release of KEYCODE_BACK).
>
> 9. TOUR
> - Start only ends the tour, on every card, also after going back a card. The page behind never gets that press.
> - With a controller every card shows the hint "Start Skip tour", the first card too, in the bar or on the card. The one exception is a last card whose button only ends the tour: no hint there, but Start still ends it.
> - By touch there is a button "Skip tour" only where that hint isn't shown. Never both.
> - "Back" and "Skip tour" are quiet buttons (FireButtonStyle.Quiet).
> - The card about the menu says "After the tour, [Start] opens the menu ...". The card never covers what it points at, on 4:3, square and a phone. If it would, shorten the text and show me.
>
> 10. SETUP
> - "Confirm button", as a card and as a row below Hearth's rows: before it is learned "Press here, then press the button you use to confirm", after it "A confirms. Press to change", with the printed letter, without an ember, and in the row without a value at the right.
> - The window that waits for the button, here and in the settings: title "Press the button you use to confirm", sentence "Then choose the letter on it.", button "Cancel". In the question for the letter a lit ember stands on the current one and a coal on the other.
> - "Choose a folder" has a coal until a folder is chosen, as in Hearth, also in the last step. "Create a Hearth folder" has none.
> - A message in the setup, also the one for closing, stands 12 above the large buttons. Today it lies on their edge.
> - Rows of cards stand 12 apart, two cards beside each other 24, in every shape.
>
> 11. KIT
> - FireHint has onFirst now: with "L1/R1" and "L2/R2" a tap on the first key does what the first button does. Your note that the kit has one action for both goes.
> - The searches use fireSearchBelow for where the results stand and for the way of the focus: on a square screen they are below the keys now.
> - The Spacer for an empty row of large buttons goes. Your own code that takes drawn lines out of the licences goes, the kit does it. The test that no word is lost stays.
>
> 12. FROM YOUR OWN LIST
> Split WindowsTest and SetupShotsTest for the faster check, in a commit of its own. Every test and every picture's name stays.
>
> TESTS AND PICTURES
> - Every point gets a test, or a picture where only the look changes. No old check is loosened.
> - Compare every changed screen in 16:9, 4:3, square and on a phone, upright and sideways, also with large letters. If something is cut off, overlaps, or starts to scroll that didn't before, stop and show me the picture.
> - Test each changed screen with a controller and by touch. The focus is always visible, also after a window closes.
> - Open a window by finger and tap the hint "A": it only ever presses something in that window, never what lies behind it.
> - One picture of each changed menu and both small windows in 16:9, 4:3 and on a phone held upright, one of each also in Light and AMOLED.
>
> THE RELEASE
> - When every test ran and passed (read the log) and only the expected pictures changed, release it as a pre-release yourself.
> - Stop before the release and report to me first if anything changes in backups, restoring, saves, or deleting and moving files, or if data could get lost.
> - The report has ten lines at most: version, tests, which pictures changed and why, which points were done already, what only I can try. Update your docs/STATUS.md.
>
> These instructions come on top of the changes I have already decided with you in this chat; those stay. If something here clashes with one of them, stop at that point and ask me before you change anything there.

**Newest test version: 0.3.0-rc26** (version code 33, commit `66feaf1e`, kit 41 `d5612c8`), a pre-release. Before it: rc25 (`d9365855`, kit 41). Last full version: 0.2.1 on `master`.

## List for the next version

- **A faster full check** (Paul, 31 December): there are five classes with pictures but `maxParallelForks = 4`, so `WindowsTest` (about 940 s) only starts when
  `LibraryShotsTest` (about 250 s) is done. Split `WindowsTest` and `SetupShotsTest` (about 830 s) into two classes each and add them to `PICTURES` in
  `tools/firelight-tests.sh`. Keep every test and every picture's name. That should save about 7 minutes.

## Open faults

- **Grey screen (#4E515A) for a moment on the way back to Hearth.** Probably Android's own. Leave it alone unless Paul asks.
- **Backups from before rc18** know games only by numbers of that install, so playtime and the like can land on the wrong game on another one. Backups up to rc18 also hold the API keys. Paul knows both.
- **A lost picture** comes back only when the Hearth folder is within reach at that start.
- **`real_library_43` once had only its first game** (one check of rc25). It didn't come back in 45 runs, so the cause isn't proven; probably the layout that
  was never carried out (below), which the tests do now.
- **The first start after an update from a version before rc12** is dark brown in every theme. That is expected.

## What only Paul can try

- **A start from Roost** up to the game, with the next Hearth and Roost: nothing shows between the apps and nothing goes dark (rc24), the card fades over the game, no second sound. Also with another game still open, with the same game still open, and a start that fails.
- **Phone:** Random, Search and Menu by finger; the setup's last line with Android's bar and keyboard; a slot's "…" with TalkBack.
- **Controller:** R1 and L1 in both searches, swapped letters, learning the confirm button in the setup, L1 and R1 in the artwork window; on 4:3 the setup's buttons and the search in the header.
- **Data:** back up and restore with pictures, the weekly backup, the SD card with the Hearth folder out and in again.
- **The update from rc24 to rc25** is the first that makes a backup before it: with the card in, and with it out.
- **rc25:** a finger on "A" in the bar presses the item with the focus, also in a window; the camera's room held upright on a real phone; the setup by touch and with a controller.
- **rc26:** "L1/R1" by finger in the settings, the licences and the pause menu; "Choose a folder" and "Create a Hearth folder" as cards, with Android's picker.
- **In a game:** undo a save, "Restart now", "Save and restart", a real update from one test version to the next, the volume in a game started from Hearth.

## Questions for Paul

- **For the guide chat:** "L1/R1" in the bars the kit draws itself (settings, licences, pause pages) does what R1 does for both keys, until a later kit has a tap for each; `FireWideRow` crashes without any button (Cauldron puts a `Spacer` there).

## Decisions that stand neither in the guide nor in the code

- **The backup before an update** is also made when "Weekly backup" is off. **Notifications** stand under System, Access.
- **Restoring:** the backup's picture and name replace a newer choice right after a restore. For a game found later, what was chosen meanwhile stays.
- **Weekly backup:** only with the Hearth folder and only when something changed; the newest ten stay, also counting those made by hand. While the card with the folder is out, nothing is written anywhere else.
- **API keys** are in a backup only when the player switches it on.
- **Artwork:** a search never replaces a picture the player chose; only "Get again" for one game does, and says so. New games get their artwork by themselves.
- **Match Hearth** takes the look, the sound volume and the blur, never Hearth's switch for sounds or animations.
- **Random** opens the game's page and never starts the game.
- **Library by touch:** the first tap selects, the second starts. Showcase starts with one tap on the cover in the middle.
- **Words:** "Touch controls", never "On-screen"; "Platform settings", never "System settings"; "Set in Hearth" on every locked row.
- **Fastest and New** beside a core keep their yellow and green in every accent.
- **Roost is also told** when a question or a game that is already open shows instead of the card, so its card never hides them. Paul has confirmed it.
- **The artwork window** may cover the bar on low screens, so its buttons stay in view (Paul, 31 December).
- **Setup, cards or rows:** cards without Hearth; below Hearth's rows "Confirm button" and "Choose a folder" are rows like them.
- **Setup:** down from a step always leads to its main button ("Next", "Skip"), never to "Back". Windows in the setup show no hints, as the setup has none.
- **"What changed"** comes from the changelog inside the app, without the internet.

## Decided against

- Other frames around the game (a warm bezel, embers, the logo, game art, a handheld): only Black and Bezel, because the frame must not draw the eye from the game.
- A backup every day: weekly, as in Hearth. Android TV. A tab "All" for cover shapes. A "View" button in the bar: it is in the Start menu.
- The setup's buttons under the step on a phone: they would jump from step to step.

## Later, only on Paul's word

- **The full 0.3.0,** in this order: Ember, Wildfire and Woodpile, then Cauldron and Skewer, then Hearth, Roost last. Each only when Paul says so. `CLAUDE.md` and this file reach `master` with it, and the README's section on building changes then.
- **Google's check of developers from 2027 on** concerns all seven apps. The guide chat takes care of it; nothing to do here.
- **The second copy of backups and shared files in Documents/Hearth** stops, in the same round as in Hearth.
- **0.3.5 "Bellows", all undecided:** more shaders (a fork of LibretroDroid), touch controls shaped like each console's pad, rewind, RetroAchievements, cheats, a second screen. Hearth shows which games are still running.
- **Ideas:** Showcase's covers tell a screen reader the game's name and the focus.

## Good to know when building and testing

- **No run after a push?** Pull request 1 has a conflict with `master`: merge `master` into the work branch. A failed download ("Too Many Requests") only needs the job again.
- **`gh release` and `gh pr` fail** in a chat (GraphQL is blocked); `gh api repos/…` works.
- **Backup tests fail only in the workspace?** `export JDK_JAVA_OPTIONS="--add-opens=java.base/java.io=ALL-UNNAMED"`. If Maven refuses downloads (429), run the same again: each time it gets further.
- **Try one test first** with `tools/chat-compile.sh 'WindowsTest.name'`: a minute instead of 25. What it needs stands in the script.
- **The test machine doesn't draw between two steps:** after a change that only moves things (Android's bar, the keyboard) ask for a new layout.
- **Read the test lines, not the colour of the run** (`FIRETEST`, `FIRECHANGE`). The pictures are in the log as `FIREPIC`. A few pixels at a logo's flame are noise.
- **A test must not end while something moves:** the tests after it then stand still. Stop the animation or switch animations off first. What the app remembers in memory leaks into the next test: reset it in `freshInstall()`.
- **The tests' own threads:** `createComposeRule()` lets a flow go on on the thread it read on. What a list shows has to be collected with `Dispatchers.Main.immediate`
  (the save slots, `GameMenu.kt`), or it can change while it is measured ("Index 0, size 0"). On a device Compose collects on the main thread anyway.
  `StandardTestDispatcher` also cures it, but moves 14 other pictures, and `drawn()` in `GameShotsTest` would have to move the clock.
- **`layOut()`** in the test helpers does what a device's next frame does. Without it rows that were just read could wait for ever ("More for Slot 2").
- **In tests:** wait with `await` for what loads (save slots); `press` finds a button by its name; `controllerInUse(true)` stands for a controller; the setup asks about notifications unless the permission is granted.
- **Settings are read by two processes** (`FreshPrefs`): one remembers its own writes for a few seconds. A new setting has to go into `IN_BACKUP` or `DEVICE_ONLY` in `Backup.kt`, or `BackupTest` fails.
- **Never use an animation as a timer:** without animations it ends at once.
- **A button inside a card** needs `semantics(mergeDescendants = true)`, or a screen reader reads it as part of the card.
