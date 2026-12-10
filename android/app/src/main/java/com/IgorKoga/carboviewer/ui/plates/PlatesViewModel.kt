package com.IgorKoga.carboviewer.ui.plates

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.IgorKoga.carboviewer.data.local.SavedPlatesStorage
import com.IgorKoga.carboviewer.data.model.BrazilianFoodItem
import com.IgorKoga.carboviewer.data.model.DailyMealSession
import com.IgorKoga.carboviewer.data.model.DetectedFood
import com.IgorKoga.carboviewer.data.model.MealFeedAnalytics
import com.IgorKoga.carboviewer.data.model.PlateFoodItem
import com.IgorKoga.carboviewer.data.model.PlateItemMeasureMode
import com.IgorKoga.carboviewer.data.model.PlateNutritionCalculator
import com.IgorKoga.carboviewer.data.model.SavedPlate
import com.IgorKoga.carboviewer.data.repository.BrazilianFoodRepository
import com.IgorKoga.carboviewer.data.repository.CarboRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

/**
 * ViewModel responsável pelo cadastro de pratos favoritos, persistência local e
 * repetição diária com ajustes livres (adicionar/remover itens para a refeição do dia).
 */
class PlatesViewModel(application: Application) : AndroidViewModel(application) {

    private val foodRepository = BrazilianFoodRepository(context = application.applicationContext)
    private val platesStorage = SavedPlatesStorage(context = application.applicationContext)
    private val carboRepository = CarboRepository(context = application.applicationContext)

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<PlatesUiState> = _uiState.asStateFlow()

    /** Atualiza o fator de insulina rápida quando o usuário volta das Configurações. */
    fun refreshInsulinSettings() {
        val latest = carboRepository.loadInsulinSettings()
        _uiState.update { current ->
            if (current.insulinSettings == latest) current else current.copy(insulinSettings = latest)
        }
    }

    private fun createInitialState(): PlatesUiState {
        val savedPlates = platesStorage.loadPlates().map { plate ->
            SavedPlateCardUi(
                plate = plate,
                calculation = PlateNutritionCalculator.calculate(plate)
            )
        }
        val activeSession = platesStorage.loadDailySession()
        return PlatesUiState(
            screenMode = PlatesScreenMode.LIST,
            savedPlates = savedPlates,
            dailySession = activeSession,
            dailySessionTotalWeightInput = formatWeightInput(activeSession?.targetTotalWeightGrams),
            itemDraft = createInitialDraft(),
            insulinSettings = carboRepository.loadInsulinSettings()
        )
    }

    private fun createInitialDraft(): ItemDraftState {
        val allFoods = foodRepository.getAllFoods()
        val defaultFood = allFoods.firstOrNull { it.id == "arroz_branco_cozido" } ?: allFoods.firstOrNull()
        return ItemDraftState(
            filteredFoods = allFoods,
            selectedFood = defaultFood,
            unitNameInput = defaultFood?.unitName ?: "unidade",
            gramsPerUnitInput = formatWeightInput(defaultFood?.unitGrams)
        )
    }

    // --- Navegação entre Lista, Editor e Refeição do Dia ---

    fun startCreateNewPlate() {
        _uiState.update {
            it.copy(
                screenMode = PlatesScreenMode.EDITOR,
                editor = PlateEditorState(),
                itemDraft = createInitialDraft(),
                feedbackMessage = null
            )
        }
    }

    fun startEditPlate(plateId: String) {
        val plate = _uiState.value.savedPlates.firstOrNull { it.plate.id == plateId }?.plate ?: return
        _uiState.update {
            it.copy(
                screenMode = PlatesScreenMode.EDITOR,
                editor = PlateEditorState(
                    editingPlateId = plate.id,
                    nameInput = plate.name,
                    totalWeightInput = formatWeightInput(plate.targetTotalWeightGrams),
                    items = plate.items
                ),
                itemDraft = createInitialDraft(),
                feedbackMessage = null
            )
        }
    }

    fun returnToPlateList() {
        _uiState.update {
            it.copy(
                screenMode = PlatesScreenMode.LIST,
                feedbackMessage = null
            )
        }
    }

    fun openActiveDailySession() {
        if (_uiState.value.dailySession == null) return
        _uiState.update {
            it.copy(
                screenMode = PlatesScreenMode.DAILY_SESSION,
                itemDraft = createInitialDraft(),
                feedbackMessage = null
            )
        }
    }

    /**
     * Inicia a refeição de hoje a partir de um prato salvo, copiando seus itens para que
     * o usuário possa adicionar ou remover itens livremente sem alterar o modelo original.
     */
    fun repeatPlateForToday(plateId: String) {
        val plate = _uiState.value.savedPlates.firstOrNull { it.plate.id == plateId }?.plate ?: return
        val session = DailyMealSession(
            sourcePlateId = plate.id,
            plateName = plate.name,
            targetTotalWeightGrams = plate.targetTotalWeightGrams,
            items = plate.items.map { it.copy(id = UUID.randomUUID().toString()) }
        )
        platesStorage.saveDailySession(session)
        _uiState.update {
            it.copy(
                screenMode = PlatesScreenMode.DAILY_SESSION,
                dailySession = session,
                dailySessionTotalWeightInput = formatWeightInput(session.targetTotalWeightGrams),
                itemDraft = createInitialDraft(),
                feedbackMessage = null
            )
        }
    }

    fun requestDeletePlate(plateId: String) {
        val target = _uiState.value.savedPlates.firstOrNull { it.plate.id == plateId }?.plate ?: return
        _uiState.update { it.copy(pendingDeletePlate = target) }
    }

    fun dismissDeletePlateDialog() {
        _uiState.update { it.copy(pendingDeletePlate = null) }
    }

    fun confirmDeleteSavedPlate() {
        val target = _uiState.value.pendingDeletePlate ?: return
        _uiState.update { current ->
            val updated = current.savedPlates.filterNot { it.plate.id == target.id }
            platesStorage.savePlates(updated.map { it.plate })
            current.copy(
                savedPlates = updated,
                pendingDeletePlate = null,
                feedbackMessage = "Prato \"${target.name}\" removido dos salvos."
            )
        }
    }

    // --- Salvar Refeição de Hoje no Feed Particular ---

    fun openSaveDailyToFeedDialog() {
        val current = _uiState.value
        val session = current.dailySession ?: return
        if (current.isSavingToFeed) return
        _uiState.update {
            it.copy(
                isSaveToFeedDialogOpen = true,
                feedTitleInput = session.plateName.ifBlank { MealFeedAnalytics.suggestMealTitle() }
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

    fun confirmSaveDailyToFeed() {
        val current = _uiState.value
        val calc = current.dailyCalculation ?: return
        if (current.isSavingToFeed || calc.resolvedItems.isEmpty()) return

        val foods = calc.resolvedItems.map { resolved ->
            DetectedFood(
                name = resolved.item.name,
                estimatedPortion = String.format(Locale.getDefault(), "%.0fg", resolved.resolvedGrams),
                carbsGrams = resolved.carbsGrams
            )
        }
        val insulinUnits = current.insulinSettings.calculateRapidInsulinUnits(calc.totalCarbsGrams)

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingToFeed = true) }
            carboRepository.saveManualMealToFeed(
                title = current.feedTitleInput,
                totalCarbsGrams = calc.totalCarbsGrams,
                mealWeightGrams = calc.totalGrams,
                foods = foods,
                userObservation = "Registrado a partir da aba Meus Pratos.",
                estimatedInsulinUnits = insulinUnits
            )
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSavingToFeed = false,
                            isSaveToFeedDialogOpen = false,
                            feedbackMessage = "Refeição registrada no Feed Particular."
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

    // --- Editor de Prato ---

    fun onEditorNameChange(name: String) {
        _uiState.update {
            it.copy(editor = it.editor.copy(nameInput = name))
        }
    }

    fun onEditorTotalWeightChange(input: String) {
        val sanitized = sanitizeNumberInput(input)
        _uiState.update {
            it.copy(editor = it.editor.copy(totalWeightInput = sanitized))
        }
    }

    fun saveEditorPlate() {
        _uiState.update { current ->
            val editor = current.editor
            if (!editor.canSave) return@update current

            val plateId = editor.editingPlateId ?: UUID.randomUUID().toString()
            val savedPlate = SavedPlate(
                id = plateId,
                name = editor.nameInput.trim(),
                targetTotalWeightGrams = editor.totalWeightInput.replace(',', '.').toDoubleOrNull()
                    ?.takeIf { it > 0.0 },
                items = editor.items,
                updatedAtEpochMs = System.currentTimeMillis()
            )

            val existingList = current.savedPlates.map { it.plate }.filterNot { it.id == plateId }
            val updatedPlates = listOf(savedPlate) + existingList
            platesStorage.savePlates(updatedPlates)

            current.copy(
                screenMode = PlatesScreenMode.LIST,
                savedPlates = updatedPlates.map {
                    SavedPlateCardUi(it, PlateNutritionCalculator.calculate(it))
                },
                feedbackMessage = "Prato \"${savedPlate.name}\" salvo!"
            )
        }
    }

    // --- Sessão da Refeição do Dia (Repetição com Ajustes) ---

    fun onDailyTotalWeightChange(input: String) {
        val sanitized = sanitizeNumberInput(input)
        _uiState.update { current ->
            val session = current.dailySession ?: return@update current
            val updatedSession = session.copy(
                targetTotalWeightGrams = sanitized.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
            )
            platesStorage.saveDailySession(updatedSession)
            current.copy(
                dailySessionTotalWeightInput = sanitized,
                dailySession = updatedSession
            )
        }
    }

    fun resetDailySessionToTemplate() {
        _uiState.update { current ->
            val session = current.dailySession ?: return@update current
            val original = current.savedPlates
                .firstOrNull { it.plate.id == session.sourcePlateId }
                ?.plate ?: return@update current

            val resetSession = DailyMealSession(
                sourcePlateId = original.id,
                plateName = original.name,
                targetTotalWeightGrams = original.targetTotalWeightGrams,
                items = original.items.map { it.copy(id = UUID.randomUUID().toString()) }
            )
            platesStorage.saveDailySession(resetSession)
            current.copy(
                dailySession = resetSession,
                dailySessionTotalWeightInput = formatWeightInput(resetSession.targetTotalWeightGrams),
                feedbackMessage = "Refeição restaurada para o prato modelo."
            )
        }
    }

    /**
     * Opcionalmente aplica os ajustes feitos hoje ao prato salvo originalmente.
     */
    fun overwriteSavedPlateFromDailySession() {
        _uiState.update { current ->
            val session = current.dailySession ?: return@update current
            val existingPlates = current.savedPlates.map { it.plate }
            val existingPlate = existingPlates.firstOrNull { it.id == session.sourcePlateId }

            val updatedPlate = SavedPlate(
                id = existingPlate?.id ?: session.sourcePlateId,
                name = session.plateName,
                targetTotalWeightGrams = session.targetTotalWeightGrams,
                items = session.items.map { it.copy(id = UUID.randomUUID().toString()) },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            val newPlates = listOf(updatedPlate) + existingPlates.filterNot { it.id == updatedPlate.id }
            platesStorage.savePlates(newPlates)

            current.copy(
                savedPlates = newPlates.map {
                    SavedPlateCardUi(it, PlateNutritionCalculator.calculate(it))
                },
                feedbackMessage = "Alterações salvas no prato \"${updatedPlate.name}\"."
            )
        }
    }

    fun finishDailySession() {
        platesStorage.saveDailySession(null)
        _uiState.update {
            it.copy(
                screenMode = PlatesScreenMode.LIST,
                dailySession = null,
                dailySessionTotalWeightInput = "",
                feedbackMessage = "Refeição do dia concluída."
            )
        }
    }

    // --- Construtor de Item (Compartilhado entre Editor e Refeição do Dia) ---

    fun onFoodSourceTabSelected(tab: FoodSourceTab) {
        _uiState.update {
            it.copy(itemDraft = it.itemDraft.copy(sourceTab = tab))
        }
    }

    fun onSearchQueryChange(query: String) {
        val filtered = foodRepository.searchFoods(query)
        _uiState.update { current ->
            val draft = current.itemDraft
            val nextSelection = if (draft.selectedFood in filtered) {
                draft.selectedFood
            } else {
                filtered.firstOrNull()
            }
            val unitName = if (nextSelection != null && nextSelection.id != draft.selectedFood?.id) {
                nextSelection.unitName
            } else {
                draft.unitNameInput
            }
            val gramsPerUnit = if (nextSelection != null && nextSelection.id != draft.selectedFood?.id) {
                formatWeightInput(nextSelection.unitGrams)
            } else {
                draft.gramsPerUnitInput
            }
            current.copy(
                itemDraft = draft.copy(
                    searchQuery = query,
                    filteredFoods = filtered,
                    selectedFood = nextSelection,
                    unitNameInput = unitName,
                    gramsPerUnitInput = gramsPerUnit
                )
            )
        }
    }

    fun onFoodSelected(food: BrazilianFoodItem) {
        _uiState.update { current ->
            current.copy(
                itemDraft = current.itemDraft.copy(
                    selectedFood = food,
                    unitNameInput = food.unitName,
                    gramsPerUnitInput = formatWeightInput(food.unitGrams)
                )
            )
        }
    }

    fun onCustomNameChange(name: String) {
        _uiState.update {
            it.copy(itemDraft = it.itemDraft.copy(customNameInput = name))
        }
    }

    fun onCustomCarbsPer100gChange(input: String) {
        val sanitized = sanitizeNumberInput(input)
        _uiState.update {
            it.copy(itemDraft = it.itemDraft.copy(customCarbsPer100gInput = sanitized))
        }
    }

    fun onMeasureModeSelected(mode: PlateItemMeasureMode) {
        _uiState.update {
            it.copy(itemDraft = it.itemDraft.copy(measureMode = mode))
        }
    }

    fun onDraftGramsChange(input: String) {
        _uiState.update {
            it.copy(itemDraft = it.itemDraft.copy(gramsInput = sanitizeNumberInput(input)))
        }
    }

    fun onDraftUnitCountChange(input: String) {
        _uiState.update {
            it.copy(itemDraft = it.itemDraft.copy(unitCountInput = sanitizeNumberInput(input)))
        }
    }

    fun onDraftUnitNameChange(name: String) {
        _uiState.update {
            it.copy(itemDraft = it.itemDraft.copy(unitNameInput = name))
        }
    }

    fun onDraftGramsPerUnitChange(input: String) {
        _uiState.update {
            it.copy(itemDraft = it.itemDraft.copy(gramsPerUnitInput = sanitizeNumberInput(input)))
        }
    }

    /**
     * Adiciona o item configurado no formulário ao destino ativo (Editor ou Refeição do Dia).
     */
    fun addDraftItemToCurrentTarget() {
        _uiState.update { current ->
            val newItem = buildItemFromDraft(current.itemDraft) ?: return@update current
            when (current.screenMode) {
                PlatesScreenMode.EDITOR -> current.copy(
                    editor = current.editor.copy(items = current.editor.items + newItem),
                    feedbackMessage = null
                )

                PlatesScreenMode.DAILY_SESSION -> {
                    val session = current.dailySession ?: return@update current
                    val updatedSession = session.copy(items = session.items + newItem)
                    platesStorage.saveDailySession(updatedSession)
                    current.copy(
                        dailySession = updatedSession,
                        feedbackMessage = null
                    )
                }

                PlatesScreenMode.LIST -> current
            }
        }
    }

    /**
     * Remove um item da lista ativa (Editor ou Refeição do Dia).
     */
    fun removeItemFromCurrentTarget(itemId: String) {
        _uiState.update { current ->
            when (current.screenMode) {
                PlatesScreenMode.EDITOR -> current.copy(
                    editor = current.editor.copy(
                        items = current.editor.items.filterNot { it.id == itemId }
                    )
                )

                PlatesScreenMode.DAILY_SESSION -> {
                    val session = current.dailySession ?: return@update current
                    val updatedSession = session.copy(
                        items = session.items.filterNot { it.id == itemId }
                    )
                    platesStorage.saveDailySession(updatedSession)
                    current.copy(dailySession = updatedSession)
                }

                PlatesScreenMode.LIST -> current
            }
        }
    }

    /**
     * Ajusta rapidamente a quantidade (+ ou -) de um item em gramas ou unidades.
     */
    fun adjustItemQuantity(itemId: String, delta: Double) {
        _uiState.update { current ->
            val adjustList: (List<PlateFoodItem>) -> List<PlateFoodItem> = { list ->
                list.map { item ->
                    if (item.id != itemId) {
                        item
                    } else {
                        when (item.measureMode) {
                            PlateItemMeasureMode.GRAMS -> {
                                val next = ((item.grams ?: 0.0) + delta * 25.0).coerceAtLeast(10.0)
                                item.copy(grams = next)
                            }
                            PlateItemMeasureMode.UNITS -> {
                                val next = ((item.unitCount ?: 1.0) + delta).coerceAtLeast(0.5)
                                item.copy(unitCount = next)
                            }
                            PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT -> item
                        }
                    }
                }
            }

            when (current.screenMode) {
                PlatesScreenMode.EDITOR -> current.copy(
                    editor = current.editor.copy(items = adjustList(current.editor.items))
                )

                PlatesScreenMode.DAILY_SESSION -> {
                    val session = current.dailySession ?: return@update current
                    val updatedSession = session.copy(items = adjustList(session.items))
                    platesStorage.saveDailySession(updatedSession)
                    current.copy(dailySession = updatedSession)
                }

                PlatesScreenMode.LIST -> current
            }
        }
    }

    fun dismissFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun buildItemFromDraft(draft: ItemDraftState): PlateFoodItem? {
        if (!draft.canAddItem) return null

        val (foodId, name, category, carbsPer100g) = when (draft.sourceTab) {
            FoodSourceTab.TACO -> {
                val food = draft.selectedFood ?: return null
                Quadruple(food.id, food.name, food.category, food.carbsPer100g)
            }
            FoodSourceTab.CUSTOM -> {
                val carbs = draft.customCarbsPer100gInput.replace(',', '.').toDoubleOrNull()
                    ?: return null
                Quadruple(null, draft.customNameInput.trim(), "Personalizado", carbs)
            }
        }

        return when (draft.measureMode) {
            PlateItemMeasureMode.GRAMS -> {
                val grams = draft.gramsInput.replace(',', '.').toDoubleOrNull() ?: return null
                PlateFoodItem(
                    foodId = foodId,
                    name = name,
                    category = category,
                    carbsPer100g = carbsPer100g,
                    measureMode = PlateItemMeasureMode.GRAMS,
                    grams = grams
                )
            }

            PlateItemMeasureMode.UNITS -> {
                val count = draft.unitCountInput.replace(',', '.').toDoubleOrNull() ?: return null
                val perUnit = draft.gramsPerUnitInput.replace(',', '.').toDoubleOrNull() ?: return null
                PlateFoodItem(
                    foodId = foodId,
                    name = name,
                    category = category,
                    carbsPer100g = carbsPer100g,
                    measureMode = PlateItemMeasureMode.UNITS,
                    unitCount = count,
                    unitName = draft.unitNameInput.trim().ifEmpty { "unidade" },
                    gramsPerUnit = perUnit
                )
            }

            PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT -> {
                PlateFoodItem(
                    foodId = foodId,
                    name = name,
                    category = category,
                    carbsPer100g = carbsPer100g,
                    measureMode = PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT
                )
            }
        }
    }

    private fun sanitizeNumberInput(input: String): String =
        input.filter { it.isDigit() || it == '.' || it == ',' }

    private fun formatWeightInput(value: Double?): String {
        if (value == null || value <= 0.0) return ""
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
