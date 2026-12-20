# Security

Cauldron is distributed only through the GitHub Releases page of this repository. Every release has a `.sha256` file; check your download against it.
Every release from 0.0.3 on is signed with the same key. Its certificate SHA-256 fingerprint is in [.github/release-cert-sha256.txt](.github/release-cert-sha256.txt) and in each release's notes.

## Reporting a problem
Please do not open a public issue for a security problem. Use **Security, Report a vulnerability** on this repository (GitHub private reporting). Include the Cauldron version, what you found and how to reproduce it. You will get an answer as soon as possible.

## What Cauldron does and does not do
- No account, analytics, ads or tracking.
- The network is used to download emulator cores (from Lemuroid's core repository and the libretro buildbot), cover pictures (libretro thumbnails and the artwork sources you add a key for) and, if turned on, a daily check for a new Cauldron release on GitHub.
- Scraper keys stay in the app's private storage.
- Cauldron reads only the folders you pick with Android's folder picker. It does not ask for all-files access.
