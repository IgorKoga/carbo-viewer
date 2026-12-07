package com.IgorKoga.carboviewer.data.network

import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import com.IgorKoga.carboviewer.data.model.HealthResponse
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.util.concurrent.TimeUnit

/**
 * Contrato HTTP entre o app Android e o servidor backend em Rust.
 *
 * O Retrofit lê essa interface e gera automaticamente a implementação
 * que faz as chamadas de rede reais usando o OkHttp por baixo dos panos.
 */
interface CarboApiService {

    /**
     * Verifica se o servidor Rust está acessível.
     * Exemplo de rota esperada no Rust: `GET /health`
     */
    @GET("health")
    suspend fun checkHealth(): HealthResponse

    /**
     * Envia a imagem do prato como `multipart/form-data` para o backend Rust,
     * junto com o peso aproximado opcional da refeição e as credenciais de IA escolhidas.
     *
     * Exemplo de rota esperada no Rust: `POST /api/v1/analyze`
     * - Campos multipart:
     *   - `"image"`: bytes da imagem
     *   - `"meal_weight_grams"`: peso total aproximado da refeição em gramas (opcional)
     * - Cabeçalhos:
     *   - `X-AI-Provider`: ex. `"gemini"`, `"openai"`, `"anthropic"`, `"custom"`
     *   - `X-AI-Model`: ex. `"gemini-2.5-flash"` (omitido se for null)
     *   - `X-AI-Api-Key`: chave informada pelo usuário (omitida se for null, permitindo
     *     que o backend use `.env` em desenvolvimento local se desejar)
     *
     * `suspend` indica que essa função é assíncrona (Kotlin Coroutines) e pode
     * esperar a resposta da rede sem travar a interface do usuário.
     */
    @Multipart
    @POST("api/v1/analyze")
    suspend fun analyzePlate(
        @Part image: MultipartBody.Part,
        @Part("meal_weight_grams") mealWeightGrams: RequestBody?,
        @Header("X-AI-Provider") provider: String,
        @Header("X-AI-Model") model: String?,
        @Header("X-AI-Api-Key") apiKey: String?
    ): CarboAnalysisResponse
}

/**
 * Objeto singleton responsável por configurar e fornecer a instância do [CarboApiService].
 */
object CarboApiClient {

    /**
     * Endereço base do seu backend Rust.
     *
     * - No **Emulador do Android Studio**, `10.0.2.2` aponta para o `localhost` do seu PC.
     * - Em um **celular físico** conectado no mesmo Wi-Fi, troque pelo IP local do seu PC
     *   (ex: `"http://192.168.1.15:3000/"`).
     * - Em **produção**, use seu domínio com HTTPS (ex: `"https://api.seudominio.com/"`).
     */
    private const val BASE_URL = "http://10.0.2.2:3000/"

    /**
     * Configura o parser JSON.
     * `ignoreUnknownKeys = true` evita que o app quebre caso o backend Rust envie
     * algum campo extra que ainda não foi mapeado nas data classes do Kotlin.
     */
    private val jsonConfig = Json {
        ignoreUnknownKeys = true
    }

    /**
     * Cliente HTTP com timeouts maiores (60s), pois o processamento da imagem
     * pelo Gemini pode levar alguns segundos.
     */
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Instância pronta do serviço para ser usada pelo Repository.
     */
    val apiService: CarboApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(
                jsonConfig.asConverterFactory("application/json".toMediaType())
            )
            .build()
            .create(CarboApiService::class.java)
    }
}
