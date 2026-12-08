package com.IgorKoga.carboviewer.ui.home

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
 *
 * Estendemos [AndroidViewModel] porque o [CarboRepository] precisa do `Application`
 * context para acessar `SharedPreferences` e `ContentResolver` sem vazar memória de Activity.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CarboRepository(context = application.applicationContext)

    /**
     * `_uiState` é mutável e privado: só o ViewModel pode alterar o estado.
     * `uiState` é somente leitura e exposto para a tela observar em Compose.
     */
    private val _uiState = MutableStateFlow(
        HomeUiState(insulinSettings = repository.loadInsulinSettings())
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /**
     * Recarrega as configurações de insulina rápida salvas em Configurações.
     * Chamado quando a tela principal volta a ficar visível após ajustes.
     */
    fun refreshInsulinSettings() {
        val latest = repository.loadInsulinSettings()
        _uiState.update { current ->
            if (current.insulinSettings == latest) current else current.copy(insulinSettings = latest)
        }
    }

    /**
     * Chamado quando o usuário escolhe uma imagem da galeria ou tira uma foto pela câmera.
     */
    fun onImageSelected(uri: Uri?) {
        if (uri == null) return
        _uiState.update { current ->
            current.copy(
                selectedImageUri = uri,
                // Limpa o resultado anterior quando uma nova foto é escolhida
                analysisState = AnalysisResultState.Idle
            )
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
     * Exibe uma mensagem amigável caso o dispositivo não consiga abrir a câmera.
     */
    fun onCameraError(message: String) {
        _uiState.update {
            it.copy(analysisState = AnalysisResultState.Error(message))
        }
    }

    /**
     * Envia a foto selecionada, o peso aproximado opcional e as configurações de IA
     * salvas (da seção de Configurações) diretamente para o provedor de IA analisar.
     */
    fun analyzeSelectedImage() {
        val currentState = _uiState.value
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

        // Lê sempre as configurações mais recentes salvas na tela de Configurações
        val aiSettings = repository.loadAiSettings()
        val latestInsulinSettings = repository.loadInsulinSettings()

        // `viewModelScope.launch` inicia uma corrotina vinculada ao ciclo de vida do ViewModel
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    analysisState = AnalysisResultState.Loading,
                    insulinSettings = latestInsulinSettings
                )
            }

            repository.analyzePlate(
                imageUri = imageUri,
                aiSettings = aiSettings,
                mealWeightGrams = parsedWeightGrams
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
                    val friendlyMessage = if (!aiSettings.hasApiKey) {
                        detail
                    } else {
                        buildString {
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

    /**
     * Limpa a foto selecionada e volta a tela para o estado inicial.
     */
    fun clearSelection() {
        _uiState.value = HomeUiState(insulinSettings = repository.loadInsulinSettings())
    }
}
