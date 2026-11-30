package com.v2ray.ang.handler

import android.content.Context
import com.v2ray.ang.AppConfig
import com.v2ray.ang.enums.Language
import java.util.Locale

/**
 * V2Zaki is strictly English-only (all non-English res/values-* directories are stripped at build time).
 * Returning the original Context untouched preserves Service/VpnService system bindings in :daemon.
 */
object AppLocaleManager {

    fun initialize(context: Context) {
        Locale.setDefault(Locale.ENGLISH)
        runCatching {
            MmkvManager.encodeSettings(AppConfig.PREF_LANGUAGE, Language.ENGLISH.code)
        }
    }

    fun onActivityCreated(context: Context) {
        Locale.setDefault(Locale.ENGLISH)
    }

    fun setApplicationLanguage(languageCode: String) {
        Locale.setDefault(Locale.ENGLISH)
        runCatching {
            MmkvManager.encodeSettings(AppConfig.PREF_LANGUAGE, Language.ENGLISH.code)
        }
    }

    fun localizedContext(context: Context): Context = context
}
