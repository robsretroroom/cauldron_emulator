# Contributing to Cauldron

Thanks for helping. The most useful things are reports from real devices.

## Reports
- **A game or core does not work:** open a *Game or core compatibility report*. Say which system, which core (Settings, Playing, Cores and BIOS) and what happens.
- **A bug:** use the *Bug report* template with your Cauldron version and device.
- **An idea:** use *Feature request*.

Never attach ROMs, BIOS files or links to them.

## Code
1. Open an issue first, so we agree on the approach before you spend time.
2. Fork, make a branch, keep the change small and focused.
3. Fetch the Firelight kit with `git submodule update --init firelight_kit`, then build with `./gradlew assembleFreeDynamicDebug` (JDK 17, Android SDK 35). Pull requests are also built by GitHub Actions, signed with the debug key.
4. Cauldron's own screens are in `lemuroid-app/src/main/java/com/swordfish/lemuroid/app/flint`. Match the style there: Kotlin, Jetpack Compose, the UI kit in `ui/Kit.kt`, Hearth's design. Keep text short and plain. Every element must work with a controller and by touch.
5. Describe what you tested on a device in the pull request.

Cauldron is licensed under the GNU GPL v3, like Lemuroid. By contributing you agree that your contribution is licensed under the same terms.
