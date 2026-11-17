# Google Play Data Safety and Declarations (draft)

Use this as a worksheet when filling in the Play Console forms. Google's definitions take precedence. Recheck the form against the current Play Console help pages before submitting.

Key Play definitions used below:
- "Collected" means data is transmitted off the device to the developer or a third party. Data that stays on the device is not "collected."
- "Shared" means transferred to a third party.

## 1. Data collected and shared

Compass Toolkit itself collects no personal data. Location (for the compass declination), microphone input (for the sound meter) and all tool readings are processed on the device and are not stored or sent. The Google AdMob SDK (ads) collects some data on the device and sends it to Google. Answer as follows, following Google's AdMob data-disclosure guidance:

| Data type (Play category) | Collected | Shared | Purpose | Notes |
|---|---|---|---|---|
| Device or other IDs (advertising ID) | Yes | Yes | Advertising or marketing | Collected and shared by AdMob for ads and measurement. Resettable by the user in Android settings. |
| Approximate location | Yes (AdMob, derived from IP address) | Yes | Advertising or marketing | This is the ad SDK only. The app's own compass use is on-device and is not collected. |
| App interactions | Yes | Yes | Advertising or marketing | Ad interactions as reported by AdMob. |

Data NOT collected by the developer:
- Compass location (ACCESS_COARSE_LOCATION). Used on-device only for magnetic declination; never stored or sent.
- Microphone audio (RECORD_AUDIO). Used on-device only to estimate sound level; never recorded, stored or sent.
- Tool readings, camera or flashlight state, and any settings (stored only on the device, if at all).
- Contacts, messages, photos, files, and installed apps.
- Personal info, account info, financial info, health info.
- Purchase details (Google Play Billing processes the "Remove ads" purchase; the developer does not receive payment details).

Declare "No" for the developer collecting personal info or location. Declare the ad SDK data above, because it is collected by a third-party SDK integrated in the app. Decision to confirm before submitting: whether the on-device location and audio use should be disclosed under "Location" or "Audio" with the note "Processed on device, not collected." Our reading is that Play's definition of "collected" excludes on-device-only processing, so these are not declared as collected. Document this reasoning in the release notes file.

## 2. Data encrypted in transit

Answer for the data the app transmits off the device: "Yes, all data is encrypted in transit." Confirm that AdMob and the Google consent (UMP) endpoints are called over HTTPS before submitting. If any endpoint is plain HTTP, change the answer.

## 3. Data deletion

- Compass Toolkit stores no user data on the developer's side, so there is nothing for the developer to delete.
- Uninstalling the app removes any data stored on the device.
- Advertising data is handled by Google under its own policies, and users can reset or delete their advertising ID in Android settings.

## 4. Account

- Does the app allow account creation? No.
- Does the app provide a way to request account deletion? Not applicable. No accounts exist.

## 5. Play Console declarations

### Ads declaration

- Does the app contain ads? Yes.
- Ads are shown through Google AdMob: banner ads and an occasional full-screen interstitial.
- Google UMP consent is used where required.

### Target audience and content

- Suggested target age group: 13 and over (general audience).
- Do not designate the app as primarily directed at children. Do not opt into the Designed for Families program.
- Keep AdMob child-directed treatment set to "no" (not child-directed).

### In-app purchases

- Contains in-app purchases: Yes. One-time "Remove ads" purchase through Google Play Billing.

### Permissions declarations

Declared and used:
- INTERNET (ads).
- ACCESS_COARSE_LOCATION (optional; compass magnetic declination, on-device only).
- RECORD_AUDIO (optional; sound meter, requested only when the sound meter tab is opened, on-device only).
- VIBRATE (haptic feedback).
- com.android.vending.BILLING (Remove ads purchase). Not in the approved facts list; confirm it is in the merged manifest because Play Billing adds it.
- Added by libraries in the merged manifest (verify in the release build): com.google.android.gms.permission.AD_ID and ACCESS_ADSERVICES_AD_ID / ATTRIBUTION / TOPICS (AdMob; declare the Advertising ID in Play Console's Ads ID question as used for advertising).

Not used, and must not be declared:
- Camera (the flashlight uses the torch without camera permission), contacts, storage and media permissions.
- ACCESS_FINE_LOCATION, background location, MANAGE_EXTERNAL_STORAGE and QUERY_ALL_PACKAGES.

Check the merged manifest before submission. If any "not used" permission is present, remove it or justify it.

## 6. Permissions rationale (for the Play Console and reviewers)

- Internet: load ads.
- Coarse location (optional): read an approximate position on the device to estimate magnetic declination for the compass. Not stored or sent. The compass works without it, showing magnetic north.
- Record audio (optional): measure the sound level on the device for the sound meter. Requested only when that tab is opened. Audio is never recorded, stored or sent.
- Vibrate: haptic feedback.
- Billing: the one-time "Remove ads" purchase.
- No camera, contacts, storage or fine location permissions.

## 7. Store listing requirements

- Privacy policy URL: the published version of PRIVACY_POLICY.md. Fill in [CONTACT EMAIL] and [DATE] first.
- App access: no login needed; all tools are available without an account.
- Ads: declared (see above).
- Contact details: [CONTACT EMAIL] until the real address is set.
