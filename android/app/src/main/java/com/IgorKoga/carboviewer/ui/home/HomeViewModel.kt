package com.IgorKoga.carboviewer.ui.home

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.IgorKoga.carboviewer.data.model.MealFeedAnalytics
import com.IgorKoga.carboviewer.data.repository.CarboRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel da tela principal.
 *
 * O **ViewModel** sobrevive a mudanças de configuração (como girar o celular)
 * e coordena as ações do usuário com a camada de dados ([CarboRepository]).
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CarboRepository(context = application.applicationContext)

    private val _uiState = MutableStateFlow(
        HomeUiState(
            hasConfiguredApiKey = repository.loadAiSettings().hasApiKey,
            insulinSettings = repository.loadInsulinSettings()
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /**
     * Recarrega as preferências locais (chave de API e fator de insulina rápida)
     * sempre que a tela principal volta a ficar visível após ajustes nas Configurações.
     */
    fun refreshLocalPreferences() {
        val latestInsulin = repository.loadInsulinSettings()
        val hasKey = repository.loadAiSettings().hasApiKey
        _uiState.update { current ->
            if (current.insulinSettings == latestInsulin && current.hasConfiguredApiKey == hasKey) {
                current
            } else {
                current.copy(
                    insulinSettings = latestInsulin,
                    hasConfiguredApiKey = hasKey
                )
            }
        }
    }

    /**
     * Chamado quando o usuário escolhe uma imagem da galeria ou tira uma foto pela câmera.
     * Também limpa fotos temporárias antigas da câmera no cache privado do app.
     */
    fun onImageSelected(uri: Uri?) {
        if (uri == null) return
        _uiState.update { current ->
            current.copy(
                selectedImageUri = uri,
                analysisState = AnalysisResultState.Idle,
                editingFoodIndex = null,
                isSaveToFeedDialogOpen = false,
                isSavingToFeed = false,
                isSavedToFeed = false,
                feedSaveError = null
            )
        }
        viewModelScope.launch {
            repository.cleanupTempPlateImages(keepUri = uri)
        }
    }

    /**
     * Atualiza o peso aproximado da refeição em gramas (aceita dígitos e ponto/vírgula).
     */
    fun onMealWeightChange(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update { it.copy(mealWeightInput = sanitized) }
    }

    /**
     * Atualiza a observação opcional sobre o prato fotografado (ex: feijão sob a farofa,
     * bebidas consumidas junto), limitando o tamanho para manter o prompt enxuto.
     */
    fun onMealObservationChange(input: String) {
        val limited = input.take(MAX_OBSERVATION_LENGTH)
        _uiState.update { it.copy(mealObservationInput = limited) }
    }

    /**
     * Exibe uma mensagem amigável caso o dispositivo não consiga abrir a câmera.
     */
    fun onCameraError(message: String) {
        _uiState.update {
            it.copy(analysisState = AnalysisResultState.Error(message))
        }
    }

    /**
     * Envia a foto selecionada, o peso aproximado opcional e as configurações de IA
     * salvas diretamente para o provedor de IA analisar.
     */
    fun analyzeSelectedImage() {
        val currentState = _uiState.value
        if (currentState.analysisState is AnalysisResultState.Loading) return

        val imageUri = currentState.selectedImageUri
        if (imageUri == null) {
            _uiState.update {
                it.copy(
                    analysisState = AnalysisResultState.Error(
                        "Selecione uma foto do prato antes de analisar."
                    )
                )
            }
            return
        }

        val parsedWeightGrams = currentState.mealWeightInput
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it > 0.0 }

        val cleanedObservation = currentState.mealObservationInput
            .trim()
            .ifEmpty { null }

        val aiSettings = repository.loadAiSettings()
        val latestInsulinSettings = repository.loadInsulinSettings()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analysisState = AnalysisResultState.Loading,
                    hasConfiguredApiKey = aiSettings.hasApiKey,
                    insulinSettings = latestInsulinSettings,
                    editingFoodIndex = null,
                    isSaveToFeedDialogOpen = false,
                    isSavingToFeed = false,
                    isSavedToFeed = false,
                    feedSaveError = null
                )
            }

            repository.analyzePlate(
                imageUri = imageUri,
                aiSettings = aiSettings,
                mealWeightGrams = parsedWeightGrams,
                mealObservation = cleanedObservation
            )
                .onSuccess { response ->
                    _uiState.update {
                        it.copy(
                            analysisState = AnalysisResultState.Success(response),
                            insulinSettings = repository.loadInsulinSettings()
                        )
                    }
                }
                .onFailure { throwable ->
                    val detail = throwable.localizedMessage ?: "Erro desconhecido"
                    val isTransientProviderIssue = listOf(
                        "HTTP 503",
                        "HTTP 529",
                        "HTTP 429",
                        "HTTP 500",
                        "HTTP 502",
                        "HTTP 504"
                    ).any { detail.contains(it) }

                    val friendlyMessage = when {
                        throwable is CarboRepository.ImageReadException -> buildString {
                            append(detail)
                            append(" Tente tirar outra foto ou selecionar a imagem novamente na galeria.")
                        }
                        !aiSettings.hasApiKey -> detail
                        isTransientProviderIssue -> buildString {
                            append("Os servidores de ${aiSettings.provider.displayName} estão temporariamente ocupados ou instáveis no momento.")
                            append("\n\n$detail")
                        }
                        else -> buildString {
                            append("Não foi possível concluir a análise com ${aiSettings.provider.displayName}. ")
                            append("Verifique sua conexão com a internet e se a chave/modelo nas Configurações estão corretos.")
                            append("\n\nDetalhes: $detail")
                        }
                    }
                    _uiState.update {
                        it.copy(analysisState = AnalysisResultState.Error(friendlyMessage))
                    }
                }
        }
    }

    // --- Ajuste manual dos alimentos identificados pela IA ---

    fun startEditingDetectedFood(index: Int) {
        val success = _uiState.value.analysisState as? AnalysisResultState.Success ?: return
        val food = success.response.foods.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                editingFoodIndex = index,
                editFoodNameInput = food.name,
                editFoodPortionInput = food.estimatedPortion,
                editFoodCarbsInput = String.format(java.util.Locale.US, "%.1f", food.carbsGrams)
            )
        }
    }

    fun onEditFoodNameChange(value: String) {
        _uiState.update { it.copy(editFoodNameInput = value.take(80)) }
    }

    fun onEditFoodPortionChange(value: String) {
        _uiState.update { it.copy(editFoodPortionInput = value.take(80)) }
    }

    fun onEditFoodCarbsChange(value: String) {
        val sanitized = value.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update { it.copy(editFoodCarbsInput = sanitized) }
    }

    fun dismissEditFoodDialog() {
        _uiState.update { it.copy(editingFoodIndex = null) }
    }

    fun confirmEditDetectedFood() {
        val current = _uiState.value
        val index = current.editingFoodIndex ?: return
        val success = current.analysisState as? AnalysisResultState.Success ?: return
        val parsedCarbs = current.editFoodCarbsInput
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0.0 }
            ?: return

        val updatedResponse = success.response.withEditedFood(
            index = index,
            name = current.editFoodNameInput,
            estimatedPortion = current.editFoodPortionInput,
            carbsGrams = parsedCarbs
        )
        _uiState.update {
            it.copy(
                analysisState = AnalysisResultState.Success(updatedResponse),
                editingFoodIndex = null,
                isSavedToFeed = false
            )
        }
    }

    fun removeDetectedFood(index: Int) {
        val success = _uiState.value.analysisState as? AnalysisResultState.Success ?: return
        if (index !in success.response.foods.indices) return
        val updatedResponse = success.response.withoutFoodAt(index)
        _uiState.update {
            it.copy(
                analysisState = AnalysisResultState.Success(updatedResponse),
                editingFoodIndex = null,
                isSavedToFeed = false
            )
        }
    }

    // --- Salvar no Feed Particular ---

    fun openSaveToFeedDialog() {
        val current = _uiState.value
        if (current.analysisState !is AnalysisResultState.Success || current.isSavingToFeed) return
        _uiState.update {
            it.copy(
                isSaveToFeedDialogOpen = true,
                feedTitleInput = it.feedTitleInput.ifBlank { MealFeedAnalytics.suggestMealTitle() },
                feedSaveError = null
            )
        }
    }

    fun onFeedTitleInputChange(value: String) {
        _uiState.update { it.copy(feedTitleInput = value.take(MAX_FEED_TITLE_LENGTH)) }
    }

    fun dismissSaveToFeedDialog() {
        if (_uiState.value.isSavingToFeed) return
        _uiState.update { it.copy(isSaveToFeedDialogOpen = false) }
    }

    fun confirmSaveToFeed() {
        val current = _uiState.value
        val successState = current.analysisState as? AnalysisResultState.Success ?: return
        if (current.isSavingToFeed) return

        val parsedWeightGrams = current.mealWeightInput
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it > 0.0 }

        val estimatedInsulinUnits = current.insulinSettings
            .calculateRapidInsulinUnits(successState.response.totalCarbsGrams)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSavingToFeed = true,
                    feedSaveError = null
                )
            }

            repository.saveAnalysisToFeed(
                title = current.feedTitleInput,
                response = successState.response,
                mealWeightGrams = parsedWeightGrams,
                userObservation = current.mealObservationInput,
                estimatedInsulinUnits = estimatedInsulinUnits
            )
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSavingToFeed = false,
                            isSaveToFeedDialogOpen = false,
                            isSavedToFeed = true,
                            feedSaveError = null
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSavingToFeed = false,
                            isSaveToFeedDialogOpen = false,
                            feedSaveError = throwable.localizedMessage
                                ?: "Não foi possível salvar a refeição no feed."
                        )
                    }
                }
        }
    }

    /**
     * Limpa a foto selecionada e volta a tela para o estado inicial.
     */
    fun clearSelection() {
        _uiState.value = HomeUiState(
            hasConfiguredApiKey = repository.loadAiSettings().hasApiKey,
            insulinSettings = repository.loadInsulinSettings()
        )
        viewModelScope.launch {
            repository.cleanupTempPlateImages(keepUri = null)
        }
    }

    private companion object {
        const val MAX_OBSERVATION_LENGTH = 500
        const val MAX_FEED_TITLE_LENGTH = 60
    }
}
