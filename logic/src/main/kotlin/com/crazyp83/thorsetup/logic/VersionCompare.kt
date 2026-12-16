package com.crazyp83.thorsetup.logic

/**
 * Compares the version text emulators put in release tags and `versionName`.
 * A leading `v` is ignored. `1.0.0-rc1` sorts before `1.0.0`.
 */
object VersionCompare {
    private val prerelease = setOf("alpha", "beta", "rc", "preview", "snapshot", "dev", "nightly", "pre")

    fun compare(left: String, right: String): Int {
        val a = tokens(left)
        val b = tokens(right)
        val count = maxOf(a.size, b.size)
        for (index in 0 until count) {
            val lt = a.getOrNull(index)
            val rt = b.getOrNull(index)
            if (lt == null) return if (rt != null && rt.prerelease) 1 else -1
            if (rt == null) return if (lt.prerelease) -1 else 1
            val compared = compareTokens(lt, rt)
            if (compared != 0) return compared
        }
        return 0
    }

    fun isNewer(remote: String, installed: String): Boolean = compare(remote, installed) > 0

    fun compareCodes(remote: Long?, installed: Long?): Int? {
        if (remote == null || installed == null) return null
        return remote.compareTo(installed)
    }

    private data class Token(val number: Long?, val text: String) {
        val prerelease: Boolean get() = number == null && text.lowercase() in VersionCompare.prerelease
    }

    private fun compareTokens(left: Token, right: Token): Int = when {
        left.number != null && right.number != null -> left.number.compareTo(right.number)
        left.number != null && right.prerelease -> 1
        right.number != null && left.prerelease -> -1
        left.number != null -> 1
        right.number != null -> -1
        else -> left.text.compareTo(right.text, ignoreCase = true)
    }

    private fun tokens(raw: String): List<Token> {
        var text = raw.trim().removePrefix("v").removePrefix("V")
        val cut = text.indexOfAny(charArrayOf(' ', '+'))
        if (cut > 0) text = text.substring(0, cut)
        if (text.isEmpty()) return emptyList()
        val parts = Regex("[0-9]+|[A-Za-z]+").findAll(text).map { it.value }.toList()
        return parts.map { part ->
            val number = part.toLongOrNull()
            Token(number, if (number == null) part else "")
        }
    }
}
