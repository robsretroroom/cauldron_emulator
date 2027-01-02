# Status

Up to date on 2 January 2027. How we work is in `CLAUDE.md`.

**Newest test version: 0.3.0-rc31** (version code 37, commit `b0ef6ebd`, kit alpha `283e6b6`), a pre-release. The guide chat has read its code for the backup and the keys. Before it: rc29 (`1f32d89f`, kit 43); there is no rc30. Last full version: 0.2.1 on `master`.

## List for the next version: 0.3.0-rc32 with kit beta

**Not before Paul's "start".** Everything stands in `rounds/rc32.md` on `main` of the kit's repo ("For every app", "See-through menus", the sign, "Cauldron"); read it again at the start, it can change. Kit beta: `19a74001`.
The new switch goes into the backup, so **stop before the release and report.** The points below were on this list before and are all in the round too; 1 is in the kit now (`FireWorkSign.kt`).

**Found in the code on 2 January, before the start:**
- **See-through menus, glass:** the Start menu, the menu on X, "How it plays", "Artwork and details", "View" and every `Dlg.Pick` outside a game, also over the setup, but for the three below. Solid: all else.
- **Solid although they are `Dlg.Pick`:** "Restore settings", "Restore saves" and "Download again" (it replaces; the table says solid, Cauldron's part doesn't name it: asked).
- **Fits no line:** the big letter of L2/R2 (`LetterBubble`). Stays solid.
- **A fault to expect in the kit, asked:** a menu that comes back after a solid window ("Change artwork", "Description", "Change name") takes a new still while that window is still on the screen, so its blurred picture would lie in the glass (`FireStills`, `KEEP_MS`). Not tried on a device.
- **B** acts on every letting go, without its press: `KeyRouter.handle` and the question about an open game in `MainActivity`. Both need the round's rule.
- **The bar:** every `FireScrim` with `windowBar()` ends above the bar today, in the library and in the pause menu. The pause menu draws its bar itself, with a band (`GameMenu.kt`).
- **The sign:** "Updating cores" and "Looking for new games" can't be stopped, so no "Stop" there. Today "Updating cores" has one that only hides the pill. Asked: a core's own download stays in its row on "Cores and BIOS".
- **The pause menu:** the new rule is for 4:3 only; 16:9 and 16:10 keep two columns, and square and phones stay as they are (asked, as the round's words could mean them too).

**The points from before** (Paul, 1 January, in the evening):

1. **One small sign for running work,** the same in every app. Picture: `mockups/24-work-sign.jpg`; rule: "Work that is counted" in `FIRELIGHT.md`; both on `main` of the kit's repo.
   - Out go the loading line over the whole width and the pill "Artwork 3 of 20 Stop", also the one in the wide header (`BusyLine` and `BusyPill` in `Library.kt`).
   - In their place a breathing ember with a few words in the header, beside the search and the time: "Artwork 48 of 112", "Details 48 of 112".
   - Where the words don't fit beside the title or the tabs, and on a phone held upright: only the ember and "43%". Work without a number shows its words, or the ember alone.
   - It covers nothing and stays behind every window.
   - A tap on it opens a small window with what is going on and "Stop". With a controller it is stopped where it is today (the Start menu).
   - The thin line stays only where a page itself is loading and shows nothing yet.
2. **The window "Artwork for …":** on every tab at least one whole row of pictures, with the edge of its focus, is in view above the buttons. Where the height isn't enough, as perhaps on a phone held
   sideways, the pictures get smaller, never the letters.
   - New pictures of the tabs "Cover" and "Logo" in every shape (there is none of a phone held sideways yet), and a test for the whole row.

**4:3, on a real 960 x 720 screen** (Paul, 1 January, late). All three are the same in rc29; the tests used 1024 x 768 until then.

3. **The pause menu on a 4:3 handheld (960 x 720)** gets the layout of 3:2: the saves two by two at the left, "This game" in one column at the right that scrolls, with the same distances as there, not 4. The next row shows in part at the lower edge.
   The row with the focus is always whole, clear of the bar and of the rows beside it. Show Paul a picture with the focus on a row in the middle and one on the last row.
   - Where all seven rows of "This game" fit without scrolling, as on 1024 x 768, the menu stays as it is, rows 4 apart. So the room there is decides, not the name of the screen's shape (Paul, 2 January).
4. **The library on 4:3:** the "Continue" row is lower, so about a quarter of the next covers shows, as on a square screen. Its words stay whole.
5. **The setup on 4:3:** the kit does that in its next version. Change nothing there.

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
- **rc27:** closing with B and with Android's back gesture; the new menus and their small windows; "L1" and "R1" by finger, each on its own; the tour on the Classic; a scan that goes on after closing.
- **rc28:** allow "Install apps" in Android and come back, the update goes on by itself; a value's window by finger, with its one sound; the setup's first step with a real Hearth; the page after a real crash and with a BIOS file missing; "Restore" from the settings; messages over a running game.
- **rc29:** learning the confirm button on a real controller, with Start and with a finger; a game's page on the G2 with long texts; the pause menu on a 3:2 handheld.
- **rc31:** Vibration, how the tick feels; the blurred glass of the menus on the G2; HD mode, the shaders and Rumble in the pause menu show their change at once; "Accounts and keys" with your own keys, also one that SteamGridDB refuses; notifications after a no; the chime next to a real download.
- **In a game:** undo a save, "Restart now", "Save and restart", a real update from one test version to the next, the volume in a game started from Hearth.

## Questions for Paul

The four marked "asked" in the list for rc32, sent on 2 January.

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
- **The pause menu on 4:3** (from 1024 x 768 on; the list has what comes next) has "This game" in one column, rows 4 apart; 16:9 keeps two (Paul, 1 January).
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
- **`gh release` and `gh pr` fail** in a chat (GraphQL is blocked); `gh api repos/…` works.
- **Backup tests fail only in the workspace?** `export JDK_JAVA_OPTIONS="--add-opens=java.base/java.io=ALL-UNNAMED"`. If Maven refuses downloads (429), run the same again: each time it gets further.
- **Try one test first** with `tools/chat-compile.sh 'WindowsTest.name'`: a minute instead of 25. What it needs stands in the script.
- **The test machine doesn't draw between two steps:** after a change that only moves things (Android's bar, the keyboard) ask for a new layout.
- **Read the test lines, not the colour of the run** (`FIRETEST`, `FIRECHANGE`). The pictures are in the log as `FIREPIC`. A few pixels at a logo's flame are noise.
- **A test must not end while something moves:** the tests after it then stand still. Stop the animation or switch animations off first. What the app remembers in memory leaks into the next test: reset it in `freshInstall()`.
- **The tests' own threads:** `createComposeRule()` lets a flow go on on the thread it read on. What a list shows has to be collected with `Dispatchers.Main.immediate`
  (all of `flint/ui` does), or it can change while it is measured ("Index 0, size 0"). On a device Compose collects on the main thread anyway.
  `StandardTestDispatcher` also cures it, but moves 14 other pictures, and `drawn()` in `GameShotsTest` would have to move the clock.
- **Every test class has a process of its own** (`forkEvery = 1`), so nothing leaks from one into the next. A full check takes 30 to 45 minutes.
- **A test that failed only at random** isn't proven by one green run: run it about ten times and say how many passed. Run the whole class of a changed test before pushing.
- **`layOut()`** in the test helpers does what a device's next frame does. Without it rows that were just read could wait for ever ("More for Slot 2").
- **In tests:** wait with `await` for what loads (save slots); `press` finds a button by its name; `controllerInUse(true)` stands for a controller; the setup asks about notifications unless the permission is granted.
- **Settings are read by two processes** (`FreshPrefs`): one remembers its own writes for a few seconds. A new setting has to go into `IN_BACKUP` or `DEVICE_ONLY` in `Backup.kt`, or `BackupTest` fails.
- **A part that shows a saved setting** calls `readsSettings()` first, or it keeps the old value until the page is opened anew (HD mode, rc29). `RoundTest.everyChange…` presses every switch and choice.
- **Little memory in the workspace:** Gradle with 4 GB and a test beside it get killed. Compile first, `./gradlew --stop`, then the tests with `-Xmx2600m`.
- **Never use an animation as a timer:** without animations it ends at once.
- **A button inside a card** needs `semantics(mergeDescendants = true)`, or a screen reader reads it as part of the card.
