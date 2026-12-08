package com.IgorKoga.carboviewer.ui.settings

import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings

/**
 * Estado da tela de Configurações ([SettingsScreen]).
 *
 * Mantém os valores digitados nos campos do formulário e o status do teste direto
 * de conexão com o provedor de IA configurado no aparelho.
 */
data class SettingsUiState(
    val selectedProvider: AiProvider = AiProvider.GEMINI,
    val modelInput: String = AiProvider.GEMINI.defaultModel,
    val apiKeyInput: String = "",
    val customBaseUrlInput: String = "",
    val savedSettings: AiSettings = AiSettings(),
    val statusMessage: String? = null,
    val isTestingConnection: Boolean = false,
    val connectionStatusMessage: String? = null
)
