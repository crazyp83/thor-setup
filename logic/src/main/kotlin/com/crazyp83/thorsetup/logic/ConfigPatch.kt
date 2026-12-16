package com.crazyp83.thorsetup.logic

object IniFile {
    fun set(text: String, section: String, values: Map<String, String>): String {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').lines().toMutableList()
        if (lines.isNotEmpty() && lines.last().isEmpty()) lines.removeAt(lines.lastIndex)
        var sectionStart = lines.indexOfFirst { isHeader(it, section) }
        if (sectionStart < 0) {
            if (lines.isNotEmpty() && lines.last().isNotBlank()) lines.add("")
            lines.add("[$section]")
            sectionStart = lines.lastIndex
        }
        var sectionEnd = lines.size
        for (index in sectionStart + 1 until lines.size) {
            if (lines[index].trim().startsWith("[") && lines[index].trim().endsWith("]")) {
                sectionEnd = index
                break
            }
        }
        val remaining = values.toMutableMap()
        var index = sectionStart + 1
        while (index < sectionEnd) {
            val key = lines[index].substringBefore('=').trim()
            if (key in remaining) {
                lines[index] = "$key=${remaining.remove(key)}"
            }
            index++
        }
        var insertAt = sectionEnd
        remaining.forEach { (key, value) ->
            lines.add(insertAt, "$key=$value")
            insertAt++
        }
        return lines.joinToString("\n").trimEnd() + "\n"
    }

    private fun isHeader(line: String, section: String): Boolean {
        val trimmed = line.trim()
        return trimmed.startsWith("[") && trimmed.endsWith("]") &&
            trimmed.substring(1, trimmed.length - 1).trim().equals(section, ignoreCase = true)
    }
}

object CemuSettingsXml {
    fun setCustomDriverPath(xml: String?, path: String): String {
        val escaped = path
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        val body = xml?.trim().orEmpty()
        if (body.isEmpty()) {
            return """
                <?xml version="1.0" encoding="UTF-8"?>
                <content>
                <custom_driver_path>$escaped</custom_driver_path>
                </content>
            """.trimIndent() + "\n"
        }
        val tag = Regex("""<custom_driver_path>.*?</custom_driver_path>""", RegexOption.DOT_MATCHES_ALL)
        if (tag.containsMatchIn(body)) {
            return tag.replace(body, "<custom_driver_path>$escaped</custom_driver_path>")
        }
        val close = body.lastIndexOf("</content>")
        if (close >= 0) {
            return body.substring(0, close) +
                "<custom_driver_path>$escaped</custom_driver_path>\n" +
                body.substring(close)
        }
        return body.trimEnd() + "\n<custom_driver_path>$escaped</custom_driver_path>\n"
    }
}

object AzaharDualScreen {
    /** Values from Azahar `settings.h`: Vulkan=2, single screen=1, bottom secondary=2, 4x. */
    val values: Map<String, Map<String, String>> = mapOf(
        "Renderer" to mapOf(
            "graphics_api" to "2",
            "resolution_factor" to "4",
            "async_shader_compilation" to "true",
            "disable_right_eye_render" to "true",
            "use_vsync" to "false",
        ),
        "Layout" to mapOf(
            "layout_option" to "1",
            "secondary_display_layout" to "2",
            "enable_secondary_display" to "true",
        ),
    )

    fun apply(existing: String): String {
        var text = existing
        values.forEach { (section, keys) ->
            text = IniFile.set(text, section, keys)
        }
        return text
    }
}

object EdenDriverConfig {
    fun withDriverPath(existing: String, driverPath: String): String =
        IniFile.set(existing, "GpuDriver", mapOf("driver_path" to driverPath))
}
