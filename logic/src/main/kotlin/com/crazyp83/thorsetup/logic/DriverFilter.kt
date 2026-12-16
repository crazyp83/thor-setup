package com.crazyp83.thorsetup.logic

/**
 * Adreno 7xx must not be offered StevenMXZ Turnip v27.0.0-R3.
 * K11MCH1's Turnip v26.0.0 R3 is a different driver and is kept.
 */
object DriverFilter {
    private val stevenR3 = Regex("""(?i)(?:^|[^0-9])v?27\.0\.0[-_]r3(?:[^0-9]|$)""")
    private val plainTurnip = Regex("""(?i)^turnip_v[0-9].*\.zip$""")
    private val skippedTurnip = Regex("""(?i)gmem|sysmem|a8xx|cb_perf|oneui|gen8""")
    private val purpleT30 = Regex("""(?i)(?:^|[^a-z0-9])t30(?:[^a-z0-9v]|$)""")
    private val purpleT31v2 = Regex("""(?i)t31v2""")
    private val stevenR2 = Regex("""(?i)^turnip_v27\.0\.0-r2\.zip$""")
    private val armsxCrash = Regex("""(?i)(?:^|[^0-9])v?(744|757|777|786)(?:[^0-9]|$)""")

    fun parseAdreno(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val number = Regex("""(?i)Adreno(?:\s*\(TM\))?\s*A?(\d+)""").find(raw)?.groupValues?.get(1)
            ?: return null
        return number.toIntOrNull()
    }

    fun isAdreno7xx(adreno: Int): Boolean = adreno in 700..799

    fun isStevenMxzR3(label: String): Boolean = stevenR3.containsMatchIn(label)

    fun blockedOnAdreno(adreno: Int, vararg labels: String): Boolean =
        isAdreno7xx(adreno) && labels.any(::isStevenMxzR3)

    fun visibleRelease(adreno: Int, release: RemoteRelease): RemoteRelease? {
        if (release.draft) return null
        val assets = release.assets.filter { asset ->
            asset.name.endsWith(".zip", ignoreCase = true) &&
                !blockedOnAdreno(adreno, release.tag, release.name, asset.name)
        }
        if (assets.isEmpty()) return null
        return release.copy(assets = assets)
    }

    fun pickK11Turnip(releases: List<RemoteRelease>, adreno: Int): RemoteAsset? {
        val ordered = releases.filter { !it.draft && !it.prerelease }.ifEmpty {
            releases.filter { !it.draft }
        }
        for (release in ordered) {
            val visible = visibleRelease(adreno, release) ?: continue
            val plain = visible.assets.filter {
                plainTurnip.containsMatchIn(it.name) && !skippedTurnip.containsMatchIn(it.name)
            }
            if (plain.size == 1) return plain.first()
            if (plain.isNotEmpty()) return plain.first()
        }
        return null
    }

    fun pickPurple(releases: List<RemoteRelease>, kind: PurpleKind): RemoteAsset? {
        val pattern = if (kind == PurpleKind.T30) purpleT30 else purpleT31v2
        return releases.asSequence()
            .filter { !it.draft }
            .flatMap { it.assets.asSequence() }
            .firstOrNull { it.name.endsWith(".zip", ignoreCase = true) && pattern.containsMatchIn(it.name) }
    }

    fun pickStevenR2(releases: List<RemoteRelease>, adreno: Int): RemoteAsset? {
        return releases.asSequence()
            .filter { !it.draft }
            .flatMap { release ->
                release.assets.asSequence().filter { asset ->
                    stevenR2.containsMatchIn(asset.name) &&
                        !blockedOnAdreno(adreno, release.tag, release.name, asset.name)
                }
            }
            .firstOrNull()
    }

    /** Qualcomm packages reported to crash the ARMSX2/3 UI on the Adreno 740. */
    fun riskyQualcommForArmsx(name: String): Boolean = armsxCrash.containsMatchIn(name)

    enum class PurpleKind { T30, T31V2 }
}
