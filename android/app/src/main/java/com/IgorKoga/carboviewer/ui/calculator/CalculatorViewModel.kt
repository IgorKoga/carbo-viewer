package com.IgorKoga.carboviewer.ui.calculator

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.IgorKoga.carboviewer.data.model.BrazilianFoodItem
import com.IgorKoga.carboviewer.data.model.MealCompositionPreset
import com.IgorKoga.carboviewer.data.model.MealItemEntry
import com.IgorKoga.carboviewer.data.repository.BrazilianFoodRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel da calculadora offline baseada na Tabela Brasileira de Composição de Alimentos (TACO).
 */
class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BrazilianFoodRepository(context = application.applicationContext)

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private fun createInitialState(): CalculatorUiState {
        val allFoods = repository.getAllFoods()
        val initialWeight = 400.0
        val initialPreset = MealCompositionPreset.BRAZILIAN_PF
        return CalculatorUiState(
            totalWeightInput = "400",
            selectedPreset = initialPreset,
            estimatedEntries = repository.estimateMealFromTotalWeight(initialWeight, initialPreset),
            filteredFoods = allFoods,
            selectedFood = allFoods.firstOrNull { it.id == "arroz_branco_cozido" } ?: allFoods.firstOrNull()
        )
    }

    fun onModeSelected(mode: CalculatorMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun onTotalWeightChange(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' || it == ',' }
        val parsedGrams = sanitized.replace(',', '.').toDoubleOrNull() ?: 0.0
        _uiState.update { current ->
            current.copy(
                totalWeightInput = sanitized,
                estimatedEntries = repository.estimateMealFromTotalWeight(
                    totalGrams = parsedGrams,
                    preset = current.selectedPreset
                )
            )
        }
    }

    fun onPresetSelected(preset: MealCompositionPreset) {
        _uiState.update { current ->
            val parsedGrams = current.totalWeightInput.replace(',', '.').toDoubleOrNull() ?: 0.0
            current.copy(
                selectedPreset = preset,
                estimatedEntries = repository.estimateMealFromTotalWeight(
                    totalGrams = parsedGrams,
                    preset = preset
                )
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        val filtered = repository.searchFoods(query)
        _uiState.update { current ->
            val updatedSelection = if (current.selectedFood in filtered) {
                current.selectedFood
            } else {
                filtered.firstOrNull()
            }
            current.copy(
                searchQuery = query,
                filteredFoods = filtered,
                selectedFood = updatedSelection
            )
        }
    }

    fun onFoodSelected(food: BrazilianFoodItem) {
        _uiState.update { it.copy(selectedFood = food) }
    }

    fun onFoodGramsChange(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update { it.copy(foodGramsInput = sanitized) }
    }

    fun addSelectedFoodToMeal() {
        _uiState.update { current ->
            val food = current.selectedFood ?: return@update current
            val grams = current.foodGramsInput.replace(',', '.').toDoubleOrNull()
            if (grams == null || grams <= 0.0) return@update current

            // Se o alimento já estiver no prato, soma a nova quantidade em gramas
            val existingIndex = current.customEntries.indexOfFirst { it.food.id == food.id }
            val updatedEntries = if (existingIndex >= 0) {
                current.customEntries.mapIndexed { index, entry ->
                    if (index == existingIndex) entry.copy(grams = entry.grams + grams) else entry
                }
            } else {
                current.customEntries + MealItemEntry(food = food, grams = grams)
            }

            current.copy(customEntries = updatedEntries)
        }
    }

    fun removeCustomEntry(foodId: String) {
        _uiState.update { current ->
            current.copy(
                customEntries = current.customEntries.filterNot { it.food.id == foodId }
            )
        }
    }

    fun clearCustomMeal() {
        _uiState.update { it.copy(customEntries = emptyList()) }
    }
}
