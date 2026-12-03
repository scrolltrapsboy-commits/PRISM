# PRISM Companion

Native Kotlin + Jetpack Compose companion for the boAt Ultima Prism / KaHa WA37V1 family. The UI follows the supplied **PRISM OS – White Liquid Glass** design system. No WebView is used.

## Current implementation

- **20 native companion screens** plus a six-page PRISM OS watch-side design prototype. The prototype is a phone preview, not firmware installed on the watch.
- **Watch Face Studio:** a curated WA37V1-only catalogue with two original boAt Crest CA3 sports backgrounds (cricket and football) plus five original Liquid Glass designs generated locally. Includes custom-photo creation, brightness/contrast/saturation, zoom and X/Y positioning, glass overlay strength, digit accents and CA3 face creation.
- **Photo and generated face installation:** import the official KaHa `ca3_diy_01.bin` CA3 template once, select one of the five Liquid Glass designs or the imported boAt Crest cricket/football artwork, build the CA3 368×448 face locally, tune image brightness/contrast/saturation and digit accent, then upload face ID 996 through the documented `02 8E` transfer with serialized BLE writes and 2 KB acknowledgements. After the final watch acknowledgement, the app sends the documented `02 8F` command to request activation. PRISM automatically imports both CA3 templates and the original cricket/football CA3 backgrounds from the installed official boAt Crest APK when available, validates them, and stores them privately in app storage. No manual extraction or template import is required. The official boAt Crest app must be installed and must contain the WA37V1 CA3 resource.
- **Weather:** city-based current conditions using Open-Meteo geocoding and forecast endpoints; no location permission or API key is required.\n- **Live sports:** cricket series discovery and scoreboards plus English Premier League football scores from public ESPN feeds. Only provider-returned matches are shown; coverage varies by provider availability.\n- **Boot Animation Studio:** 8 local animation styles, text/font/size/spacing/alignment/speed/theme controls, preview and local presets. Applying boot animations to the watch is intentionally disabled.
- **Appearance Studio:** White Liquid Glass / Obsidian theme, app-wide transparency and saved presets. Main activity requests a 60 Hz display refresh rate and uses hardware-accelerated rendering; actual FPS depends on the phone, refresh policy and workload.
- **Bluetooth:** generic BLE scanning, battery, standard Heart Rate Service and Device Information Service; WA37V1-specific commands unlock only after the Nordic UART handshake is acknowledged.
- **Verified WA37V1 controls:** time sync, 24-hour clock, vibration, live heart-rate stream, live steps stream, test notification and user-authorized notification forwarding.
- **Health:** live readings with provenance and locally stored one-minute heart-rate samples (up to 24 hours). Demo values are clearly labelled and never mixed with device data.
- **Notifications:** Android notification-listener access is opt-in. Per-app switches cover WhatsApp, Instagram, Messenger, Telegram, Facebook, Snapchat, X, LinkedIn, Gmail, Calendar, SMS, phone calls and other apps. Notifications use the documented WA37V1 app-type IDs and are sent only after the command handshake; message text stays on the phone/Bluetooth link and is not uploaded to a server.
- **Bluetooth calling setup:** the Notifications Centre links to Android Bluetooth settings and explains the separate Classic Bluetooth Calls/Hands-Free profile. Call audio is not carried over BLE; actual calling requires working watch speaker/microphone hardware and HFP firmware.
- **In-app updates:** Profile & Settings checks GitHub Releases, downloads the `PRISM-Companion.apk` asset, validates the APK package identity and opens Android's package installer. Updates require the same persistent signing certificate. See [IN_APP_UPDATES.md](docs/IN_APP_UPDATES.md) for the one-time signing setup.
- **PRISM-only screens:** Boot Studio, watch settings, firmware page and watch-side prototype are hidden until a WA37V1 profile and command handshake are verified. Generic BLE watches retain generic functions.

## Build the APK

Open [GitHub Actions](https://github.com/scrolltrapsboy-commits/PRISM/actions) → **Android APK Build** → latest green run → download **PRISM-Companion-Debug-APK** → extract `app-debug.apk`.

JDK 17 and Android SDK 35 are used by CI. The workflow regenerates the missing Gradle wrapper JAR with Gradle 8.9 when needed.

## Local build

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Architecture

| Package | Role |
|---|---|
| `designsystem` | White Liquid Glass tokens, typography, motion, components |
| `navigation` | 21 routes and adaptive PRISM-only dock entry |
| `bluetooth` | BLE scan/GATT, queue, reconnect, standard GATT, Nordic UART, safe WA37V1 commands and CA3 transfer |
| `capabilities` | Feature visibility derived from observed services and handshake |
| `notifications` | User-authorized Android notification listener |
| `storage` | DataStore preferences, designs, event logs and heart-rate history |
| `prismos` | Watch-face/boot previews and CA3 image-to-face builder |
| `ui` | Companion screens and guarded watch UI prototype |
| `core` | Telemetry value provenance: DEVICE / DEMO / NONE |

## Hardware protocol and safety

The WA37V1 Nordic UART implementation follows the public reverse-engineering notes in [udaysinh-git/boat-watch](https://github.com/udaysinh-git/boat-watch). It implements only documented non-destructive commands and validates CA3 files before transfer.

**Never sent:** factory reset, power-off, BLE-disable, MAC/serial rewrite, factory-test, AGPS, firmware-push, or Realtek DFU commands. The app never writes to Realtek OTA services.

**Not implemented / not verified:**
- PRISM OS firmware or a flashable watch OS image. The six watch-side designs are a phone prototype only.
- Firmware updates, boot-animation flashing, Wi-Fi/OS configuration or recovery. The exact flash layout, signed image and safe recovery path are not established.
- SpO2, sleep and historical step sync. No verified WA37V1 data stream for these is implemented; missing data is never fabricated.
- Background BLE persistence after Android kills the app process. The current GATT session lives while the app process is alive.
- Physical-watch validation of generated/photo face transfer, automatic face activation and expanded notification delivery. The BLE protocol is reverse-engineered, not an official boAt SDK.
- Bluetooth calling is not implemented as an audio bridge in this app. For WA37V1, pair the separate Classic Bluetooth Hands-Free/Calls profile in Android settings; the watch firmware must expose that profile. VoIP call audio/control also depends on the Android dialer/VoIP app and OEM Telecom implementation.

## boAt Crest feature parity

See [BOAT_CREST_FEATURE_PARITY.md](docs/BOAT_CREST_FEATURE_PARITY.md) for the source-APK resource audit, current PRISM implementation status, and exact remaining WA37V1 protocol requirements.

## Universal watch platform

The universal capability-driven dashboard, watch-only discovery, adaptive watch geometry, charting, adapter tiers, compatibility limits and release criteria are specified in [docs/UNIVERSAL_WATCH_PLATFORM_SPEC.md](docs/UNIVERSAL_WATCH_PLATFORM_SPEC.md). Current code includes conservative watch-candidate filtering, per-device dashboard capability filtering, and a model-hint-based watch-shape preview. Full brand-specific integrations and physical-device validation remain separate work; a BLE scan result does not mean every brand feature is supported.

## References and verification

The original 26 HTML design references and design-system Markdown remain under `design-reference/`. Screen mapping is in `docs/IMPLEMENTATION_CHECKLIST.md`; live CI results and remaining hardware checks are in `docs/VERIFICATION_REPORT.md`.
