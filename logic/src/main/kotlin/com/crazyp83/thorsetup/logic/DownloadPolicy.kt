package com.crazyp83.thorsetup.logic

import java.net.URI
import java.util.Locale

object DownloadPolicy {
    private val appHosts = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
        "codeload.github.com",
        "stable.eden-emu.dev",
        "git.eden-emu.dev",
        "git.mythrax-rs.org",
        "www.ppsspp.org",
        "ppsspp.org",
        "buildbot.libretro.com",
        "downloads.scummvm.org",
        "www.scummvm.org",
    )

    fun allowsAppOrDriver(url: String): Boolean {
        val uri = parseHttp(url) ?: return false
        return uri.host.lowercase() in appHosts
    }

    /**
     * BIOS and keys may only be fetched from the server the user typed.
     * A public host that is fine for an emulator APK is still rejected here.
     */
    fun allowsBios(fileUrl: String, userBase: String): Boolean {
        val file = parseHttp(fileUrl) ?: return false
        val base = parseHttp(userBase) ?: return false
        if (!file.host.equals(base.host, ignoreCase = true)) return false
        val prefix = base.path.trimEnd('/')
        val path = file.path
        return prefix.isEmpty() || path == prefix || path.startsWith("$prefix/")
    }

    fun biosFileUrl(userBase: String, fileName: String): String? {
        if (fileName.isBlank() || '/' in fileName || '\\' in fileName || ".." in fileName || '\u0000' in fileName) {
            return null
        }
        val baseName = fileName
        val base = userBase.trim().trimEnd('/')
        val joined = "$base/$baseName"
        return joined.takeIf { allowsBios(it, userBase) }
    }

    private fun parseHttp(url: String): URI? {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrBlank()) return null
        return uri
    }
}

object SyncthingId {
    private val grouped = Regex("""^[A-Z2-7]{7}(?:-[A-Z2-7]{7}){7}$""")

    fun normalize(raw: String): String? {
        val compact = raw.trim().uppercase(Locale.ROOT).replace(" ", "")
        val groupedForm = if ('-' in compact) {
            compact
        } else if (compact.length == 56 && compact.all { it in "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567" }) {
            compact.chunked(7).joinToString("-")
        } else {
            compact
        }
        return groupedForm.takeIf { grouped.matches(it) }
    }
}

object OfficialPages {
    const val PPSSPP_APK = "https://www.ppsspp.org/files/2_0/ppsspp.apk"
    const val PPSSPP_PAGE = "https://www.ppsspp.org/download/"
    const val RETROARCH_APK = "https://buildbot.libretro.com/stable/1.22.2/android/RetroArch_aarch64.apk"
    const val RETROARCH_PAGE = "https://buildbot.libretro.com/stable/"
    const val SCUMMVM_APK = "https://downloads.scummvm.org/frs/scummvm/2026.4.1/scummvm-2026.4.1-android-arm64-v8a.apk"
    const val SCUMMVM_PAGE = "https://www.scummvm.org/downloads/"
    const val EDEN_RELEASE_JSON = "https://stable.eden-emu.dev/latest/release.json"
    const val CITRON_RELEASES = "https://git.mythrax-rs.org/api/v1/repos/Citron-NEO/emulator/releases?limit=10"
    const val CHIAKI_SEARCH = "https://play.google.com/store/search?q=Chiaki&c=apps"
    const val ESDE_PAGE = "https://es-de.org/"
    const val REPO = "https://github.com/crazyp83/thor-setup"

    fun linkedFileNames(html: String): List<String> =
        Regex("""href="([^"]+)"""", RegexOption.IGNORE_CASE).findAll(html).map { match ->
            match.groupValues[1].substringBefore('?').substringBefore('#').substringAfterLast('/').trim()
        }.filter { name ->
            name.isNotEmpty() && name != "." && name != ".." && '.' in name && '/' !in name && '\\' !in name
        }.distinct().toList()

    fun retroArchApkFromListing(html: String): String? {
        val versions = Regex("""href="(\d+\.\d+(?:\.\d+)?)/"""").findAll(html).map { it.groupValues[1] }.toList()
        val best = versions.maxWithOrNull { a, b -> VersionCompare.compare(a, b) } ?: return null
        return "https://buildbot.libretro.com/stable/$best/android/RetroArch_aarch64.apk"
    }
}
