package com.IgorKoga.carboviewer.data.local

import android.content.Context
import androidx.core.content.edit
import com.IgorKoga.carboviewer.data.model.ThemeMode

/**
 * Armazena localmente a preferência de tema (Sistema, Claro ou Escuro)
 * usando `SharedPreferences` privado (`MODE_PRIVATE`).
 */
class ThemeSettingsStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Carrega o tema salvo ou retorna [ThemeMode.SYSTEM] por padrão. */
    fun load(): ThemeMode =
        ThemeMode.fromId(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.id))

    /** Persiste a escolha de tema do usuário. */
    fun save(mode: ThemeMode) {
        prefs.edit {
            putString(KEY_THEME_MODE, mode.id)
        }
    }

    private companion object {
        const val PREFS_NAME = "carbo_viewer_theme_settings"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
