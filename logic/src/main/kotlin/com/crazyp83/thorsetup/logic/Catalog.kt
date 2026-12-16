package com.crazyp83.thorsetup.logic

enum class AppGroup { EMULATOR, COMPANION, UTILITY, OPTIONAL }

sealed class AppSource {
    data class GitHub(val owner: String, val repo: String, val rule: AssetRule = AssetRule()) : AppSource()
    data class Direct(val pageUrl: String, val apkUrl: String) : AppSource()
    data class PlayStore(val packageName: String) : AppSource()
    data class PlaySearch(val url: String) : AppSource()
    data class Website(val url: String) : AppSource()
    data class Eden(val rule: AssetRule) : AppSource()
    data class Forgejo(val releasesUrl: String, val rule: AssetRule) : AppSource()
}

data class AppEntry(
    val id: String,
    val name: String,
    val packageName: String?,
    val group: AppGroup,
    val summary: String,
    val source: AppSource,
    val dualScreen: String? = null,
    val optional: Boolean = false,
)

object Catalog {
    val vanilla = AssetRule(include = Regex("""(?i)vanilla"""), exclude = Regex("""(?i)googleplay|\.aab$"""))
    val jarngreipr = AssetRule(include = Regex("""(?i)^jarngreipr-[\d.]+\.apk$"""))
    val esdeCompanion = AssetRule(include = Regex("""(?i)^ES-DE-Companion-v[\d.]+\.apk$"""))
    val citron = AssetRule(include = Regex("""(?i)^app-mainline-release\.apk$"""))
    val edenStandard = AssetRule(
        include = Regex("""(?i)^Eden-Android-.*-standard\.apk$"""),
        exclude = Regex("""(?i)chromeos|legacy"""),
    )
    val armsx2Android13 = AssetRule(include = Regex("""(?i)a13-armv8\.2-sdk33\.apk$"""))
    val gamenative = AssetRule(
        include = Regex("""(?i)^gamenative-v[\d.]+\.apk$"""),
        exclude = Regex("""(?i)legacy"""),
    )
    val moonlight = AssetRule(include = Regex("""(?i)nonRoot"""), exclude = Regex("""(?i)app-root-"""))
    val nethersx2Turnip = AssetRule(
        include = Regex("""(?i)^NetherSX2-v.*-Turnip-.*\.apk$"""),
        exclude = Regex("""(?i)Classic"""),
    )
    val pixelGuide = AssetRule(include = Regex("""(?i)universal"""))

    val apps: List<AppEntry> = listOf(
        AppEntry(
            "watermelonds", "WatermelonDS", "me.magnum.melondualds", AppGroup.EMULATOR,
            "Dual-screen melonDS fork. Use the GitHub build.",
            AppSource.GitHub("SapphireRhodonite", "WatermelonDS"),
            dualScreen = "Settings > Video > Renderer OpenGL, Internal Resolution 4x, Dual Screen Presets > Internal: Top, External: Bottom. Input > Soft Input Behavior > Always Invisible. Keep DS aspect ratio and integer scale are optional.",
        ),
        AppEntry(
            "azahar", "Azahar", "org.azahar_emu.azahar", AppGroup.EMULATOR,
            "3DS. The vanilla APK, not the Play build.",
            AppSource.GitHub("azahar-emu", "azahar", vanilla),
            dualScreen = "Graphics API Vulkan, async shader compilation on, internal resolution 4x, disable right-eye render, landscape layout single screen, secondary display bottom screen, V-Sync off. This app can write those keys once the user folder is set.",
        ),
        AppEntry(
            "cemu", "Cemu dual-screen", "info.cemu.cemu", AppGroup.EMULATOR,
            "SapphireRhodonite's Wii U build.",
            AppSource.GitHub("SapphireRhodonite", "Cemu"),
            dualScreen = "Controller 1 = Wii U GamePad, then Setup all inputs. In a game, swipe from the left and enable Show Pad and External Pad Screen.",
        ),
        AppEntry(
            "dolphin", "Dolphin", "org.dolphinemu.dolphinemu", AppGroup.EMULATOR,
            "Official GameCube and Wii app on the Play Store.",
            AppSource.PlayStore("org.dolphinemu.dolphinemu"),
        ),
        AppEntry(
            "nethersx2", "NetherSX2", "xyz.aethersx2.android", AppGroup.EMULATOR,
            "PS2 patch build. No custom driver picker.",
            AppSource.GitHub("Trixarian", "NetherSX2-patch"),
        ),
        AppEntry(
            "armsx2", "ARMSX2", "com.armsx2", AppGroup.EMULATOR,
            "PS2 alternative. Android 13 / sdk 33 APK. The package id is not confirmed from the APK.",
            AppSource.GitHub("ARMSX2", "ARMSX2", armsx2Android13),
            optional = true,
        ),
        AppEntry(
            "ppsspp", "PPSSPP", "org.ppsspp.ppsspp", AppGroup.EMULATOR,
            "Official site APK. GitHub releases do not ship an APK.",
            AppSource.Direct(OfficialPages.PPSSPP_PAGE, OfficialPages.PPSSPP_APK),
        ),
        AppEntry(
            "vita3k", "Vita3K", "org.vita3k.emulator", AppGroup.EMULATOR,
            "Android builds from the Vita3K build repository.",
            AppSource.GitHub("Vita3K", "Vita3K-builds"),
        ),
        AppEntry(
            "eden", "Eden", "dev.eden.eden_emulator", AppGroup.EMULATOR,
            "Switch. Standard Android APK from the Eden release feed, not chromeos or legacy.",
            AppSource.Eden(edenStandard),
        ),
        AppEntry(
            "citron", "Citron NEO", "org.citron.citron_emu", AppGroup.EMULATOR,
            "Citron continuation. app-mainline-release.apk from the Forgejo releases.",
            AppSource.Forgejo(OfficialPages.CITRON_RELEASES, citron),
        ),
        AppEntry(
            "winlator", "Winlator", "com.winlator", AppGroup.EMULATOR,
            "Official Winlator. Select a GPU driver per container after it is copied.",
            AppSource.GitHub("brunodev85", "winlator"),
        ),
        AppEntry(
            "gamenative", "GameNative", "app.gamenative", AppGroup.EMULATOR,
            "Argosy already offers this installer. The plain APK, not the legacy-xr build.",
            AppSource.GitHub("utkarshdalal", "GameNative", gamenative),
        ),
        AppEntry(
            "retroarch", "RetroArch", "com.retroarch.aarch64", AppGroup.EMULATOR,
            "64-bit stable build from the libretro buildbot, not the Play Store build.",
            AppSource.Direct(OfficialPages.RETROARCH_PAGE, OfficialPages.RETROARCH_APK),
        ),
        AppEntry(
            "flycast", "Flycast", "com.flycast.emulator", AppGroup.EMULATOR,
            "Dreamcast, Naomi, and Atomiswave.",
            AppSource.GitHub("flyinghead", "flycast"),
        ),
        AppEntry(
            "scummvm", "ScummVM", "org.scummvm.scummvm", AppGroup.EMULATOR,
            "Official Android arm64 APK.",
            AppSource.Direct(OfficialPages.SCUMMVM_PAGE, OfficialPages.SCUMMVM_APK),
        ),
        AppEntry(
            "duckstation", "DuckStation", "com.github.stenzek.duckstation", AppGroup.EMULATOR,
            "Official Play Store app.",
            AppSource.PlayStore("com.github.stenzek.duckstation"),
        ),
        AppEntry(
            "mupen", "Mupen64Plus FZ", "org.mupen64plusae.v3.fzurita", AppGroup.EMULATOR,
            "Play Store build. Joey64 is the optional alternative.",
            AppSource.PlayStore("org.mupen64plusae.v3.fzurita"),
        ),
        AppEntry(
            "joey64", "Joey64", "com.joeysretro.joey64", AppGroup.EMULATOR,
            "N64 alternative when you do not need hardcore RetroAchievements.",
            AppSource.GitHub("JoeysRetroHandhelds", "Joey64"),
            optional = true,
        ),
        AppEntry(
            "mjolnir", "Mjolnir", "xyz.blacksheep.mjolnir", AppGroup.COMPANION,
            "Home-button router. Advanced mode needs notification access and accessibility.",
            AppSource.GitHub("blacksheepmvp", "mjolnir"),
        ),
        AppEntry(
            "jarngreipr", "Jarngreipr", "jr.brian.home", AppGroup.COMPANION,
            "Bottom-screen launcher. The standard APK, not the h variant.",
            AppSource.GitHub("BrianJr03", "Jarngreipr", jarngreipr),
        ),
        AppEntry(
            "esde-companion", "ES-DE Companion", "com.esde.companion", AppGroup.COMPANION,
            "Bottom-screen artwork. Needs ES-DE. Standard APK, not an h variant.",
            AppSource.GitHub("RobZombie9043", "es-de-companion", esdeCompanion),
        ),
        AppEntry(
            "thorkbm", "ThorKBM", "jr.brian.thorkbm", AppGroup.COMPANION,
            "Bottom-screen keyboard and trackpad. Shizuku is recommended.",
            AppSource.GitHub("BrianJr03", "Thor-Ergo-Android"),
            optional = true,
        ),
        AppEntry(
            "shizuku", "Shizuku", "moe.shizuku.privileged.api", AppGroup.UTILITY,
            "Lets this app copy drivers, BIOS, and APKs as the shell user. Start it from wireless debugging after every reboot.",
            AppSource.GitHub("RikkaApps", "Shizuku"),
        ),
        AppEntry(
            "syncthing", "Syncthing-Fork", "com.github.catfriend1.syncthingfork", AppGroup.UTILITY,
            "Syncs save folders to the RetroNAS device id you enter. The arm64 APK is preferred.",
            AppSource.GitHub("researchxxl", "syncthing-android"),
        ),
        AppEntry(
            "moonlight", "Moonlight", "com.limelight", AppGroup.UTILITY,
            "GameStream client. The non-root APK.",
            AppSource.GitHub("moonlight-stream", "moonlight-android", moonlight),
        ),
        AppEntry(
            "steamlink", "Steam Link", "com.valvesoftware.steamlink", AppGroup.UTILITY,
            "Official Play Store app.",
            AppSource.PlayStore("com.valvesoftware.steamlink"),
        ),
        AppEntry(
            "chiaki", "Chiaki", null, AppGroup.UTILITY,
            "Original Play Store remote play. chiaki-ng has no Android build. The package id was not confirmed, so this opens a Play Store search.",
            AppSource.PlaySearch(OfficialPages.CHIAKI_SEARCH),
        ),
        AppEntry(
            "esde", "ES-DE", null, AppGroup.UTILITY,
            "Paid frontend. Install it from the official site, then add ES-DE Companion.",
            AppSource.Website(OfficialPages.ESDE_PAGE),
        ),
        AppEntry(
            "keymapper", "Key Mapper", "io.github.sds100.keymapper", AppGroup.UTILITY,
            "Remaps physical buttons.",
            AppSource.GitHub("keymapperorg", "KeyMapper"),
        ),
        AppEntry(
            "bifrost", "Bifrost", null, AppGroup.OPTIONAL,
            "Thor LED controller from the Retro Game Corps guide.",
            AppSource.GitHub("Pollux-MoonBench", "Bifrost"),
            optional = true,
        ),
        AppEntry(
            "pixel-guide", "Pixel Guide", null, AppGroup.OPTIONAL,
            "Offline game guides on the second screen.",
            AppSource.GitHub("rexmont", "Pixel-Guide-Android", pixelGuide),
            optional = true,
        ),
        AppEntry(
            "jesty", "Jesty Thor Fix", null, AppGroup.OPTIONAL,
            "Top-mode display power and dashboard clock tweaks.",
            AppSource.GitHub("JestyLabs", "Jesty-Thor-Fix"),
            optional = true,
        ),
        AppEntry(
            "cocoon", "Cocoon", null, AppGroup.OPTIONAL,
            "Dual-screen frontend. The repository now lives at KansoMirai/CocoonFE.",
            AppSource.GitHub("KansoMirai", "CocoonFE"),
            optional = true,
        ),
        AppEntry(
            "drastic", "DraStic rev", null, AppGroup.OPTIONAL,
            "Revised DraStic with Thor bottom-screen touch. External display bottom, border about 14%.",
            AppSource.GitHub("R-YaTian", "DraStic_rev_i18n"),
            optional = true,
        ),
        AppEntry(
            "nethersx2-turnip", "NetherSX2-Turnip", "xyz.aethersx2.tturnip", AppGroup.OPTIONAL,
            "PS2 build that bundles Turnip. The package id was not read from the APK. The non-Classic asset is used.",
            AppSource.GitHub("nckstwrt", "NetherSX2-Turnip", nethersx2Turnip),
            optional = true,
        ),
        AppEntry(
            "shizuku-fork", "Shizuku start-on-boot fork", "moe.shizuku.privileged.api", AppGroup.OPTIONAL,
            "thedjchi's fork can start after Wi-Fi connects. It conflicts with official Shizuku. Uninstall one before installing the other.",
            AppSource.GitHub("thedjchi", "Shizuku"),
            optional = true,
        ),
    )

    fun byId(id: String): AppEntry = apps.first { it.id == id }

    fun directApks(): List<String> = apps.mapNotNull { entry ->
        (entry.source as? AppSource.Direct)?.apkUrl
    }
}
