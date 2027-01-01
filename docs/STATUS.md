# Status

Up to date on 1 January 2027. How we work is in `CLAUDE.md`.

**Newest test version: 0.3.0-rc29** (version code 36, commit `1f32d89f`, kit 43 `e81ab4d`), a pre-release. Before it: rc28 (`afb2bb66`, kit 43). Last full version: 0.2.1 on `master`. The guide chat has checked rc29. `docs/GUIDE-CHECK.md` stays until its big check of all seven apps is done.

## List for the next version

From Paul, 1 January. Not before his "start". When it is built: compare every changed screen in 16:9, 4:3, square and on a phone, upright and sideways, also with large letters. Check all of them
to the end first. If something is cut off, overlaps, or starts to scroll that didn't before, stop once and show him all of it together, with a proposal for each.

- **The lowest line of a game's page is always whole** (the guide chat's check of rc29). On a page with a picture it ends with "…" beside the hints on 3:2 and 4:3 ("Core: … · Shader: …", or a long
  "Played … · Auto save …" where no core stands below it). Measure it: where the lowest line doesn't fit whole beside the hints, all the words end above the hints, as they do without a picture. The description
  gives way for it first, then the logo, as now. Where it fits, everything stays as it is. If a line alone is wider than the whole screen, only that one may end with "…".
  - Test: the longest "Played … · Auto save …" and the longest names of a core and a shader, with "Continue" and with "Play", in 16:9, 16:10, 3:2, 4:3, square and on a phone held sideways. New pictures of 3:2 and 4:3.
- **Clearer words for a game's artwork.** The guide on `main` has the words; Hearth gets exactly the same. Only words change: what the rows do, their order, icons, the focus and the player's own pictures stay.
  1. A game's menu: "Artwork and name" becomes "Artwork and details".
  2. Its small window has that title too, below it the game's name, small and quiet, in one line, with "…" where it is too long. "How it plays" gets the name below its title in the same way. Rows:
     "Choose artwork" becomes "Change artwork" (below it "Cover, background and logo"); "Get again" becomes "Download again" ("Replaces artwork, details or both"); "Rename" becomes "Change name"
     ("The right name finds better artwork", for a game with a name of its own "Your own name. Clear it to undo").
  3. The window behind "Download again" has that title and the game's or the platform's name below it. "Artwork": "Cover, background and logo". "Details": "Release date, genre, description and more".
     The warning about artwork the player chose stays word for word.
  4. A platform's page: "Get again" becomes "Download again"; the rest of that row and "Get missing artwork" stay.
  5. "Wide capsule" is "Wide cover" everywhere one can read it (the artwork window's tab, the settings, their search, the README). Names in the code stay.
  6. Everything else that says "Get again", "Rename" or "Choose artwork" for this follows (messages, TalkBack, button help, the settings' search). The old words still find the rows.
  - Test: no word cut, no line below a row breaks, in 16:9, 4:3, square, phone upright and sideways, for the small menu too. New pictures of both windows in every shape.

- **The core's name in a game's menu** ("How it plays", `produceState` in `GameSheet`, `Dialogs.kt`) is taken on the thread it was read on, as the auto save of a game's page was before rc29.
  No harm on a device, but a test could fail at random. Take it with `Dispatchers.Main.immediate`, as in `Showcase.kt`. (Found by the chat; Paul wants it on the list.)

**From the big check** (Paul, 1 January). Words and pictures: `mockups/README.md` in the kit's repo, branch `main`, with these numbers. Where a picture and the guide differ, the guide counts; the words in the pictures are meant exactly.

- **11, first:** the 4:3 tests use 960 x 720, not 1024 x 768. Paul looks at the new pictures before anything is released, above all the pause menu. What is cut there becomes a point of its own.
- **8:** settings rows keep their second line, in one line, beside "About this setting", the four themes too (`Kit.kt`).
- **9:** the setup on a phone: 9 above and below the text of a row, not 4 (`LocalDenseRows`).
- **10:** the row "Vibration" under "Sound and feel", between "Sound volume" and "Animations", off at first; the rumble rows stay under Controls. It needs a new saved setting, which goes into the backup (`IN_BACKUP`): report before the release.
- **15:** "Notifications" under "Access": ember or coal, "Allowed" or "Not allowed", below the name "Allow in Android settings" after a no; our own window says why before Android asks.
- **18:** the pause menu on Light: a light logo gets a soft dark halo, nothing moves (`GameMenu.kt`).
- **21:** the chime is for news: the last column of the picture's table counts.
- **23:** the tour's cards: "Back" with "Skip tour" right beside it, "Next" at the far right; where they don't fit, "Next" alone below at the right.
- **The sign after a value:** "›" on a row that opens a choice, as the kit draws it.

**Waits for kit 44** (not built yet; the kit brings it, never build it here; wait for Paul's message):

- **1:** "Starting": a name in two lines is centred, 24 free at each side.
- **2:** the kit darkens the accent on Light; Cauldron then takes out its own darkening, or it is done twice.
- **16:** the menu on X is the kit's small card, 300 wide, beside the game.
- **19:** one second line for each shared setting, from the kit.
- **22:** a preview of the theme in "Look and sound".
- The Start menu and the menu on X become the same blurred glass, 82% solid, fully solid on AMOLED and over a game.
- A tap on a row that Hearth locks says "Hearth sets this".

## List for the version after 0.3.0-rc31

From Paul, 1 January, in the evening. Nothing of it goes into rc31. Point 1 also waits for his next message: the sign may become a part of the kit first.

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
- **In a game:** undo a save, "Restart now", "Save and restart", a real update from one test version to the next, the volume in a game started from Hearth.

## Questions for Paul

None.

## Decisions that stand neither in the guide nor in the code

- **The backup before an update** is also made when "Weekly backup" is off. Without a Hearth folder Cauldron asks first, "Not now" has the focus. **Notifications** stand under System, Access.
- **Restoring** asks first everywhere, in the settings, in the setup and for saves. The backup's picture and name replace a newer choice right after a restore. For a game found later, what was chosen meanwhile stays.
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
- **The tour's card about a game** points at the cover beside "Continue" on 4:3 and square screens, and is narrower with a shorter text (Paul, 31 December).
- **A game's menu:** "Description" goes back to the menu when it closes, "Delete saves" closes to the page (the chat's own choice).
- **B and Android's back** always go back one step, also while artwork is searched. "Stop" is in the header for a finger and in the Start menu.
- **The library's list view** opens every tab on its first row, the grid and Showcase on the game played last.
- **"Choose platforms":** "Done" with the number beside the buttons, Start is Done, "Back" stays.
- **Rows of buttons on the tour's cards** follow the guide, also on narrow cards (Paul, 1 January; it replaces "stay as they are"). In rc29 still the old way; point 23 of the list.
- **The pause menu on 4:3** has "This game" in one column, rows 4 apart; 16:9 keeps two (Paul, 1 January).
- **The pause menu on 3:2** has one column too, which scrolls; its tiles stand up to 10 apart, so the edge goes through one that can still be read (`TileColumn`). 16:10 keeps two (Paul asked for 3:2 only).
- **A game's page held sideways** never scrolls. What gives way, in this order: the description to two lines, the logo down to two thirds, the description to one line and to none (Paul, 1 January);
  last of all "Core" and "Shader" go into the last line. In rc29 the lowest line ends in "…" before the hints; that changes with the next version (list). A cover gets narrower where a button beside it would be cut (`PageWords` in `Showcase.kt`, `FitsTest`).
- **Messages** that say something worked or failed have an ember or a coal; "nothing to do" and "up to date" have neither. `everyMessageHasItsEmber` checks it.
- **After a crash** the first button stays "Back to library". Only missing BIOS files and the like have a sentence of their own.
- **Setup, cards or rows:** cards without Hearth; below Hearth's rows "Confirm button" and "Choose a folder" are rows like them.
- **Setup:** down from a step always leads to its main button ("Next", "Skip"), never to "Back". Windows in the setup show no hints, as the setup has none.
- **"What changed"** comes from the changelog inside the app, without the internet.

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
- **Never use an animation as a timer:** without animations it ends at once.
- **A button inside a card** needs `semantics(mergeDescendants = true)`, or a screen reader reads it as part of the card.
