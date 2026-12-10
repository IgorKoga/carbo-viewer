package com.IgorKoga.carboviewer

import com.IgorKoga.carboviewer.data.model.BrazilianFoodItem
import com.IgorKoga.carboviewer.data.model.MealCompositionPreset
import com.IgorKoga.carboviewer.data.repository.BrazilianFoodRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes unitários para os cálculos de carboidratos com a base brasileira (TACO/TBCA).
 */
class BrazilianFoodRepositoryTest {

    private val sampleFoods = listOf(
        BrazilianFoodItem("arroz_branco_cozido", "Arroz branco cozido", "Cereais", 28.1, "TACO"),
        BrazilianFoodItem("feijao_carioca_cozido", "Feijão carioca cozido", "Leguminosas", 13.6, "TACO"),
        BrazilianFoodItem("carne_bovina_grelhada", "Carne bovina grelhada", "Carnes", 0.0, "TACO"),
        BrazilianFoodItem("alface_crua", "Alface crua", "Hortaliças", 1.7, "TACO"),
        BrazilianFoodItem("tomate_cru", "Tomate cru", "Hortaliças", 3.1, "TACO")
    )

    private val repository = BrazilianFoodRepository(foodsLoader = { sampleFoods })

    @Test
    fun `calculateCarbs scales linearly with weight in grams`() {
        val arroz = sampleFoods.first()
        // 150g de arroz branco cozido (28.1g carb / 100g) = 42.15g
        assertEquals(42.15, arroz.calculateCarbs(150.0), 0.001)
        assertEquals(0.0, arroz.calculateCarbs(0.0), 0.001)
    }

    @Test
    fun `estimateMealFromTotalWeight distributes PF proportions accurately`() {
        val entries = repository.estimateMealFromTotalWeight(
            totalGrams = 500.0,
            preset = MealCompositionPreset.BRAZILIAN_PF
        )

        val totalGrams = entries.sumOf { it.grams }
        val totalCarbs = entries.sumOf { it.carbsGrams }

        // 500g total: 200g arroz (56.2g) + 100g feijão (13.6g) + 125g carne (0g) + 40g alface (0.68g) + 35g tomate (1.085g)
        assertEquals(500.0, totalGrams, 0.01)
        assertEquals(71.565, totalCarbs, 0.01)
    }

    @Test
    fun `searchFoods filters by name and category case-insensitively`() {
        val result = repository.searchFoods("feijão")
        assertEquals(1, result.size)
        assertTrue(result.first().id == "feijao_carioca_cozido")
    }

    @Test
    fun `searchFoods ignora acentos e cedilha no nome e na categoria`() {
        val byNameWithoutAccent = repository.searchFoods("feijao")
        assertEquals(1, byNameWithoutAccent.size)
        assertEquals("feijao_carioca_cozido", byNameWithoutAccent.first().id)

        val byCategoryWithoutCedilla = repository.searchFoods("hortalicas")
        assertEquals(2, byCategoryWithoutCedilla.size)
    }
}
