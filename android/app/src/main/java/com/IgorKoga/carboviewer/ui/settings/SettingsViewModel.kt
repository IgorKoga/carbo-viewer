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
 * Gerencia a persistência local das credenciais de IA e o teste direto de conexão
 * do celular para o provedor escolhido (sem precisar de servidor no PC).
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
            customBaseUrlInput = saved.customBaseUrl,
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
                statusMessage = null,
                connectionStatusMessage = null
            )
        }
    }

    fun onModelChange(model: String) {
        _uiState.update { it.copy(modelInput = model, statusMessage = null) }
    }

    fun onApiKeyChange(apiKey: String) {
        _uiState.update { it.copy(apiKeyInput = apiKey, statusMessage = null) }
    }

    fun onCustomBaseUrlChange(url: String) {
        _uiState.update { it.copy(customBaseUrlInput = url, statusMessage = null) }
    }

    /** Salva as configurações localmente no aparelho. */
    fun saveSettings() {
        val current = _uiState.value
        val newSettings = AiSettings(
            provider = current.selectedProvider,
            model = current.modelInput.trim(),
            apiKey = current.apiKeyInput.trim(),
            customBaseUrl = current.customBaseUrlInput.trim()
        )
        repository.saveAiSettings(newSettings)
        _uiState.update {
            it.copy(
                modelInput = newSettings.model,
                apiKeyInput = newSettings.apiKey,
                customBaseUrlInput = newSettings.customBaseUrl,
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
                statusMessage = "Chave de API removida do dispositivo.",
                connectionStatusMessage = null
            )
        }
    }

    /** Testa diretamente a conexão e a chave de API junto ao provedor configurado. */
    fun testAiConnection() {
        val current = _uiState.value
        val candidateSettings = AiSettings(
            provider = current.selectedProvider,
            model = current.modelInput.trim(),
            apiKey = current.apiKeyInput.trim(),
            customBaseUrl = current.customBaseUrlInput.trim()
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(isTestingConnection = true, connectionStatusMessage = null)
            }
            repository.testAiConnection(candidateSettings)
                .onSuccess { message ->
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            connectionStatusMessage = message
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            connectionStatusMessage = error.localizedMessage ?: "Não foi possível conectar à API."
                        )
                    }
                }
        }
    }
}
