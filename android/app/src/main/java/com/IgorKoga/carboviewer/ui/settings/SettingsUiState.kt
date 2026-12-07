package com.IgorKoga.carboviewer.ui.settings

import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings

/**
 * Estado da tela de Configurações ([SettingsScreen]).
 *
 * Mantém tanto os valores atualmente digitados nos campos do formulário
 * quanto mensagens de feedback (ex: "Configurações salvas" ou resultado do teste `/health`).
 */
data class SettingsUiState(
    val selectedProvider: AiProvider = AiProvider.GEMINI,
    val modelInput: String = AiProvider.GEMINI.defaultModel,
    val apiKeyInput: String = "",
    val savedSettings: AiSettings = AiSettings(),
    val statusMessage: String? = null,
    val isTestingBackend: Boolean = false,
    val backendHealthMessage: String? = null
)
