# Cauldron

**To take over: read this file, then `docs/STATUS.md`, then wait for Paul.** Build nothing before he says so.

Cauldron is an emulator for Android handhelds, played with a controller first: a fork of Lemuroid (GPL-3.0, keep its credits and `NOTICE.md`), one of Paul's seven "Firelight" apps. It goes with Hearth, the launcher. App id `app.hearth.cauldron`.

Before you change anything on screen, read `firelight_kit/FIRELIGHT.md`. Use the kit's parts and values. Never change the kit or the guide here. If a rule is missing or unclear, stop and tell Paul, so he can ask the guide chat.

Fetch the kit with `git submodule update --init firelight_kit` (name it: `lemuroid-cores` is huge and not needed). Cauldron's own Firelight parts are in `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/flint/ui/firelight/cauldron`.

## Paul's rules
- Answer in English, short and in plain words, the answer first. A question stands alone at the end.
- **Build, push or release only on his "start".** What he reports or wishes goes on the list in `docs/STATUS.md` until then. New ideas of yours go there too; don't build them.
- **On "start: 0.3.0-rcNN"** you build, test and release it as a pre-release yourself, when every test ran and passed and only the expected pictures changed. Otherwise ask first.
- **Stop before the release and report first** when it changes backups, restoring, saves, or deleting and moving files, or when data could get lost. He shows that report to the guide chat.
- **A full release and any push to `master` only on his word.** Pull request 1 stays open and is never merged without it.
- His instructions come on top of what is decided. If something clashes, stop at that point and ask.
- The report has ten lines at most: version, tests, which pictures changed and why, what only he can try.
- Save tokens: read only what is new in the guide, check each thing once, look only at pictures that changed.
- **Going back by going forward:** never offer an older version. A bad version is answered by the last good one, released again under a higher number, after checking that it reads what the bad one wrote. **Look at the database first:** if the bad version raised its version (`RetrogradeDatabase`), the older code would empty the library (`fallbackToDestructiveMigration`). Then the good code keeps the higher number and gets the migration too.
- Focus, saves and the emulation stay as they are unless he agrees. Don't rename the "flint" and "lemuroid" packages. `ScaleSpec.kt` is the same file as in Hearth. Other apps' repos are only read.
- The repo is public: no keys, no passwords, nothing private, no game art. The signing key is in GitHub's secrets.

## Where things are
Work branch `firelight-kit`, main branch `master`, releases from `release-0.3.0`. Below `lemuroid-app/src/main/java/com/swordfish/lemuroid/app`:
- `flint/`: Cauldron's own code (settings `FlintPrefs`, state `FlintState`, `Backup`, `SuiteFolder` for the Hearth folder, `HearthTheme`, `Updates`, `RoostStart`); `flint/ui/`: its screens, `Kit.kt` the shared parts.
- `shared/game/ExternalGameLauncherActivity.kt`: the small screen Hearth and Roost start a game through. The game runs in its own process (`:game`, `BaseGameActivity`).
- Tests: `lemuroid-app/src/test/java/app/hearth/cauldron`; `FirelightShots.kt` has their helpers. Reference pictures: `docs/firelight-pictures`.

## Tests
The full check runs on GitHub: a push to `firelight-kit` starts it through pull request 1, about 13 minutes, 16 when the code has to be compiled anew. It runs on three machines at once; the job `pictures` at the end counts every test and compares the pictures. Only when that job passed has the check passed, and the release asks for it (`tools/firelight-checked.sh`). `tools/chat-check.sh <commit> <folder>` waits and shows tests and changed pictures. Before that, `tools/chat-compile.sh` compiles in the workspace and runs single tests there. It needs Android's SDK: Paul has accepted Google's licence for it, for every chat of this app, so download it into your own workspace, outside the repo, without asking. If Google's servers can't be reached, don't look for a way around it: GitHub builds. `[only WindowsTest]` in a commit message runs one class on one machine; `[skip ci]` runs nothing. A new test class goes onto a machine in `tools/firelight-parts.py`, or the run fails.

## A test version, step by step
1. Kit: check out its commit in `firelight_kit`; read its part of `CHANGES.md` and what is new in the guide.
2. Build it with tests. Raise `versionCode` and `versionName` in `lemuroid-app/build.gradle.kts`. New section on top of `CHANGELOG.md`: first three short points (the update window shows those), at the end the kit's commit.
3. Push to `firelight-kit`, wait for the full check, look at every changed picture beside its reference.
4. `git push origin <checked commit>:refs/heads/release-0.3.0`. Its message must not have `[skip ci]`. About 8 minutes later the pre-release is there.
5. Check it: a pre-release from that commit, `sha256sum -c`, `master` unchanged.
6. Copy the new pictures into `docs/firelight-pictures`, bring `docs/STATUS.md` up to date, commit with `[skip ci]`, push to `firelight-kit`. Then report.

"What only Paul can try" in `docs/STATUS.md` has only what is new in a version, in five short lines at most (Paul, 2 January).

Change `docs/STATUS.md` with every version and every decision of Paul's. It stays one page: what is done goes out, git keeps it. Copy nothing from the guide.
