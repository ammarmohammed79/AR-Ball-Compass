package com.arballcompass.ui

import com.arballcompass.model.AppLanguage

/**
 * Lightweight bilingual UI strings (English default, optional Arabic toggle in Settings).
 */
object AppStrings {
    fun pick(lang: AppLanguage, en: String, ar: String): String =
        if (lang == AppLanguage.ARABIC) ar else en
}
