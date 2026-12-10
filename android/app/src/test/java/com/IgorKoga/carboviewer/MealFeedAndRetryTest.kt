package com.IgorKoga.carboviewer

import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.model.FeedPeriodFilter
import com.IgorKoga.carboviewer.data.model.MealFeedAnalytics
import com.IgorKoga.carboviewer.data.model.MealFeedEntry
import com.IgorKoga.carboviewer.data.model.MealHealthRating
import com.IgorKoga.carboviewer.data.network.DirectAiAnalyzer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.EOFException
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

class MealFeedAndRetryTest {

    private val zone = ZoneId.of("America/Sao_Paulo")
    private val ptBr = Locale.forLanguageTag("pt-BR")

    private fun epochAt(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDate.of(year, month, day)
            .atTime(hour, minute)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

    @Test
    fun `filterEntries e summarize filtram corretamente por periodo semanal e classificacao`() {
        val now = epochAt(2026, 12, 8, 15, 0)
        val entries = listOf(
            MealFeedEntry(
                id = "today",
                title = "Almoço",
                createdAtEpochMs = epochAt(2026, 12, 8, 12, 30),
                totalCarbsGrams = 50.0,
                healthRating = "saudavel"
            ),
            MealFeedEntry(
                id = "3days_ago",
                title = "Jantar",
                createdAtEpochMs = epochAt(2026, 12, 5, 20, 0),
                totalCarbsGrams = 110.0,
                healthRating = "pouco_saudavel"
            ),
            MealFeedEntry(
                id = "12days_ago",
                title = "Lanche",
                createdAtEpochMs = epochAt(2026, 11, 26, 16, 0),
                totalCarbsGrams = 40.0,
                healthRating = "moderada"
            )
        )

        val weekEntries = MealFeedAnalytics.filterEntries(
            entries = entries,
            period = FeedPeriodFilter.THIS_WEEK,
            nowEpochMs = now,
            zoneId = zone
        )
        assertEquals(listOf("today", "3days_ago"), weekEntries.map { it.id })

        val weekSummary = MealFeedAnalytics.summarize(weekEntries)
        assertEquals(2, weekSummary.mealCount)
        assertEquals(160.0, weekSummary.totalCarbsGrams, 0.001)
        assertEquals(80.0, weekSummary.averageCarbsGrams, 0.001)
        assertEquals(1, weekSummary.healthyCount)
        assertEquals(0, weekSummary.moderateCount)
        assertEquals(1, weekSummary.unhealthyCount)

        val unhealthyOnly = MealFeedAnalytics.filterEntries(
            entries = entries,
            period = FeedPeriodFilter.LAST_90_DAYS,
            healthFilter = MealHealthRating.UNHEALTHY,
            nowEpochMs = now,
            zoneId = zone
        )
        assertEquals(listOf("3days_ago"), unhealthyOnly.map { it.id })
    }

    @Test
    fun `pruneExpired mantem refeicoes dentro de 90 dias e remove mais antigas`() {
        val now = epochAt(2026, 12, 8, 15, 0)
        val todayEntry = MealFeedEntry(
            id = "today",
            title = "Almoço",
            createdAtEpochMs = epochAt(2026, 12, 8, 12, 0),
            totalCarbsGrams = 50.0
        )
        // 89 dias antes de 08/12/2026 = 10/09/2026 (ainda dentro da janela de 90 dias)
        val day90Entry = MealFeedEntry(
            id = "day_90",
            title = "Jantar limite",
            createdAtEpochMs = epochAt(2026, 9, 10, 19, 0),
            totalCarbsGrams = 60.0
        )
        // 90 dias antes de 08/12/2026 = 09/09/2026 (91º dia -> deve expirar)
        val expiredEntry = MealFeedEntry(
            id = "expired_91",
            title = "Refeição expirada",
            createdAtEpochMs = epochAt(2026, 9, 9, 23, 59),
            totalCarbsGrams = 70.0
        )

        val pruned = MealFeedAnalytics.pruneExpired(
            entries = listOf(expiredEntry, day90Entry, todayEntry),
            nowEpochMs = now,
            zoneId = zone
        )

        assertEquals(listOf("today", "day_90"), pruned.map { it.id })
    }

    @Test
    fun `desserializacao do feed ignora campo legado photo_path sem erro`() {
        val legacyJson = """
            {
              "id": "legacy-1",
              "title": "Almoço",
              "created_at_epoch_ms": 1796742000000,
              "photo_path": "/data/user/0/app/files/meal_feed_photos/meal_1.jpg",
              "total_carbs_grams": 54.5,
              "health_rating": "saudavel"
            }
        """.trimIndent()

        val json = Json { ignoreUnknownKeys = true }
        val entry = json.decodeFromString<MealFeedEntry>(legacyJson)
        assertEquals("legacy-1", entry.id)
        assertEquals(54.5, entry.totalCarbsGrams, 0.001)
        assertEquals(MealHealthRating.HEALTHY, entry.resolvedHealthRating)
    }

    @Test
    fun `groupByDay rotula Hoje Ontem e data formatada`() {
        val now = epochAt(2026, 12, 8, 15, 0)
        val entries = listOf(
            MealFeedEntry(id = "1", title = "Almoço", createdAtEpochMs = epochAt(2026, 12, 8, 12, 0), totalCarbsGrams = 45.0),
            MealFeedEntry(id = "2", title = "Jantar", createdAtEpochMs = epochAt(2026, 12, 7, 19, 30), totalCarbsGrams = 60.0),
            MealFeedEntry(id = "3", title = "Almoço", createdAtEpochMs = epochAt(2026, 12, 5, 13, 0), totalCarbsGrams = 70.0)
        )

        val sections = MealFeedAnalytics.groupByDay(entries, nowEpochMs = now, zoneId = zone, locale = ptBr)
        assertEquals(3, sections.size)
        assertEquals("Hoje", sections[0].headerLabel)
        assertEquals("Ontem", sections[1].headerLabel)
        assertTrue(sections[2].headerLabel.contains("05"))
    }

    @Test
    fun `suggestMealTitle sugere periodo coerente com o horario`() {
        assertEquals("Café da manhã", MealFeedAnalytics.suggestMealTitle(epochAt(2026, 12, 8, 8, 0), zone))
        assertEquals("Almoço", MealFeedAnalytics.suggestMealTitle(epochAt(2026, 12, 8, 12, 30), zone))
        assertEquals("Lanche da tarde", MealFeedAnalytics.suggestMealTitle(epochAt(2026, 12, 8, 16, 0), zone))
        assertEquals("Jantar", MealFeedAnalytics.suggestMealTitle(epochAt(2026, 12, 8, 20, 0), zone))
        assertEquals("Lanche / Ceia", MealFeedAnalytics.suggestMealTitle(epochAt(2026, 12, 8, 23, 30), zone))
    }

    @Test
    fun `DirectAiAnalyzer recupera automaticamente quando primeira requisicao falha com IOException`() {
        val attempts = AtomicInteger(0)
        val validGeminiBody = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\"total_carbs_grams\":56.0,\"foods\":[{\"name\":\"Arroz\",\"estimated_portion\":\"150g\",\"carbs_grams\":42.0}],\"confidence\":\"alta\",\"health_rating\":\"saudavel\",\"health_summary\":\"Prato equilibrado.\"}"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val current = attempts.incrementAndGet()
                if (current == 1) {
                    throw EOFException("Simulated stale/cold connection drop on first request")
                }
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(validGeminiBody.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val analyzer = DirectAiAnalyzer(httpClient = client, sleepMs = {})
        val result = analyzer.analyzePlate(
            imageBytes = byteArrayOf(1, 2, 3, 4),
            mimeType = "image/jpeg",
            aiSettings = AiSettings(
                provider = AiProvider.GEMINI,
                model = "gemini-2.5-flash",
                apiKey = "test-key"
            ),
            mealWeightGrams = 400.0
        )

        assertEquals(2, attempts.get())
        assertEquals(56.0, result.totalCarbsGrams, 0.001)
        assertEquals(MealHealthRating.HEALTHY, result.resolvedHealthRating)
    }

    @Test
    fun `DirectAiAnalyzer recupera automaticamente de HTTP 503 transitorio na primeira chamada`() {
        val attempts = AtomicInteger(0)
        val validOpenAiBody = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\"total_carbs_grams\":80.0,\"foods\":[],\"confidence\":\"media\",\"health_rating\":\"moderada\",\"health_summary\":\"Porção grande de carboidratos.\"}"
                  }
                }
              ]
            }
        """.trimIndent()

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val current = attempts.incrementAndGet()
                if (current == 1) {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(503)
                        .message("Service Unavailable")
                        .body("""{"error":{"message":"Temporarily unavailable"}}""".toResponseBody("application/json".toMediaType()))
                        .build()
                } else {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(validOpenAiBody.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            }
            .build()

        val analyzer = DirectAiAnalyzer(httpClient = client, sleepMs = {})
        val result = analyzer.analyzePlate(
            imageBytes = byteArrayOf(1, 2, 3),
            mimeType = "image/jpeg",
            aiSettings = AiSettings(
                provider = AiProvider.OPENAI,
                model = "gpt-4o-mini",
                apiKey = "test-key"
            ),
            mealWeightGrams = null
        )

        assertEquals(2, attempts.get())
        assertEquals(80.0, result.totalCarbsGrams, 0.001)
        assertEquals(MealHealthRating.MODERATE, result.resolvedHealthRating)
    }

    @Test
    fun `DirectAiAnalyzer nao faz retry em HTTP 401 de chave invalida`() {
        val attempts = AtomicInteger(0)
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                attempts.incrementAndGet()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(401)
                    .message("Unauthorized")
                    .body("""{"error":{"message":"Invalid API key"}}""".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val analyzer = DirectAiAnalyzer(httpClient = client, sleepMs = {})
        try {
            analyzer.analyzePlate(
                imageBytes = byteArrayOf(1, 2, 3),
                mimeType = "image/jpeg",
                aiSettings = AiSettings(
                    provider = AiProvider.OPENAI,
                    model = "gpt-4o-mini",
                    apiKey = "bad-key"
                ),
                mealWeightGrams = null
            )
            fail("Era esperada IOException para HTTP 401")
        } catch (ex: IOException) {
            assertEquals(1, attempts.get())
            assertTrue(ex.message.orEmpty().contains("401"))
        }
    }

    @Test
    fun `Gemini alterna automaticamente para modelo de fallback quando modelo principal retorna HTTP 503`() {
        val requestedModels = mutableListOf<String>()
        val validGeminiBody = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\"total_carbs_grams\":62.0,\"foods\":[{\"name\":\"Arroz\",\"estimated_portion\":\"150g\",\"carbs_grams\":42.0}],\"confidence\":\"alta\",\"health_rating\":\"saudavel\",\"health_summary\":\"Refeição equilibrada.\"}"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val path = chain.request().url.encodedPath
                val modelName = path.substringAfter("/models/").substringBefore(":")
                requestedModels.add(modelName)

                if (modelName == "gemini-4-hydrogen") {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(503)
                        .message("Service Unavailable")
                        .body("""{"error":{"message":"This model is currently experiencing high demand."}}""".toResponseBody("application/json".toMediaType()))
                        .build()
                } else {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(validGeminiBody.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            }
            .build()

        val analyzer = DirectAiAnalyzer(httpClient = client, maxTransientRetries = 1, sleepMs = {})
        val result = analyzer.analyzePlate(
            imageBytes = byteArrayOf(1, 2, 3),
            mimeType = "image/jpeg",
            aiSettings = AiSettings(
                provider = AiProvider.GEMINI,
                model = "gemini-4-hydrogen",
                apiKey = "test-key"
            ),
            mealWeightGrams = null
        )

        assertEquals(
            listOf("gemini-4-hydrogen", "gemini-4-hydrogen", "gemini-3.5-flash-lite"),
            requestedModels
        )
        assertEquals(62.0, result.totalCarbsGrams, 0.001)
    }

    @Test
    fun `Gemini 4 envia thinkingLevel LOW sem temperature e ignora partes thought na resposta`() {
        var capturedRequestBody = ""
        val geminiResponseWithThought = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "thought": true,
                        "text": "Raciocínio interno do modelo..."
                      },
                      {
                        "text": "{\"total_carbs_grams\":48.0,\"foods\":[{\"name\":\"Batata doce\",\"estimated_portion\":\"200g\",\"carbs_grams\":48.0}],\"confidence\":\"alta\",\"health_rating\":\"saudavel\",\"health_summary\":\"Carboidrato complexo com fibras.\"}"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val buffer = Buffer()
                chain.request().body?.writeTo(buffer)
                capturedRequestBody = buffer.readUtf8()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(geminiResponseWithThought.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val analyzer = DirectAiAnalyzer(httpClient = client, sleepMs = {})
        val result = analyzer.analyzePlate(
            imageBytes = byteArrayOf(1, 2, 3),
            mimeType = "image/jpeg",
            aiSettings = AiSettings(
                provider = AiProvider.GEMINI,
                model = "gemini-4-hydrogen",
                apiKey = "test-key"
            ),
            mealWeightGrams = null
        )

        val parsedRequest = Json.parseToJsonElement(capturedRequestBody).jsonObject
        val generationConfig = parsedRequest["generationConfig"]!!.jsonObject
        assertFalse(generationConfig.containsKey("temperature"))
        assertEquals(
            "LOW",
            generationConfig["thinkingConfig"]!!.jsonObject["thinkingLevel"]!!.jsonPrimitive.content
        )
        assertEquals(48.0, result.totalCarbsGrams, 0.001)
        assertEquals(MealHealthRating.HEALTHY, result.resolvedHealthRating)
    }
}
