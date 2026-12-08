package com.IgorKoga.carboviewer.data.local

import android.content.Context
import androidx.core.content.edit
import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings

/**
 * Armazena localmente no dispositivo as preferências de IA do usuário
 * (provedor escolhido, modelo, URL customizada opcional e chave de API).
 *
 * Usamos `SharedPreferences` com `Context.MODE_PRIVATE`, garantindo que apenas
 * este aplicativo acesse o arquivo salvo no armazenamento interno do Android.
 *
 * Importante:
 * - Nunca imprima `apiKey` em logs (`Log.d`, `println`, etc.).
 * - A chave sai do aparelho exclusivamente via cabeçalho HTTPS direto para o provedor escolhido.
 */
class AiSettingsStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Carrega as configurações salvas ou retorna os valores padrão. */
    fun load(): AiSettings {
        val provider = AiProvider.fromId(prefs.getString(KEY_PROVIDER, AiProvider.GEMINI.id))
        val model = prefs.getString(KEY_MODEL, provider.defaultModel) ?: provider.defaultModel
        val apiKey = prefs.getString(KEY_API_KEY, "") ?: ""
        val customBaseUrl = prefs.getString(KEY_CUSTOM_URL, "") ?: ""

        return AiSettings(
            provider = provider,
            model = model,
            apiKey = apiKey,
            customBaseUrl = customBaseUrl
        )
    }

    /** Salva provedor, modelo, URL customizada e chave de API localmente. */
    fun save(settings: AiSettings) {
        prefs.edit {
            putString(KEY_PROVIDER, settings.provider.id)
            putString(KEY_MODEL, settings.model.trim())
            putString(KEY_API_KEY, settings.apiKey.trim())
            putString(KEY_CUSTOM_URL, settings.customBaseUrl.trim())
        }
    }

    /** Remove apenas a chave de API salva, mantendo provedor e modelo. */
    fun clearApiKey() {
        prefs.edit {
            remove(KEY_API_KEY)
        }
    }

    private companion object {
        const val PREFS_NAME = "carbo_viewer_ai_settings"
        const val KEY_PROVIDER = "ai_provider"
        const val KEY_MODEL = "ai_model"
        const val KEY_API_KEY = "ai_api_key"
        const val KEY_CUSTOM_URL = "ai_custom_base_url"
    }
}
