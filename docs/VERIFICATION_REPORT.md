# Verification report

## CI build

| Check | Result |
|---|---|
| Latest fully green APK workflow | [Run 47035390247](https://github.com/scrolltrapsboy-commits/PRISM/actions/runs/47035390247) |
| Verified commit | 3f916a276ee1af42837c2f4f6bef155eb78c31c2 |
| Debug APK artifact | PRISM-Companion-Debug-APK · artifact ID 15685382868 |
| APK size | 17,048,174 bytes |\n| APK SHA-256 | 9b04f699c6af2b21152793af6b1554a348281a21c4b91c9284a0c2d55ae1f173 |
| Kotlin compilation / assembleDebug | **Passed** |
| Unit tests | **Passed** |
| Latest second-by-second face-preview refinement | Included in the latest green build |
| Gradle wrapper JAR | Absent in source; workflow regenerates the official wrapper using Gradle 8.9 |

## Implemented

- 26 HTML design references and design-system Markdown inspected.
- 20 native Jetpack Compose companion screens and six-page watch-side prototype.
- 20 watch-face presets, editable preview, local persistence and photo-to-CA3 face builder.
- Validated CA3 02 8E upload framing, serialized BLE writes and acknowledgement pacing.
- Generic BLE battery / heart-rate / device-info support.
- WA37V1 Nordic UART handshake, time sync, clock format, vibration, live HR/steps and notification commands.
- User-authorized Android notification listener with per-app switches.
- Locally persisted real heart-rate samples and clear DEVICE / DEMO / NONE provenance.
- PRISM-only controls gated until a WA37V1 profile and command handshake are verified.

## Hardware limitations still requiring a physical watch

- No physical boAt Ultima Prism has been connected for end-to-end testing in this environment. The protocol is reverse-engineered, not an official boAt SDK.
- Photo-face creation requires the user to import res/raw/ca3_diy_01.bin from their own boAt Crest APK. The proprietary template is not bundled.
- Firmware/OTA, boot-animation flashing, Wi-Fi configuration and a flashable PRISM OS are not implemented. The watch-side OS pages are a phone prototype only. The SoC flash layout, bootloader, signed image format and recovery method are not established.
- SpO2, sleep and historical step sync are not implemented because no verified WA37V1 data stream for them is available in this app.
- The BLE GATT connection is held while the app process is alive; no foreground service currently guarantees reconnection after Android kills the process.
- Notification forwarding requires the user to grant Android notification-listener access and keep a verified watch connection active.

## Safety boundary

The app sends only documented non-destructive WA37V1 commands after the Nordic UART handshake. It never sends factory reset, power-off, BLE-disable, MAC/serial rewrite, factory-test, AGPS, firmware-push or Realtek DFU commands.