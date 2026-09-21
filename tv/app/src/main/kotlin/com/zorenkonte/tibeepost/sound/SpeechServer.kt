package com.zorenkonte.tibeepost.sound

import java.net.URLEncoder

class SpeechServer private constructor(private val template: String) {
    sealed class Request(val url: String) {
        class Get(url: String) : Request(url)
        class PostJson(url: String, val body: String) : Request(url)
    }

    fun request(text: String): Request =
        if (template.contains(PLACEHOLDER)) {
            Request.Get(template.replace(PLACEHOLDER, URLEncoder.encode(text, "UTF-8")))
        } else {
            Request.PostJson(template, """{"text":"${escapeJson(text)}"}""")
        }

    val displayValue: String get() = template

    private fun escapeJson(text: String): String = buildString {
        for (ch in text) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') append(String.format("\\u%04x", ch.code)) else append(ch)
            }
        }
    }

    companion object {
        const val PLACEHOLDER = "{text}"
        const val DEFAULT_PATH = "/synthesize"

        fun parse(setting: String): SpeechServer? {
            val trimmed = setting.trim()
            if (trimmed.isEmpty()) return null
            val withScheme = if (trimmed.contains("://")) trimmed else "http://$trimmed"
            if (withScheme.contains(PLACEHOLDER)) return SpeechServer(withScheme)
            val schemeEnd = withScheme.indexOf("://") + 3
            val pathStart = withScheme.indexOf('/', schemeEnd)
            val hasPath = pathStart >= 0 && withScheme.substring(pathStart).trimEnd('/').isNotEmpty()
            val normalized = if (hasPath) withScheme.trimEnd('/') else withScheme.trimEnd('/') + DEFAULT_PATH
            return SpeechServer(normalized)
        }
    }
}
