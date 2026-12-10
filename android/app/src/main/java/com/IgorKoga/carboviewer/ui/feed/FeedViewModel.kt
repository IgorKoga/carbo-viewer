package com.IgorKoga.carboviewer.ui.feed

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.IgorKoga.carboviewer.data.local.MealFeedStorage
import com.IgorKoga.carboviewer.data.model.FeedPeriodFilter
import com.IgorKoga.carboviewer.data.model.MealFeedAnalytics
import com.IgorKoga.carboviewer.data.model.MealFeedEntry
import com.IgorKoga.carboviewer.data.model.MealHealthRating
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel do Feed Particular de refeições.
 *
 * Gerencia o carregamento local das refeições salvas, filtros de período (7 dias / 30 dias / tudo)
 * e qualidade nutricional (✅ / ⚠️ / ❗), expansão de itens, edição de notas e exclusão.
 */
class FeedViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = MealFeedStorage(application.applicationContext)

    private val _uiState = MutableStateFlow(buildState(allEntries = storage.loadEntries()))
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    /** Recarrega o feed do armazenamento local (chamado ao entrar na aba Feed). */
    fun refreshFeed() {
        val latest = storage.loadEntries()
        _uiState.update { current ->
            recomputeDerived(current.copy(allEntries = latest))
        }
    }

    fun onPeriodSelected(period: FeedPeriodFilter) {
        _uiState.update { current ->
            recomputeDerived(current.copy(selectedPeriod = period))
        }
    }

    fun onHealthFilterSelected(rating: MealHealthRating?) {
        _uiState.update { current ->
            val nextRating = if (current.selectedHealthFilter == rating) null else rating
            recomputeDerived(current.copy(selectedHealthFilter = nextRating))
        }
    }

    fun toggleFoodsExpanded(entryId: String) {
        _uiState.update { current ->
            val updated = if (entryId in current.expandedEntryIds) {
                current.expandedEntryIds - entryId
            } else {
                current.expandedEntryIds + entryId
            }
            current.copy(expandedEntryIds = updated)
        }
    }

    fun startEditingEntry(entry: MealFeedEntry) {
        _uiState.update { current ->
            current.copy(
                editingEntry = entry,
                editTitleInput = entry.title,
                editObservationInput = entry.userObservation.orEmpty()
            )
        }
    }

    fun onEditTitleChange(value: String) {
        _uiState.update { it.copy(editTitleInput = value.take(MAX_TITLE_LENGTH)) }
    }

    fun onEditObservationChange(value: String) {
        _uiState.update { it.copy(editObservationInput = value.take(MAX_OBSERVATION_LENGTH)) }
    }

    fun dismissEditDialog() {
        _uiState.update {
            it.copy(
                editingEntry = null,
                editTitleInput = "",
                editObservationInput = ""
            )
        }
    }

    fun confirmEditEntry() {
        val current = _uiState.value
        val target = current.editingEntry ?: return
        val updatedEntries = storage.updateEntry(
            entryId = target.id,
            title = current.editTitleInput,
            userObservation = current.editObservationInput
        )
        _uiState.update { state ->
            recomputeDerived(
                state.copy(
                    allEntries = updatedEntries,
                    editingEntry = null,
                    editTitleInput = "",
                    editObservationInput = "",
                    feedbackMessage = "Refeição atualizada no seu feed."
                )
            )
        }
    }

    fun requestDeleteEntry(entry: MealFeedEntry) {
        _uiState.update { it.copy(pendingDeleteEntry = entry) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(pendingDeleteEntry = null) }
    }

    fun confirmDeleteEntry() {
        val target = _uiState.value.pendingDeleteEntry ?: return
        val updatedEntries = storage.deleteEntry(target.id)
        _uiState.update { state ->
            recomputeDerived(
                state.copy(
                    allEntries = updatedEntries,
                    expandedEntryIds = state.expandedEntryIds - target.id,
                    pendingDeleteEntry = null,
                    feedbackMessage = "Refeição removida do feed."
                )
            )
        }
    }

    fun dismissFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun buildState(allEntries: List<MealFeedEntry>): FeedUiState =
        recomputeDerived(FeedUiState(allEntries = allEntries))

    private fun recomputeDerived(state: FeedUiState): FeedUiState {
        // O resumo do período considera o recorte de datas (7 dias / 30 dias / tudo)
        val periodEntries = MealFeedAnalytics.filterEntries(
            entries = state.allEntries,
            period = state.selectedPeriod,
            healthFilter = null
        )
        val filteredEntries = MealFeedAnalytics.filterEntries(
            entries = state.allEntries,
            period = state.selectedPeriod,
            healthFilter = state.selectedHealthFilter
        )
        return state.copy(
            periodSummary = MealFeedAnalytics.summarize(periodEntries),
            daySections = MealFeedAnalytics.groupByDay(filteredEntries)
        )
    }

    private companion object {
        const val MAX_TITLE_LENGTH = 60
        const val MAX_OBSERVATION_LENGTH = 500
    }
}
