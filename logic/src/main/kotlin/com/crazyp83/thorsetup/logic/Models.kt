package com.crazyp83.thorsetup.logic

data class RemoteAsset(
    val name: String,
    val downloadUrl: String,
    val size: Long = 0L,
)

data class RemoteRelease(
    val tag: String,
    val name: String,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<RemoteAsset> = emptyList(),
)

fun newestStable(releases: List<RemoteRelease>): RemoteRelease? =
    releases.firstOrNull { !it.prerelease && !it.draft }

enum class SelectionKind { CHOSEN, NONE, AMBIGUOUS }

data class AssetSelection(
    val kind: SelectionKind,
    val asset: RemoteAsset? = null,
    val options: List<RemoteAsset> = emptyList(),
)
