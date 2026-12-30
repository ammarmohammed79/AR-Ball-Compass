package com.arballcompass.ui

import com.arballcompass.model.AppLanguage

/**
 * 30-Language UI string resolver.
 * English defaults cleanly to [en], Arabic uses [ar], and the other 28 languages
 * resolve through [AppLocalization.translate].
 */
object AppStrings {
    fun pick(lang: AppLanguage, en: String, ar: String): String = when (lang) {
        AppLanguage.ENGLISH -> en
        AppLanguage.ARABIC -> ar
        else -> AppLocalization.translate(lang, en)
    }
}
