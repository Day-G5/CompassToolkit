# Compass Toolkit

Small Android toolkit (Kotlin + Compose, minSdk 26): **Compass, Bubble level, Ruler, Protractor/inclinometer, Sound meter, Flashlight**.
Ads: AdMob banner + occasional interstitial on tool switch, UMP consent, one-time "remove ads" IAP. Debug builds use Google test IDs.
Package `com.dextral.toolkit` is a placeholder; change `namespace`/`applicationId` in `app/build.gradle.kts` and the source folders before release.

## Build

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
export ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"
./gradlew test            # JVM unit tests (angle / heading / level / ruler / sound maths)
./gradlew assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
```

PowerShell: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat assembleDebug`. `local.properties` (git-ignored) holds `sdk.dir`.

## Permissions

`INTERNET` (ads), `VIBRATE`, and two optional runtime permissions: `ACCESS_COARSE_LOCATION` (only from the Compass "True north" switch, last-known fix, used on device for declination)
and `RECORD_AUDIO` (only from the Sound tab's button). Flashlight uses `CameraManager.setTorchMode`, no camera permission.

## Manual test checklist (needs a device)

Oppo A12 (Android 9) may lack a magnetometer/gyro: the Compass tab should then show the "your phone doesn't have this sensor" card, other tabs still work.

1. Compass: rotates smoothly, no jump at N; figure-8 card appears on low accuracy; Lock bearing shows offset; True north asks for location once and shows declination.
2. Level: flat phone reads ~0; bubble drifts to the *high* side (check direction); Zero/Reset; Bar mode on an edge; vibrate once when level.
3. Ruler: hold a bank card to the screen, Calibrate until the outline matches, Save; 10 cm should measure 10 cm. cm/inch toggle.
4. Angle: top edge elevation 0 flat, 90 upright; Hold/Zero.
5. Sound: permission asked only here; denied state is friendly; reading is plausible (talking ~60 dB). Stops when leaving the tab.
6. Flashlight toggles; reflects external changes.
7. Ads: banner after consent; interstitial after 3 tool switches and at most once per 4 min; none after purchase (license tester).

## Release

Same approach as the sibling apps: `keystore.properties` (git-ignored) with `storeFile/storePassword/keyAlias/keyPassword`, then `./gradlew bundleRelease`.
Set `ADMOB_APP_ID`, `ADMOB_BANNER_ID`, `ADMOB_INTERSTITIAL_ID`, `PRIVACY_POLICY_URL` (gradle properties) first; `-PSTRICT_RELEASE=true` fails the build if they are missing.
Create the one-time product `remove_ads` in Play Console. Store text: `store/`; policy: `PRIVACY_POLICY.md` (fill `[DATE]`, `[CONTACT EMAIL]`, host publicly).
