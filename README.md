# Azra Player

A music player for Android that themes itself from album covers. It plays the songs stored on your phone.

## Theme features

- **Colors from the cover.** Every song's cover is analyzed and the whole app, not only an accent color, is rebuilt from it. When the song changes, the colors fade smoothly to the new ones.
- **Palette style.** Choose Vibrant, Muted, Dominant, Pastel or Mono. Each chip shows the color that style would take from the current cover.
- **Pick any color from the cover.** Tap one of the cover's colors to make it the lead color. The app remembers your pick for that album.
- **Tint strength.** Set how much of the cover color flows into backgrounds and cards, from subtle to bold.
- **Modes.** System, Light, Dark or AMOLED black, plus a high-contrast text option.
- **Now Playing background.** Living colors (soft blobs that drift slowly), gradient, blurred cover or solid.
- **Artwork shape.** Rounded, square, or a vinyl record that spins while music plays.
- **Lock and save themes.** Keep colors you like for every song, or save them as a named theme to use again later.
- **Album pages wear their own cover's colors** before you even press play.
- **Fallback accent** for songs with no cover art: presets plus a hue slider.

## Player features

Background playback with notification and lock-screen controls. Headphone and Bluetooth buttons work. Playback pauses when you unplug headphones. You get shuffle, repeat one or all, an Up Next queue (play next, add to queue, remove), search, and sorting. Swipe the cover left or right to skip; swipe down to close the player. Your queue and position are kept when you close the app.

## Build

You need JDK 17 and the Android SDK (platform 35). This PC has portable copies in `C:\Users\abdulrahman.mohamed_\android-build-tools`.

```powershell
$env:JAVA_HOME = "C:\Users\abdulrahman.mohamed_\android-build-tools\jdk17"
.\gradlew.bat assembleRelease
```

The APK is written to `app\build\outputs\apk\release\app-release.apk`.

## Signing key (do not lose it)

`azra-release.jks` and `keystore.properties` hold the key that signs your APK. Android only installs an update over an existing copy when both are signed with the same key. Back up both files somewhere safe. They are kept out of git on purpose.
