# Architecture

Single-activity Compose app, manual DI, no database, no network except ads/billing.

```
MainActivity -> AppRoot (Scaffold: top bar menu, banner + NavigationBar)
  ui/CompassScreen   Compass + Dial + NoSensorCard
  ui/TiltScreens     LevelScreen (surface/bar), ProtractorScreen
  ui/OtherScreens    RulerScreen (+calibration), SoundScreen, FlashlightScreen
sensors/Sensors.kt   Capabilities, compassFlow, accelFlow
core/AngleMath.kt    pure maths: AngleMath, LevelMath, RulerMath, SoundMath   (unit-tested)
ads/ billing/        UMP + AdMob + InterstitialPolicy; Play Billing "remove_ads" (copied from UnitConverter)
ToolkitApp.kt        AppContainer (prefs, caps, billing, ads), Prefs
```

## Key decisions

- **Only the selected tool is composed**, so its sensor/mic is the only one registered. Sensor flows are `callbackFlow`s collected with
  `collectAsStateWithLifecycle`, so they unregister when the app is backgrounded. `SENSOR_DELAY_UI` keeps CPU low on cheap phones.
- **Missing hardware**: `Capabilities` checks per tool (compass = rotation vector or accel+magnetometer; level/angle = accelerometer;
  sound = microphone feature; flashlight = flash feature). Missing -> `NoSensorCard`. Manifest `uses-feature` are all `required=false`.
- **Compass**: `TYPE_ROTATION_VECTOR` preferred; fallback low-passes accel and magnetometer (alpha 0.2) then `getRotationMatrix`.
  Heading is then smoothed with a circular low-pass (`AngleMath.lowPassAngle`, shortest-arc so 359->1 doesn't swing). When the phone is
  upright the matrix is remapped (X, Z). True north = magnetic + `GeomagneticField` declination from `getLastKnownLocation` (coarse, no
  continuous updates, nothing stored). No fix -> magnetic north, with a note.
- **Level maths** use the low-passed accelerometer vector only (no gyro dependency). Zero offsets are persisted in `Prefs`.
- **Ruler**: px/mm from `xdpi/ydpi` (falls back to densityDpi if implausible) x a persisted calibration scale. Calibration: the user stretches an
  outline of a known object (card/coin) to match; `RulerMath.calibrationScale` turns that into the scale.
- **Sound**: `AudioRecord` on IO, 250 ms windows -> RMS -> dB (`rmsToDb`, offset 90, uncalibrated) -> samples discarded. Permission requested from
  a button on that tab only; the recording loop is cancelled when the tab leaves composition.
- **Ads**: banner above the nav bar once consent allows; interstitial via `AdsManager.onToolSwitched`, capped by `InterstitialPolicy`
  (>= 3 switches and >= 4 min). Debug builds always use Google test IDs; release IDs come from gradle properties.

## Not done in v1

UI strings are inline Kotlin literals (only billing strings are in `strings.xml`), so localisation is future work. No gyroscope use, no landscape-specific layouts.
