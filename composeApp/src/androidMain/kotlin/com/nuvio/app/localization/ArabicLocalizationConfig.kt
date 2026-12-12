package com.nuvio.app.localization

import java.util.Locale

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
