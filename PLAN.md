# Thor Setup plan

Companion app for the AYN Thor Max (Snapdragon 8 Gen 2, Adreno 740, Android 13, top screen is the primary display). It works next to Argosy 3.6.1. Argosy stays the launcher. This app does the setup Argosy does not finish.

Reviewed before writing code: the uploaded Thor notes, Argosy tag `v3.6.1` (`ApkAssetMatcher`, `DriverFetcherRepository`, `GpuDriverManager`, `CemuDriverInstaller`, `BiosPathRegistry`, `GitHubReleaseClient`, `SeededInstallers`, `ShizukuExecutor`), the Shizuku API README (v13.1.5), Azahar `settings.h` / `GpuDriverHelper.kt`, and the current GitHub release asset names.

## What Argosy already does (do not rebuild)

- GPU driver browser for Mr. Purple, StevenMXZ, K11MCH1, and GameHub 8xx, plus a recommendation map that still says "Mr. Purple T22" for Adreno 711–799.
- Driver install into Eden (`gpu_drivers` zip + `config/config.ini` `[GpuDriver] driver_path`) and Cemu (`customDrivers/<uuid>/` + `settings.xml` `custom_driver_path`).
- BIOS path registry and a distributor for firmware the user already has on the device.
- Emulator download/update manager, libretro core downloads, and Shizuku file access.
- Managed Installers: GitHub repos only, `/releases/latest` unless that row opts into prereleases, `.apk` assets only. One APK is installed as-is. Several APKs are filtered by ABI (`arm64-v8a`, `arm64`, `aarch64`, …) then by `universal` / `all` / `fat` / `multi`. Two or more names containing `chromeos`, `handheld`, `tablet`, `phone`, `tv`, `desktop`, `performance`, `accuracy`, `balanced`, `mainline`, `legacy`, or `experimental` always ask the user. A stored `packageName` that does not match the APK fails with `WRONG_PACKAGE`.
- Seeded installers already cover GameNative, DroidDeck, and Handheld Keyboard. There is no third-party manifest. Paul adds `crazyp83/thor-setup` once under Settings > Managed Installers.

This app still copies a chosen driver into Eden and Cemu, because one action has to cover every emulator. It does not ship another multi-repo browser, a core downloader, or a second BIOS scanner.

## Architecture

- `:logic` is plain Kotlin. It owns release matching, version comparison, the v27.0.0-R3 filter, path maps, ini/xml edits, the catalog, and the BIOS URL rule. JUnit runs here with no device and no Android SDK.
- `:app` is Jetpack Compose. It fetches official URLs, stores RomM/Syncthing settings in encrypted preferences, and uses a Shizuku user service (binder transactions, not the deprecated `Shizuku.newProcess`) to copy files and `pm install`.
- `applicationId` is `com.crazyp83.thorsetup`. `versionCode` starts at 1 and must increase every release. The only release asset is `ThorSetup.apk` (universal; no native libs and no ABI split). That name has none of Argosy's variant words, and a single `.apk` is taken as-is.

## Drivers

Main list: `K11MCH1/AdrenoToolsDrivers` release zips, newest Turnip zip that is not a Gmem, Sysmem, or a8xx variant. Optional cards only: Mr. Purple T30, Mr. Purple T31v2, StevenMXZ `Turnip_v27.0.0-R2.zip` (not OneUI, not Gen8). On Adreno 700–799, hide anything that is StevenMXZ v27.0.0-R3 (`v27.0.0-R3`, `27.0.0_R3`, …). K11's Turnip v26.0.0 R3 is a different file and stays.

Install targets: Eden, Citron NEO, Azahar (zip into the user folder's `gpu_drivers` once that folder is known), Cemu, Dolphin, PPSSPP, Vita3K, Winlator, GameNative, and Ludashi's Winlator package when it is installed. NetherSX2 and WatermelonDS get on-screen steps instead of a guessed path. NetherSX2-Turnip is an optional APK because NetherSX2 has no driver picker.

## Apps

Official hosts only. GitHub releases where the project publishes an APK. Eden from `stable.eden-emu.dev` (`Eden-Android-*-standard.apk`, not chromeos or legacy). Citron NEO from `git.mythrax-rs.org` (`app-mainline-release.apk`). PPSSPP, RetroArch, and ScummVM from their own download hosts. Dolphin, DuckStation, Mupen64Plus FZ, and Steam Link open Play Store pages. Chiaki opens a Play Store search because no original package id could be confirmed. Joey64 and ARMSX2 (Android 13 / sdk 33 APK) are the alternatives next to Mupen and NetherSX2.

Azahar dual-screen values come from Azahar's own enums: Vulkan `graphics_api=2`, `resolution_factor=4`, async shaders on, right-eye render off, vsync off, landscape `layout_option=1` (single screen), `secondary_display_layout=2` (bottom), secondary display enabled. WatermelonDS and Cemu's pad toggles are shown as steps.

## BIOS, keys, Syncthing

No BIOS or key URL is built in. The user types a RetroNAS/RomM base URL and credentials. Those stay in app-private storage. Copies go only to the mapped emulator folders, and only when the file URL's host is the host the user typed. Syncthing-Fork can be installed; the device id and address are typed in the app and are not hard-coded. Pairing stays a Syncthing step.

## Signing and CI

Three workflows: `test` (unit tests only, so they can be re-run alone), `build` (debug APK artifact `ThorSetup-debug.apk`), `release` (manual). The release job writes a keystore file on the runner from GitHub Actions secrets and signs with it. A new key every run would not install over the previous APK, so the secret has to be the keystore itself. No keystore, password, or certificate is committed.

Gradle cache keys hash `gradle/libs.versions.toml`, Gradle scripts, the wrapper properties, and `logic/gradle.lockfile`, with no restore-keys prefix.

If those secrets are missing, the release job stops. This repo's secret list could not be read (GitHub 403), so none were assumed to exist.

## Pitfalls

- Shizuku's README says the ADB uid cannot access `/data/user/0/<package>`. Dolphin, PPSSPP, Vita3K, Winlator, and GameNative extract drivers there. A failed copy is reported and the manual steps stay on screen.
- Android's `unzip` is not guaranteed. The app extracts in its own process and `cp`s with the shell.
- GitHub's unauthenticated API allows 60 requests an hour per IP. The UI fetches one app at a time unless the user asks to check all.
- Azahar's user directory is a document-tree URI. The dual-screen write needs a real folder path.
- Jarngreipr publishes `jarngreipr-4.5.1.apk` and `jarngreipr-4.5.1h.apk`. Only the standard name is used. The same idea picks Azahar vanilla, GameNative without `legacy`, Moonlight `nonRoot`, and Syncthing's `arm64-v8a` APK.
- thedjchi's Shizuku fork conflicts with the official app. It is optional and off to the side.
- Qualcomm v744 / v757 / v777 / v786 are flagged because they are reported to crash ARMSX2/3 on the 740.
