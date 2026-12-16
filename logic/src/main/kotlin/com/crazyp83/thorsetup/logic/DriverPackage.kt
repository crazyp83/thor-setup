package com.crazyp83.thorsetup.logic

import java.util.UUID

object DriverPackage {
    fun stringField(json: String, key: String): String? =
        Regex(""""${Regex.escape(key)}"\s*:\s*"([^"\\]*)"""").find(json)?.groupValues?.get(1)?.trim()

    fun intField(json: String, key: String): Int? =
        Regex(""""${Regex.escape(key)}"\s*:\s*(-?\d+)""").find(json)?.groupValues?.get(1)?.toIntOrNull()

    fun isCompatible(metaJson: String): Boolean {
        val library = stringField(metaJson, "libraryName").orEmpty()
        if (library.isEmpty() || library == "." || library == "..") return false
        if ('/' in library || '\\' in library) return false
        return intField(metaJson, "schemaVersion") == 1 && (intField(metaJson, "minApi") ?: -1) > 0
    }

    fun folderId(driverName: String, metaJson: String): String =
        UUID.nameUUIDFromBytes("$driverName\n$metaJson".toByteArray(Charsets.UTF_8)).toString()

    fun safeFolderName(name: String): String {
        val cleaned = name.trim().replace(Regex("""[^A-Za-z0-9._-]+"""), "_").trim('_', '.')
        return cleaned.ifEmpty { "driver" }.take(80)
    }

    /** Prefer a root `meta.json`. A single wrapping folder is accepted. */
    fun metaEntry(names: List<String>): String? {
        val metas = names.filter { it == "meta.json" || it.endsWith("/meta.json") }
        return metas.firstOrNull { !it.contains('/') } ?: metas.firstOrNull { it.count { c -> c == '/' } == 1 }
    }
}
