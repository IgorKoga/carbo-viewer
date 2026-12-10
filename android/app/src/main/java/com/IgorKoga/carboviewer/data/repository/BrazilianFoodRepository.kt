package com.IgorKoga.carboviewer.data.repository

import android.content.Context
import com.IgorKoga.carboviewer.data.model.BrazilianFoodItem
import com.IgorKoga.carboviewer.data.model.MealCompositionPreset
import com.IgorKoga.carboviewer.data.model.MealItemEntry
import kotlinx.serialization.json.Json
import java.text.Normalizer
import java.util.Locale

/**
 * Carrega a base brasileira de alimentos (`assets/taco_foods.json`) e realiza
 * cálculos de carboidratos a partir do peso aproximado em gramas.
 */
class BrazilianFoodRepository(
    private val foodsLoader: () -> List<BrazilianFoodItem>
) {

    constructor(context: Context) : this(
        foodsLoader = { loadFromAssets(context) }
    )

    private val cachedFoods: List<BrazilianFoodItem> by lazy { foodsLoader() }
    private val sortedFoods: List<BrazilianFoodItem> by lazy {
        cachedFoods.sortedBy { normalizeForSearch(it.name) }
    }

    /** Retorna todos os alimentos da base TACO/TBCA ordenados alfabeticamente. */
    fun getAllFoods(): List<BrazilianFoodItem> = sortedFoods

    /**
     * Filtra alimentos pelo nome ou categoria, ignorando acentos, cedilha e maiúsculas
     * (ex: buscar "feijao", "pao" ou "acai" encontra "Feijão", "Pão" e "Açaí").
     */
    fun searchFoods(query: String): List<BrazilianFoodItem> {
        val normalizedQuery = normalizeForSearch(query)
        if (normalizedQuery.isEmpty()) return sortedFoods
        return sortedFoods.filter { item ->
            normalizeForSearch(item.name).contains(normalizedQuery) ||
                normalizeForSearch(item.category).contains(normalizedQuery)
        }
    }

    /**
     * Estima os carboidratos de uma refeição completa usando apenas seu peso total em [totalGrams]
     * e a distribuição proporcional do [preset] escolhido.
     */
    fun estimateMealFromTotalWeight(
        totalGrams: Double,
        preset: MealCompositionPreset
    ): List<MealItemEntry> {
        if (totalGrams <= 0.0) return emptyList()
        val foodsById = cachedFoods.associateBy { it.id }
        return preset.proportions.mapNotNull { (foodId, ratio) ->
            val food = foodsById[foodId] ?: return@mapNotNull null
            MealItemEntry(
                food = food,
                grams = totalGrams * ratio
            )
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
        val DIACRITICS_REGEX = Regex("\\p{Mn}+")

        fun normalizeForSearch(text: String): String =
            Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
                .replace(DIACRITICS_REGEX, "")
                .lowercase(Locale.ROOT)

        fun loadFromAssets(context: Context): List<BrazilianFoodItem> {
            val rawJson = context.assets.open("taco_foods.json").bufferedReader().use {
                it.readText()
            }
            return json.decodeFromString<List<BrazilianFoodItem>>(rawJson)
        }
    }
}
