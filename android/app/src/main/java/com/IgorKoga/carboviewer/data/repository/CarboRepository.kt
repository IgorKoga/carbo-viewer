package com.IgorKoga.carboviewer.data.repository

import android.content.Context
import android.net.Uri
import com.IgorKoga.carboviewer.data.local.AiSettingsStorage
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import com.IgorKoga.carboviewer.data.network.CarboApiClient
import com.IgorKoga.carboviewer.data.network.CarboApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Camada Repository (Repositório).
 *
 * O papel do Repository é esconder os detalhes técnicos de "de onde vêm os dados"
 * (armazenamento local da chave de API, leitura de arquivo no Android, conversão em multipart,
 * chamada HTTP ao Rust). Assim, o ViewModel só chama funções de alto nível.
 */
class CarboRepository(
    private val context: Context,
    private val apiService: CarboApiService = CarboApiClient.apiService,
    private val settingsStorage: AiSettingsStorage = AiSettingsStorage(context)
) {

    /** Carrega as configurações de IA salvas localmente no dispositivo. */
    fun loadAiSettings(): AiSettings = settingsStorage.load()

    /** Salva as configurações de IA escolhidas pelo usuário. */
    fun saveAiSettings(settings: AiSettings) {
        settingsStorage.save(settings)
    }

    /** Remove a chave de API salva no dispositivo. */
    fun clearAiApiKey(): AiSettings {
        settingsStorage.clearApiKey()
        return settingsStorage.load()
    }

    /**
     * Lê a imagem selecionada a partir da [imageUri] e envia para o backend Rust
     * junto com o peso aproximado opcional em gramas ([mealWeightGrams]) e as
     * credenciais configuradas em [aiSettings].
     *
     * `withContext(Dispatchers.IO)` garante que a leitura do arquivo e a chamada de rede
     * rodem em uma thread de entrada/saída (IO), nunca travando a thread principal (UI).
     */
    suspend fun analyzePlate(
        imageUri: Uri,
        aiSettings: AiSettings,
        mealWeightGrams: Double? = null
    ): Result<CarboAnalysisResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(imageUri) ?: "image/jpeg"

            val imageBytes = contentResolver.openInputStream(imageUri)?.use { inputStream ->
                inputStream.readBytes()
            } ?: error("Não foi possível ler a imagem selecionada.")

            require(imageBytes.isNotEmpty()) {
                "A imagem selecionada está vazia."
            }

            val requestBody = imageBytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val multipartImage = MultipartBody.Part.createFormData(
                name = "image",
                filename = "plate.jpg",
                body = requestBody
            )

            val weightBody = mealWeightGrams
                ?.takeIf { it > 0.0 }
                ?.toString()
                ?.toRequestBody("text/plain".toMediaTypeOrNull())

            apiService.analyzePlate(
                image = multipartImage,
                mealWeightGrams = weightBody,
                provider = aiSettings.provider.id,
                model = aiSettings.model.trim().ifEmpty { null },
                apiKey = aiSettings.apiKey.trim().ifEmpty { null }
            )
        }
    }

    /**
     * Verifica se o backend Rust está respondendo em `GET /health`.
     */
    suspend fun checkBackendHealth(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            apiService.checkHealth().status
        }
    }
}
