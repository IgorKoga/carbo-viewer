package com.IgorKoga.carboviewer.ui.home

import android.net.Uri
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import com.IgorKoga.carboviewer.data.model.InsulinSettings

/**
 * Representa TODO o estado visual da tela principal ([HomeScreen]).
 *
 * No Jetpack Compose seguimos o padrão **UDF (Unidirectional Data Flow / Fluxo Unidirecional de Dados)**:
 * 1. O [HomeViewModel] guarda e atualiza este estado.
 * 2. A [HomeScreen] apenas lê este estado e desenha a interface correspondente.
 * 3. Quando o usuário toca em um botão, a tela avisa o ViewModel, que gera um novo [HomeUiState].
 */
data class HomeUiState(
    /** URI da foto do prato escolhida na galeria ou tirada pela câmera. */
    val selectedImageUri: Uri? = null,

    /** Peso aproximado opcional da refeição em gramas informado pelo usuário (ex: "400"). */
    val mealWeightInput: String = "",

    /**
     * Observação opcional do usuário sobre o prato fotografado
     * (ex: ingredientes encobertos, bebidas ou acompanhamentos consumidos junto).
     */
    val mealObservationInput: String = "",

    /** Indica se há uma chave de API configurada para exibir aviso antecipado se faltar. */
    val hasConfiguredApiKey: Boolean = true,

    /** Estado atual da análise de carboidratos (parado, carregando, sucesso ou erro). */
    val analysisState: AnalysisResultState = AnalysisResultState.Idle,

    /** Configuração opcional do fator de sensibilidade de insulina rápida (ativa somente se configurada). */
    val insulinSettings: InsulinSettings = InsulinSettings(),

    /** Índice do alimento identificado pela IA atualmente em edição manual (null se fechado). */
    val editingFoodIndex: Int? = null,
    val editFoodNameInput: String = "",
    val editFoodPortionInput: String = "",
    val editFoodCarbsInput: String = "",

    /** Controla a abertura do diálogo rápido para salvar a refeição analisada no Feed Particular. */
    val isSaveToFeedDialogOpen: Boolean = false,

    /** Título editável da refeição ao salvar no Feed Particular (ex: "Almoço"). */
    val feedTitleInput: String = "",

    /** Indica que a gravação no feed está em andamento. */
    val isSavingToFeed: Boolean = false,

    /** Indica que a análise atual já foi salva no Feed Particular. */
    val isSavedToFeed: Boolean = false,

    /** Eventual mensagem de erro ao tentar salvar no Feed Particular. */
    val feedSaveError: String? = null
)

/**
 * Estados possíveis do resultado da análise vinda da IA multimodal.
 *
 * Usar uma `sealed interface` garante que o compilador nos obrigue a tratar
 * todos os casos possíveis (`when (state)`) na tela.
 */
sealed interface AnalysisResultState {
    /** Nenhuma análise iniciada ainda. */
    data object Idle : AnalysisResultState

    /** Aguardando resposta da API de IA configurada. */
    data object Loading : AnalysisResultState

    /** Análise concluída com sucesso. */
    data class Success(val response: CarboAnalysisResponse) : AnalysisResultState

    /** Ocorreu um erro (ex: chave ausente/inválida, sem conexão ou falha na imagem). */
    data class Error(val message: String) : AnalysisResultState
}
