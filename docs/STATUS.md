# Status

Up to date on 30 December 2026. How we work is in `CLAUDE.md`.

**Newest test version: 0.3.0-rc23** (version code 30, commit `3efbc3e5`, kit 39 `243a43c`), a pre-release. Before it: rc22 (`252f92dd`, kit 38). Last full version: 0.2.1 on `master`.

## Built, not released: 0.3.0-rc24

Version code 31, commit `95675631`, kit 40 (`56e4fca`). All 328 tests passed, only the expected pictures changed. **It changes backups and restoring, so it waits for Paul's word.** Then: steps 4 to 6 in `CLAUDE.md`, with exactly this commit. Two things it does that Paul has not decided himself: the backup before an update is made also with "Weekly backup" off, and Notifications moved from Playing to System, Access.

## List for the next version

Empty.

## Open faults

- **Grey screen (#4E515A) for a moment on the way back to Hearth.** Probably Android's own. Leave it alone unless Paul asks.
- **Backups from before rc18** know games only by numbers of that install, so playtime and the like can land on the wrong game on another one. Backups up to rc18 also hold the API keys. Paul knows both.
- **A lost picture** comes back only when the Hearth folder is within reach at that start.
- **One test failed once and not again:** `GameShotsTest.realPauseSlotsFinger`, "Index 0, size 0" while the pause menu opened, in one of three full
  checks of rc23; six runs in the workspace were fine. The cause isn't known. If it comes back, the log now says where it broke.
- **The first start after an update from a version before rc12** is dark brown in every theme. That is expected.

## What only Paul can try

- **A start from Roost** up to the game, with the next Hearth and Roost: nothing shows between the apps and nothing goes dark (rc24), the card fades over the game, no second sound. Also with another game still open, with the same game still open, and a start that fails.
- **Phone:** Random, Search and Menu by finger; the setup's last line with Android's bar and keyboard; a slot's "…" with TalkBack.
- **Controller:** R1 and L1 in both searches, swapped letters, learning the confirm button in the setup, L1 and R1 in the artwork window; on 4:3 the setup's buttons and the search in the header.
- **Data:** back up and restore with pictures, the weekly backup, the SD card with the Hearth folder out and in again.
- **rc24:** the backup before an update shows only at the update after it (to rc25), with the card in and out.
- **In a game:** undo a save, "Restart now", "Save and restart", a real update from one test version to the next, the volume in a game started from Hearth.

## Questions for Paul

None open.

## Decisions that stand neither in the guide nor in the code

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
