# In-app PRISM updates

The Profile & Settings screen checks the public GitHub Releases endpoint for a newer release containing the asset named `PRISM-Companion.apk`. The app downloads the asset to its private cache, checks that it is a valid APK for package `com.prism.companion`, then opens Android's package installer. Android still requires the user to confirm installation.

## One-time release signing setup

Android only permits an in-place update when the new APK is signed with the same certificate as the installed APK. CI debug keystores are ephemeral, so debug APKs are not suitable for the update channel. Create one private release keystore and keep it safe. Never commit it to Git.

On Windows, run this once from a private folder:

```powershell
keytool -genkeypair -v -keystore prism-release.jks -alias prism-release -keyalg RSA -keysize 2048 -validity 10000
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD/prism-release.jks")) | Set-Clipboard
```

In GitHub, open **Settings → Secrets and variables → Actions → New repository secret** and add:

- `PRISM_RELEASE_KEYSTORE_BASE64` — the Base64 text copied above
- `PRISM_RELEASE_STORE_PASSWORD` — the keystore password
- `PRISM_RELEASE_KEY_ALIAS` — `prism-release`
- `PRISM_RELEASE_KEY_PASSWORD` — the key password

Keep a secure offline backup of the keystore and passwords. If they are lost, future in-place updates signed with a replacement key will not install over the existing release.

## Publish an update

After the one-time signing setup, create and push a version tag such as `v1.0.1`. The **PRISM Signed Release** workflow builds a signed APK with an increasing version code and publishes it as `PRISM-Companion.apk`. Users can then open **Profile & Settings → PRISM app updates → Check for updates**.

The first signed release cannot update an already installed CI debug APK because its signing certificate differs. Uninstall the debug build once, install the first signed release APK, and subsequent signed releases can be installed in place. Uninstalling clears local app data; export or keep a copy of any important customizations first.
