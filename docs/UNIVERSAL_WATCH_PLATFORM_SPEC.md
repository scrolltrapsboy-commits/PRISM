# PRISM Universal Watch Platform — Product and Engineering Specification

## Product rule
PRISM is a watch-first universal companion. The connected wearable is the source of truth for the dashboard. Never show a feature merely because it exists in the app: show it only when the connected watch advertises a compatible standard service, a validated brand adapter, or an explicitly authorized provider integration.

## Connection and discovery
- Scan BLE peripherals and classify them as wearable candidates using advertised services, manufacturer data, device information, known model identifiers, and user confirmation.
- Do not classify every BLE peripheral as a watch. Hide phones, computers, audio devices, TVs, and unknown peripherals from the default watch list. Offer a separate diagnostic view only if needed.
- Show watch name, detected brand/model (or Unknown smartwatch), RSSI, connection state, battery when available, and connection method.
- Support manual selection for watches that do not advertise enough metadata. A user-confirmed unknown wearable remains labelled unknown until the protocol is identified.
- Reconnect safely, serialize GATT operations, respect Android BLE permissions, and provide clear pairing/permission instructions.
- Do not claim global compatibility: Bluetooth discovery is broad, but pairing and proprietary feature access are vendor-dependent.

## Capability-driven dashboard
After connection, build the dashboard from a WatchCapabilities snapshot. Each capability has a stable identifier; availability state (SUPPORTED, PERMISSION_REQUIRED, UNSUPPORTED, UNKNOWN, or TEMPORARILY_UNAVAILABLE); data source and protocol adapter; units, update cadence, last-updated timestamp; and supported actions.
Only SUPPORTED capabilities appear as normal feature cards. PERMISSION_REQUIRED appears as a permission prompt. UNKNOWN, UNSUPPORTED, and TEMPORARILY_UNAVAILABLE must not appear as functional controls. An optional Device capabilities diagnostics page may explain unavailable features without pretending they work.

Feature registry should cover, when genuinely exposed by the device:
- heart rate and heart-rate history; steps, distance, calories and activity goals; SpO2; sleep stages and sleep history; stress, HRV, skin temperature and respiratory rate;
- workouts, workout controls and workout history; GPS/location tracks; battery and charging;
- notifications, calls and contacts; music/media controls; alarms, timers, stopwatch and reminders; weather;
- watch-face listing, preview, customization and installation; time/date synchronization; device information and firmware metadata.
Do not infer support for SpO2, sleep, GPS, calls, or watch-face installation from a marketing name alone. Require a verified data interface or a vendor-authorized API. Missing values must remain missing; no demo values in live device views.

## Adaptive watch appearance
Create a WatchGeometry model with shape (ROUND, SQUARE, RECTANGULAR, CUSTOM, UNKNOWN), physical/display dimensions, pixel density when known, and corner radius/aspect ratio. Derive geometry from validated model metadata or user selection; do not guess solely from a product name.
- ROUND: circular watch silhouette and circular screen mask.
- SQUARE: square body/screen preview.
- RECTANGULAR: rectangular preview with the detected aspect ratio.
- CUSTOM/UNKNOWN: neutral adaptive preview with a manual shape selector.
- Keep the connected brand/model label centred in the watch preview, with a restrained device bezel and realistic screen proportions.
- Render charts and tiles responsively within the watch-specific preview and within the phone dashboard.

## Graphs and history
- Use real timestamped samples from the watch/provider, with explicit source and units.
- Show trends for each supported metric: day/week/month ranges where data exists, summary statistics, latest value, min/max/average, and gaps where no samples were received.
- Persist samples locally with retention limits and efficient paging/aggregation.
- Never connect missing periods with fabricated data. Label the source (watch, vendor health API, or phone sensor) and last sync time.
- Avoid polling when the watch cannot provide that metric; use notifications/indications or vendor-supported sync mechanisms where available.

## Adapter architecture
Define a common WatchAdapter contract: identify(device, advertisement, gattServices), connect(device), discoverCapabilities(), read(metric), subscribe(metric, listener), perform(action, arguments), and disconnect().
Implement adapters in tiers:
1. Standard Bluetooth SIG GATT services (Battery Service, Heart Rate Service, Device Information, and other applicable standard services).
2. Validated brand/model protocol adapters, each with protocol versioning, tests, and hardware validation.
3. Official vendor SDKs / health platforms / companion integrations, subject to permissions, device support, account requirements, and platform availability.
An adapter must not expose a capability until it has a validated read/subscribe/action path. Keep existing WA37V1 / Nordic UART adapter intact and isolated. Do not send undocumented commands, firmware updates, DFU, factory reset, power, MAC rewrite, or other destructive commands.

## Brand compatibility reality
- Wear OS and Samsung Galaxy Watch models may require Wear OS / Health Services / Health Connect or vendor-approved integrations; generic BLE alone does not provide all health metrics or watch control.
- Apple Watch pairing, health data, and watch-face control are restricted by Apple's platform and ecosystem. Do not promise full direct Android pairing or full Apple Watch feature access from a generic BLE app.
- Garmin, Fitbit, Huawei, Xiaomi, Amazfit, boAt, Noise, OnePlus, Realme, and other brands require model- and API-specific validation. Brand logos or a successful BLE connection do not prove feature compatibility.
- Publish a compatibility matrix with model, Android version, adapter version, verified capabilities, test date, and known limitations.

## UX acceptance criteria
1. Nearby watch list excludes known phone/computer/audio peripherals by default.
2. Selecting a watch connects within a bounded timeout and shows a clear error/retry state when it fails.
3. Dashboard contains only capabilities verified for that exact connected device and current permission state.
4. Switching watches rebuilds the dashboard and clears stale values/subscriptions from the previous watch.
5. Every live value displays source, unit, and freshness; stale data is visibly marked.
6. Graphs use persisted real samples and show honest empty states when history is unavailable.
7. Watch preview shape matches validated geometry or user-selected geometry.
8. Unknown watches get only generic services that are actually discovered; no brand-specific controls are guessed.
9. No demo data is mixed into a connected-device dashboard.
10. Unit tests cover capability filtering, device switching, geometry, stale samples, and adapter routing; hardware tests cover every advertised model/feature.

## Release gate
A universal label is a compatibility goal, not a claim that every watch already works. A brand/model may be marked supported only after its advertised capabilities have passed tests on physical hardware. Build and publish a compatibility report with the APK.