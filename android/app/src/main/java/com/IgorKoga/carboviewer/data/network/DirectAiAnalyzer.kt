package com.IgorKoga.carboviewer.data.network

import android.util.Base64
import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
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
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Cliente HTTP direto que executa a análise multimodal no próprio celular,
 * comunicando-se diretamente com as APIs oficiais de IA (Gemini, OpenAI, Anthropic
 * ou endpoint compatível com OpenAI), sem depender de servidor intermediário no PC.
 *
 * Segurança:
 * - A chave de API é enviada exclusivamente via cabeçalhos HTTPS (`x-goog-api-key`,
 *   `Authorization: Bearer`, `x-api-key`) e nunca em query string ou logs.
 */
class DirectAiAnalyzer(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * Envia a imagem comprimida + prompt nutricional diretamente para o provedor configurado
     * e devolve o resultado padronizado em [CarboAnalysisResponse].
     */
    fun analyzePlate(
        imageBytes: ByteArray,
        mimeType: String,
        aiSettings: AiSettings,
        mealWeightGrams: Double?
    ): CarboAnalysisResponse {
        val apiKey = aiSettings.apiKey.trim()
        require(apiKey.isNotEmpty()) {
            "Nenhuma chave de API configurada. Abra as Configurações (ícone de engrenagem) e informe sua chave."
        }

        val model = aiSettings.model.trim().ifEmpty { aiSettings.provider.defaultModel }
        require(model.isNotEmpty()) {
            "Informe o nome do modelo nas Configurações antes de analisar."
        }

        val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
        val prompt = buildNutritionPrompt(mealWeightGrams)

        val rawModelText = when (aiSettings.provider) {
            AiProvider.GEMINI -> callGemini(
                apiKey = apiKey,
                model = model,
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

        return parseCarboResponse(rawModelText)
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

        httpClient.newCall(request).execute().use { response ->
            val bodyText = response.body.string()
            if (!response.isSuccessful) {
                throw IOException(extractApiErrorMessage(response.code, bodyText))
            }
            return "Conectado diretamente à API ${aiSettings.provider.displayName} (HTTP ${response.code})."
        }
    }

    /**
     * Chama a API REST oficial do Google Gemini usando Structured Outputs (`responseSchema`)
     * e autenticação via cabeçalho `x-goog-api-key`.
     */
    private fun callGemini(
        apiKey: String,
        model: String,
        mimeType: String,
        base64Image: String,
        prompt: String
    ): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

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
                put("temperature", 0.2)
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

        val responseJson = executeJsonRequest(request)
        val candidates = responseJson["candidates"]?.jsonArray
            ?: throw IOException("A resposta do Gemini não trouxe candidatos válidos.")
        val parts = candidates.firstOrNull()
            ?.jsonObject?.get("content")
            ?.jsonObject?.get("parts")
            ?.jsonArray
            ?: throw IOException("A resposta do Gemini veio vazia.")

        return parts.firstOrNull()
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
            put("max_tokens", 1024)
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

    private fun executeJsonRequest(request: Request): JsonObject {
        httpClient.newCall(request).execute().use { response ->
            val bodyText = response.body.string()
            if (!response.isSuccessful) {
                throw IOException(extractApiErrorMessage(response.code, bodyText))
            }
            return json.parseToJsonElement(bodyText).jsonObject
        }
    }

    /**
     * Limpa eventuais cercas Markdown (```json ... ```) e desserializa para [CarboAnalysisResponse].
     */
    private fun parseCarboResponse(rawText: String): CarboAnalysisResponse {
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
            else -> "Erro HTTP $statusCode da API de IA. ${parsedDetail ?: bodyText.take(180)}".trim()
        }
    }

    private fun buildNutritionPrompt(mealWeightGrams: Double?): String {
        val weightInstruction = mealWeightGrams
            ?.takeIf { it > 0.0 }
            ?.let { weight ->
                val formatted = String.format(Locale.US, "%.0f", weight)
                "\nO usuário informou que o peso total aproximado do prato é de ${formatted}g. Use esse peso como referência principal para distribuir proporcionalmente as gramaturas de cada alimento."
            }
            .orEmpty()

        return """
Você é um nutricionista especializado em contagem de carboidratos (referência TACO/TBCA brasileira).
Analise a foto da refeição, identifique todos os alimentos visíveis e estime a quantidade de carboidratos em gramas.$weightInstruction

Regras:
- Responda em português do Brasil.
- Quando houver incerteza sobre o volume, informe uma estimativa clara na porção (ex: "150g (4 colheres de sopa)" ou "120g a 160g").
- `total_carbs_grams` deve corresponder à soma aproximada de `carbs_grams` dos alimentos identificados.
- `confidence` deve ser exatamente "alta", "media" ou "baixa".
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
  "notes": "Estimativa visual aproximada."
}
        """.trimIndent()
    }

    private fun buildGeminiResponseSchema(): JsonObject = buildJsonObject {
        put("type", "OBJECT")
        put("properties", buildJsonObject {
            put("total_carbs_grams", buildJsonObject { put("type", "NUMBER") })
            put("confidence", buildJsonObject { put("type", "STRING") })
            put("notes", buildJsonObject { put("type", "STRING") })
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
            JsonPrimitive("confidence")
        )))
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val OPENAI_CHAT_URL = "https://api.openai.com/v1/chat/completions"
        private const val ANTHROPIC_MESSAGES_URL = "https://api.anthropic.com/v1/messages"
        private const val ANTHROPIC_VERSION = "2023-06-01"

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
