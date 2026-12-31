# Status

Up to date on 31 December 2026. How we work is in `CLAUDE.md`.

**Newest test version: 0.3.0-rc25** (version code 32, commit `d9365855`, kit 41 `d5612c8`), a pre-release. Before it: rc24 (`95675631`, kit 40). Last full version: 0.2.1 on `master`.

## List for the next version

- **The pause menu tests that fail now and then** (Paul, 31 December; the fault is described below). Likely cause: `createComposeRule()` uses an
  `UnconfinedTestDispatcher`, so after `withContext(IO)` in `StatesManager` and `StatesPreviewManager` the flow behind `uiStates` goes on on the IO thread
  and changes the state there, while the main thread measures the `LazyRow`.
  1. In `FirelightShots.kt` try `createComposeRule(StandardTestDispatcher())`: results only arrive while the test moves its clock.
  2. Prove it: `realPauseSlotsFinger` and `inTheGameOnTheClassic` at least 30 times each, before and after. The first came through 60 times in the
     workspace without the change, so the runs before have to show the fault, or the ones after prove nothing.
  3. If other tests or pictures change, take it back and tell Paul. The smaller way: `collectAsState(initial, Dispatchers.Main.immediate)` for the slots in `GameMenu.kt`.
  4. Don't loosen the check, don't skip the test, don't just wait longer.
  5. `real_library_43` differed only in the failed run (374058 pixels): look whether it has the same cause.

## Open faults

- **Grey screen (#4E515A) for a moment on the way back to Hearth.** Probably Android's own. Leave it alone unless Paul asks.
- **Backups from before rc18** know games only by numbers of that install, so playtime and the like can land on the wrong game on another one. Backups up to rc18 also hold the API keys. Paul knows both.
- **A lost picture** comes back only when the Hearth folder is within reach at that start.
- **A pause menu test fails now and then:** `GameShotsTest.realPauseSlotsFinger` in two of four full checks of rc25 (once in rc23), and once
  `WindowsTest.inTheGameOnTheClassic` with "Index 0, size 0". The save slots load in the background and their row (`LazyRow` in `GameMenu.kt`) stays empty or
  breaks; once a library picture also had only its first game. 60 openings in the workspace were fine. The likely cause and what to do are on the list above.
- **The first start after an update from a version before rc12** is dark brown in every theme. That is expected.

## What only Paul can try

- **A start from Roost** up to the game, with the next Hearth and Roost: nothing shows between the apps and nothing goes dark (rc24), the card fades over the game, no second sound. Also with another game still open, with the same game still open, and a start that fails.
- **Phone:** Random, Search and Menu by finger; the setup's last line with Android's bar and keyboard; a slot's "…" with TalkBack.
- **Controller:** R1 and L1 in both searches, swapped letters, learning the confirm button in the setup, L1 and R1 in the artwork window; on 4:3 the setup's buttons and the search in the header.
- **Data:** back up and restore with pictures, the weekly backup, the SD card with the Hearth folder out and in again.
- **The update from rc24 to rc25** is the first that makes a backup before it: with the card in, and with it out.
- **rc25:** a finger on "A" in the bar presses the item with the focus, also in a window; the camera's room held upright on a real phone; the setup by touch and with a controller.
- **In a game:** undo a save, "Restart now", "Save and restart", a real update from one test version to the next, the volume in a game started from Hearth.

## Questions for Paul

- **The artwork window** still covers the bar and shows no hints there, because it was decided earlier that its buttons stay in view on low screens. Keep it, or end it above the bar like the others?
- **For the guide chat:** "L1/R1" in the bars the kit draws itself (settings, licences, pause pages) can't be tapped, as the kit has one action for two keys; and `FireWideRow` crashes without any button (Cauldron puts a `Spacer` there).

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
- **In tests:** wait with `await` for what loads (save slots); `press` finds a button by its name; `controllerInUse(true)` stands for a controller; the setup asks about notifications unless the permission is granted.
- **Settings are read by two processes** (`FreshPrefs`): one remembers its own writes for a few seconds. A new setting has to go into `IN_BACKUP` or `DEVICE_ONLY` in `Backup.kt`, or `BackupTest` fails.
- **Never use an animation as a timer:** without animations it ends at once.
- **A button inside a card** needs `semantics(mergeDescendants = true)`, or a screen reader reads it as part of the card.
