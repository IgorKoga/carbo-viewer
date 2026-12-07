package com.IgorKoga.carboviewer.data.local

import android.content.Context
import androidx.core.content.edit
import com.IgorKoga.carboviewer.data.model.DailyMealSession
import com.IgorKoga.carboviewer.data.model.SavedPlate
import kotlinx.serialization.json.Json

/**
 * Persiste localmente no aparelho os pratos cadastrados pelo usuário e a
 * refeição repetida ativa do dia, usando `SharedPreferences` privado + JSON.
 */
class SavedPlatesStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Carrega todos os pratos salvos ordenados do mais recente para o mais antigo. */
    fun loadPlates(): List<SavedPlate> {
        val raw = prefs.getString(KEY_SAVED_PLATES, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<SavedPlate>>(raw)
                .sortedByDescending { it.updatedAtEpochMs }
        }.getOrDefault(emptyList())
    }

    /** Salva a lista completa de pratos cadastrados. */
    fun savePlates(plates: List<SavedPlate>) {
        val encoded = json.encodeToString(plates)
        prefs.edit {
            putString(KEY_SAVED_PLATES, encoded)
        }
    }

    /** Carrega a sessão da refeição do dia em andamento, caso exista. */
    fun loadDailySession(): DailyMealSession? {
        val raw = prefs.getString(KEY_DAILY_SESSION, null) ?: return null
        return runCatching {
            json.decodeFromString<DailyMealSession>(raw)
        }.getOrNull()
    }

    /** Salva ou limpa a sessão da refeição do dia em andamento. */
    fun saveDailySession(session: DailyMealSession?) {
        prefs.edit {
            if (session == null) {
                remove(KEY_DAILY_SESSION)
            } else {
                putString(KEY_DAILY_SESSION, json.encodeToString(session))
            }
        }
    }

    private companion object {
        const val PREFS_NAME = "carbo_viewer_saved_plates"
        const val KEY_SAVED_PLATES = "saved_plates_json"
        const val KEY_DAILY_SESSION = "daily_meal_session_json"

        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
