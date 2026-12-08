package com.IgorKoga.carboviewer.ui.settings

import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.model.InsulinSettings

/**
 * Estado da tela de Configurações ([SettingsScreen]).
 *
 * Mantém os valores digitados nos formulários (fator de sensibilidade de insulina rápida
 * e credenciais de IA) e o status do teste direto de conexão com o provedor configurado.
 */
data class SettingsUiState(
    val selectedProvider: AiProvider = AiProvider.GEMINI,
    val modelInput: String = AiProvider.GEMINI.defaultModel,
    val apiKeyInput: String = "",
    val customBaseUrlInput: String = "",
    val savedSettings: AiSettings = AiSettings(),
    val statusMessage: String? = null,
    val isTestingConnection: Boolean = false,
    val connectionStatusMessage: String? = null,

    /** Indica se o interruptor do cálculo de insulina rápida está ligado na tela. */
    val insulinEnabled: Boolean = false,

    /** Valor digitado para unidades de insulina rápida na proporção (ex: "1"). */
    val insulinUnitsInput: String = "1",

    /** Valor digitado para gramas de carboidrato na proporção (ex: "10"). */
    val insulinCarbsInput: String = "",

    /** Última configuração de insulina rápida persistida no aparelho. */
    val savedInsulinSettings: InsulinSettings = InsulinSettings(),

    /** Feedback positivo após salvar ou desativar o fator de sensibilidade. */
    val insulinStatusMessage: String? = null,

    /** Mensagem de validação caso os campos numéricos estejam vazios ou inválidos. */
    val insulinErrorMessage: String? = null,

    /** Controla a exibição do diálogo de aviso obrigatório ao ativar o recurso. */
    val showInsulinWarningDialog: Boolean = false
)
