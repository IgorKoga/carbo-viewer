package com.IgorKoga.carboviewer.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.repository.CarboRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel responsável pela seção de Configurações ([SettingsScreen]).
 *
 * Gerencia a persistência local das credenciais de IA, o fator de sensibilidade para
 * cálculo de insulina rápida e o teste direto de conexão do celular para o provedor escolhido.
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CarboRepository(context = application.applicationContext)

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private fun createInitialState(): SettingsUiState {
        val saved = repository.loadAiSettings()
        val savedInsulin = repository.loadInsulinSettings()
        return SettingsUiState(
            selectedProvider = saved.provider,
            modelInput = saved.model,
            apiKeyInput = saved.apiKey,
            customBaseUrlInput = saved.customBaseUrl,
            savedSettings = saved,
            insulinEnabled = savedInsulin.enabled,
            insulinUnitsInput = savedInsulin.insulinUnits
                ?.let { InsulinSettings.formatCompactDecimal(it) }
                ?: "1",
            insulinCarbsInput = savedInsulin.carbsGrams
                ?.let { InsulinSettings.formatCompactDecimal(it) }
                ?: "",
            savedInsulinSettings = savedInsulin
        )
    }

    /**
     * Chamado quando o usuário alterna o interruptor do cálculo de insulina rápida.
     * Ao ativar, exibe primeiro o aviso obrigatório de segurança antes de habilitar o recurso.
     */
    fun onInsulinToggleRequested(requestedEnabled: Boolean) {
        if (requestedEnabled) {
            _uiState.update {
                it.copy(
                    showInsulinWarningDialog = true,
                    insulinStatusMessage = null,
                    insulinErrorMessage = null
                )
            }
        } else {
            val disabledSettings = _uiState.value.savedInsulinSettings.copy(enabled = false)
            repository.saveInsulinSettings(disabledSettings)
            _uiState.update {
                it.copy(
                    insulinEnabled = false,
                    savedInsulinSettings = disabledSettings,
                    showInsulinWarningDialog = false,
                    insulinErrorMessage = null,
                    insulinStatusMessage = null
                )
            }
        }
    }

    /** Fecha o diálogo de aviso mantendo o recurso desativado. */
    fun onDismissInsulinWarning() {
        _uiState.update { it.copy(showInsulinWarningDialog = false) }
    }

    /**
     * Confirma que o usuário leu o aviso e libera a configuração do fator de sensibilidade.
     * Caso já exista um fator válido salvo anteriormente, reativa-o imediatamente.
     */
    fun onConfirmEnableInsulin() {
        val current = _uiState.value
        if (current.savedInsulinSettings.isConfigured) {
            val reactivated = current.savedInsulinSettings.copy(enabled = true)
            repository.saveInsulinSettings(reactivated)
            _uiState.update {
                it.copy(
                    insulinEnabled = true,
                    savedInsulinSettings = reactivated,
                    showInsulinWarningDialog = false,
                    insulinErrorMessage = null,
                    insulinStatusMessage = "Cálculo de insulina rápida ativado."
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    insulinEnabled = true,
                    showInsulinWarningDialog = false,
                    insulinErrorMessage = null,
                    insulinStatusMessage = null
                )
            }
        }
    }

    /** Atualiza o campo de unidades de insulina (aceita dígitos, vírgula e ponto). */
    fun onInsulinUnitsChange(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update {
            it.copy(
                insulinUnitsInput = sanitized,
                insulinStatusMessage = null,
                insulinErrorMessage = null
            )
        }
    }

    /** Atualiza o campo de gramas de carboidratos (aceita dígitos, vírgula e ponto). */
    fun onInsulinCarbsChange(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' || it == ',' }
        _uiState.update {
            it.copy(
                insulinCarbsInput = sanitized,
                insulinStatusMessage = null,
                insulinErrorMessage = null
            )
        }
    }

    /** Valida e persiste o fator de sensibilidade de insulina rápida no aparelho. */
    fun saveInsulinSettings() {
        val current = _uiState.value
        val parsedUnits = InsulinSettings.parsePositiveDecimal(current.insulinUnitsInput)
        val parsedCarbs = InsulinSettings.parsePositiveDecimal(current.insulinCarbsInput)

        if (parsedUnits == null || parsedCarbs == null) {
            _uiState.update {
                it.copy(
                    insulinErrorMessage = "Informe valores maiores que zero para unidades e gramas de carboidrato.",
                    insulinStatusMessage = null
                )
            }
            return
        }

        val updated = InsulinSettings(
            enabled = current.insulinEnabled,
            insulinUnits = parsedUnits,
            carbsGrams = parsedCarbs
        )
        repository.saveInsulinSettings(updated)
        _uiState.update {
            it.copy(
                insulinUnitsInput = InsulinSettings.formatCompactDecimal(parsedUnits),
                insulinCarbsInput = InsulinSettings.formatCompactDecimal(parsedCarbs),
                savedInsulinSettings = updated,
                insulinErrorMessage = null,
                insulinStatusMessage = "Fator de sensibilidade salvo neste dispositivo."
            )
        }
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
