package com.IgorKoga.carboviewer.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.repository.CarboRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel responsável pela seção de Configurações ([SettingsScreen]).
 *
 * Gerencia a edição e persistência local da chave de API/provedor escolhido pelo usuário,
 * além do teste de conexão com o backend Rust (`GET /health`).
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CarboRepository(context = application.applicationContext)

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private fun createInitialState(): SettingsUiState {
        val saved = repository.loadAiSettings()
        return SettingsUiState(
            selectedProvider = saved.provider,
            modelInput = saved.model,
            apiKeyInput = saved.apiKey,
            savedSettings = saved
        )
    }

    /** Atualiza o provedor selecionado e sugere o modelo padrão quando aplicável. */
    fun onProviderSelected(provider: AiProvider) {
        _uiState.update { current ->
            val previousDefault = current.selectedProvider.defaultModel
            val nextModel = if (current.modelInput.isBlank() || current.modelInput == previousDefault) {
                provider.defaultModel
            } else {
                current.modelInput
            }
            current.copy(
                selectedProvider = provider,
                modelInput = nextModel,
                statusMessage = null
            )
        }
    }

    fun onModelChange(model: String) {
        _uiState.update { it.copy(modelInput = model, statusMessage = null) }
    }

    fun onApiKeyChange(apiKey: String) {
        _uiState.update { it.copy(apiKeyInput = apiKey, statusMessage = null) }
    }

    /** Salva as configurações localmente no aparelho. */
    fun saveSettings() {
        val current = _uiState.value
        val newSettings = AiSettings(
            provider = current.selectedProvider,
            model = current.modelInput.trim(),
            apiKey = current.apiKeyInput.trim()
        )
        repository.saveAiSettings(newSettings)
        _uiState.update {
            it.copy(
                modelInput = newSettings.model,
                apiKeyInput = newSettings.apiKey,
                savedSettings = newSettings,
                statusMessage = "Configurações salvas neste dispositivo."
            )
        }
    }

    /** Remove a chave de API salva do dispositivo. */
    fun clearApiKey() {
        val updated = repository.clearAiApiKey()
        _uiState.update {
            it.copy(
                apiKeyInput = "",
                savedSettings = updated,
                statusMessage = "Chave de API removida do dispositivo."
            )
        }
    }

    /** Testa se o servidor Rust está respondendo em `GET /health`. */
    fun checkBackendHealth() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isTestingBackend = true, backendHealthMessage = null)
            }
            repository.checkBackendHealth()
                .onSuccess { status ->
                    _uiState.update {
                        it.copy(
                            isTestingBackend = false,
                            backendHealthMessage = "Servidor conectado! Status: $status"
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isTestingBackend = false,
                            backendHealthMessage = "Sem resposta do servidor (${error.localizedMessage ?: "erro"})."
                        )
                    }
                }
        }
    }
}
