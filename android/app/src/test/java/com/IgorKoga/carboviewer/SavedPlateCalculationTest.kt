package com.IgorKoga.carboviewer

import com.IgorKoga.carboviewer.data.model.DailyMealSession
import com.IgorKoga.carboviewer.data.model.PlateFoodItem
import com.IgorKoga.carboviewer.data.model.PlateItemMeasureMode
import com.IgorKoga.carboviewer.data.model.PlateNutritionCalculator
import com.IgorKoga.carboviewer.data.model.SavedPlate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedPlateCalculationTest {

    @Test
    fun `calcula carboidratos misturando gramas e unidades`() {
        val plate = SavedPlate(
            id = "p1",
            name = "Almoço simples",
            items = listOf(
                PlateFoodItem(
                    id = "i1",
                    name = "Arroz branco cozido",
                    carbsPer100g = 28.1,
                    measureMode = PlateItemMeasureMode.GRAMS,
                    grams = 150.0
                ),
                PlateFoodItem(
                    id = "i2",
                    name = "Carne bovina grelhada",
                    carbsPer100g = 0.0,
                    measureMode = PlateItemMeasureMode.UNITS,
                    unitCount = 2.0,
                    unitName = "bife médio",
                    gramsPerUnit = 100.0
                ),
                PlateFoodItem(
                    id = "i3",
                    name = "Feijão carioca cozido",
                    carbsPer100g = 13.6,
                    measureMode = PlateItemMeasureMode.UNITS,
                    unitCount = 1.0,
                    unitName = "concha média",
                    gramsPerUnit = 100.0
                )
            )
        )

        val result = PlateNutritionCalculator.calculate(plate)

        // Arroz: 150 * 28.1 / 100 = 42.15; Bife: 0.0; Feijão: 100 * 13.6 / 100 = 13.6
        assertEquals(450.0, result.totalGrams, 0.01)
        assertEquals(55.75, result.totalCarbsGrams, 0.01)
        assertFalse(result.missingTotalWeightForAutoItems)
    }

    @Test
    fun `distribui peso restante do prato para itens sem peso individual`() {
        val plate = SavedPlate(
            id = "p2",
            name = "PF por peso total",
            targetTotalWeightGrams = 400.0,
            items = listOf(
                PlateFoodItem(
                    id = "i1",
                    name = "Carne bovina grelhada",
                    carbsPer100g = 0.0,
                    measureMode = PlateItemMeasureMode.UNITS,
                    unitCount = 2.0,
                    unitName = "bife médio",
                    gramsPerUnit = 100.0
                ),
                PlateFoodItem(
                    id = "i2",
                    name = "Arroz branco cozido",
                    carbsPer100g = 28.1,
                    measureMode = PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT
                ),
                PlateFoodItem(
                    id = "i3",
                    name = "Feijão carioca cozido",
                    carbsPer100g = 13.6,
                    measureMode = PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT
                )
            )
        )

        val result = PlateNutritionCalculator.calculate(plate)

        // 400g total - 200g dos 2 bifes = 200g restantes -> 100g arroz + 100g feijão
        assertEquals(400.0, result.totalGrams, 0.01)
        assertEquals(41.7, result.totalCarbsGrams, 0.01)
        assertTrue(result.hasAutoWeightItems)
        assertFalse(result.missingTotalWeightForAutoItems)
    }

    @Test
    fun `sinaliza quando faltou informar peso total para itens automaticos`() {
        val plate = SavedPlate(
            id = "p3",
            name = "Sem peso total",
            targetTotalWeightGrams = null,
            items = listOf(
                PlateFoodItem(
                    id = "i1",
                    name = "Arroz branco cozido",
                    carbsPer100g = 28.1,
                    measureMode = PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT
                )
            )
        )

        val result = PlateNutritionCalculator.calculate(plate)

        assertTrue(result.missingTotalWeightForAutoItems)
        assertEquals(0.0, result.totalCarbsGrams, 0.01)
    }

    @Test
    fun `serializa e desserializa prato salvo e sessao diaria`() {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        val plate = SavedPlate(
            id = "plate-1",
            name = "Café da manhã",
            targetTotalWeightGrams = 180.0,
            items = listOf(
                PlateFoodItem(
                    id = "item-1",
                    foodId = "pao_frances",
                    name = "Pão francês",
                    carbsPer100g = 58.6,
                    measureMode = PlateItemMeasureMode.UNITS,
                    unitCount = 2.0,
                    unitName = "unidade",
                    gramsPerUnit = 50.0
                )
            ),
            updatedAtEpochMs = 123456789L
        )

        val encoded = json.encodeToString(plate)
        val decoded = json.decodeFromString<SavedPlate>(encoded)
        assertEquals(plate, decoded)

        val session = DailyMealSession(
            sourcePlateId = plate.id,
            plateName = plate.name,
            targetTotalWeightGrams = plate.targetTotalWeightGrams,
            items = plate.items,
            startedAtEpochMs = 987654321L
        )
        val decodedSession = json.decodeFromString<DailyMealSession>(json.encodeToString(session))
        assertEquals(session, decodedSession)
    }
}
