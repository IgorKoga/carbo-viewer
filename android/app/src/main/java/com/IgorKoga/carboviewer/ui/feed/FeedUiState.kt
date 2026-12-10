package com.IgorKoga.carboviewer.ui.feed

import com.IgorKoga.carboviewer.data.model.FeedPeriodFilter
import com.IgorKoga.carboviewer.data.model.MealFeedDaySection
import com.IgorKoga.carboviewer.data.model.MealFeedEntry
import com.IgorKoga.carboviewer.data.model.MealFeedSummary
import com.IgorKoga.carboviewer.data.model.MealHealthRating

/**
 * Estado imutável da tela do Feed Particular de refeições ([FeedScreen]).
 */
data class FeedUiState(
    /** Todas as refeições salvas no aparelho (sem filtros aplicados). */
    val allEntries: List<MealFeedEntry> = emptyList(),

    /** Filtro de período ativo (padrão: últimos 7 dias — visão semanal). */
    val selectedPeriod: FeedPeriodFilter = FeedPeriodFilter.THIS_WEEK,

    /** Filtro opcional por classificação nutricional (null = mostrar todas). */
    val selectedHealthFilter: MealHealthRating? = null,

    /** Refeições filtradas e agrupadas por dia para renderização no feed. */
    val daySections: List<MealFeedDaySection> = emptyList(),

    /** Resumo numérico e contagem de ✅ / ⚠️ / ❗ das refeições no período selecionado. */
    val periodSummary: MealFeedSummary = MealFeedSummary(
        mealCount = 0,
        totalCarbsGrams = 0.0,
        averageCarbsGrams = 0.0,
        healthyCount = 0,
        moderateCount = 0,
        unhealthyCount = 0
    ),

    /** IDs das postagens com a lista de alimentos atualmente expandida. */
    val expandedEntryIds: Set<String> = emptySet(),

    /** Entrada selecionada para edição rápida de título/observação (null = diálogo fechado). */
    val editingEntry: MealFeedEntry? = null,
    val editTitleInput: String = "",
    val editObservationInput: String = "",

    /** Entrada aguardando confirmação de exclusão (null = diálogo fechado). */
    val pendingDeleteEntry: MealFeedEntry? = null,

    /** Mensagem breve de retorno após edição ou exclusão. */
    val feedbackMessage: String? = null
) {
    val hasAnySavedMeals: Boolean
        get() = allEntries.isNotEmpty()
}
