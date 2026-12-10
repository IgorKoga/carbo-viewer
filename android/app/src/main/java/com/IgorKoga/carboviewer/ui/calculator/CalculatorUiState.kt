package com.IgorKoga.carboviewer.ui.calculator

import com.IgorKoga.carboviewer.data.model.BrazilianFoodItem
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.model.MealCompositionPreset
import com.IgorKoga.carboviewer.data.model.MealItemEntry

/**
 * Modos de cálculo disponíveis na aba "Por Gramas".
 */
enum class CalculatorMode(val label: String) {
    BY_TOTAL_WEIGHT("Refeição completa"),
    BY_FOOD_ITEMS("Alimento por alimento")
}

/**
 * Estado imutável da tela de cálculo por peso usando a base brasileira TACO/TBCA.
 */
data class CalculatorUiState(
    val mode: CalculatorMode = CalculatorMode.BY_TOTAL_WEIGHT,

    // --- Modo 1: Estimativa pelo peso total aproximado da refeição ---
    val totalWeightInput: String = "400",
    val selectedPreset: MealCompositionPreset = MealCompositionPreset.BRAZILIAN_PF,
    val estimatedEntries: List<MealItemEntry> = emptyList(),

    // --- Modo 2: Montagem alimento por alimento ---
    val searchQuery: String = "",
    val filteredFoods: List<BrazilianFoodItem> = emptyList(),
    val selectedFood: BrazilianFoodItem? = null,
    val foodGramsInput: String = "100",
    val customEntries: List<MealItemEntry> = emptyList(),

    // --- Integração com Insulina Rápida e Feed Particular ---
    val insulinSettings: InsulinSettings = InsulinSettings(),
    val isSaveToFeedDialogOpen: Boolean = false,
    val feedTitleInput: String = "",
    val isSavingToFeed: Boolean = false,
    val feedbackMessage: String? = null
) {
    /** Total de carboidratos (em gramas) no modo atualmente selecionado. */
    val totalCarbsGrams: Double
        get() = activeEntries.sumOf { it.carbsGrams }

    /** Peso total somado (em gramas) no modo atualmente selecionado. */
    val totalMealGrams: Double
        get() = activeEntries.sumOf { it.grams }

    val activeEntries: List<MealItemEntry>
        get() = when (mode) {
            CalculatorMode.BY_TOTAL_WEIGHT -> estimatedEntries
            CalculatorMode.BY_FOOD_ITEMS -> customEntries
        }
}
