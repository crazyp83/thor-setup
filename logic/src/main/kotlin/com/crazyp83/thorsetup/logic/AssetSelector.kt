package com.crazyp83.thorsetup.logic

data class AssetRule(
    val include: Regex? = null,
    val exclude: Regex? = null,
    val abi: String = "arm64-v8a",
)

object AssetSelector {
    fun select(assets: List<RemoteAsset>, rule: AssetRule = AssetRule()): AssetSelection {
        var apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        rule.include?.let { pattern -> apks = apks.filter { pattern.containsMatchIn(it.name) } }
        rule.exclude?.let { pattern -> apks = apks.filterNot { pattern.containsMatchIn(it.name) } }
        return ArgosyAssetMatcher.match(apks, deviceAbi = rule.abi)
    }
}
