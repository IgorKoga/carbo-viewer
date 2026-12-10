package com.IgorKoga.carboviewer

import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import com.IgorKoga.carboviewer.data.model.DetectedFood
import com.IgorKoga.carboviewer.data.model.MealHealthRating
import com.IgorKoga.carboviewer.data.network.DirectAiAnalyzer
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarboAnalysisAndPromptTest {

    private val analyzer = DirectAiAnalyzer()

    @Test
    fun `MealHealthRating mapeia valores canonicos e simbolos corretos`() {
        assertEquals(MealHealthRating.HEALTHY, MealHealthRating.fromRaw("saudavel"))
        assertEquals(MealHealthRating.MODERATE, MealHealthRating.fromRaw("moderada"))
        assertEquals(MealHealthRating.UNHEALTHY, MealHealthRating.fromRaw("pouco_saudavel"))

        assertEquals("✅", MealHealthRating.HEALTHY.symbol)
        assertEquals("⚠️", MealHealthRating.MODERATE.symbol)
        assertEquals("❗", MealHealthRating.UNHEALTHY.symbol)
    }

    @Test
    fun `MealHealthRating tolera acentos maiusculas espacos e emojis diretos`() {
        assertEquals(MealHealthRating.HEALTHY, MealHealthRating.fromRaw("Saudável"))
        assertEquals(MealHealthRating.HEALTHY, MealHealthRating.fromRaw("✅"))
        assertEquals(MealHealthRating.MODERATE, MealHealthRating.fromRaw("Atenção"))
        assertEquals(MealHealthRating.MODERATE, MealHealthRating.fromRaw("⚠️"))
        assertEquals(MealHealthRating.UNHEALTHY, MealHealthRating.fromRaw("Pouco saudável"))
        assertEquals(MealHealthRating.UNHEALTHY, MealHealthRating.fromRaw("❗"))
        assertEquals(MealHealthRating.UNHEALTHY, MealHealthRating.fromRaw("ruim"))

        assertNull(MealHealthRating.fromRaw(null))
        assertNull(MealHealthRating.fromRaw("   "))
        assertNull(MealHealthRating.fromRaw("desconhecido"))
    }

    @Test
    fun `prompt inclui observacao do usuario quando preenchida`() {
        val observation = "Tem feijão por baixo da farofa e tomei 4 copos de refrigerante conquista guaraná"
        val prompt = analyzer.buildNutritionPrompt(
            mealWeightGrams = 420.0,
            mealObservation = observation
        )

        assertTrue(prompt.contains("420g"))
        assertTrue(prompt.contains(observation))
        assertTrue(prompt.contains("Observações adicionais informadas pelo usuário"))
        assertTrue(prompt.contains("health_rating"))
        assertTrue(prompt.contains("pouco_saudavel"))
    }

    @Test
    fun `prompt omite bloco de observacao quando em branco`() {
        val prompt = analyzer.buildNutritionPrompt(
            mealWeightGrams = null,
            mealObservation = "   "
        )

        assertFalse(prompt.contains("Observações adicionais informadas pelo usuário"))
        assertTrue(prompt.contains("health_rating"))
        assertTrue(prompt.contains("health_summary"))
    }

    @Test
    fun `schema do Gemini exige health_rating com enum valido e health_summary`() {
        val schema = analyzer.buildGeminiResponseSchema()
        val properties = schema["properties"]!!.jsonObject
        val healthRatingEnum = properties["health_rating"]!!.jsonObject["enum"]!!.jsonArray
            .map { it.jsonPrimitive.content }
        val requiredFields = schema["required"]!!.jsonArray.map { it.jsonPrimitive.content }

        assertEquals(listOf("saudavel", "moderada", "pouco_saudavel"), healthRatingEnum)
        assertTrue(properties.containsKey("health_summary"))
        assertTrue(requiredFields.contains("health_rating"))
        assertTrue(requiredFields.contains("health_summary"))
    }

    @Test
    fun `parseCarboResponse desserializa classificacao de saude e aceita respostas legadas sem ela`() {
        val rawWithHealth = """
            ```json
            {
              "total_carbs_grams": 138.0,
              "foods": [
                {
                  "name": "Refrigerante Conquista Guaraná",
                  "estimated_portion": "4 copos (800ml)",
                  "carbs_grams": 84.0
                }
              ],
              "confidence": "alta",
              "notes": "Inclui bebida informada nas observações.",
              "health_rating": "pouco_saudavel",
              "health_summary": "Alto teor de açúcares simples devido aos 4 copos de refrigerante."
            }
            ```
        """.trimIndent()

        val parsed = analyzer.parseCarboResponse(rawWithHealth)
        assertEquals(138.0, parsed.totalCarbsGrams, 0.001)
        assertEquals(MealHealthRating.UNHEALTHY, parsed.resolvedHealthRating)
        assertEquals(
            "Alto teor de açúcares simples devido aos 4 copos de refrigerante.",
            parsed.healthSummary
        )

        val legacyJson = """
            {
              "total_carbs_grams": 45.0,
              "foods": [],
              "confidence": "media"
            }
        """.trimIndent()

        val parsedLegacy = analyzer.parseCarboResponse(legacyJson)
        assertEquals(45.0, parsedLegacy.totalCarbsGrams, 0.001)
        assertNull(parsedLegacy.resolvedHealthRating)
        assertNull(parsedLegacy.healthSummary)
    }

    @Test
    fun `edicao e remocao manual de alimentos recalcula totalCarbsGrams corretamente`() {
        val original = CarboAnalysisResponse(
            totalCarbsGrams = 56.0,
            foods = listOf(
                DetectedFood("Arroz branco", "150g", 42.0),
                DetectedFood("Feijão carioca", "100g", 14.0)
            ),
            confidence = "alta"
        )

        val edited = original.withEditedFood(
            index = 0,
            name = "Arroz integral",
            estimatedPortion = "100g",
            carbsGrams = 25.8
        )
        assertEquals(39.8, edited.totalCarbsGrams, 0.001)
        assertEquals("Arroz integral", edited.foods[0].name)
        assertEquals("100g", edited.foods[0].estimatedPortion)

        val afterRemove = edited.withoutFoodAt(1)
        assertEquals(1, afterRemove.foods.size)
        assertEquals(25.8, afterRemove.totalCarbsGrams, 0.001)
    }

    @Test
    fun `Gemini oferece chips de modelos principais Hydrogen Carbon e Neon`() {
        assertEquals("gemini-4-hydrogen", AiProvider.GEMINI.defaultModel)
        assertEquals(
            listOf("gemini-4-hydrogen", "gemini-4-carbon", "gemini-4-neon"),
            AiProvider.GEMINI.suggestedModels
        )
    }
}
