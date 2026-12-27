# ThumbDS

<img src="app/src/main/ic_launcher-web.png" alt="ThumbDS icon" width="96">

A mobile-first fork of [melonDS](https://melonds.kuribo64.net/) designed for one-handed gaming and quick play sessions. An alternative to doomscrolling.

> [!NOTE]
> ThumbDS is in early development. Keep a backup of your save files.

## What's different
*  **Floating stick:** drag anywhere outside the buttons and the touch screen, and a stick appears under your thumb. Four directions by default, with optional diagonals.
*  **Tap to press A:** tap any of those same areas, including the non-touch screen.
*  **Continue where you left off:** the game is saved when you leave the app and restored the next time you open it. This doesn't use your save state slots, and it never replaces a newer save file.

Each one can be turned off in the settings. Everything else works like melonDS Android, and both apps can be installed at the same time.

## Games and BIOS
ThumbDS doesn't include any games or BIOS files, and requests for them will be closed. Use your own.

## Building
You will need JDK 21 and the Android SDK, NDK and CMake.

1.  Clone the project, including submodules:

    `git clone --recurse-submodules https://github.com/gpressutto5/thumbDS-android.git`
2.  Build it with `./gradlew :app:assemblePlayStoreProdDebug`
3.  The APK will be in `app/build/outputs/apk/playStoreProd/debug`

Every push to `master` also builds an APK, available in the [Actions](https://github.com/gpressutto5/thumbDS-android/actions) tab. To sign those builds with a permanent key, which is required to install updates over a previous version, add these repository secrets:

*  `THUMBDS_KEYSTORE`: the keystore file, encoded in Base64. The key alias must be `thumbds`
*  `THUMBDS_KEYSTORE_PASSWORD`: the password of both the keystore and the key

## Credits and license
ThumbDS is a modified version of [melonDS Android](https://github.com/rafaelvcaetano/melonDS-android) by Rafael Caetano, which is based on [melonDS](https://github.com/melonDS-emu/melonDS) by Arisotura and contributors. The modifications started in December 2026. ThumbDS is not affiliated with or endorsed by either project, so please don't report ThumbDS issues to them.

Licensed under the [GNU General Public License v3](LICENSE).
