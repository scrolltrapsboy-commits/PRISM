# boAt Crest / Ultima Prism feature parity audit

Target: boAt Ultima Prism, KaHa WA37V1, BLE name observed as `PRISM_8E23`.

This audit separates three different things:
1. Features documented by boAt for Ultima Prism.
2. Features that PRISM currently implements in its Android app.
3. Features that still require a verified WA37V1 watch command, Classic Bluetooth HFP behaviour, or authenticated vendor service.

A screen is not considered complete just because a button is visible. A watch operation is complete only after the correct command and response have been verified against the physical WA37V1.

## Source APK inspection

The supplied `boAtCrest.apk` was inspected locally. Confirmed relevant resources include:

- `res/raw/ca3_diy_01.bin` and `res/raw/ca3_diy_02.bin`: CA3 custom-face templates.
- `assets/cricket_bg_ca3.bmp` and `assets/football_ca3.bmp`: WA37V1-sized cricket and football face artwork.
- `res/raw/config.json`: a mixed-device face configuration list. It includes several different screen sizes/projects, so it must not be treated as a WA37V1 protocol definition.
- `assets/chrome_iris_activities.json`: 119 activity-name/session-type entries for a Chrome Iris device family. This is a multi-device reference catalogue, not evidence that WA37V1 supports these activities or session commands.
- `res/raw/gym_workout_type.json`: 20 strength-exercise entries (shoulder/chest/back/biceps/triceps); it is not the complete 700+ sports-mode catalogue.
- `assets/ActionIntents.json`: manufacturer-specific Android autostart and power-management intent hints. They are not safe, universal background-service APIs.
- APK strings show multiple unrelated device protocol families and API handlers. The presence of a command name in the APK does not prove that the command applies to WA37V1.

No third-party account credentials, tokens, signing keys, or private user data are copied into PRISM.

## Feature status

| boAt Crest / Ultima Prism feature | PRISM status | Remaining requirement |
|---|---|---|
| Custom photo watch face | CA3 photo editor with crop/zoom/position, brightness, contrast, saturation, glass finish and digit tint | Physical transfer validation and persistence validation |
| CA3 templates and cricket/football face artwork | Imported from supplied Crest resources | Confirm activation on physical watch |
| PRISM Cloud Faces recipe gallery | Implemented in-app | It is PRISM's gallery, not Crest's authenticated private catalogue |
| Watch-face time/date/steps/heart-rate/battery fields | Uses the fixed WA37V1 CA3 template layout | Verify which telemetry fields are rendered by the firmware; positions cannot be edited in this template |
| Heart-rate live reading | Implemented from observed standard HR service / WA37V1 stream | Physical measurement workflow validation |
| Live steps | Implemented through observed WA37V1 stream | Validate values and long-session reliability |
| Battery and device information | Implemented through standard GATT | Additional proprietary fields remain unknown |
| Music play/pause/previous/next | Phone-side controls added in PRISM | Watch-originated music key events still need verified decoding |
| Music volume up/down | Phone-side controls added in PRISM | Watch-originated volume key events still need verified decoding |
| Phone dialer and selected contact | PRISM Phone & Calling screen added | Does not program the watch dial pad |
| Classic Bluetooth calling setup | Pairing guidance added | HFP connection, call audio, contact sharing and watch buttons need physical verification |
| Call notifications | Existing notification bridge | Validate with Android dialer and HFP connection |
| App notifications | Existing user-authorized notification listener | Per-app delivery validation |
| Weather | City weather lookup in PRISM | Automatic location/weather push protocol to watch remains unverified |
| Live cricket / football scores | Public-feed score cards in PRISM | Native watch score page/push protocol remains unverified |
| Activity mode catalogue | 119 boAt Crest activity names shown in PRISM on the parity branch | The catalogue belongs to another device family; WA37V1 start/stop commands and workout history remain unverified |
| Workout history and activity records | Not implemented for real watch data | WA37V1 workout-history transfer protocol |
| SpO2 | Not implemented | Verified WA37V1 measurement/data protocol |
| Sleep stages / sleep score | Not implemented | Verified sleep-history protocol |
| Stress / energy score | Not implemented | Verified sensor/data protocol |
| Breathing exercises | Not implemented as a watch command | Verified breathing control protocol |
| Alarm and reminders | Not implemented as watch settings | Verified read/write protocol |
| Stopwatch and timer | Not implemented as watch controls | Verified control protocol |
| Camera remote | Not implemented as watch control | Verified camera key event protocol |
| Find my phone | Not implemented as watch control | Verified watch trigger protocol |
| QR tray | Not implemented | Verified image/QR transfer and storage protocol |
| Female wellness | Not implemented | User-consented private data model and verified reminder protocol |
| Firmware OTA | Intentionally disabled | Exact signed firmware, model match, safe recovery and official update protocol |
| Watch brightness / AOD / raise-to-wake | Local preview/preferences only where labelled | Verified settings protocol |
| Manual sync | Basic BLE battery/device refresh | Verified workout, sleep, SpO2 and other history transfer protocols |

## Implemented in the current PRISM branch

- Phone & Calling screen: opens Android's dialer, lets the user choose a phone contact, opens call history, and guides pairing the watch's separate Classic Bluetooth HFP connection.
- Phone music panel: active media-session title/artist, previous, play/pause, next, volume up and volume down.
- Sports & Activity: displays the 119 activity names extracted from `assets/chrome_iris_activities.json`, with search. Every entry remains labelled as catalogue/reference data; no workout command is sent.
- Watch Face Studio: expanded to 16 selectable CA3 designs (2 boAt Crest sports backgrounds plus 14 original locally generated themes), 16 background palettes, 10 supported digit accents, photo crop/zoom/position, brightness, contrast, saturation and glass-finish adjustment. Preview and generated photo artwork use the same customization settings.
- Existing PRISM cloud recipe gallery, weather, live sports feeds, notifications, BLE connection, battery, heart rate, steps and diagnostics remain in place.

## Watch-face customization boundary

The APK includes many watch-family-specific face engines and resources. The PRISM studio uses the validated 368×448 WA37V1 CA3 template and the two model-matched CA3 sports backgrounds. Its fixed CA3 layout supplies the clock/date/data glyph positions. PRISM can safely customize the encoded background artwork, crop, image adjustments, glass finish and supported digit tint. It cannot truthfully claim arbitrary widget repositioning, changing the firmware clock layout, video faces, or importing another watch model's binary dial format into WA37V1.

The official Crest cloud watch-face catalogue remains account-bound in boAt Crest; PRISM does not reuse private account tokens or claim access to that authenticated catalogue.

## Why some Crest functions cannot be copied directly

The boAt Crest APK supports many watch families and multiple protocol stacks. A string or class in that APK may belong to another model. Sending an unverified command to the WA37V1 can cause a failed transfer or device malfunction. PRISM therefore does not guess commands for calls, SpO2, sleep, alarms, camera, QR, reminders or firmware updates.

The official Ultima Prism guide documents the features and separate Bluetooth calling pairing flow. The APK's 119-item `chrome_iris_activities.json` and 20-item `gym_workout_type.json` are resource data for different contexts and do not provide the WA37V1's command mapping or complete 700+ activity catalogue.

## References

- boAt Ultima Prism support guide: https://support.boat-lifestyle.com/articles/wearables/watch-ultima-prism/65a661b694970840016313e3
- Ultima Prism user manual: https://old-warranty-s3.boat-lifestyle.com/shopify/manual/sp_666041622668e6c3c7a6fb.pdf
- boAt Crest Play listing: https://play.google.com/store/apps/details?id=com.coveiot.android.boat

## Release signing

In-app updates require a persistent release keystore. The repository owner must configure the four `PRISM_RELEASE_*` GitHub Actions secrets and publish a `v*` tag. This cannot be completed by changing Android UI code or by extracting the Crest APK.
