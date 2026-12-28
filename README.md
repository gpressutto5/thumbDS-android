# ThumbDS

<img src="app/src/main/ic_launcher-web.png" alt="ThumbDS icon" width="96">

A mobile-first fork of [melonDS](https://melonds.kuribo64.net/) designed for one-handed gaming and quick play sessions. An alternative to doomscrolling.

> [!NOTE]
> ThumbDS is in early development. Keep a backup of your save files.

<table>
  <tr>
    <td><img src=".github/images/layout-default.png" alt="Default layout: both screens at the top, and the floating stick and a column of buttons on the right below them" width="240"></td>
    <td><img src=".github/images/layout-comfort.png" alt="Comfort layout: the floating stick and a column of buttons on the right between the two screens" width="240"></td>
    <td><img src=".github/images/layout-default-left-handed.png" alt="Left-handed Default layout: both screens at the top, and the floating stick and a column of buttons on the left below them" width="240"></td>
  </tr>
  <tr>
    <td align="center"><b>Default</b></td>
    <td align="center"><b>Comfort</b></td>
    <td align="center"><b>Default (left-handed)</b></td>
  </tr>
</table>

*Comfort* also has a left-handed version.

## Installing
You need a 64-bit device with Android 7.0 or newer.

1.  Download [ThumbDS.apk](https://github.com/gpressutto5/thumbDS-android/releases/latest/download/ThumbDS.apk) from the [latest release](https://github.com/gpressutto5/thumbDS-android/releases/latest).
2.  Open it on your phone. If Android asks, allow your browser or file manager to install apps.
3.  Open ThumbDS, tap **Set ROM directory** and select the folder where you keep your games.

To update, install the latest release over the current version. Your saves, layouts and settings are kept. ThumbDS doesn't update itself.

## What ThumbDS adds to melonDS

### Playing with one hand
*  **Floating stick:** drag anywhere outside the buttons and the touch screen, and a stick appears under your thumb. Four directions by default, with optional diagonals.
*  **Run with the stick:** optionally hold B while the stick is pushed all the way, so that you can run without a second finger. Off by default, since B may also go back in menus.
*  **Tap to press A:** tap any of those same areas, including the non-touch screen.

### Quick sessions
*  **Continue where you left off:** the game is saved when you leave the app and restored the next time you open it. This doesn't use your save state slots, and it never replaces a newer save file.
*  **Nothing runs in the background:** the game stops as soon as you leave the app, even if it's still loading. The play time counter and RetroAchievements activity stop too, and pick up again when you come back.
*  **Add to home screen:** create a shortcut that opens a game directly. Touch and hold a game in the list, or use the ⋮ menu in its settings page.
*  **Faster shortcuts:** games opened from a shortcut no longer wait for all your ROM folders to be scanned.

### Layouts
*  **Two new layouts for one hand:** *Default* has both screens at the top and the controls at the bottom. *Comfort* has the controls between the screens, so that the touch screen is also within reach. In both, the buttons are in a column at one edge and the rest of the space is for the floating stick. Each one has a version for the right hand and another for the left. The default layout of melonDS is still available as *Classic*.
*  **Separate buttons:** A, B, X and Y can be placed individually, besides the group with all four.
*  **Copy the built-in layouts:** duplicate any of them to use it as a starting point.
*  **Share layouts:** send a layout, including its background images, to someone else or save it to a file. Available in the layout's menu.
*  **Import layouts:** add layouts from one of those files.
*  **Layouts adapt to other phones:** a layout made for one screen is resized to fit phones with a different resolution or proportions, instead of being replaced by the default one.

### Fixes
*  Layout backgrounds, and all custom layouts in devices with a folding screen, could be lost after an update.
*  After switching to another game, the first one could be opened instead if Android had closed the app in the background.

The floating stick, tap to press A and continuing where you left off can be turned off in the settings. Everything else works like melonDS Android, and both apps can be installed at the same time.

## Games and BIOS
ThumbDS doesn't include any games or BIOS files, and requests for them will be closed. Use your own.

## Building
You will need JDK 21 and the Android SDK, NDK and CMake.

1.  Clone the project, including submodules:

    `git clone --recurse-submodules https://github.com/gpressutto5/thumbDS-android.git`
2.  Build it with `./gradlew :app:assemblePlayStoreProdDebug`
3.  The APK will be in `app/build/outputs/apk/playStoreProd/debug`

Every push also builds an APK, available in the [Actions](https://github.com/gpressutto5/thumbDS-android/actions) tab.

### Releasing
Increase `versionCode` and `versionName` in `buildSrc/src/main/kotlin/AppConfig.kt`, then [create a release](https://github.com/gpressutto5/thumbDS-android/releases/new) with a new tag for the same version, such as `v0.3.0`, or just push the tag. The APK is built and added to the release a few minutes later. The tagged commit must not have `[skip ci]` in its message.

### Signing
Android only installs an update if it's signed with the same key as the installed version. Run [`scripts/setup-signing.sh`](scripts/setup-signing.sh) once to create a permanent key and store it in the repository's secrets (`THUMBDS_KEYSTORE` and `THUMBDS_KEYSTORE_PASSWORD`). Without them, each build is signed with a temporary key.

## Credits and license
ThumbDS is a modified version of [melonDS Android](https://github.com/rafaelvcaetano/melonDS-android) by Rafael Caetano, which is based on [melonDS](https://github.com/melonDS-emu/melonDS) by Arisotura and contributors. The modifications started in December 2026. ThumbDS is not affiliated with or endorsed by either project, so please don't report ThumbDS issues to them.

Licensed under the [GNU General Public License v3](LICENSE).
