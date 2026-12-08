package com.IgorKoga.carboviewer.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.IgorKoga.carboviewer.data.local.AiSettingsStorage
import com.IgorKoga.carboviewer.data.local.InsulinSettingsStorage
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.network.DirectAiAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Camada Repository (Repositório).
 *
 * Centraliza a persistência local das credenciais de IA, as preferências do cálculo
 * de insulina rápida, o preparo/otimização da foto do prato no dispositivo e a chamada
 * direta às APIs multimodais via [DirectAiAnalyzer], permitindo que o aplicativo
 * funcione de forma autônoma no celular (sem PC).
 */
class CarboRepository(
    private val context: Context,
    private val directAiAnalyzer: DirectAiAnalyzer = DirectAiAnalyzer(),
    private val settingsStorage: AiSettingsStorage = AiSettingsStorage(context),
    private val insulinSettingsStorage: InsulinSettingsStorage = InsulinSettingsStorage(context)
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

    /** Carrega as configurações locais do cálculo de insulina rápida. */
    fun loadInsulinSettings(): InsulinSettings = insulinSettingsStorage.load()

    /** Salva as configurações locais do cálculo de insulina rápida. */
    fun saveInsulinSettings(settings: InsulinSettings) {
        insulinSettingsStorage.save(settings)
    }

    /**
     * Lê e otimiza a imagem selecionada a partir da [imageUri] e envia diretamente
     * para o provedor de IA configurado em [aiSettings] (junto com o peso aproximado opcional).
     */
    suspend fun analyzePlate(
        imageUri: Uri,
        aiSettings: AiSettings,
        mealWeightGrams: Double? = null
    ): Result<CarboAnalysisResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val (preparedBytes, mimeType) = loadAndOptimizeImage(imageUri)
            directAiAnalyzer.analyzePlate(
                imageBytes = preparedBytes,
                mimeType = mimeType,
                aiSettings = aiSettings,
                mealWeightGrams = mealWeightGrams
            )
        }
    }

    /**
     * Valida diretamente no celular se a chave e a conexão com o provedor de IA estão operacionais.
     */
    suspend fun testAiConnection(aiSettings: AiSettings): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            directAiAnalyzer.testConnection(aiSettings)
        }
    }

    /**
     * Redimensiona fotos muito grandes (lado máximo de 1280px) e comprime em JPEG
     * para reduzir latência, uso de dados móveis e evitar rejeição por tamanho de payload.
     */
    private fun loadAndOptimizeImage(imageUri: Uri): Pair<ByteArray, String> {
        val contentResolver = context.contentResolver
        val rawBytes = contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: error("Não foi possível ler a imagem selecionada.")

        require(rawBytes.isNotEmpty()) {
            "A imagem selecionada está vazia."
        }

        val originalBitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: return rawBytes to (contentResolver.getType(imageUri) ?: "image/jpeg")

        val maxSide = MAX_IMAGE_DIMENSION_PX
        val width = originalBitmap.width
        val height = originalBitmap.height

        val scaledBitmap = if (width > maxSide || height > maxSide) {
            val ratio = maxSide.toFloat() / maxOf(width, height).toFloat()
            val targetW = (width * ratio).toInt().coerceAtLeast(1)
            val targetH = (height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(originalBitmap, targetW, targetH, true).also {
                if (it !== originalBitmap) originalBitmap.recycle()
            }
        } else {
            originalBitmap
        }

        val compressed = ByteArrayOutputStream().use { output ->
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            scaledBitmap.recycle()
            output.toByteArray()
        }

        return compressed to "image/jpeg"
    }

    private companion object {
        const val MAX_IMAGE_DIMENSION_PX = 1280
        const val JPEG_QUALITY = 82
    }
}
