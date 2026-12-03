# Verification report

## Latest parity branch changes (2026-12-03)

- Created branch `feat/boat-crest-parity-audit` to keep parity work separate from `main`.
- Added the 119 activity names extracted from `assets/chrome_iris_activities.json` to the searchable Sports & Activity screen. Each is marked as catalogue/reference data; no unsupported WA37V1 workout command is sent.
- Updated the boAt Crest parity audit and screen checklist with exact APK resource findings.
- Opened tracking issue: https://github.com/scrolltrapsboy-commits/PRISM/issues/1.
- The branch must still pass its own CI build; no claim of successful compilation is made until GitHub Actions reports it.

## CI build (previous verified main-branch run)

| Check | Result |
|---|---|
| Latest fully green APK workflow | [Run 47037434476](https://github.com/scrolltrapsboy-commits/PRISM/actions/runs/47037434476) |
| Verified commit | 4d9f38db38a21db07bd766d246fb73cb9007c5f2 |
| Debug APK artifact | PRISM-Companion-Debug-APK · artifact ID 15686736917 |
| APK size | 17,064,558 bytes |
| APK SHA-256 | b3bb9a91eb5ef0b18e2958f38d741528849ce6f4528eca0ef73fed35d0485deb |
| Kotlin compilation / assembleDebug | **Passed** |
| Unit tests | **Passed** |
| Latest second-by-second face-preview refinement | Included in the latest green build |
| Gradle wrapper JAR | Absent in source; workflow regenerates the official wrapper using Gradle 8.9 |

## Implemented

- 26 HTML design references and design-system Markdown inspected.
- 20 native Jetpack Compose companion screens and six-page watch-side prototype.
- 20 watch-face presets, editable preview, local persistence and photo-to-CA3 face builder.
- Validated CA3 02 8E upload framing, serialized BLE writes and acknowledgement pacing.
- Watch-only BLE discovery filtering; generic Battery, Heart Rate and Device Information service support.
- Per-device capability filtering: unsupported and unknown controls are hidden from the main dashboard.
- Adaptive round / square / rectangular watch identity preview with a manual shape override for unknown models.
- Detection of standard Pulse Oximeter, Health Thermometer, Blood Pressure, Fitness Machine, Running Speed/Cadence, Cycling, Location/Navigation and Weight Scale services; these are surfaced only when the connected watch exposes the service.
- WA37V1 Nordic UART handshake, time sync, clock format, vibration, live HR/steps and notification commands.
- User-authorized Android notification listener with per-app switches.
- Locally persisted real heart-rate samples and clear DEVICE / DEMO / NONE provenance.
- PRISM-only controls gated until a WA37V1 profile and command handshake are verified.

## Hardware limitations still requiring a physical watch

- No physical boAt Ultima Prism has been connected for end-to-end testing in this environment. The protocol is reverse-engineered, not an official boAt SDK.
- Photo-face creation imports or extracts the official WA37V1 CA3 `res/raw/ca3_diy_01.bin` template when the user has compatible boAt Crest installed; bundled CA3 assets are also used when present.
- Firmware/OTA, boot-animation flashing, Wi-Fi configuration and a flashable PRISM OS are not implemented. The watch-side OS pages are a phone prototype only. The SoC flash layout, bootloader, signed image format and recovery method are not established.
- SpO2, sleep and historical step sync are not implemented for WA37V1 because no verified data stream is available. Standard GATT service discovery can identify several additional health services on other watches, but measurement parsing, history graphs and per-brand adapters still require implementation and physical-device validation.
- The BLE GATT connection is held while the app process is alive; no foreground service currently guarantees reconnection after Android kills the process.
- Notification forwarding requires the user to grant Android notification-listener access and keep a verified watch connection active.

## Safety boundary

The app sends only documented non-destructive WA37V1 commands after the Nordic UART handshake. It never sends factory reset, power-off, BLE-disable, MAC/serial rewrite, factory-test, AGPS, firmware-push or Realtek DFU commands.