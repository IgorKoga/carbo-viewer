package com.IgorKoga.carboviewer.ui.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.IgorKoga.carboviewer.data.model.DetectedFood
import com.IgorKoga.carboviewer.data.model.FeedPeriodFilter
import com.IgorKoga.carboviewer.data.model.MealFeedAnalytics
import com.IgorKoga.carboviewer.data.model.MealFeedEntry
import com.IgorKoga.carboviewer.data.model.MealFeedSummary
import com.IgorKoga.carboviewer.data.model.MealHealthRating
import com.IgorKoga.carboviewer.ui.components.CarboPanel
import com.IgorKoga.carboviewer.ui.components.CarboPillChip
import com.IgorKoga.carboviewer.ui.components.CarboSegmentedControl
import com.IgorKoga.carboviewer.ui.components.EditorialEmptyState
import com.IgorKoga.carboviewer.ui.components.EditorialScreenHeader
import com.IgorKoga.carboviewer.ui.components.HairlineSectionHeader
import com.IgorKoga.carboviewer.ui.components.LabeledFieldBlock
import com.IgorKoga.carboviewer.ui.components.MonoStatusBadge
import com.IgorKoga.carboviewer.ui.components.TactilePrimaryButton
import com.IgorKoga.carboviewer.ui.components.rememberHealthRatingVisuals
import com.IgorKoga.carboviewer.ui.components.tactilePress
import com.IgorKoga.carboviewer.ui.theme.CarboMonoStyles
import com.IgorKoga.carboviewer.ui.theme.CarboTheme
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme
import java.util.Locale

/**
 * Aba "Feed": diário visual particular com as refeições salvas localmente no aparelho.
 */
@Composable
fun FeedScreen(
    onOpenSettingsClick: () -> Unit,
    onGoToPhotoClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FeedViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshFeed()
    }

    FeedScreenContent(
        uiState = uiState,
        onOpenSettingsClick = onOpenSettingsClick,
        onGoToPhotoClick = onGoToPhotoClick,
        onPeriodSelected = viewModel::onPeriodSelected,
        onHealthFilterSelected = viewModel::onHealthFilterSelected,
        onToggleFoodsExpanded = viewModel::toggleFoodsExpanded,
        onStartEditEntry = viewModel::startEditingEntry,
        onEditTitleChange = viewModel::onEditTitleChange,
        onEditObservationChange = viewModel::onEditObservationChange,
        onDismissEditDialog = viewModel::dismissEditDialog,
        onConfirmEditEntry = viewModel::confirmEditEntry,
        onRequestDeleteEntry = viewModel::requestDeleteEntry,
        onDismissDeleteDialog = viewModel::dismissDeleteDialog,
        onConfirmDeleteEntry = viewModel::confirmDeleteEntry,
        onDismissFeedback = viewModel::dismissFeedback,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedScreenContent(
    uiState: FeedUiState,
    onOpenSettingsClick: () -> Unit,
    onGoToPhotoClick: () -> Unit,
    onPeriodSelected: (FeedPeriodFilter) -> Unit,
    onHealthFilterSelected: (MealHealthRating?) -> Unit,
    onToggleFoodsExpanded: (String) -> Unit,
    onStartEditEntry: (MealFeedEntry) -> Unit,
    onEditTitleChange: (String) -> Unit,
    onEditObservationChange: (String) -> Unit,
    onDismissEditDialog: () -> Unit,
    onConfirmEditEntry: () -> Unit,
    onRequestDeleteEntry: (MealFeedEntry) -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onConfirmDeleteEntry: () -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "feed_header") {
            EditorialScreenHeader(
                eyebrow = "Diário particular • 90 dias",
                title = "Meu feed",
                subtitle = "Dados das suas refeições salvos localmente por até 90 dias, sem armazenar fotos.",
                onOpenSettingsClick = onOpenSettingsClick
            )
        }

        if (uiState.feedbackMessage != null) {
            item(key = "feed_feedback") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.feedbackMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissFeedback,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Fechar aviso",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!uiState.hasAnySavedMeals) {
            item(key = "feed_empty") {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    EditorialEmptyState(
                        icon = Icons.Outlined.AutoStories,
                        eyebrow = "NENHUMA REFEIÇÃO SALVA",
                        title = "Seu feed particular está vazio",
                        description = "Fotografe um prato na aba Foto, aguarde o cálculo dos carboidratos e toque em \"Salvar no feed\" para registrar sua semana."
                    )
                    TactilePrimaryButton(
                        onClick = onGoToPhotoClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Fotografar primeira refeição")
                    }
                }
            }
        } else {
            item(key = "feed_period_control") {
                CarboSegmentedControl(
                    options = FeedPeriodFilter.entries,
                    selectedOption = uiState.selectedPeriod,
                    optionLabel = { it.label },
                    onOptionSelected = onPeriodSelected
                )
            }

            item(key = "feed_summary_panel") {
                FeedPeriodSummaryPanel(
                    period = uiState.selectedPeriod,
                    summary = uiState.periodSummary
                )
            }

            item(key = "feed_health_filters") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CarboPillChip(
                        label = "Todas",
                        selected = uiState.selectedHealthFilter == null,
                        onClick = { onHealthFilterSelected(null) }
                    )
                    MealHealthRating.entries.forEach { rating ->
                        CarboPillChip(
                            label = rating.label,
                            selected = uiState.selectedHealthFilter == rating,
                            onClick = { onHealthFilterSelected(rating) }
                        )
                    }
                }
            }

            if (uiState.daySections.isEmpty()) {
                item(key = "feed_filtered_empty") {
                    EditorialEmptyState(
                        icon = Icons.Outlined.AutoStories,
                        eyebrow = "SEM RESULTADOS NO FILTRO",
                        title = "Nenhuma refeição neste recorte",
                        description = "Altere o período ou o filtro de qualidade acima para visualizar outras refeições salvas."
                    )
                }
            } else {
                uiState.daySections.forEach { section ->
                    item(key = "day_header_${section.date}") {
                        HairlineSectionHeader(
                            label = section.headerLabel,
                            trailing = {
                                MonoStatusBadge(
                                    text = if (section.entries.size == 1) {
                                        "1 refeição"
                                    } else {
                                        "${section.entries.size} refeições"
                                    }
                                )
                            }
                        )
                    }

                    items(
                        items = section.entries,
                        key = { it.id }
                    ) { entry ->
                        MealFeedPostCard(
                            entry = entry,
                            foodsExpanded = entry.id in uiState.expandedEntryIds,
                            onToggleFoodsExpanded = { onToggleFoodsExpanded(entry.id) },
                            onEditClick = { onStartEditEntry(entry) },
                            onDeleteClick = { onRequestDeleteEntry(entry) }
                        )
                    }
                }
            }
        }

        item(key = "feed_bottom_spacer") {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    // Diálogo rápido para editar título ou observação de uma refeição salva
    if (uiState.editingEntry != null) {
        AlertDialog(
            onDismissRequest = onDismissEditDialog,
            containerColor = CarboTheme.colors.panelSurface,
            title = {
                Text(
                    text = "Editar refeição",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LabeledFieldBlock(
                        label = "Título",
                        value = uiState.editTitleInput,
                        onValueChange = onEditTitleChange,
                        placeholder = "Ex: Almoço de terça",
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    )
                    LabeledFieldBlock(
                        label = "Observação (opcional)",
                        value = uiState.editObservationInput,
                        onValueChange = onEditObservationChange,
                        placeholder = "Ex: almoço fora de casa, sem sobremesa",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmEditEntry) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissEditDialog) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Confirmação de exclusão para evitar remoção acidental
    uiState.pendingDeleteEntry?.let { entryToDelete ->
        AlertDialog(
            onDismissRequest = onDismissDeleteDialog,
            containerColor = CarboTheme.colors.panelSurface,
            title = {
                Text(
                    text = "Remover do feed?",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = "Os dados da refeição \"${entryToDelete.title}\" serão removidos permanentemente do seu feed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteEntry) {
                    Text(
                        text = "Excluir",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDialog) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun FeedPeriodSummaryPanel(
    period: FeedPeriodFilter,
    summary: MealFeedSummary
) {
    val periodSubtitle = when (period) {
        FeedPeriodFilter.THIS_WEEK -> "RESUMO DOS ÚLTIMOS 7 DIAS"
        FeedPeriodFilter.THIS_MONTH -> "RESUMO DOS ÚLTIMOS 30 DIAS"
        FeedPeriodFilter.LAST_90_DAYS -> "RESUMO DOS ÚLTIMOS 90 DIAS"
    }

    CarboPanel(contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = periodSubtitle,
                    style = CarboMonoStyles.eyebrow,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${summary.mealCount}",
                        style = CarboMonoStyles.metricLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (summary.mealCount == 1) "refeição" else "refeições",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "MÉDIA / REFEIÇÃO",
                    style = CarboMonoStyles.eyebrow,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${formatFeedGrams(summary.averageCarbsGrams)} g",
                    style = CarboMonoStyles.metricLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = CarboTheme.colors.hairlineBorder)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val healthyVisuals = rememberHealthRatingVisuals(MealHealthRating.HEALTHY)
            val moderateVisuals = rememberHealthRatingVisuals(MealHealthRating.MODERATE)
            val unhealthyVisuals = rememberHealthRatingVisuals(MealHealthRating.UNHEALTHY)

            HealthCountChip(
                icon = healthyVisuals.icon,
                iconTint = healthyVisuals.accentColor,
                label = MealHealthRating.HEALTHY.label,
                count = summary.healthyCount,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            HealthCountChip(
                icon = moderateVisuals.icon,
                iconTint = moderateVisuals.accentColor,
                label = MealHealthRating.MODERATE.label,
                count = summary.moderateCount,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            HealthCountChip(
                icon = unhealthyVisuals.icon,
                iconTint = unhealthyVisuals.accentColor,
                label = MealHealthRating.UNHEALTHY.label,
                count = summary.unhealthyCount,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HealthCountChip(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    count: Int,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CarboTheme.colors.recessedSurface,
        border = BorderStroke(1.dp, CarboTheme.colors.hairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$count",
                style = CarboMonoStyles.metricMedium,
                color = contentColor
            )
        }
    }
}

/**
 * Cartão leve de refeição no Feed Particular (apenas dados, sem foto):
 * título, horário, carboidratos, metadados, observação do usuário, classificação
 * nutricional (✅/⚠️/❗) e lista expansível de alimentos.
 */
@Composable
private fun MealFeedPostCard(
    entry: MealFeedEntry,
    foodsExpanded: Boolean,
    onToggleFoodsExpanded: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val carboColors = CarboTheme.colors
    val rating = entry.resolvedHealthRating
    val timeText = remember(entry.createdAtEpochMs) {
        MealFeedAnalytics.formatTime(entry.createdAtEpochMs)
    }
    val metadataParts = remember(entry.mealWeightGrams, entry.estimatedInsulinUnits, entry.foods.size) {
        buildList {
            entry.mealWeightGrams?.takeIf { it > 0.0 }?.let {
                add("${formatFeedWholeGrams(it)} g prato")
            }
            entry.estimatedInsulinUnits?.let {
                add("${formatFeedGrams(it)} un insulina")
            }
            if (entry.foods.isNotEmpty()) {
                add("${entry.foods.size} itens")
            }
        }
    }

    CarboPanel(contentPadding = PaddingValues(18.dp)) {
        // Cabeçalho com título, horário, carboidratos em destaque e ações rápidas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = carboColors.recessedSurface,
                        border = BorderStroke(1.dp, carboColors.hairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = timeText,
                                style = CarboMonoStyles.metricSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "${formatFeedGrams(entry.totalCarbsGrams)} g carb",
                    style = CarboMonoStyles.metricLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                if (metadataParts.isNotEmpty()) {
                    Text(
                        text = metadataParts.joinToString("  •  "),
                        style = CarboMonoStyles.metricSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val editInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onEditClick,
                    interactionSource = editInteraction,
                    shape = CircleShape,
                    color = carboColors.recessedSurface,
                    border = BorderStroke(1.dp, carboColors.hairlineBorder),
                    modifier = Modifier
                        .size(38.dp)
                        .tactilePress(editInteraction)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar ${entry.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                val deleteInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onDeleteClick,
                    interactionSource = deleteInteraction,
                    shape = CircleShape,
                    color = carboColors.recessedSurface,
                    border = BorderStroke(1.dp, carboColors.hairlineBorder),
                    modifier = Modifier
                        .size(38.dp)
                        .tactilePress(deleteInteraction)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Excluir ${entry.title}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

            // Observação do usuário (se houver)
            entry.userObservation?.takeIf { it.isNotBlank() }?.let { obs ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = carboColors.recessedSurface,
                    border = BorderStroke(1.dp, carboColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(17.dp)
                        )
                        Text(
                            text = obs,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Resumo da avaliação de saúde (com ícone vetorial semântico)
            if (rating != null) {
                val visuals = rememberHealthRatingVisuals(rating)
                val summaryText = entry.healthSummary?.takeIf { it.isNotBlank() } ?: rating.defaultSummary

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = visuals.containerColor,
                    border = BorderStroke(1.dp, visuals.borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = visuals.icon,
                            contentDescription = rating.label,
                            tint = visuals.accentColor,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = "${rating.label} — $summaryText",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.contentColor
                        )
                    }
                }
            }

            // Lista recolhível dos alimentos detectados
            if (entry.foods.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = carboColors.hairlineBorder.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleFoodsExpanded)
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (foodsExpanded) {
                            "Ocultar alimentos (${entry.foods.size})"
                        } else {
                            "Ver alimentos (${entry.foods.size})"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (foodsExpanded) {
                            Icons.Outlined.ExpandLess
                        } else {
                            Icons.Outlined.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                AnimatedVisibility(
                    visible = foodsExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        entry.foods.forEachIndexed { index, food ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = food.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = food.estimatedPortion,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${formatFeedGrams(food.carbsGrams)} g",
                                    style = CarboMonoStyles.metricSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (index < entry.foods.lastIndex) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = carboColors.hairlineBorder.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

private fun formatFeedGrams(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", value)

private fun formatFeedWholeGrams(value: Double): String =
    String.format(Locale.getDefault(), "%.0f", value)

@Preview(name = "Feed Particular — Light", showBackground = true)
@Composable
private fun FeedScreenPreview() {
    val sampleEntries = listOf(
        MealFeedEntry(
            id = "1",
            title = "Almoço",
            totalCarbsGrams = 56.0,
            mealWeightGrams = 420.0,
            userObservation = "Tem feijão por baixo da farofa",
            foods = listOf(
                DetectedFood("Arroz branco", "150g", 42.0),
                DetectedFood("Feijão carioca", "100g", 14.0)
            ),
            healthRating = "saudavel",
            healthSummary = "Boa combinação de proteínas, fibras do feijão e carboidratos."
        ),
        MealFeedEntry(
            id = "2",
            title = "Jantar",
            totalCarbsGrams = 138.0,
            userObservation = "Tomei 4 copos de refrigerante Conquista Guaraná",
            foods = listOf(
                DetectedFood("Refrigerante Guaraná", "4 copos (800ml)", 84.0)
            ),
            healthRating = "pouco_saudavel",
            healthSummary = "Alto teor de açúcar simples por conta dos 4 copos de refrigerante."
        )
    )
    CarboViewerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            FeedScreenContent(
                uiState = FeedUiState(
                    allEntries = sampleEntries,
                    daySections = MealFeedAnalytics.groupByDay(sampleEntries),
                    periodSummary = MealFeedAnalytics.summarize(sampleEntries),
                    expandedEntryIds = setOf("1")
                ),
                onOpenSettingsClick = {},
                onGoToPhotoClick = {},
                onPeriodSelected = {},
                onHealthFilterSelected = {},
                onToggleFoodsExpanded = {},
                onStartEditEntry = {},
                onEditTitleChange = {},
                onEditObservationChange = {},
                onDismissEditDialog = {},
                onConfirmEditEntry = {},
                onRequestDeleteEntry = {},
                onDismissDeleteDialog = {},
                onConfirmDeleteEntry = {},
                onDismissFeedback = {}
            )
        }
    }
}
