package com.example

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object AppLanguage {
    fun selected(context: Context): String =
        context.getSharedPreferences("app_language", Context.MODE_PRIVATE).getString("language", "vi") ?: "vi"

    fun wrap(context: Context): Context {
        val locale = Locale.forLanguageTag(selected(context))
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    fun change(activity: Activity, language: String) {
        require(language == "vi" || language == "en")
        if (selected(activity) == language) return
        activity.getSharedPreferences("app_language", Context.MODE_PRIVATE)
            .edit().putString("language", language).apply()
        activity.recreate()
    }
}