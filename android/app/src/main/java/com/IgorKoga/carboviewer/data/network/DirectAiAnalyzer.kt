package com.IgorKoga.carboviewer.data.network

import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Base64
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Cliente HTTP direto que executa a análise multimodal no próprio celular,
 * comunicando-se diretamente com as APIs oficiais de IA (Gemini, OpenAI, Anthropic
 * ou endpoint compatível com OpenAI), sem depender de servidor intermediário no PC.
 *
 * Resiliência de rede mobile:
 * - Usa pool compartilhado com `fastFallback(true)` (Happy Eyeballs IPv4/IPv6) e `pingInterval`.
 * - Descarta conexões ociosas/half-open (`connectionPool.evictAll()`) e faz retentativa automática
 *   em falhas transitórias de rede, handshake frio ou HTTP 408/429/5xx, evitando que o usuário
 *   precise clicar duas vezes em "Analisar prato" na primeira requisição.
 *
 * Segurança:
 * - A chave de API é enviada exclusivamente via cabeçalhos HTTPS (`x-goog-api-key`,
 *   `Authorization: Bearer`, `x-api-key`) e nunca em query string ou logs.
 */
class DirectAiAnalyzer(
    private val httpClient: OkHttpClient = sharedHttpClient,
    private val maxTransientRetries: Int = DEFAULT_MAX_TRANSIENT_RETRIES,
    private val sleepMs: (Long) -> Unit = { delay ->
        try {
            Thread.sleep(delay)
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("Requisição cancelada.", interrupted)
        }
    }
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * Envia a imagem comprimida + prompt nutricional diretamente para o provedor configurado
     * e devolve o resultado padronizado em [CarboAnalysisResponse].
     *
     * @param mealWeightGrams Peso aproximado opcional do prato em gramas.
     * @param mealObservation Observação opcional do usuário (ex: itens encobertos ou bebidas).
     */
    fun analyzePlate(
        imageBytes: ByteArray,
        mimeType: String,
        aiSettings: AiSettings,
        mealWeightGrams: Double?,
        mealObservation: String? = null
    ): CarboAnalysisResponse {
        val apiKey = aiSettings.apiKey.trim()
        require(apiKey.isNotEmpty()) {
            "Nenhuma chave de API configurada. Abra as Configurações (ícone de engrenagem) e informe sua chave."
        }

        val model = aiSettings.model.trim().ifEmpty { aiSettings.provider.defaultModel }
        require(model.isNotEmpty()) {
            "Informe o nome do modelo nas Configurações antes de analisar."
        }

        val base64Image = Base64.getEncoder().encodeToString(imageBytes)
        val prompt = buildNutritionPrompt(
            mealWeightGrams = mealWeightGrams,
            mealObservation = mealObservation
        )

        // Em caso raro de resposta JSON truncada/malformada na 1ª resposta fria do modelo,
        // refaz uma única vez antes de falhar.
        var parseAttempt = 0
        while (true) {
            val rawModelText = requestProviderAnalysis(
                aiSettings = aiSettings,
                apiKey = apiKey,
                model = model,
                mimeType = mimeType,
                base64Image = base64Image,
                prompt = prompt
            )
            try {
                return parseCarboResponse(rawModelText)
            } catch (ex: SerializationException) {
                if (parseAttempt >= MAX_PARSE_RETRIES) {
                    throw IOException(
                        "A IA retornou um formato inesperado. Tente novamente.",
                        ex
                    )
                }
                parseAttempt++
                sleepMs(RETRY_BACKOFF_MS.first())
            }
        }
    }

    private fun requestProviderAnalysis(
        aiSettings: AiSettings,
        apiKey: String,
        model: String,
        mimeType: String,
        base64Image: String,
        prompt: String
    ): String = when (aiSettings.provider) {
        AiProvider.GEMINI -> callGeminiWithFallback(
            apiKey = apiKey,
            primaryModel = model,
            mimeType = mimeType,
            base64Image = base64Image,
            prompt = prompt
        )

        AiProvider.OPENAI -> callOpenAiCompatible(
            endpointUrl = OPENAI_CHAT_URL,
            apiKey = apiKey,
            model = model,
            mimeType = mimeType,
            base64Image = base64Image,
            prompt = prompt
        )

        AiProvider.ANTHROPIC -> callAnthropic(
            apiKey = apiKey,
            model = model,
            mimeType = mimeType,
            base64Image = base64Image,
            prompt = prompt
        )

        AiProvider.CUSTOM -> {
            val customUrl = aiSettings.customBaseUrl.trim()
            require(customUrl.startsWith("http://") || customUrl.startsWith("https://")) {
                "Informe uma URL válida para o provedor customizado nas Configurações (ex: https://openrouter.ai/api/v1/chat/completions)."
            }
            callOpenAiCompatible(
                endpointUrl = customUrl,
                apiKey = apiKey,
                model = model,
                mimeType = mimeType,
                base64Image = base64Image,
                prompt = prompt
            )
        }
    }

    /**
     * Valida a conectividade e a chave de API configurada diretamente com o provedor.
     */
    fun testConnection(aiSettings: AiSettings): String {
        val apiKey = aiSettings.apiKey.trim()
        require(apiKey.isNotEmpty()) {
            "Salve uma chave de API antes de testar a conexão."
        }

        val request = when (aiSettings.provider) {
            AiProvider.GEMINI -> Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models")
                .addHeader("x-goog-api-key", apiKey)
                .get()
                .build()

            AiProvider.OPENAI -> Request.Builder()
                .url("https://api.openai.com/v1/models")
                .addHeader("Authorization", "Bearer $apiKey")
                .get()
                .build()

            AiProvider.ANTHROPIC -> Request.Builder()
                .url("https://api.anthropic.com/v1/models")
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", ANTHROPIC_VERSION)
                .get()
                .build()

            AiProvider.CUSTOM -> {
                val customUrl = aiSettings.customBaseUrl.trim()
                require(customUrl.startsWith("http://") || customUrl.startsWith("https://")) {
                    "Informe a URL do endpoint customizado para testar a conexão."
                }
                val modelsUrl = customUrl.substringBefore("/chat/completions").trimEnd('/') + "/models"
                Request.Builder()
                    .url(modelsUrl)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .get()
                    .build()
            }
        }

        val statusCode = executeHttpWithRetry(request) { response, bodyText ->
            if (!response.isSuccessful) {
                throw ApiHttpException(
                    statusCode = response.code,
                    message = extractApiErrorMessage(response.code, bodyText),
                    retryable = isRetryableStatusCode(response.code)
                )
            }
            response.code
        }
        return "Conectado diretamente à API ${aiSettings.provider.displayName} (HTTP $statusCode)."
    }

    /**
     * Tenta primeiro o modelo Gemini escolhido pelo usuário (com retry transitório).
     * Caso o modelo sofra pico de demanda (HTTP 503), cota temporária (429), instabilidade (5xx)
     * ou não esteja disponível (404), alterna automaticamente para modelos estáveis de fallback
     * para evitar que o usuário receba erro quando a API principal está congestionada.
     */
    private fun callGeminiWithFallback(
        apiKey: String,
        primaryModel: String,
        mimeType: String,
        base64Image: String,
        prompt: String
    ): String {
        val primaryError = try {
            return callGemini(
                apiKey = apiKey,
                model = primaryModel,
                mimeType = mimeType,
                base64Image = base64Image,
                prompt = prompt
            )
        } catch (ex: ApiHttpException) {
            if (!shouldFallbackGeminiModel(ex.statusCode)) {
                throw ex
            }
            ex
        }

        val fallbackModels = GEMINI_FALLBACK_MODELS.filterNot {
            it.equals(primaryModel, ignoreCase = true)
        }
        for (fallbackModel in fallbackModels) {
            try {
                return callGemini(
                    apiKey = apiKey,
                    model = fallbackModel,
                    mimeType = mimeType,
                    base64Image = base64Image,
                    prompt = prompt,
                    retriesOverride = 0
                )
            } catch (ex: ApiHttpException) {
                if (!shouldFallbackGeminiModel(ex.statusCode)) {
                    throw ex
                }
            } catch (_: IOException) {
                // Continua tentando o próximo modelo de fallback disponível
            }
        }

        throw primaryError
    }

    private fun shouldFallbackGeminiModel(statusCode: Int): Boolean =
        statusCode == 503 || statusCode == 429 || statusCode == 404 || statusCode in 500..504

    /**
     * Chama a API REST oficial do Google Gemini usando Structured Outputs (`responseSchema`)
     * e autenticação via cabeçalho `x-goog-api-key`.
     */
    private fun callGemini(
        apiKey: String,
        model: String,
        mimeType: String,
        base64Image: String,
        prompt: String,
        retriesOverride: Int? = null
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val isGemini4 = model.startsWith("gemini-4", ignoreCase = true)

        val payload = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject {
                            put("text", prompt)
                        })
                        add(buildJsonObject {
                            put("inline_data", buildJsonObject {
                                put("mime_type", mimeType)
                                put("data", base64Image)
                            })
                        })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                if (isGemini4) {
                    // Gemini 4 ignora `temperature` e usa `thinkingLevel = HIGH` por padrão;
                    // `LOW` reduz latência e consumo de tokens/cota na extração estruturada.
                    put("thinkingConfig", buildJsonObject {
                        put("thinkingLevel", "LOW")
                    })
                } else {
                    put("temperature", 0.2)
                }
                put("responseMimeType", "application/json")
                put("responseSchema", buildGeminiResponseSchema())
            })
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val responseJson = executeJsonRequest(request, retriesOverride = retriesOverride)
        val candidates = responseJson["candidates"]?.jsonArray
            ?: throw IOException("A resposta do Gemini não trouxe candidatos válidos.")
        val parts = candidates.firstOrNull()
            ?.jsonObject?.get("content")
            ?.jsonObject?.get("parts")
            ?.jsonArray
            ?: throw IOException("A resposta do Gemini veio vazia.")

        // Ignora eventuais blocos internos de raciocínio (`"thought": true`) ao ler o JSON final
        val textPart = parts.firstOrNull { part ->
            val obj = part.jsonObject
            obj["thought"]?.jsonPrimitive?.content != "true" && obj["text"] != null
        } ?: parts.firstOrNull()

        return textPart
            ?.jsonObject?.get("text")
            ?.jsonPrimitive?.content
            ?: throw IOException("Não foi possível ler o texto JSON retornado pelo Gemini.")
    }

    /**
     * Chama a API Chat Completions da OpenAI ou qualquer endpoint compatível (OpenRouter, Groq, etc.).
     */
    private fun callOpenAiCompatible(
        endpointUrl: String,
        apiKey: String,
        model: String,
        mimeType: String,
        base64Image: String,
        prompt: String
    ): String {
        val payload = buildJsonObject {
            put("model", model)
            put("temperature", 0.2)
            put("response_format", buildJsonObject {
                put("type", "json_object")
            })
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", buildJsonArray {
                        add(buildJsonObject {
                            put("type", "text")
                            put("text", prompt)
                        })
                        add(buildJsonObject {
                            put("type", "image_url")
                            put("image_url", buildJsonObject {
                                put("url", "data:$mimeType;base64,$base64Image")
                            })
                        })
                    })
                })
            })
        }

        val request = Request.Builder()
            .url(endpointUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val responseJson = executeJsonRequest(request)
        val choices = responseJson["choices"]?.jsonArray
            ?: throw IOException("A resposta da API não trouxe o campo 'choices'.")
        return choices.firstOrNull()
            ?.jsonObject?.get("message")
            ?.jsonObject?.get("content")
            ?.jsonPrimitive?.content
            ?: throw IOException("Conteúdo vazio retornado pela API.")
    }

    /**
     * Chama a API Messages da Anthropic (Claude).
     */
    private fun callAnthropic(
        apiKey: String,
        model: String,
        mimeType: String,
        base64Image: String,
        prompt: String
    ): String {
        val payload = buildJsonObject {
            put("model", model)
            put("max_tokens", 1536)
            put("temperature", 0.2)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", buildJsonArray {
                        add(buildJsonObject {
                            put("type", "image")
                            put("source", buildJsonObject {
                                put("type", "base64")
                                put("media_type", mimeType)
                                put("data", base64Image)
                            })
                        })
                        add(buildJsonObject {
                            put("type", "text")
                            put("text", prompt)
                        })
                    })
                })
            })
        }

        val request = Request.Builder()
            .url(ANTHROPIC_MESSAGES_URL)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", ANTHROPIC_VERSION)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val responseJson = executeJsonRequest(request)
        val contentBlocks = responseJson["content"]?.jsonArray
            ?: throw IOException("A resposta do Claude não trouxe o campo 'content'.")

        return contentBlocks
            .mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }
            .joinToString("\n")
            .ifBlank { throw IOException("Conteúdo vazio retornado pelo Claude.") }
    }

    private fun executeJsonRequest(
        request: Request,
        retriesOverride: Int? = null
    ): JsonObject =
        executeHttpWithRetry(request, retriesOverride = retriesOverride) { response, bodyText ->
            if (!response.isSuccessful) {
                throw ApiHttpException(
                    statusCode = response.code,
                    message = extractApiErrorMessage(response.code, bodyText),
                    retryable = isRetryableStatusCode(response.code)
                )
            }
            try {
                json.parseToJsonElement(bodyText).jsonObject
            } catch (ex: Exception) {
                throw IOException("Resposta JSON inválida recebida da API de IA.", ex)
            }
        }

    /**
     * Executa uma chamada HTTP com retentativa automática para erros transitórios:
     * - Falhas de socket/TLS/DNS/HTTP2 (ex.: conexão fria ou socket encerrado após voltar da câmera):
     *   limpa o pool de conexões (`evictAll()`) e abre uma conexão nova.
     * - Códigos HTTP temporários (408, 429, 500, 502, 503, 504, 529): aguarda breve backoff e reenvia.
     * - Erros definitivos de cliente (400, 401, 403, 404, 422): falha imediatamente sem atrasar o usuário.
     */
    private fun <T> executeHttpWithRetry(
        request: Request,
        retriesOverride: Int? = null,
        onResponse: (okhttp3.Response, String) -> T
    ): T {
        val retryLimit = retriesOverride ?: maxTransientRetries
        var attempt = 0
        while (true) {
            try {
                return httpClient.newCall(request).execute().use { response ->
                    val bodyText = response.body.string()
                    onResponse(response, bodyText)
                }
            } catch (apiError: ApiHttpException) {
                if (!apiError.retryable || attempt >= retryLimit) {
                    throw apiError
                }
                sleepMs(backoffForAttempt(attempt))
                attempt++
            } catch (ioError: IOException) {
                if (attempt >= retryLimit) {
                    throw ioError
                }
                // Evita reutilizar socket half-open ou conexão HTTP/2 corrompida na próxima tentativa
                httpClient.connectionPool.evictAll()
                sleepMs(backoffForAttempt(attempt))
                attempt++
            }
        }
    }

    private fun isRetryableStatusCode(code: Int): Boolean =
        code == 408 || code == 429 || code in 500..504 || code == 529

    private fun backoffForAttempt(attempt: Int): Long =
        RETRY_BACKOFF_MS.getOrElse(attempt) { RETRY_BACKOFF_MS.last() }

    private class ApiHttpException(
        val statusCode: Int,
        message: String,
        val retryable: Boolean
    ) : IOException(message)

    /**
     * Limpa eventuais cercas Markdown (```json ... ```) e desserializa para [CarboAnalysisResponse].
     */
    internal fun parseCarboResponse(rawText: String): CarboAnalysisResponse {
        val cleaned = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val jsonStart = cleaned.indexOf('{')
        val jsonEnd = cleaned.lastIndexOf('}')
        val jsonSlice = if (jsonStart >= 0 && jsonEnd > jsonStart) {
            cleaned.substring(jsonStart, jsonEnd + 1)
        } else {
            cleaned
        }

        return json.decodeFromString<CarboAnalysisResponse>(jsonSlice)
    }

    private fun extractApiErrorMessage(statusCode: Int, bodyText: String): String {
        val parsedDetail = runCatching {
            val root = json.parseToJsonElement(bodyText).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
                ?: root["message"]?.jsonPrimitive?.content
        }.getOrNull()

        return when (statusCode) {
            401, 403 -> "Chave de API inválida ou sem permissão (HTTP $statusCode). ${parsedDetail.orEmpty()}".trim()
            404 -> "Modelo ou endpoint não encontrado (HTTP 404). Verifique o nome do modelo nas Configurações."
            429 -> "Limite de requisições ou cota da API atingido (HTTP 429). ${parsedDetail.orEmpty()}".trim()
            503, 529 -> "Modelo temporariamente sobrecarregado nos servidores da IA (HTTP $statusCode). Tente novamente em instantes ou troque o modelo nas Configurações."
            500, 502, 504 -> "Instabilidade temporária nos servidores da IA (HTTP $statusCode). Tente novamente em alguns segundos."
            else -> "Erro HTTP $statusCode da API de IA. ${parsedDetail ?: bodyText.take(180)}".trim()
        }
    }

    internal fun buildNutritionPrompt(
        mealWeightGrams: Double?,
        mealObservation: String? = null
    ): String {
        val weightInstruction = mealWeightGrams
            ?.takeIf { it > 0.0 }
            ?.let { weight ->
                val formatted = String.format(Locale.US, "%.0f", weight)
                "\nO usuário informou que o peso total aproximado do prato é de ${formatted}g. Use esse peso como referência principal para distribuir proporcionalmente as gramaturas dos alimentos no prato."
            }
            .orEmpty()

        val observationInstruction = mealObservation
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { observation ->
                """

Observações adicionais informadas pelo usuário (CONSIDERE OBRIGATORIAMENTE no cálculo e na avaliação):
"$observation"
Inclua na lista `foods`, no `total_carbs_grams` e na avaliação nutricional todos os itens extras citados pelo usuário (como alimentos encobertos sob outros ingredientes, bebidas, acompanhamentos ou sobremesas).
                """.trimEnd()
            }
            .orEmpty()

        return """
Você é um nutricionista especializado em contagem de carboidratos (referência TACO/TBCA brasileira) e avaliação nutricional.
Analise a foto da refeição, identifique todos os alimentos visíveis (e os itens citados nas observações do usuário, quando houver), estime a quantidade de carboidratos em gramas e avalie o quanto a refeição é saudável.$weightInstruction$observationInstruction

Regras:
- Responda em português do Brasil.
- Quando houver incerteza sobre o volume, informe uma estimativa clara na porção (ex: "150g (4 colheres de sopa)" ou "120g a 160g").
- `total_carbs_grams` deve corresponder à soma aproximada de `carbs_grams` dos alimentos identificados (incluindo itens das observações do usuário).
- `confidence` deve ser exatamente "alta", "media" ou "baixa".
- `health_rating` deve classificar o conjunto completo da refeição (prato + bebidas/observações) usando exatamente um destes valores:
  - "saudavel": refeição equilibrada, com alimentos minimamente processados, boa presença de fibras, proteínas ou vegetais e baixo teor de açúcares adicionados ou ultraprocessados.
  - "moderada": refeição aceitável, mas com pontos de atenção (ex: excesso de carboidratos refinados, poucos vegetais/fibras, frituras leves ou bebida açucarada em quantidade moderada).
  - "pouco_saudavel": refeição nutricionalmente desbalanceada, com excesso de açúcares simples, bebidas açucaradas (ex: vários copos de refrigerante), frituras pesadas ou ultraprocessados.
- `health_summary` deve trazer 1 a 2 frases curtas e diretas explicando o motivo da classificação nutricional.
- Responda APENAS com um JSON válido, sem texto extra ou markdown, seguindo exatamente o esquema:
{
  "total_carbs_grams": 56.0,
  "foods": [
    {
      "name": "Arroz branco cozido",
      "estimated_portion": "150g (4 colheres de sopa)",
      "carbs_grams": 42.0
    }
  ],
  "confidence": "alta",
  "notes": "Estimativa visual aproximada.",
  "health_rating": "saudavel",
  "health_summary": "Boa combinação de carboidratos complexos, proteínas e fibras, com baixo teor de açúcares adicionados."
}
        """.trimIndent()
    }

    internal fun buildGeminiResponseSchema(): JsonObject = buildJsonObject {
        put("type", "OBJECT")
        put("properties", buildJsonObject {
            put("total_carbs_grams", buildJsonObject { put("type", "NUMBER") })
            put("confidence", buildJsonObject { put("type", "STRING") })
            put("notes", buildJsonObject { put("type", "STRING") })
            put("health_rating", buildJsonObject {
                put("type", "STRING")
                put("enum", JsonArray(listOf(
                    JsonPrimitive("saudavel"),
                    JsonPrimitive("moderada"),
                    JsonPrimitive("pouco_saudavel")
                )))
            })
            put("health_summary", buildJsonObject { put("type", "STRING") })
            put("foods", buildJsonObject {
                put("type", "ARRAY")
                put("items", buildJsonObject {
                    put("type", "OBJECT")
                    put("properties", buildJsonObject {
                        put("name", buildJsonObject { put("type", "STRING") })
                        put("estimated_portion", buildJsonObject { put("type", "STRING") })
                        put("carbs_grams", buildJsonObject { put("type", "NUMBER") })
                    })
                    put("required", JsonArray(listOf(
                        JsonPrimitive("name"),
                        JsonPrimitive("estimated_portion"),
                        JsonPrimitive("carbs_grams")
                    )))
                })
            })
        })
        put("required", JsonArray(listOf(
            JsonPrimitive("total_carbs_grams"),
            JsonPrimitive("foods"),
            JsonPrimitive("confidence"),
            JsonPrimitive("health_rating"),
            JsonPrimitive("health_summary")
        )))
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val OPENAI_CHAT_URL = "https://api.openai.com/v1/chat/completions"
        private const val ANTHROPIC_MESSAGES_URL = "https://api.anthropic.com/v1/messages"
        private const val ANTHROPIC_VERSION = "2023-06-01"
        private const val DEFAULT_MAX_TRANSIENT_RETRIES = 2
        private const val MAX_PARSE_RETRIES = 1
        private val RETRY_BACKOFF_MS = longArrayOf(700L, 1_600L)

        /**
         * Modelos estáveis do Gemini usados automaticamente em caso de pico de demanda (HTTP 503)
         * ou indisponibilidade temporária do modelo selecionado pelo usuário.
         */
        internal val GEMINI_FALLBACK_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite"
        )

        /**
         * Cliente HTTP compartilhado entre análises e testes de conexão para reaproveitar
         * cache DNS/TLS e evitar abertura fria redundante de conexões.
         */
        private val sharedHttpClient: OkHttpClient by lazy { defaultHttpClient() }

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .retryOnConnectionFailure(true)
            .fastFallback(true)
            .pingInterval(20, TimeUnit.SECONDS)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
