package com.IgorKoga.carboviewer.ui.calculator

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.IgorKoga.carboviewer.data.model.BrazilianFoodItem
import com.IgorKoga.carboviewer.data.model.DetectedFood
import com.IgorKoga.carboviewer.data.model.MealCompositionPreset
import com.IgorKoga.carboviewer.data.model.MealFeedAnalytics
import com.IgorKoga.carboviewer.data.model.MealItemEntry
import com.IgorKoga.carboviewer.data.repository.BrazilianFoodRepository
import com.IgorKoga.carboviewer.data.repository.CarboRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * ViewModel da calculadora offline baseada na Tabela Brasileira de Composição de Alimentos (TACO).
 */
class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BrazilianFoodRepository(context = application.applicationContext)
    private val carboRepository = CarboRepository(context = application.applicationContext)

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    /** Atualiza o fator de insulina rápida quando o usuário volta das Configurações. */
    fun refreshInsulinSettings() {
        val latest = carboRepository.loadInsulinSettings()
        _uiState.update { current ->
            if (current.insulinSettings == latest) current else current.copy(insulinSettings = latest)
        }
    }

    private fun createInitialState(): CalculatorUiState {
        val allFoods = repository.getAllFoods()
        val initialWeight = 400.0
        val initialPreset = MealCompositionPreset.BRAZILIAN_PF
        return CalculatorUiState(
            totalWeightInput = "400",
            selectedPreset = initialPreset,
            estimatedEntries = repository.estimateMealFromTotalWeight(initialWeight, initialPreset),
            filteredFoods = allFoods,
            selectedFood = allFoods.firstOrNull { it.id == "arroz_branco_cozido" } ?: allFoods.firstOrNull(),
            insulinSettings = carboRepository.loadInsulinSettings()
        )
    }

    fun onModeSelected(mode: CalculatorMode) {
        _uiState.update { it.copy(mode = mode, feedbackMessage = null) }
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

    // --- Salvar no Feed Particular ---

    fun openSaveToFeedDialog() {
        val current = _uiState.value
        if (current.activeEntries.isEmpty() || current.isSavingToFeed) return
        _uiState.update {
            it.copy(
                isSaveToFeedDialogOpen = true,
                feedTitleInput = MealFeedAnalytics.suggestMealTitle()
            )
        }
    }

    fun onFeedTitleChange(value: String) {
        _uiState.update { it.copy(feedTitleInput = value.take(60)) }
    }

    fun dismissSaveToFeedDialog() {
        if (_uiState.value.isSavingToFeed) return
        _uiState.update { it.copy(isSaveToFeedDialogOpen = false) }
    }

    fun confirmSaveToFeed() {
        val current = _uiState.value
        val entries = current.activeEntries
        if (entries.isEmpty() || current.isSavingToFeed) return

        val foods = entries.map { entry ->
            DetectedFood(
                name = entry.food.name,
                estimatedPortion = String.format(Locale.getDefault(), "%.0fg", entry.grams),
                carbsGrams = entry.carbsGrams
            )
        }
        val insulinUnits = current.insulinSettings.calculateRapidInsulinUnits(current.totalCarbsGrams)
        val sourceNote = when (current.mode) {
            CalculatorMode.BY_TOTAL_WEIGHT -> "Calculado offline pelo peso total (${current.selectedPreset.title})."
            CalculatorMode.BY_FOOD_ITEMS -> "Calculado offline alimento por alimento (Base TACO)."
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingToFeed = true) }
            carboRepository.saveManualMealToFeed(
                title = current.feedTitleInput,
                totalCarbsGrams = current.totalCarbsGrams,
                mealWeightGrams = current.totalMealGrams,
                foods = foods,
                userObservation = sourceNote,
                estimatedInsulinUnits = insulinUnits
            )
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSavingToFeed = false,
                            isSaveToFeedDialogOpen = false,
                            feedbackMessage = "Refeição salva no Feed Particular."
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSavingToFeed = false,
                            isSaveToFeedDialogOpen = false,
                            feedbackMessage = "Não foi possível salvar no feed."
                        )
                    }
                }
        }
    }

    fun dismissFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }
}
