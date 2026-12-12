package com.nuvio.app.localization

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import org.json.JSONArray

object ArabicLocalizationConfig {
    const val TARGET_LANGUAGE = "ar"
    const val TARGET_LOCALE_TAG = "ar-SA"

    fun decorateTitle(title: String): String {
        val clean = title.trim()
        return if (clean.isEmpty()) clean else "✦ $clean ✦"
    }

    fun applyArabicLocale() {
        val locale = Locale.forLanguageTag(TARGET_LOCALE_TAG)
        Locale.setDefault(locale)
    }

    fun defaultQueryParams(): Map<String, String> = mapOf(
        "language" to TARGET_LOCALE_TAG,
        "lang" to TARGET_LANGUAGE,
        "subtitles" to TARGET_LANGUAGE
    )

    fun buildArabicTrailerQuery(title: String, year: Int? = null): String {
        val yearPart = year?.let { " $it" } ?: ""
        return "${title.trim()}$yearPart إعلان رسمي مترجم عربي"
    }
}

object ArabicContentFormatter {

    fun formatTitle(rawTitle: String): String {
        val cleaned = rawTitle.trim()
        if (cleaned.isEmpty()) return ""
        return ArabicLocalizationConfig.decorateTitle(cleaned)
    }

    fun formatEpisodeTitle(seasonNumber: Int?, episodeNumber: Int?, title: String): String {
        val cleanTitle = title.trim()
        val sPart = seasonNumber?.let { "الموسم $it" } ?: ""
        val ePart = episodeNumber?.let { "الحلقة $it" } ?: ""
        val prefix = listOf(sPart, ePart).filter { it.isNotEmpty() }.joinToString(" • ")
        val combined = if (prefix.isNotEmpty() && cleanTitle.isNotEmpty()) {
            "$prefix: $cleanTitle"
        } else if (prefix.isNotEmpty()) {
            prefix
        } else {
            cleanTitle
        }
        return if (combined.isEmpty()) "" else "✦ $combined ✦"
    }

    fun hasArabicText(text: String): Boolean {
        return text.any { it in '\u0600'..'\u06FF' }
    }

    fun resolveArabicText(
        text: String?,
        fallbackText: String = "لا يتوفر وصف عربي مباشر؛ جاري الاعتماد على المصدر المتاح",
        translateIfNotArabic: Boolean = true,
        customTranslator: ((String) -> String?)? = null
    ): String {
        val source = text?.trim().orEmpty()
        if (source.isEmpty()) return fallbackText
        if (hasArabicText(source)) return source

        if (translateIfNotArabic) {
            customTranslator?.invoke(source)?.let { translated ->
                if (translated.isNotBlank()) return translated.trim()
            }
            translateViaGoogleWeb(source)?.let { translated ->
                if (translated.isNotBlank()) return translated.trim()
            }
        }
        return source
    }

    fun buildTrailerSearchQuery(title: String, year: Int? = null): String {
        return ArabicLocalizationConfig.buildArabicTrailerQuery(title, year)
    }

    private fun translateViaGoogleWeb(text: String): String? {
        return try {
            val encoded = URLEncoder.encode(text, "UTF-8")
            val urlStr = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=ar&dt=t&q=$encoded"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val outer = JSONArray(body)
            val segments = outer.optJSONArray(0) ?: return null
            val sb = StringBuilder()
            for (i in 0 until segments.length()) {
                val item = segments.optJSONArray(i)
                val part = item?.optString(0)
                if (!part.isNullOrEmpty() && part != "null") {
                    sb.append(part)
                }
            }
            sb.toString().ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }
}
