package com.crazyp83.thorsetup.logic

/**
 * Same decisions as Argosy 3.6.1 `ApkAssetMatcher`. Used to prove this repo's
 * release asset is one Argosy can install without asking, and to break ABI ties
 * when a third-party repo ships several APKs.
 */
object ArgosyAssetMatcher {
    val variantKeywords = listOf(
        "chromeos", "handheld", "tablet", "phone", "tv", "desktop",
        "performance", "accuracy", "balanced",
        "mainline", "legacy", "experimental",
    )

    private val abiPatterns = mapOf(
        "arm64-v8a" to listOf("arm64-v8a", "arm64", "aarch64", "64bit", "a64"),
        "armeabi-v7a" to listOf("armeabi-v7a", "armeabi", "arm32", "armv7", "32bit", "a32"),
        "x86_64" to listOf("x86_64", "x86-64", "x64"),
        "x86" to listOf("x86", "i686", "i386"),
    )

    private val universalPatterns = listOf("universal", "all", "fat", "multi")

    const val RELEASE_APK_NAME = "ThorSetup.apk"

    fun match(
        assets: List<RemoteAsset>,
        deviceAbi: String = "arm64-v8a",
        storedVariant: String? = null,
    ): AssetSelection {
        val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (apks.isEmpty()) return AssetSelection(SelectionKind.NONE)
        if (apks.size == 1) return AssetSelection(SelectionKind.CHOSEN, apks.first())

        if (storedVariant != null) {
            val stored = apks.find { it.name.contains(storedVariant, ignoreCase = true) }
            if (stored != null) return AssetSelection(SelectionKind.CHOSEN, stored)
        }

        if (hasDeviceTypeVariants(apks)) {
            return AssetSelection(SelectionKind.AMBIGUOUS, options = apks)
        }

        val patterns = abiPatterns[deviceAbi] ?: abiPatterns.getValue("arm64-v8a")
        for (pattern in patterns) {
            val matches = apks.filter { it.name.contains(pattern, ignoreCase = true) }
            if (matches.size == 1) return AssetSelection(SelectionKind.CHOSEN, matches.first())
        }

        for (pattern in universalPatterns) {
            val match = apks.find { it.name.contains(pattern, ignoreCase = true) }
            if (match != null) return AssetSelection(SelectionKind.CHOSEN, match)
        }

        return AssetSelection(SelectionKind.AMBIGUOUS, options = apks)
    }

    fun releaseNameIsSilentMatch(name: String = RELEASE_APK_NAME): Boolean {
        if (!name.endsWith(".apk", ignoreCase = true)) return false
        val lower = name.lowercase()
        if (variantKeywords.any { it in lower }) return false
        val selection = match(listOf(RemoteAsset(name, "https://github.com/crazyp83/thor-setup/releases/download/v1/$name")))
        return selection.kind == SelectionKind.CHOSEN && selection.asset?.name == name
    }

    private fun hasDeviceTypeVariants(apks: List<RemoteAsset>): Boolean {
        val hits = apks.count { asset ->
            val lower = asset.name.lowercase()
            variantKeywords.any { it in lower }
        }
        return hits >= 2
    }
}
