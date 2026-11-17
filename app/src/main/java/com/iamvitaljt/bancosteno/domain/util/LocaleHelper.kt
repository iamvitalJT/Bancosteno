package com.iamvitaljt.bancosteno.domain.util

import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LocaleHelper {
    fun setLocale(languageCode: String) {
        val appLocales = when (languageCode) {
            "es" -> LocaleListCompat.forLanguageTags("es")
            "en" -> LocaleListCompat.forLanguageTags("en")
            else -> LocaleListCompat.getEmptyLocaleList()
        }
        val currentLocales = AppCompatDelegate.getApplicationLocales()
        if (currentLocales.toLanguageTags() != appLocales.toLanguageTags()) {
            AppCompatDelegate.setApplicationLocales(appLocales)
        }
    }

    fun getCurrentLanguageCode(): String {
        val currentLocales = AppCompatDelegate.getApplicationLocales()
        if (currentLocales.isEmpty) return "system"
        val tag = currentLocales.get(0)?.language ?: "system"
        return when (tag) {
            "es" -> "es"
            "en" -> "en"
            else -> "system"
        }
    }
}
