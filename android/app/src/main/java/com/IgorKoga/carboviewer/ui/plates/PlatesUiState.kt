package com.IgorKoga.carboviewer.ui.plates

import com.IgorKoga.carboviewer.data.model.BrazilianFoodItem
import com.IgorKoga.carboviewer.data.model.DailyMealSession
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.model.PlateCalculationResult
import com.IgorKoga.carboviewer.data.model.PlateFoodItem
import com.IgorKoga.carboviewer.data.model.PlateItemMeasureMode
import com.IgorKoga.carboviewer.data.model.PlateNutritionCalculator
import com.IgorKoga.carboviewer.data.model.SavedPlate

/**
 * Sub-fluxos dentro da aba "Meus Pratos".
 */
enum class PlatesScreenMode {
    /** Lista de pratos salvos pelo usuário. */
    LIST,

    /** Cadastro de um novo prato ou edição do prato modelo salvo. */
    EDITOR,

    /** Repetição de um prato salvo para a refeição de hoje (adição/remoção temporária). */
    DAILY_SESSION
}

/**
 * Origem do alimento ao adicionar um novo item ao prato ou à refeição do dia.
 */
enum class FoodSourceTab(val label: String) {
    TACO("Base TACO"),
    CUSTOM("Outro alimento")
}

/**
 * Estado do formulário de criação/adição de um item (usado tanto no editor quanto na refeição do dia).
 */
data class ItemDraftState(
    val sourceTab: FoodSourceTab = FoodSourceTab.TACO,
    val searchQuery: String = "",
    val filteredFoods: List<BrazilianFoodItem> = emptyList(),
    val selectedFood: BrazilianFoodItem? = null,
    val customNameInput: String = "",
    val customCarbsPer100gInput: String = "",
    val measureMode: PlateItemMeasureMode = PlateItemMeasureMode.GRAMS,
    val gramsInput: String = "100",
    val unitCountInput: String = "1",
    val unitNameInput: String = "unidade",
    val gramsPerUnitInput: String = "100"
) {
    val canAddItem: Boolean
        get() {
            val hasValidFood = when (sourceTab) {
                FoodSourceTab.TACO -> selectedFood != null
                FoodSourceTab.CUSTOM -> {
                    customNameInput.isNotBlank() &&
                        (customCarbsPer100gInput.replace(',', '.').toDoubleOrNull() ?: -1.0) >= 0.0
                }
            }
            if (!hasValidFood) return false

            return when (measureMode) {
                PlateItemMeasureMode.GRAMS ->
                    (gramsInput.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0

                PlateItemMeasureMode.UNITS ->
                    (unitCountInput.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0 &&
                        (gramsPerUnitInput.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0

                PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT -> true
            }
        }
}

/**
 * Estado do editor de prato salvo (novo prato ou edição de existente).
 */
data class PlateEditorState(
    val editingPlateId: String? = null,
    val nameInput: String = "",
    val totalWeightInput: String = "",
    val items: List<PlateFoodItem> = emptyList()
) {
    val calculation: PlateCalculationResult
        get() = PlateNutritionCalculator.calculate(
            items = items,
            targetTotalWeightGrams = totalWeightInput.replace(',', '.').toDoubleOrNull()
        )

    val canSave: Boolean
        get() = nameInput.isNotBlank() && items.isNotEmpty()
}

/**
 * Item pronto para exibição na lista de pratos salvos, já com o total calculado.
 */
data class SavedPlateCardUi(
    val plate: SavedPlate,
    val calculation: PlateCalculationResult
)

/**
 * Estado completo e imutável da tela "Meus Pratos".
 */
data class PlatesUiState(
    val screenMode: PlatesScreenMode = PlatesScreenMode.LIST,
    val savedPlates: List<SavedPlateCardUi> = emptyList(),
    val editor: PlateEditorState = PlateEditorState(),
    val dailySession: DailyMealSession? = null,
    val dailySessionTotalWeightInput: String = "",
    val itemDraft: ItemDraftState = ItemDraftState(),
    val insulinSettings: InsulinSettings = InsulinSettings(),
    val pendingDeletePlate: SavedPlate? = null,
    val isSaveToFeedDialogOpen: Boolean = false,
    val feedTitleInput: String = "",
    val isSavingToFeed: Boolean = false,
    val feedbackMessage: String? = null
) {
    val dailyCalculation: PlateCalculationResult?
        get() = dailySession?.let {
            PlateNutritionCalculator.calculate(
                items = it.items,
                targetTotalWeightGrams = dailySessionTotalWeightInput.replace(',', '.').toDoubleOrNull()
            )
        }
}
