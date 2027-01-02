# Status

Up to date on 2 January 2027. How we work is in `CLAUDE.md`.

**Newest test version: 0.3.0-rc32** (version code 38, commit `44cdf66d`, kit beta `d27003c`), a pre-release. Last full version: 0.2.1 on `master`.

## List for the next version

**0.3.0-rc33 with kit gamma** (`a0cf8f71c6be965228ed46d54a8151a32290cded`, 46 in the code), version code 39. Waits for Paul's "start". The order is `rounds/rc33.md` on `main` of `firelight_kit`: "For every app", "The menu on X", "The sign for running work", "See-through menus follows Match Hearth", "Cauldron"; mockups 29, 33, 36, 37, 38. What the code says about it:

- **The menu on X** is `GameSheetHost` alone: library, search, Showcase and a game's page, by X, the "…" button or a held finger. Its `WindowHints` go, `FireMenuScrim` comes with "hint-X" and "key-X" from `TourTargets`, `room` ends at the number of `StartMenuHost`
  (hints: 60; touch bar: its `HEIGHT` - 10 + 12). X closes it a moment later, as Start does, so the page doesn't open it again. "X Change core" opens a window to choose from, no menu: it keeps its own hints. A save's menu (`GameMenu.kt`) stays.
- **The sign:** `StatusStrip` gives it to the kit's strip on every page held upright, never in the pause menu, the setup and after a crash. `HintBar` gives it to the bar, with `workRoom`. Out go `SignBesideTabs`, `HeaderPlaces`, `WorkEmber`, `tabs` of `Frame`, `fireWorkRoom` and `longest`.
  In the strip it stays while its own window is open. The tour's bar has none. Still none beside the page of the first search, and none where a row on the page shows the same download.
- **The kit's own pages** (`FireSettingsHome`, `FireSettingsPage`, `FireLicences`, `FireLicencePage`) draw their bar themselves and take no `work`: they get `bar = false` and Cauldron's `HintBar` below them, so the kit stays as it is.
- **See-through menus:** `seeThrough` into `HearthRow` (0, 1, or none from an older Hearth), one function for the value that counts, `SetInHearthRow` in place of the switch. `cauldron_see_through` stays the own choice and stays in the backup; `Backup.kt` doesn't change. The pause menu never gets the value, so it stays solid.
- **Tests:** a new class for the round, on a machine in `tools/firelight-parts.py`; the sign's tests for the header go back to what they were before rc32. The release step is used for real for the first time: look at it.

## Open faults

- **Grey screen (#4E515A) for a moment on the way back to Hearth.** Probably Android's own. Leave it alone unless Paul asks.
- **Backups from before rc18** know games only by numbers of that install, so playtime and the like can land on the wrong game on another one. Backups up to rc18 also hold the API keys. Paul knows both.
- **A lost picture** comes back only when the Hearth folder is within reach at that start.
- **`real_library_43` once had only its first game** (one check of rc25). It didn't come back in 45 runs, so the cause isn't proven; probably the layout that
  was never carried out (below), which the tests do now.
- **The first start after an update from a version before rc12** is dark brown in every theme. That is expected.

## What only Paul can try

Nothing. Everything up to rc32 is closed by Paul, 2 January.

## Questions for Paul

- **rc33 is built and stopped before its full run** (kit gamma corrected, `32468163`). A game's page on a wide screen: its lowest line stands beside the hints (Paul, 1 January), where the sign's new place is. Proposal: a game's page shows the sign only held upright. The other way: its words always stand 36 higher.
- rc33, the first page of the settings on a square screen: "L1/R1 Page" goes while work runs, as the guide says for a bar that is too full. Proposal: leave it so.

## Decisions that stand neither in the guide nor in the code

- **The backup before an update** is also made when "Weekly backup" is off. Without a Hearth folder Cauldron asks first, "Not now" has the focus. **Notifications** stand under System, Access.
- **Restoring** asks first everywhere, in the settings, in the setup and for saves. The backup's picture and name replace a newer choice right after a restore. For a game found later, what was chosen meanwhile stays.
- **Weekly backup:** only with the Hearth folder and only when something changed; the newest ten stay, also counting those made by hand. While the card with the folder is out, nothing is written anywhere else.
- **API keys** are in a backup only when the player switches it on.
- **Artwork:** a search never replaces a picture the player chose; only "Download again" for one game does, and says so. New games get their artwork by themselves.
- **Match Hearth** takes the look, the sound volume and the blur, never Hearth's switch for sounds or animations.
- **Random** opens the game's page and never starts the game.
- **Library by touch:** the first tap selects, the second starts. Showcase starts with one tap on the cover in the middle.
- **Words:** "Touch controls", never "On-screen"; "Platform settings", never "System settings"; "Set in Hearth" on every locked row.
- **Fastest and New** beside a core keep their yellow and green in every accent.
- **Roost is also told** when a question or a game that is already open shows instead of the card, so its card never hides them. Paul has confirmed it.
- **The artwork window** may cover the bar on low screens, so its buttons stay in view (Paul, 31 December).
- **The tour's card about a game** points at the cover beside "Continue" on 4:3 and square screens, and is narrower with a shorter text (Paul, 31 December).
- **A game's menu:** "Description" goes back to the menu when it closes, "Delete saves" closes to the page (the chat's own choice).
- **B and Android's back** always go back one step, also while artwork is searched. "Stop" is in the header for a finger and in the Start menu.
- **The library's list view** opens every tab on its first row, the grid and Showcase on the game played last.
- **"Choose platforms":** "Done" with the number beside the buttons, Start is Done, "Back" stays.
- **Rows of buttons on the tour's cards** follow the guide, also on narrow cards (Paul, 1 January; it replaces "stay as they are").
- **The pause menu on 4:3** has the saves two by two and "This game" in one column: rows 4 apart where all seven fit, as on 1024 x 768, else as on 3:2 (Paul, 2 January); 16:9 keeps two columns.
  By touch alone a 4:3 handheld keeps the saves in a row, because each slot needs its round button there (the chat's own choice).
- **The library on a 4:3 handheld:** the cover beside "Continue" is as low as the card, so its top and bottom are cropped.
- **Solid although they are lists:** "Download again", "Restore settings", "Restore saves", "Which letter is on that button?" (`Dlg.Pick.solid`).
- **The artwork window** stands over the bar on every screen that isn't held upright and is low, and the page's hints don't show around it.
- **The sign beside tabs** never takes room from them (Paul, 2 January): the percentage where it is free, else the ember alone, between the search and the time, or upright in the strip left of the battery. A finger on the time or the battery opens the window too (`SignBesideTabs`, `WorkEmber` in `Kit.kt`).
- **The sign** also shows Cauldron's own update while it loads, except on the page System, where its row is.
- **The pause menu on 3:2** has one column too, which scrolls; its tiles stand up to 10 apart, so the edge goes through one that can still be read (`TileColumn`). 16:10 keeps two (Paul asked for 3:2 only).
- **A game's page held sideways** never scrolls. What gives way, in this order: the description to two lines, the logo down to two thirds, the description to one line and to none (Paul, 1 January);
  last of all "Core" and "Shader" go into the last line. The lowest line goes above the hints where it has no room beside them, whole. A cover gets narrower where a button beside it would be cut (`PageWords` in `Showcase.kt`, `FitsTest`).
- **Messages** that say something worked or failed have an ember or a coal; "nothing to do" and "up to date" have neither. `everyMessageHasItsEmber` checks it.
- **After a crash** the first button stays "Back to library". Only missing BIOS files and the like have a sentence of their own.
- **Setup, cards or rows:** cards without Hearth; below Hearth's rows "Confirm button" and "Choose a folder" are rows like them.
- **Setup:** down from a step always leads to its main button ("Next", "Skip"), never to "Back". Windows in the setup show no hints, as the setup has none.
- **"What changed"** comes from the changelog inside the app, without the internet.

- **Shorter lines beside "About this setting"** on 3:2 (below 760 wide): "Asked one after the other", "For artwork and details", "Favorites, keys and backups", "Theme, colour and sound volume". A core's row there has only the core's name; the panel has the rest.
- **The panel of a BIOS file** has what the file is as its title and the file's name below it: the name is one long word that would break.

## Decided against

- Other frames around the game (a warm bezel, embers, the logo, game art, a handheld): only Black and Bezel, because the frame must not draw the eye from the game.
- A backup every day: weekly, as in Hearth. Android TV. A tab "All" for cover shapes. A "View" button in the bar: it is in the Start menu.
- The setup's buttons under the step on a phone: they would jump from step to step.

## Later, only on Paul's word

- **The full 0.3.0,** in this order: Ember, Wildfire and Woodpile, then Cauldron and Skewer, then Hearth, Roost last. Each only when Paul says so. `CLAUDE.md` and this file reach `master` with it, and the README's section on building changes then.
- **Google's check of developers from 2027 on** concerns all seven apps. Paul decides about it before the full versions.
- **The second copy of backups and shared files in Documents/Hearth** stops, in the same round as in Hearth.
- **0.3.5 "Bellows", all undecided:** more shaders (a fork of LibretroDroid), touch controls shaped like each console's pad, rewind, RetroAchievements, cheats, a second screen. Hearth shows which games are still running.
- **Ideas:** Showcase's covers tell a screen reader the game's name and the focus.

## Good to know when building and testing

- **No run after a push?** Pull request 1 has a conflict with `master`: merge `master` into the work branch. A failed download ("Too Many Requests") only needs the job again.
- **The release push is refused ("non-fast-forward")?** The clone is shallow and doesn't know the old versions: `git fetch --unshallow origin`. Never force it.
- **`gh release` and `gh pr` fail** in a chat (GraphQL is blocked); `gh api repos/…` works.
- **Backup tests fail only in the workspace?** `export JDK_JAVA_OPTIONS="--add-opens=java.base/java.io=ALL-UNNAMED"`. If Maven refuses downloads (429), run the same again: each time it gets further.
- **Try one test first** with `tools/chat-compile.sh 'WindowsTest.name'`: a minute instead of 13. What it needs stands in the script.
- **The test machine doesn't draw between two steps:** after a change that only moves things (Android's bar, the keyboard) ask for a new layout.
- **Read the test lines, not the colour of the run** (`FIRETEST`, `FIRECHANGE`). Changed and new pictures are in the log as `FIREPIC`. A few pixels at a logo's flame are noise (`--noise 8 --spot 40 12`), listed as `FIRELIGHT NOISE`.
- **A test must not end while something moves:** the tests after it then stand still. Stop the animation or switch animations off first. What the app remembers in memory leaks into the next test: reset it in `freshInstall()`.
- **The tests' own threads:** `createComposeRule()` lets a flow go on on the thread it read on. What a list shows has to be collected with `Dispatchers.Main.immediate`
  (all of `flint/ui` does), or it can change while it is measured ("Index 0, size 0"). On a device Compose collects on the main thread anyway.
  `StandardTestDispatcher` also cures it, but moves 14 other pictures, and `drawn()` in `GameShotsTest` would have to move the clock.
- **Every test class has a process of its own** (`forkEvery = 1`), so nothing leaks from one into the next. The four longest run in halves on two machines (`tools/firelight-parts.py`), so a test must not need the one before it.
- **The full check on three machines:** 13 minutes, before that 33 on one. Gradle deals the classes out to its four processes in turn, by name, so the 1st and the 5th of a machine run one after the other.
  "Play" in a test's name would make Gradle build the Google Play version; `firelight-tests.sh` prevents it. `ScreensTest` only draws for `[screens]` and is no part of the check.
- **A test that failed only at random** isn't proven by one green run: run it about ten times and say how many passed. Run the whole class of a changed test before pushing.
- **`layOut()`** in the test helpers does what a device's next frame does. Without it rows that were just read could wait for ever ("More for Slot 2").
- **In tests:** wait with `await` for what loads (save slots); `press` finds a button by its name; `controllerInUse(true)` stands for a controller; the setup asks about notifications unless the permission is granted.
- **Settings are read by two processes** (`FreshPrefs`): one remembers its own writes for a few seconds. A new setting has to go into `IN_BACKUP` or `DEVICE_ONLY` in `Backup.kt`, or `BackupTest` fails.
- **A part that shows a saved setting** calls `readsSettings()` first, or it keeps the old value until the page is opened anew (HD mode, rc29). `RoundTest.everyChange…` presses every switch and choice.
- **Little memory in the workspace:** Gradle with 4 GB and a test beside it get killed. Compile first, `./gradlew --stop`, then the tests with `-Xmx2600m`.
- **Never use an animation as a timer:** without animations it ends at once.
- **A button inside a card** needs `semantics(mergeDescendants = true)`, or a screen reader reads it as part of the card.
