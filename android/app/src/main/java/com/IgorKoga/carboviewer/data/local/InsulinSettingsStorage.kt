package com.IgorKoga.carboviewer.data.local

import android.content.Context
import androidx.core.content.edit
import com.IgorKoga.carboviewer.data.model.InsulinSettings

/**
 * Armazena localmente no aparelho as configurações de insulina rápida
 * (ativação do recurso e fator de sensibilidade em unidades por gramas de carboidrato).
 *
 * Usa `SharedPreferences` com `Context.MODE_PRIVATE`, mantendo os dados
 * estritamente locais no dispositivo do usuário.
 */
class InsulinSettingsStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Carrega as configurações salvas ou retorna o estado padrão (desativado). */
    fun load(): InsulinSettings {
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val units = prefs.getString(KEY_INSULIN_UNITS, null)
            ?.toDoubleOrNull()
            ?.takeIf { it.isFinite() && it > 0.0 }
            ?: InsulinSettings.DEFAULT_INSULIN_UNITS
        val carbs = prefs.getString(KEY_CARBS_GRAMS, null)
            ?.toDoubleOrNull()
            ?.takeIf { it.isFinite() && it > 0.0 }

        return InsulinSettings(
            enabled = enabled,
            insulinUnits = units,
            carbsGrams = carbs
        )
    }

    /** Persiste o estado de ativação e a proporção de insulina por carboidratos. */
    fun save(settings: InsulinSettings) {
        prefs.edit {
            putBoolean(KEY_ENABLED, settings.enabled)
            if (settings.insulinUnits != null && settings.insulinUnits.isFinite() && settings.insulinUnits > 0.0) {
                putString(KEY_INSULIN_UNITS, settings.insulinUnits.toString())
            } else {
                remove(KEY_INSULIN_UNITS)
            }
            if (settings.carbsGrams != null && settings.carbsGrams.isFinite() && settings.carbsGrams > 0.0) {
                putString(KEY_CARBS_GRAMS, settings.carbsGrams.toString())
            } else {
                remove(KEY_CARBS_GRAMS)
            }
        }
    }

    private companion object {
        const val PREFS_NAME = "carbo_viewer_insulin_settings"
        const val KEY_ENABLED = "insulin_enabled"
        const val KEY_INSULIN_UNITS = "insulin_units"
        const val KEY_CARBS_GRAMS = "insulin_carbs_grams"
    }
}
