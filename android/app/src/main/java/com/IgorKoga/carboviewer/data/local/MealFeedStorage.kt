package com.IgorKoga.carboviewer.data.local

import android.content.Context
import androidx.core.content.edit
import com.IgorKoga.carboviewer.data.model.MealFeedAnalytics
import com.IgorKoga.carboviewer.data.model.MealFeedEntry
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Armazena localmente na memória privada do aplicativo o Feed Particular de refeições.
 *
 * Para manter o app leve no celular:
 * - Persiste somente os dados estruturados em JSON (`SharedPreferences` privado), sem salvar fotos.
 * - Aplica retenção automática de no máximo 90 dias ([MealFeedAnalytics.MAX_RETENTION_DAYS]),
 *   removendo registros expirados sempre que o feed é carregado ou atualizado.
 */
class MealFeedStorage(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        // Remove qualquer pasta de fotos legada para garantir zero espaço desperdiçado
        cleanupLegacyPhotosDir()
    }

    /**
     * Carrega as refeições válidas dos últimos 90 dias (ordenadas da mais recente para a mais antiga).
     * Se houver registros com mais de 90 dias, eles são removidos automaticamente do disco.
     */
    fun loadEntries(): List<MealFeedEntry> {
        val raw = prefs.getString(KEY_FEED_ENTRIES, null) ?: return emptyList()
        val decoded = runCatching {
            json.decodeFromString<List<MealFeedEntry>>(raw)
        }.getOrDefault(emptyList())

        val pruned = MealFeedAnalytics.pruneExpired(decoded)
        if (pruned.size != decoded.size) {
            saveEntries(pruned)
        }
        return pruned
    }

    /** Salva a lista de refeições já filtrada para a janela máxima de 90 dias. */
    fun saveEntries(entries: List<MealFeedEntry>) {
        val validEntries = MealFeedAnalytics.pruneExpired(entries)
        prefs.edit {
            putString(KEY_FEED_ENTRIES, json.encodeToString(validEntries))
        }
    }

    /** Adiciona uma nova refeição ao topo do feed (expirando itens com > 90 dias) e retorna a lista. */
    fun addEntry(entry: MealFeedEntry): List<MealFeedEntry> {
        val updated = MealFeedAnalytics.pruneExpired(
            listOf(entry) + loadEntries().filterNot { it.id == entry.id }
        )
        saveEntries(updated)
        return updated
    }

    /** Atualiza título e observação de uma refeição já salva no feed. */
    fun updateEntry(
        entryId: String,
        title: String,
        userObservation: String?
    ): List<MealFeedEntry> {
        val normalizedTitle = title.trim().ifEmpty { "Refeição" }
        val normalizedObs = userObservation?.trim()?.ifEmpty { null }
        val updated = loadEntries().map { entry ->
            if (entry.id == entryId) {
                entry.copy(
                    title = normalizedTitle,
                    userObservation = normalizedObs
                )
            } else {
                entry
            }
        }
        saveEntries(updated)
        return updated
    }

    /** Remove uma refeição do feed e retorna a lista atualizada. */
    fun deleteEntry(entryId: String): List<MealFeedEntry> {
        val updated = loadEntries().filterNot { it.id == entryId }
        saveEntries(updated)
        return updated
    }

    private fun cleanupLegacyPhotosDir() {
        runCatching {
            val legacyDir = File(appContext.filesDir, LEGACY_PHOTOS_DIR_NAME)
            if (legacyDir.exists()) {
                legacyDir.deleteRecursively()
            }
        }
    }

    private companion object {
        const val PREFS_NAME = "carbo_viewer_meal_feed"
        const val KEY_FEED_ENTRIES = "meal_feed_entries_json"
        const val LEGACY_PHOTOS_DIR_NAME = "meal_feed_photos"

        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
