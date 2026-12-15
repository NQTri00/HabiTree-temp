package com.mamxanh.app.core.components.localization

import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.mamxanh.shared.localization.AppLanguage
import com.mamxanh.shared.localization.AppText
import java.util.Locale

private class LocalizedContextWrapper(
    base: Context,
    private val localized: Context,
) : ContextWrapper(base) {
    override fun getResources(): Resources = localized.resources

    override fun getAssets(): AssetManager = localized.assets
}

/** Persisted per-app language with live in-place Compose switching (zero Activity recreation flash). */
object AppLanguageController {
    private const val PREFERENCES = "app_language"
    private const val SELECTED_LANGUAGE = "selected_language"
    private const val FRAMEWORK_INITIALIZED = "framework_initialized"

    var activeLanguage: AppLanguage by mutableStateOf(AppText.language)
        private set

    fun current(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val saved = prefs.getString(SELECTED_LANGUAGE, null)
        if (!saved.isNullOrBlank()) return AppLanguage.fromTag(saved)
        val systemChoice =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.getSystemService(LocaleManager::class.java)?.applicationLocales?.let { if (it.isEmpty) null else it[0].language }
            } else {
                null
            }
        return AppLanguage.fromTag(systemChoice ?: AppLanguage.Vietnamese.tag)
    }

    fun initialize(context: Context) {
        val language = current(context)
        AppText.language = language
        activeLanguage = language
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        if (prefs.getBoolean(FRAMEWORK_INITIALIZED, false)) return
        val manager = context.getSystemService(LocaleManager::class.java)
        prefs.edit().putBoolean(FRAMEWORK_INITIALIZED, true).apply()
        if (manager.applicationLocales.isEmpty) manager.applicationLocales = LocaleList.forLanguageTags(language.tag)
    }

    fun wrap(context: Context): Context {
        val language = current(context)
        val locale = Locale.forLanguageTag(language.tag)
        AppText.language = language
        activeLanguage = language
        Locale.setDefault(locale)
        val configuration =
            Configuration(context.resources.configuration).apply {
                setLocale(locale)
                setLayoutDirection(locale)
            }
        return context.createConfigurationContext(configuration)
    }

    fun select(
        context: Context,
        tag: String,
    ) {
        val language = AppLanguage.fromTag(tag)
        if (activeLanguage == language && current(context) == language) return
        context
            .getSharedPreferences(
                PREFERENCES,
                Context.MODE_PRIVATE,
            ).edit()
            .putString(SELECTED_LANGUAGE, language.tag)
            .putBoolean(FRAMEWORK_INITIALIZED, true)
            .apply()
        AppText.language = language
        Locale.setDefault(Locale.forLanguageTag(language.tag))
        activeLanguage = language
    }
}

@Composable
fun ProvideAppLanguage(content: @Composable () -> Unit) {
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val language = AppLanguageController.activeLanguage
    val (localizedContext, localizedConfig) =
        remember(baseContext, baseConfig, language) {
            val locale = Locale.forLanguageTag(language.tag)
            val config =
                Configuration(baseConfig).apply {
                    setLocale(locale)
                    setLayoutDirection(locale)
                }
            val resContext = baseContext.createConfigurationContext(config)
            LocalizedContextWrapper(baseContext, resContext) to config
        }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        content = content,
    )
}
