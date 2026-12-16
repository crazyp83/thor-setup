# Thor Setup

Setup app for the AYN Thor Max. It sits beside [Argosy](https://github.com/rommapp/argosy-launcher) and installs the pieces Argosy does not: Turnip drivers into every emulator that can take one, official emulator and companion APKs, and BIOS or keys copied only from a RetroNAS or RomM address you type in.

Package: `com.crazyp83.thorsetup`. License: MIT, (c) 2026 Paul Doyle.

The plan, including what Argosy already covers, is in [PLAN.md](PLAN.md). The app keeps an on-screen list of anything that still has to be checked on the device.

## Argosy Managed Installers

Argosy 3.6.1 installs a GitHub release when it contains exactly one `.apk`. This repo's release asset is `ThorSetup.apk`. In Argosy, open Settings > Managed Installers and add `crazyp83/thor-setup`. Leave prereleases off. `versionCode` has to increase for each release or Android will refuse the update.

## Signing secrets

Updates only replace the installed app when they are signed with the same key. The keystore is not in git. The Release workflow builds it on the runner from these GitHub Actions secrets:

- `THORSETUP_KEYSTORE_BASE64` — base64 of the release keystore file
- `THORSETUP_KEYSTORE_PASSWORD` — store password
- `THORSETUP_KEY_ALIAS` — key alias
- `THORSETUP_KEY_PASSWORD` — key password

Create the keystore on your own machine and add the secrets before the first signed release:

```bash
keytool -genkeypair -v \
  -keystore thorsetup-release.jks \
  -alias thorsetup \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Thor Setup, O=crazyp83"
base64 -w0 thorsetup-release.jks
```

Keep `thorsetup-release.jks` somewhere safe and out of this repository. The Release workflow stops if any of the four secrets is missing. It publishes a GitHub release only when you run it by hand and turn on `publish_release`.

The Build workflow uploads `ThorSetup-debug.apk`. That debug build is signed with the debug key, so it will not update over a later release build.

## Develop

Unit tests do not need an Android SDK:

```bash
./gradlew :logic:test
```

A debug APK does:

```bash
./gradlew :app:assembleDebug
```

`logic/gradle.lockfile` locks that module's dependencies. CI caches Gradle only when the version catalog, Gradle scripts, wrapper, and that lockfile are unchanged, and it does not restore an older cache.
