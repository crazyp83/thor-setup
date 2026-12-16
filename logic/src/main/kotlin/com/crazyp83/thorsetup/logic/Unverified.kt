package com.crazyp83.thorsetup.logic

data class UnverifiedNote(val title: String, val detail: String)

object UnverifiedNotes {
    val all: List<UnverifiedNote> = listOf(
        UnverifiedNote(
            "Argosy on this Thor",
            "Argosy 3.6.1 can already fetch drivers and install them into Eden and Cemu, and it has its own emulator downloads. This app still writes Eden and Cemu so one driver action covers every emulator. Confirm on the device that the two apps are not saving over each other.",
        ),
        UnverifiedNote(
            "Shizuku and other apps' private files",
            "Shizuku's docs say the ADB user cannot read /data/user/0 of other apps. Dolphin, PPSSPP, Vita3K, Winlator, and GameNative extract drivers there. Whether this Thor's Android 13 image allows that write is unverified. A failed copy stays failed, and the manual steps stay on the Drivers screen.",
        ),
        UnverifiedNote(
            "WatermelonDS driver folder",
            "The GitHub build supports a custom Vulkan driver. The on-disk folder was not verified, so the app does not guess a path.",
        ),
        UnverifiedNote(
            "Azahar user folder",
            "Azahar stores the user directory as a document-tree URI named CITRA_DIRECTORY. It is a different path on every device. Type the folder on the Library screen before copying a driver zip or writing dual-screen settings.",
        ),
        UnverifiedNote(
            "Cemu second screen",
            "Show Pad and External Pad Screen are in-game quick-menu toggles. They are not written to settings.xml. custom_driver_path is the setting this app does write.",
        ),
        UnverifiedNote(
            "PPSSPP and Vita3K selection keys",
            "PPSSPP's CustomDriver value and Vita3K's driver_name.txt follow the public source layout. They were not confirmed by launching either app on a Thor.",
        ),
        UnverifiedNote(
            "Winlator and GameNative containers",
            "Files copied into contents/adrenotools are not selected until you pick the driver on that container.",
        ),
        UnverifiedNote(
            "ARMSX2 and NetherSX2-Turnip package ids",
            "com.armsx2 is the id Argosy uses for an ARMSX2 BIOS path. xyz.aethersx2.tturnip is the id from the same research for the Turnip build. Neither was read out of the current APK.",
        ),
        UnverifiedNote(
            "Chiaki package",
            "com.metallic.chiaki is not on the Play Store (HTTP 404). The button opens a Play Store search for Chiaki instead of installing a guessed package. chiaki-ng has no Android build.",
        ),
        UnverifiedNote(
            "Eden standard versus optimized",
            "The Android release ships standard, optimized, legacy, and chromeos APKs. This app installs the standard APK. Optimized was not timed on an Adreno 740.",
        ),
        UnverifiedNote(
            "Storage root",
            "Shared storage is assumed to be /storage/emulated/0. Change it on the Library screen if the Thor uses another root.",
        ),
        UnverifiedNote(
            "RomM API",
            "RomM's login and ROM list differ between versions. A failed request does not invent files. BIOS and keys are never downloaded from a public URL.",
        ),
        UnverifiedNote(
            "Syncthing pairing",
            "The device id and address you type are stored in this app so you can copy them. They are not written into Syncthing's config, and no address is built in.",
        ),
        UnverifiedNote(
            "Shizuku fork",
            "thedjchi/Shizuku can start on boot and conflicts with the official app. It is optional.",
        ),
        UnverifiedNote(
            "Which Turnip build is fastest",
            "v27.0.0-R3 is hidden on Adreno 7xx. K11's v26.0.0 R3 is a different driver and stays in the K11 list. T30, T31v2, StevenMXZ R2, and the latest K11 Turnip were not timed on this Thor.",
        ),
        UnverifiedNote(
            "Qualcomm packages on ARMSX2",
            "v744, v757, v777, and v786 are reported to crash the ARMSX2/3 UI on the Adreno 740. They are flagged and are not the recommended K11 Turnip pick.",
        ),
    )
}
