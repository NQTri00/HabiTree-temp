package com.mamxanh.app.presentation.bio

import android.content.Context

internal object StartupThemePrefs {
    private const val PREFS_NAME = "habitree_ui_prefs"
    private const val KEY_LAST_HOME_SPECIES = "last_home_species"

    fun readLastHomeSpecies(context: Context): String =
        context
            .applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_HOME_SPECIES, "")
            .orEmpty()

    fun writeLastHomeSpecies(
        context: Context,
        speciesId: String,
    ) {
        if (speciesId.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_HOME_SPECIES, "") != speciesId) {
            prefs.edit().putString(KEY_LAST_HOME_SPECIES, speciesId).apply()
        }
    }
}
