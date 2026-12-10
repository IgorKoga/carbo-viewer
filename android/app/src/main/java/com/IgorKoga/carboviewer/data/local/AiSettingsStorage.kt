package com.IgorKoga.carboviewer.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.content.edit
import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Armazena localmente no dispositivo as preferências de IA do usuário
 * (provedor escolhido, modelo, URL customizada opcional e chave de API).
 *
 * Segurança:
 * - A chave de API é criptografada em repouso com AES-256-GCM usando uma chave
 *   armazenada no **Android Keystore** (isolada pelo hardware/SO do aparelho).
 * - O arquivo `carbo_viewer_ai_settings.xml` também é explicitamente excluído do
 *   Auto Backup e da transferência entre dispositivos (`backup_rules.xml` e `data_extraction_rules.xml`).
 * - Chaves antigas salvas em texto puro são migradas automaticamente na primeira leitura,
 *   sem obrigar o usuário a digitar novamente.
 * - Nunca imprima `apiKey` em logs (`Log.d`, `println`, etc.).
 */
class AiSettingsStorage(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Carrega as configurações salvas ou retorna os valores padrão. */
    fun load(): AiSettings {
        val provider = AiProvider.fromId(prefs.getString(KEY_PROVIDER, AiProvider.GEMINI.id))
        val model = prefs.getString(KEY_MODEL, provider.defaultModel) ?: provider.defaultModel
        val customBaseUrl = prefs.getString(KEY_CUSTOM_URL, "") ?: ""
        val apiKey = loadApiKeyWithMigration()

        return AiSettings(
            provider = provider,
            model = model,
            apiKey = apiKey,
            customBaseUrl = customBaseUrl
        )
    }

    /** Salva provedor, modelo, URL customizada e chave de API localmente (cifrada). */
    fun save(settings: AiSettings) {
        val trimmedKey = settings.apiKey.trim()
        val encryptedKey = if (trimmedKey.isNotEmpty()) encryptWithKeystore(trimmedKey) else null

        prefs.edit {
            putString(KEY_PROVIDER, settings.provider.id)
            putString(KEY_MODEL, settings.model.trim())
            putString(KEY_CUSTOM_URL, settings.customBaseUrl.trim())

            if (trimmedKey.isEmpty()) {
                remove(KEY_API_KEY_ENCRYPTED)
                remove(KEY_API_KEY_LEGACY)
            } else if (encryptedKey != null) {
                putString(KEY_API_KEY_ENCRYPTED, encryptedKey)
                // Remove qualquer cópia legada em texto puro após cifrar com sucesso
                remove(KEY_API_KEY_LEGACY)
            } else {
                // Fallback raro caso o Keystore esteja temporariamente indisponível no dispositivo
                putString(KEY_API_KEY_LEGACY, trimmedKey)
            }
        }
    }

    /** Remove apenas a chave de API salva, mantendo provedor e modelo. */
    fun clearApiKey() {
        prefs.edit {
            remove(KEY_API_KEY_ENCRYPTED)
            remove(KEY_API_KEY_LEGACY)
        }
    }

    /**
     * Lê a chave cifrada; se encontrar uma chave legada em texto puro, migra-a
     * silenciosamente para o formato criptografado via Android Keystore.
     */
    private fun loadApiKeyWithMigration(): String {
        val encrypted = prefs.getString(KEY_API_KEY_ENCRYPTED, null)
        if (!encrypted.isNullOrBlank()) {
            val decrypted = decryptWithKeystore(encrypted)
            if (decrypted != null) return decrypted
        }

        val legacyPlain = prefs.getString(KEY_API_KEY_LEGACY, "") ?: ""
        if (legacyPlain.isNotBlank()) {
            val migrated = encryptWithKeystore(legacyPlain)
            if (migrated != null) {
                prefs.edit {
                    putString(KEY_API_KEY_ENCRYPTED, migrated)
                    remove(KEY_API_KEY_LEGACY)
                }
            }
        }
        return legacyPlain
    }

    private fun encryptWithKeystore(plainText: String): String? = runCatching {
        val secretKey = getOrCreateKeystoreKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        "${encoder.encodeToString(iv)}:${encoder.encodeToString(cipherBytes)}"
    }.getOrNull()

    private fun decryptWithKeystore(encodedPayload: String): String? = runCatching {
        val parts = encodedPayload.split(':', limit = 2)
        if (parts.size != 2) return@runCatching null
        val decoder = Base64.getDecoder()
        val iv = decoder.decode(parts[0])
        val cipherBytes = decoder.decode(parts[1])

        val secretKey = getOrCreateKeystoreKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }.getOrNull()

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE_PROVIDER).apply { load(null) }
        val existing = (keyStore.getEntry(KEYSTORE_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "carbo_viewer_ai_settings"
        const val KEY_PROVIDER = "ai_provider"
        const val KEY_MODEL = "ai_model"
        const val KEY_API_KEY_LEGACY = "ai_api_key"
        const val KEY_API_KEY_ENCRYPTED = "ai_api_key_enc_v1"
        const val KEY_CUSTOM_URL = "ai_custom_base_url"

        const val ANDROID_KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEYSTORE_ALIAS = "carbo_viewer_api_key_aes_gcm_v1"
        const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_LENGTH_BITS = 128
    }
}
