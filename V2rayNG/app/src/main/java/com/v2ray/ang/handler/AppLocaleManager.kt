package com.v2ray.ang.handler

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.ConfigurationCompat
import androidx.core.os.LocaleListCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.enums.Language
import java.util.Locale

/**
 * Enforces English-only localization across the entire V2Zaki application and background services.
 */
object AppLocaleManager {

    private val englishLocaleListCompat: LocaleListCompat = LocaleListCompat.forLanguageTags("en")

    fun initialize(context: Context) {
        Locale.setDefault(Locale.ENGLISH)
        MmkvManager.encodeSettings(AppConfig.PREF_LANGUAGE, Language.ENGLISH.code)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val localeManager = context.getSystemService(LocaleManager::class.java)
                val current = localeManager.applicationLocales
                if (current.isEmpty || current.get(0)?.language != "en") {
                    localeManager.applicationLocales = LocaleList(Locale.ENGLISH)
                }
            }
            MmkvManager.encodeSettings(AppConfig.PREF_APP_LOCALE_MIGRATED, true)
        } else {
            runCatching {
                AppCompatDelegate.setApplicationLocales(englishLocaleListCompat)
            }
        }
    }

    fun onActivityCreated(context: Context) {
        Locale.setDefault(Locale.ENGLISH)
        val current = AppCompatDelegate.getApplicationLocales()
        if (current.isEmpty || current.get(0)?.language != "en") {
            AppCompatDelegate.setApplicationLocales(englishLocaleListCompat)
        }
    }

    fun setApplicationLanguage(languageCode: String) {
        // V2Zaki is strictly English-only.
        Locale.setDefault(Locale.ENGLISH)
        MmkvManager.encodeSettings(AppConfig.PREF_LANGUAGE, Language.ENGLISH.code)
        AppCompatDelegate.setApplicationLocales(englishLocaleListCompat)
    }

    fun localizedContext(context: Context): Context {
        val configuration = Configuration(context.resources.configuration)
        ConfigurationCompat.setLocales(configuration, englishLocaleListCompat)
        return context.createConfigurationContext(configuration)
    }
}
