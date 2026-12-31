# Jetropolis

An ad-free match-3 game for Android where you build your own city. Match suitcases, taxis and control towers, win stars, and spend them on 42 different buildings.

[Download the latest APK](https://github.com/ItsElectriix/jetropolis/raw/main/Jetropolis.apk)

Needs Android 7 or newer, with an up-to-date Android System WebView.

## Privacy policy

The game has no accounts, no ads and no tracking. Read the [Jetropolis privacy policy](https://itselectriix.github.io/jetropolis/privacy-policy.html).

## How updates work

The app reads `version.json` each time it opens.

- `game`: number of the newest game file. The app fetches `game-N.html`, checks `game-N.sig` against its own signing key, and swaps it in. Progress is kept.
- `loud`: the last game number that gets an "Update needed" message. A higher `game` than this is a quiet fix, which downloads in the background and starts next time.
- `code`: version code of the newest `Jetropolis.apk`. This only goes up when the app itself changes, and then the APK has to be installed over the old one.

Changing `release.json` makes a new entry on the Releases tab. Small updates and quiet fixes leave it alone.

## Making an update

1. Change the game in `game/index.html`.
2. In `version.json`, raise `game` by one and set `name` and `notes`. Raise `loud` to match, unless it's a quiet fix.
3. Run `python3 build.py game`, or `python3 build.py apk` with `code` raised if anything in `app/` changed.
4. For a full release, update `release.json` as well.

The signing key is private and must never be added to this repo.
