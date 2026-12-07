package com.IgorKoga.carboviewer.ui.home

import android.net.Uri
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse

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

    /** Estado atual da análise de carboidratos (parado, carregando, sucesso ou erro). */
    val analysisState: AnalysisResultState = AnalysisResultState.Idle
)

/**
 * Estados possíveis do resultado da análise vinda do backend Rust + IA.
 *
 * Usar uma `sealed interface` garante que o compilador nos obrigue a tratar
 * todos os casos possíveis (`when (state)`) na tela.
 */
sealed interface AnalysisResultState {
    /** Nenhuma análise iniciada ainda. */
    data object Idle : AnalysisResultState

    /** Aguardando resposta do backend Rust / API da IA. */
    data object Loading : AnalysisResultState

    /** Análise concluída com sucesso. */
    data class Success(val response: CarboAnalysisResponse) : AnalysisResultState

    /** Ocorreu um erro (ex: servidor Rust desligado, chave ausente/inválida ou falha na imagem). */
    data class Error(val message: String) : AnalysisResultState
}
