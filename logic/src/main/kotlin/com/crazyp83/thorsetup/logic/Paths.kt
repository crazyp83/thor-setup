package com.crazyp83.thorsetup.logic

object StoragePaths {
    const val DEFAULT_ROOT = "/storage/emulated/0"

    fun join(root: String, relative: String): String {
        val base = root.trimEnd('/')
        val child = relative.trim().trimStart('/')
        require(base.startsWith("/")) { "Storage root must be absolute" }
        require(child.isNotEmpty()) { "Relative path is empty" }
        require(!child.startsWith("/")) { "Relative path must stay under the storage root" }
        require(child.split('/').none { it == ".." || it == "." }) { "Relative path cannot climb" }
        require(!child.contains('\u0000') && !child.contains('\n')) { "Relative path is not a single path" }
        return "$base/$child"
    }
}

enum class DriverPlacement {
    COPY_ZIP,
    EXTRACT_TREE,
    MANUAL,
}

data class DriverTarget(
    val id: String,
    val label: String,
    val packageName: String,
    val placement: DriverPlacement,
    /** Under the shared storage root. Null when the files live in internal app data. */
    val relativeDir: String?,
    /** Absolute internal path template. `{name}` is the driver folder name. */
    val internalDir: String?,
    val configRelative: String?,
    val manual: String,
)

object DriverTargets {
    val all: List<DriverTarget> = listOf(
        DriverTarget(
            id = "eden",
            label = "Eden",
            packageName = "dev.eden.eden_emulator",
            placement = DriverPlacement.COPY_ZIP,
            relativeDir = "Android/data/dev.eden.eden_emulator/files/gpu_drivers",
            internalDir = null,
            configRelative = "Android/data/dev.eden.eden_emulator/files/config/config.ini",
            manual = "Eden also has a Driver Manager. This app copies the zip into gpu_drivers and sets driver_path.",
        ),
        DriverTarget(
            id = "citron",
            label = "Citron NEO",
            packageName = "org.citron.citron_emu",
            placement = DriverPlacement.COPY_ZIP,
            relativeDir = "Android/data/org.citron.citron_emu/files/gpu_drivers",
            internalDir = null,
            configRelative = "Android/data/org.citron.citron_emu/files/config/config.ini",
            manual = "Same layout as Eden. Open the Driver Manager if the game still uses the system driver.",
        ),
        DriverTarget(
            id = "azahar",
            label = "Azahar",
            packageName = "org.azahar_emu.azahar",
            placement = DriverPlacement.COPY_ZIP,
            relativeDir = null,
            internalDir = null,
            configRelative = null,
            manual = "Azahar keeps driver zips in the user folder you picked at first launch, under gpu_drivers. Enter that folder on the Library screen. Then open Options > GPU Driver Manager and select the zip. Retro Game Corps saw no gain over the stock driver on the Thor.",
        ),
        DriverTarget(
            id = "cemu",
            label = "Cemu",
            packageName = "info.cemu.cemu",
            placement = DriverPlacement.EXTRACT_TREE,
            relativeDir = "Android/data/info.cemu.cemu/files/customDrivers",
            internalDir = null,
            configRelative = "Android/data/info.cemu.cemu/files/settings.xml",
            manual = "Cemu reads custom_driver_path in settings.xml. In a game, swipe from the left and turn on Show Pad and External Pad Screen. Those two toggles are not a config file.",
        ),
        DriverTarget(
            id = "dolphin",
            label = "Dolphin",
            packageName = "org.dolphinemu.dolphinemu",
            placement = DriverPlacement.EXTRACT_TREE,
            relativeDir = null,
            internalDir = "/data/data/org.dolphinemu.dolphinemu/files/GPUDrivers/Extracted",
            configRelative = null,
            manual = "Dolphin: Settings > Graphics > GPU driver > Install driver. The zip is extracted and replaces the previous driver. The stock driver is the right starting point on the Thor.",
        ),
        DriverTarget(
            id = "ppsspp",
            label = "PPSSPP",
            packageName = "org.ppsspp.ppsspp",
            placement = DriverPlacement.EXTRACT_TREE,
            relativeDir = null,
            internalDir = "/data/data/org.ppsspp.ppsspp/files/drivers/{name}",
            configRelative = null,
            manual = "PPSSPP: Settings > Tools > Developer tools > Adreno Driver Manager > Install custom driver. The ini key is CustomDriver.",
        ),
        DriverTarget(
            id = "vita3k",
            label = "Vita3K",
            packageName = "org.vita3k.emulator",
            placement = DriverPlacement.EXTRACT_TREE,
            relativeDir = null,
            internalDir = "/data/data/org.vita3k.emulator/files/driver/{name}",
            configRelative = null,
            manual = "Vita3K: Configuration > Settings > Add Custom Driver. If the copied driver is not selected, pick it there.",
        ),
        DriverTarget(
            id = "winlator",
            label = "Winlator",
            packageName = "com.winlator",
            placement = DriverPlacement.EXTRACT_TREE,
            relativeDir = null,
            internalDir = "/data/data/com.winlator/files/contents/adrenotools/{name}",
            configRelative = null,
            manual = "Winlator: Settings > Adrenotools GPU Drivers > Install, then pick the driver on the container. Copying the files does not select it.",
        ),
        DriverTarget(
            id = "gamenative",
            label = "GameNative",
            packageName = "app.gamenative",
            placement = DriverPlacement.EXTRACT_TREE,
            relativeDir = null,
            internalDir = "/data/data/app.gamenative/files/contents/adrenotools/{name}",
            configRelative = null,
            manual = "GameNative: Settings > Emulation > Driver Manager, then pick the driver on the container. Argosy can already install the GameNative APK.",
        ),
        DriverTarget(
            id = "winlator-cmod",
            label = "Winlator Ludashi",
            packageName = "com.winlator.cmod",
            placement = DriverPlacement.EXTRACT_TREE,
            relativeDir = null,
            internalDir = "/data/data/com.winlator.cmod/files/contents/adrenotools/{name}",
            configRelative = null,
            manual = "Only used when the Ludashi package is installed. Select the driver inside each container.",
        ),
    )

    val manualOnly: List<Pair<String, String>> = listOf(
        "NetherSX2" to "NetherSX2 has no custom-driver picker. Install the optional NetherSX2-Turnip build if you want a Turnip driver bundled for the GPU.",
        "WatermelonDS" to "The GitHub build can use a custom Vulkan driver. The folder on the Thor was not verified, so pick the driver in WatermelonDS rather than expecting a copied file.",
    )

    fun internalPath(target: DriverTarget, driverName: String): String? =
        target.internalDir?.replace("{name}", DriverPackage.safeFolderName(driverName))
}

data class BiosRule(
    val id: String,
    val filePattern: Regex,
    val relativeDirs: List<String>,
)

object BiosMap {
    val rules: List<BiosRule> = listOf(
        BiosRule(
            "nds",
            Regex("""(?i)^(bios7|bios9|firmware)\.bin$"""),
            listOf(
                "Android/data/me.magnum.melondualds/files/bios",
                "melonDS/bios",
            ),
        ),
        BiosRule(
            "ps1",
            Regex("""(?i)^scph\d{3,4}\.bin$"""),
            listOf(
                "Android/data/com.github.stenzek.duckstation/files/bios",
                "RetroArch/system",
                "Android/data/com.retroarch.aarch64/files/system",
            ),
        ),
        BiosRule(
            "dreamcast",
            Regex("""(?i)^(dc_boot|dc_flash)\.bin$"""),
            listOf(
                "Android/data/com.flycast.emulator/files/data",
                "Flycast/data",
                "RetroArch/system/dc",
            ),
        ),
        BiosRule(
            "switch-keys",
            Regex("""(?i)^(prod|title)\.keys$"""),
            listOf(
                "Android/data/dev.eden.eden_emulator/files/keys",
                "Android/data/org.citron.citron_emu/files/keys",
            ),
        ),
        BiosRule(
            "cemu-keys",
            Regex("""(?i)^keys\.txt$"""),
            listOf("Android/data/info.cemu.cemu/files"),
        ),
        BiosRule(
            "ps2",
            Regex("""(?i)^ps2[-_].*\.bin$"""),
            listOf("Android/data/xyz.aethersx2.android/files/bios"),
        ),
        BiosRule(
            "azahar-sys",
            Regex("""(?i)^(shared_font\.bin|seeddb\.bin)$"""),
            emptyList(),
        ),
    )

    /**
     * Relative directories under the storage root, plus an absolute Azahar sysdata
     * path when [azaharUserDir] is an absolute folder the user entered.
     */
    fun destinations(fileName: String, azaharUserDir: String? = null): List<String> {
        val base = fileName.substringAfterLast('/').substringAfterLast('\\')
        val found = rules.filter { it.filePattern.matches(base) }.flatMap { it.relativeDirs }.distinct()
        val azahar = rules.first { it.id == "azahar-sys" }
        if (!azahar.filePattern.matches(base) || azaharUserDir.isNullOrBlank()) return found
        val dir = azaharUserDir.trim().trimEnd('/')
        if (!dir.startsWith("/") || dir.split('/').any { it == ".." }) return found
        return found + "$dir/sysdata"
    }

    fun resolve(root: String, destination: String): String {
        if (destination.startsWith("/")) {
            val base = root.trimEnd('/')
            require(destination == base || destination.startsWith("$base/")) {
                "BIOS destination is outside the storage root"
            }
            require(destination.split('/').none { it == ".." })
            return destination
        }
        return StoragePaths.join(root, destination)
    }
}
