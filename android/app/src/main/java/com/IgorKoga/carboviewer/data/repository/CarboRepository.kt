package com.IgorKoga.carboviewer.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.IgorKoga.carboviewer.data.local.AiSettingsStorage
import com.IgorKoga.carboviewer.data.local.InsulinSettingsStorage
import com.IgorKoga.carboviewer.data.local.MealFeedStorage
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import com.IgorKoga.carboviewer.data.model.DetectedFood
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.model.MealFeedAnalytics
import com.IgorKoga.carboviewer.data.model.MealFeedEntry
import com.IgorKoga.carboviewer.data.network.DirectAiAnalyzer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Camada Repository (Repositório).
 *
 * Centraliza a persistência local das credenciais de IA, as preferências do cálculo
 * de insulina rápida, o Feed Particular de refeições, o preparo/otimização da foto
 * do prato no dispositivo e a chamada direta às APIs multimodais via [DirectAiAnalyzer],
 * permitindo que o aplicativo funcione de forma autônoma no celular (sem PC).
 */
class CarboRepository(
    private val context: Context,
    private val directAiAnalyzer: DirectAiAnalyzer = DirectAiAnalyzer(),
    private val settingsStorage: AiSettingsStorage = AiSettingsStorage(context),
    private val insulinSettingsStorage: InsulinSettingsStorage = InsulinSettingsStorage(context),
    private val mealFeedStorage: MealFeedStorage = MealFeedStorage(context)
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
     * Lê e otimiza a imagem selecionada a partir da [imageUri] (corrigindo orientação EXIF
     * e aplicando downsampling para economizar RAM) e envia diretamente para o provedor de IA
     * configurado em [aiSettings].
     */
    suspend fun analyzePlate(
        imageUri: Uri,
        aiSettings: AiSettings,
        mealWeightGrams: Double? = null,
        mealObservation: String? = null
    ): Result<CarboAnalysisResponse> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val (preparedBytes, mimeType) = loadAndOptimizeImage(imageUri)
            directAiAnalyzer.analyzePlate(
                imageBytes = preparedBytes,
                mimeType = mimeType,
                aiSettings = aiSettings,
                mealWeightGrams = mealWeightGrams,
                mealObservation = mealObservation
            )
        }
    }

    /**
     * Valida diretamente no celular se a chave e a conexão com o provedor de IA estão operacionais.
     */
    suspend fun testAiConnection(aiSettings: AiSettings): Result<String> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            directAiAnalyzer.testConnection(aiSettings)
        }
    }

    /**
     * Salva somente os dados da refeição analisada no Feed Particular (sem foto),
     * com retenção automática de até 90 dias para manter o aplicativo leve.
     */
    suspend fun saveAnalysisToFeed(
        title: String,
        response: CarboAnalysisResponse,
        mealWeightGrams: Double?,
        userObservation: String?,
        estimatedInsulinUnits: Double?
    ): Result<MealFeedEntry> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val now = System.currentTimeMillis()
            val finalTitle = title.trim().ifEmpty { MealFeedAnalytics.suggestMealTitle(now) }
            val entry = MealFeedEntry(
                id = UUID.randomUUID().toString(),
                title = finalTitle,
                createdAtEpochMs = now,
                totalCarbsGrams = response.totalCarbsGrams,
                mealWeightGrams = mealWeightGrams,
                userObservation = userObservation?.trim()?.ifEmpty { null },
                foods = response.foods,
                confidence = response.confidence,
                aiNotes = response.notes,
                healthRating = response.healthRating,
                healthSummary = response.healthSummary,
                estimatedInsulinUnits = estimatedInsulinUnits
            )
            mealFeedStorage.addEntry(entry)
            entry
        }
    }

    /**
     * Salva no Feed Particular uma refeição montada offline (abas "Pratos" ou "Gramas").
     */
    suspend fun saveManualMealToFeed(
        title: String,
        totalCarbsGrams: Double,
        mealWeightGrams: Double?,
        foods: List<DetectedFood>,
        userObservation: String? = null,
        estimatedInsulinUnits: Double? = null
    ): Result<MealFeedEntry> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val now = System.currentTimeMillis()
            val finalTitle = title.trim().ifEmpty { MealFeedAnalytics.suggestMealTitle(now) }
            val entry = MealFeedEntry(
                id = UUID.randomUUID().toString(),
                title = finalTitle,
                createdAtEpochMs = now,
                totalCarbsGrams = totalCarbsGrams,
                mealWeightGrams = mealWeightGrams?.takeIf { it > 0.0 },
                userObservation = userObservation?.trim()?.ifEmpty { null },
                foods = foods,
                estimatedInsulinUnits = estimatedInsulinUnits
            )
            mealFeedStorage.addEntry(entry)
            entry
        }
    }

    /**
     * Remove fotos temporárias antigas gravadas pela câmera em `cache/plates`,
     * preservando apenas o arquivo atualmente selecionado (quando houver).
     */
    suspend fun cleanupTempPlateImages(keepUri: Uri? = null) = withContext(Dispatchers.IO) {
        runCatching {
            val platesDir = File(context.cacheDir, TEMP_PLATES_DIR)
            if (!platesDir.exists() || !platesDir.isDirectory) return@runCatching
            val keepFileName = keepUri?.lastPathSegment
            platesDir.listFiles()?.forEach { file ->
                if (file.isFile && file.name != keepFileName) {
                    file.delete()
                }
            }
        }
    }

    /**
     * Lê a imagem com downsampling (`inSampleSize`) para evitar pico de RAM em fotos
     * de alta resolução, corrige a orientação EXIF (para a foto nunca ir deitada à IA),
     * limita o lado máximo a 1280px e comprime em JPEG.
     */
    private fun loadAndOptimizeImage(imageUri: Uri): Pair<ByteArray, String> {
        val contentResolver = context.contentResolver

        // 1. Lê orientação EXIF antes de decodificar o bitmap (recompressão JPEG remove EXIF)
        val exifOrientation = runCatching {
            contentResolver.openInputStream(imageUri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        // 2. Mede dimensões sem alocar os pixels na memória.
        // Atenção: com `inJustDecodeBounds = true`, `BitmapFactory.decodeStream` SEMPRE
        // retorna `null` por contrato do Android (apenas preenche `outWidth` e `outHeight`).
        // Por isso validamos a abertura do stream antes de chamar `decodeStream`.
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        val boundsStream = contentResolver.openInputStream(imageUri)
            ?: throw ImageReadException("Não foi possível ler a imagem selecionada.")
        boundsStream.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        // Se o formato não puder ser decodificado como Bitmap (ex: fallback raro), envia os bytes originais
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            val rawStream = contentResolver.openInputStream(imageUri)
                ?: throw ImageReadException("Não foi possível ler a imagem selecionada.")
            val rawBytes = rawStream.use { it.readBytes() }
            if (rawBytes.isEmpty()) {
                throw ImageReadException("A imagem selecionada está vazia.")
            }
            return rawBytes to (contentResolver.getType(imageUri) ?: "image/jpeg")
        }

        // 3. Decodifica já reduzido (potência de 2) para evitar OutOfMemoryError em fotos 48MP+
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(
                width = boundsOptions.outWidth,
                height = boundsOptions.outHeight,
                maxSide = MAX_IMAGE_DIMENSION_PX
            )
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decodeStream = contentResolver.openInputStream(imageUri)
            ?: throw ImageReadException("Não foi possível ler a imagem selecionada.")
        val sampledBitmap = decodeStream.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw ImageReadException("Não foi possível decodificar a imagem selecionada.")

        // 4. Corrige rotação/espelhamento EXIF se necessário
        val orientedBitmap = applyExifOrientation(sampledBitmap, exifOrientation)

        // 5. Ajuste fino para garantir que o lado maior não ultrapasse 1280px
        val maxSide = MAX_IMAGE_DIMENSION_PX
        val width = orientedBitmap.width
        val height = orientedBitmap.height
        val finalBitmap = if (width > maxSide || height > maxSide) {
            val ratio = maxSide.toFloat() / maxOf(width, height).toFloat()
            val targetW = (width * ratio).toInt().coerceAtLeast(1)
            val targetH = (height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(orientedBitmap, targetW, targetH, true).also {
                if (it !== orientedBitmap) orientedBitmap.recycle()
            }
        } else {
            orientedBitmap
        }

        val compressed = ByteArrayOutputStream().use { output ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            finalBitmap.recycle()
            output.toByteArray()
        }

        if (compressed.isEmpty()) {
            throw ImageReadException("A imagem selecionada está vazia.")
        }
        return compressed to "image/jpeg"
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxSide: Int): Int {
        var sampleSize = 1
        var halfWidth = width / 2
        var halfHeight = height / 2
        while (maxOf(halfWidth, halfHeight) >= maxSide) {
            sampleSize *= 2
            halfWidth /= 2
            halfHeight /= 2
        }
        return sampleSize
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }

        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) {
            bitmap.recycle()
        }
        return rotated
    }

    /**
     * Variante segura de `runCatching` para corrotinas: nunca engole [CancellationException],
     * preservando a concorrência estruturada do Kotlin.
     */
    private inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (throwable: Throwable) {
            Result.failure(throwable)
        }

    /**
     * Erro local ao ler ou decodificar a imagem escolhida/fotografada no aparelho,
     * separado de falhas de rede ou autenticação da API de IA.
     */
    class ImageReadException(message: String, cause: Throwable? = null) : IOException(message, cause)

    private companion object {
        const val MAX_IMAGE_DIMENSION_PX = 1280
        const val JPEG_QUALITY = 82
        const val TEMP_PLATES_DIR = "plates"
    }
}
