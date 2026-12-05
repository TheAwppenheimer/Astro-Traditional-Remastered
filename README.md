# Astro Traditional Remastered

A Wear OS Watch Face Format 4 port of Samsung Astro Traditional, tested on the Galaxy Watch8 Classic. The face and companion are separate packages. The watch face preserves the original 480 × 480 layout proportions and scales to the watch panel.

The project includes Samsung artwork. The maintainer states they have permission to use and publish these assets in this project; that permission does not grant reuse rights to others.

## Install

1. Download **AstroTraditionalRemastered.apk** and **AstroCompass.apk** from the [latest release](../../releases/latest).
2. Enable **ADB debugging** and **Wireless debugging** on the watch. Pair and connect from a computer with Android Platform Tools. The watch shows separate pairing and debugging ports.
3. Install both APKs, then touch and hold the watch face and choose **Add watch face → Astro Traditional Remastered**.

```powershell
adb pair WATCH_IP:PAIRING_PORT
adb connect WATCH_IP:DEBUGGING_PORT
adb -s WATCH_IP:DEBUGGING_PORT install -r AstroCompass.apk
adb -s WATCH_IP:DEBUGGING_PORT install -r AstroTraditionalRemastered.apk
```

With the signed release APKs, use the same commands to update in place. You can turn Wireless debugging off after installation.

## Use the watch face

- **Compass**. Tap the right dial to toggle live heading. If it stays empty, choose **Astro Compass heading** for the heading slot under **Customize → Complications**. Sampling pauses when the watch sleeps or locks and resumes when it is awake and unlocked.
- **Calendar and moon**. Tap the left dial to open Calendar. The lunar display uses the bundled quarter-event table through 2030.
- **Sky artwork**. In **Customize**, choose **Automatic** or one of the four manual skies. Automatic uses the saved location to switch between the original sunrise, noon, sunset, and night artwork, with the sun glyph following the original vertical path.
- **Always-On Display**. Turn it on in the watch settings and wear the unlocked watch. The face has a separate ambient layout.

## Set up location-based skies

1. Open **Astro Compass → Solar location → Update location** and allow location. **Allow precise location** is optional and can make fresh fixes more reliable. Saved coordinates are rounded.
2. Choose the first sky option, **Automatic**. The face configures its full-screen solar schedule internally; it is not an extra user complication choice. If the scene stays on Night, update or manually refresh the saved solar location in the companion.
3. The companion displays the saved coordinates, place name when available, and the recorded date, plus the last successful manual and automatic fixes. Reused fixes keep their original timestamp.
4. **Refresh when Location turns on** is optional and requires background location permission. With the companion closed, Astro briefly listens for fixes already being made by another app. If it misses the event or gets no fresh fix, it can retry when Astro next starts or opens. There is no continuous GPS service.

The companion can be scrolled with the rotating bezel or a vertical swipe. On round screens, tracing the right rim also scrolls.

## Build from source

Use JDK 17, Gradle 8.13, Android SDK Platform 36, and Android Build-Tools 35.0.0. Set `JAVA_HOME` and `ANDROID_HOME` before building. From the repository root:

```powershell
gradle --no-daemon assembleRelease
java -jar PATH_TO_WFF_VALIDATOR_JAR 4 src/main/res/raw/watchface.xml
```

The unsigned face and companion are in `build/outputs/apk/release` and `compass/build/outputs/apk/release`. Run [Sign-WatchFace.ps1](Sign-WatchFace.ps1) for the face. For the companion, use Android Build-Tools `zipalign` and `apksigner` directly so its DEX is retained. Keep your keystore and password file outside the repository. Updating the installed release APKs requires the original private signing key.

The generated WFF resources are included. After changing the template or lunar data, regenerate the face with `node tools/generate-solar.mjs`. To regenerate artwork from an authorized original APK, or rebuild the generated pulse images, run the corresponding command:

```powershell
java tools/ResizeArtwork.java PATH_TO_ORIGINAL_APK src/main/res/drawable-nodpi
java tools/DrawTouchPulse.java src/main/res/drawable-nodpi
```

## Releases and compatibility

- [Release inventory](RELEASES.md)
- [Compatibility and known differences](COMPATIBILITY.md)
- [Development progress and verification](PROGRESS.md)
- [Visual comparison](VISUAL-COMPARISON.md)


Project and asset terms are described in [LICENSE.md](LICENSE.md). Signing guidance is in [SECURITY.md](SECURITY.md).
