package com.IgorKoga.carboviewer.ui.plates

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.IgorKoga.carboviewer.data.model.BrazilianFoodItem
import com.IgorKoga.carboviewer.data.model.DailyMealSession
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.model.PlateCalculationResult
import com.IgorKoga.carboviewer.data.model.PlateFoodItem
import com.IgorKoga.carboviewer.data.model.PlateItemMeasureMode
import com.IgorKoga.carboviewer.data.model.PlateNutritionCalculator
import com.IgorKoga.carboviewer.data.model.ResolvedPlateItem
import com.IgorKoga.carboviewer.data.model.SavedPlate
import com.IgorKoga.carboviewer.ui.components.AnimatedCarbMetric
import com.IgorKoga.carboviewer.ui.components.CarboPanel
import com.IgorKoga.carboviewer.ui.components.CarboPillChip
import com.IgorKoga.carboviewer.ui.components.CarboSegmentedControl
import com.IgorKoga.carboviewer.ui.components.EditorialEmptyState
import com.IgorKoga.carboviewer.ui.components.EditorialScreenHeader
import com.IgorKoga.carboviewer.ui.components.HairlineSectionHeader
import com.IgorKoga.carboviewer.ui.components.LabeledFieldBlock
import com.IgorKoga.carboviewer.ui.components.MonoStatusBadge
import com.IgorKoga.carboviewer.ui.components.RapidInsulinEstimateCard
import com.IgorKoga.carboviewer.ui.components.SaveMealToFeedDialog
import com.IgorKoga.carboviewer.ui.components.SubFlowHeader
import com.IgorKoga.carboviewer.ui.components.TactilePrimaryButton
import com.IgorKoga.carboviewer.ui.components.TactileSecondaryButton
import com.IgorKoga.carboviewer.ui.components.tactilePress
import com.IgorKoga.carboviewer.ui.theme.CarboMonoStyles
import com.IgorKoga.carboviewer.ui.theme.CarboTheme
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme
import java.util.Locale

/**
 * Aba "Meus Pratos": cadastro de refeições recorrentes (gramas, unidades caseiras ou
 * peso total) e repetição rápida no dia a dia com ajustes sem alterar o modelo salvo.
 */
@Composable
fun PlatesScreen(
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlatesViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshInsulinSettings()
    }

    BackHandler(enabled = uiState.screenMode != PlatesScreenMode.LIST) {
        viewModel.returnToPlateList()
    }

    PlatesScreenContent(
        uiState = uiState,
        onOpenSettingsClick = onOpenSettingsClick,
        onDismissFeedback = viewModel::dismissFeedback,
        onStartCreatePlate = viewModel::startCreateNewPlate,
        onStartEditPlate = viewModel::startEditPlate,
        onRepeatPlateClick = viewModel::repeatPlateForToday,
        onDeletePlateClick = viewModel::requestDeletePlate,
        onDismissDeletePlateDialog = viewModel::dismissDeletePlateDialog,
        onConfirmDeletePlate = viewModel::confirmDeleteSavedPlate,
        onOpenSaveDailyToFeedDialog = viewModel::openSaveDailyToFeedDialog,
        onFeedTitleChange = viewModel::onFeedTitleChange,
        onDismissSaveToFeedDialog = viewModel::dismissSaveToFeedDialog,
        onConfirmSaveDailyToFeed = viewModel::confirmSaveDailyToFeed,
        onOpenActiveDailyClick = viewModel::openActiveDailySession,
        onReturnToListClick = viewModel::returnToPlateList,
        onEditorNameChange = viewModel::onEditorNameChange,
        onEditorTotalWeightChange = viewModel::onEditorTotalWeightChange,
        onSaveEditorPlateClick = viewModel::saveEditorPlate,
        onDailyTotalWeightChange = viewModel::onDailyTotalWeightChange,
        onResetDailyClick = viewModel::resetDailySessionToTemplate,
        onOverwriteTemplateClick = viewModel::overwriteSavedPlateFromDailySession,
        onFinishDailyClick = viewModel::finishDailySession,
        onFoodSourceTabSelected = viewModel::onFoodSourceTabSelected,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onFoodSelected = viewModel::onFoodSelected,
        onCustomNameChange = viewModel::onCustomNameChange,
        onCustomCarbsPer100gChange = viewModel::onCustomCarbsPer100gChange,
        onMeasureModeSelected = viewModel::onMeasureModeSelected,
        onDraftGramsChange = viewModel::onDraftGramsChange,
        onDraftUnitCountChange = viewModel::onDraftUnitCountChange,
        onDraftUnitNameChange = viewModel::onDraftUnitNameChange,
        onDraftGramsPerUnitChange = viewModel::onDraftGramsPerUnitChange,
        onAddDraftItemClick = viewModel::addDraftItemToCurrentTarget,
        onAdjustItemQuantity = viewModel::adjustItemQuantity,
        onRemoveItemClick = viewModel::removeItemFromCurrentTarget,
        modifier = modifier
    )
}

@Composable
fun PlatesScreenContent(
    uiState: PlatesUiState,
    onOpenSettingsClick: () -> Unit,
    onDismissFeedback: () -> Unit,
    onStartCreatePlate: () -> Unit,
    onStartEditPlate: (String) -> Unit,
    onRepeatPlateClick: (String) -> Unit,
    onDeletePlateClick: (String) -> Unit,
    onDismissDeletePlateDialog: () -> Unit = {},
    onConfirmDeletePlate: () -> Unit = {},
    onOpenSaveDailyToFeedDialog: () -> Unit = {},
    onFeedTitleChange: (String) -> Unit = {},
    onDismissSaveToFeedDialog: () -> Unit = {},
    onConfirmSaveDailyToFeed: () -> Unit = {},
    onOpenActiveDailyClick: () -> Unit,
    onReturnToListClick: () -> Unit,
    onEditorNameChange: (String) -> Unit,
    onEditorTotalWeightChange: (String) -> Unit,
    onSaveEditorPlateClick: () -> Unit,
    onDailyTotalWeightChange: (String) -> Unit,
    onResetDailyClick: () -> Unit,
    onOverwriteTemplateClick: () -> Unit,
    onFinishDailyClick: () -> Unit,
    onFoodSourceTabSelected: (FoodSourceTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFoodSelected: (BrazilianFoodItem) -> Unit,
    onCustomNameChange: (String) -> Unit,
    onCustomCarbsPer100gChange: (String) -> Unit,
    onMeasureModeSelected: (PlateItemMeasureMode) -> Unit,
    onDraftGramsChange: (String) -> Unit,
    onDraftUnitCountChange: (String) -> Unit,
    onDraftUnitNameChange: (String) -> Unit,
    onDraftGramsPerUnitChange: (String) -> Unit,
    onAddDraftItemClick: () -> Unit,
    onAdjustItemQuantity: (String, Double) -> Unit,
    onRemoveItemClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        AnimatedVisibility(
            visible = uiState.feedbackMessage != null,
            enter = fadeIn(tween(180)) + expandVertically(),
            exit = fadeOut(tween(140)) + shrinkVertically()
        ) {
            uiState.feedbackMessage?.let { msg ->
                FeedbackBanner(
                    message = msg,
                    onDismiss = onDismissFeedback
                )
            }
        }

        AnimatedContent(
            targetState = uiState.screenMode,
            transitionSpec = {
                fadeIn(tween(200)).togetherWith(fadeOut(tween(140)))
            },
            label = "plates_screen_mode"
        ) { mode ->
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                when (mode) {
                    PlatesScreenMode.LIST -> {
                        PlatesListView(
                            savedPlates = uiState.savedPlates,
                            dailySession = uiState.dailySession,
                            dailyCalculation = uiState.dailyCalculation,
                            onOpenSettingsClick = onOpenSettingsClick,
                            onStartCreatePlate = onStartCreatePlate,
                            onOpenActiveDailyClick = onOpenActiveDailyClick,
                            onRepeatPlateClick = onRepeatPlateClick,
                            onStartEditPlate = onStartEditPlate,
                            onDeletePlateClick = onDeletePlateClick
                        )
                    }

                    PlatesScreenMode.EDITOR -> {
                        PlateEditorView(
                            editor = uiState.editor,
                            itemDraft = uiState.itemDraft,
                            insulinSettings = uiState.insulinSettings,
                            onReturnToListClick = onReturnToListClick,
                            onEditorNameChange = onEditorNameChange,
                            onEditorTotalWeightChange = onEditorTotalWeightChange,
                            onSaveEditorPlateClick = onSaveEditorPlateClick,
                            onFoodSourceTabSelected = onFoodSourceTabSelected,
                            onSearchQueryChange = onSearchQueryChange,
                            onFoodSelected = onFoodSelected,
                            onCustomNameChange = onCustomNameChange,
                            onCustomCarbsPer100gChange = onCustomCarbsPer100gChange,
                            onMeasureModeSelected = onMeasureModeSelected,
                            onDraftGramsChange = onDraftGramsChange,
                            onDraftUnitCountChange = onDraftUnitCountChange,
                            onDraftUnitNameChange = onDraftUnitNameChange,
                            onDraftGramsPerUnitChange = onDraftGramsPerUnitChange,
                            onAddDraftItemClick = onAddDraftItemClick,
                            onAdjustItemQuantity = onAdjustItemQuantity,
                            onRemoveItemClick = onRemoveItemClick
                        )
                    }

                    PlatesScreenMode.DAILY_SESSION -> {
                        val session = uiState.dailySession
                        val calc = uiState.dailyCalculation
                        if (session != null && calc != null) {
                            DailyMealSessionView(
                                session = session,
                                totalWeightInput = uiState.dailySessionTotalWeightInput,
                                calculation = calc,
                                itemDraft = uiState.itemDraft,
                                insulinSettings = uiState.insulinSettings,
                                isSavingToFeed = uiState.isSavingToFeed,
                                onSaveDailyToFeedClick = onOpenSaveDailyToFeedDialog,
                                onReturnToListClick = onReturnToListClick,
                                onDailyTotalWeightChange = onDailyTotalWeightChange,
                                onResetDailyClick = onResetDailyClick,
                                onOverwriteTemplateClick = onOverwriteTemplateClick,
                                onFinishDailyClick = onFinishDailyClick,
                                onFoodSourceTabSelected = onFoodSourceTabSelected,
                                onSearchQueryChange = onSearchQueryChange,
                                onFoodSelected = onFoodSelected,
                                onCustomNameChange = onCustomNameChange,
                                onCustomCarbsPer100gChange = onCustomCarbsPer100gChange,
                                onMeasureModeSelected = onMeasureModeSelected,
                                onDraftGramsChange = onDraftGramsChange,
                                onDraftUnitCountChange = onDraftUnitCountChange,
                                onDraftUnitNameChange = onDraftUnitNameChange,
                                onDraftGramsPerUnitChange = onDraftGramsPerUnitChange,
                                onAddDraftItemClick = onAddDraftItemClick,
                                onAdjustItemQuantity = onAdjustItemQuantity,
                                onRemoveItemClick = onRemoveItemClick
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    uiState.pendingDeletePlate?.let { plateToDelete ->
        AlertDialog(
            onDismissRequest = onDismissDeletePlateDialog,
            containerColor = CarboTheme.colors.panelSurface,
            title = {
                Text(
                    text = "Excluir prato salvo?",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = "O modelo \"${plateToDelete.name}\" será removido permanentemente dos seus pratos salvos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeletePlate) {
                    Text(
                        text = "Excluir",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeletePlateDialog) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (uiState.isSaveToFeedDialogOpen) {
        SaveMealToFeedDialog(
            titleInput = uiState.feedTitleInput,
            onTitleChange = onFeedTitleChange,
            isSaving = uiState.isSavingToFeed,
            onDismiss = onDismissSaveToFeedDialog,
            onConfirm = onConfirmSaveDailyToFeed
        )
    }
}

@Composable
private fun PlatesListView(
    savedPlates: List<SavedPlateCardUi>,
    dailySession: DailyMealSession?,
    dailyCalculation: PlateCalculationResult?,
    onOpenSettingsClick: () -> Unit,
    onStartCreatePlate: () -> Unit,
    onOpenActiveDailyClick: () -> Unit,
    onRepeatPlateClick: (String) -> Unit,
    onStartEditPlate: (String) -> Unit,
    onDeletePlateClick: (String) -> Unit
) {
    EditorialScreenHeader(
        eyebrow = "Biblioteca pessoal",
        title = "Meus pratos",
        subtitle = "Monte refeições recorrentes uma vez e ajuste em segundos quando repetir.",
        onOpenSettingsClick = onOpenSettingsClick
    )

    if (dailySession != null && dailyCalculation != null) {
        CarboPanel(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = "REFEIÇÃO DE HOJE EM ABERTO",
                    style = CarboMonoStyles.eyebrow,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = dailySession.plateName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${dailySession.items.size} itens · ${formatDecimal(dailyCalculation.totalGrams)} g",
                        style = CarboMonoStyles.metricSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "${formatDecimal(dailyCalculation.totalCarbsGrams)} g",
                    style = CarboMonoStyles.metricLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            TactilePrimaryButton(
                onClick = onOpenActiveDailyClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continuar ajustando hoje")
            }
        }
    }

    TactilePrimaryButton(
        onClick = onStartCreatePlate,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Cadastrar novo prato")
    }

    if (savedPlates.isEmpty()) {
        EditorialEmptyState(
            eyebrow = "Sem modelos salvos",
            title = "Crie seu primeiro prato",
            description = "Informe alimentos em gramas, unidades caseiras (ex: 2 bifes médios) ou apenas o peso total. Depois repita com um toque e ajuste só o que mudou.",
            icon = Icons.Outlined.RestaurantMenu
        )
    } else {
        HairlineSectionHeader(
            label = "Modelos salvos",
            trailing = { MonoStatusBadge(text = "${savedPlates.size}") }
        )

        savedPlates.forEach { cardUi ->
            SavedPlateItemPanel(
                cardUi = cardUi,
                onRepeatClick = { onRepeatPlateClick(cardUi.plate.id) },
                onEditClick = { onStartEditPlate(cardUi.plate.id) },
                onDeleteClick = { onDeletePlateClick(cardUi.plate.id) }
            )
        }
    }
}

@Composable
private fun SavedPlateItemPanel(
    cardUi: SavedPlateCardUi,
    onRepeatClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val plate = cardUi.plate
    val calc = cardUi.calculation
    val carboColors = CarboTheme.colors

    CarboPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = plate.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${plate.items.size} itens · ${formatDecimal(calc.totalGrams)} g estimados",
                    style = CarboMonoStyles.metricSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            MonoStatusBadge(
                text = "${formatDecimal(calc.totalCarbsGrams)} g carb",
                highlighted = true
            )
        }

        HorizontalDivider(thickness = 1.dp, color = carboColors.hairlineBorder)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            calc.resolvedItems.take(4).forEach { resolved ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = resolved.item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = describeItemPortion(resolved),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${formatDecimal(resolved.carbsGrams)} g",
                        style = CarboMonoStyles.metricSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (calc.resolvedItems.size > 4) {
                Text(
                    text = "+ ${calc.resolvedItems.size - 4} item(ns) neste modelo",
                    style = CarboMonoStyles.eyebrow,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactilePrimaryButton(
                onClick = onRepeatClick,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Replay,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Repetir hoje")
            }

            CompactIconAction(
                icon = Icons.Outlined.Edit,
                contentDescription = "Editar prato",
                onClick = onEditClick
            )

            CompactIconAction(
                icon = Icons.Outlined.DeleteOutline,
                contentDescription = "Excluir prato",
                onClick = onDeleteClick,
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun CompactIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    val interactionSource = remember { MutableInteractionSource() }
    val carboColors = CarboTheme.colors

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = carboColors.recessedSurface,
        border = BorderStroke(1.dp, carboColors.hairlineBorder),
        modifier = Modifier
            .size(52.dp)
            .tactilePress(interactionSource)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun PlateEditorView(
    editor: PlateEditorState,
    itemDraft: ItemDraftState,
    insulinSettings: InsulinSettings,
    onReturnToListClick: () -> Unit,
    onEditorNameChange: (String) -> Unit,
    onEditorTotalWeightChange: (String) -> Unit,
    onSaveEditorPlateClick: () -> Unit,
    onFoodSourceTabSelected: (FoodSourceTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFoodSelected: (BrazilianFoodItem) -> Unit,
    onCustomNameChange: (String) -> Unit,
    onCustomCarbsPer100gChange: (String) -> Unit,
    onMeasureModeSelected: (PlateItemMeasureMode) -> Unit,
    onDraftGramsChange: (String) -> Unit,
    onDraftUnitCountChange: (String) -> Unit,
    onDraftUnitNameChange: (String) -> Unit,
    onDraftGramsPerUnitChange: (String) -> Unit,
    onAddDraftItemClick: () -> Unit,
    onAdjustItemQuantity: (String, Double) -> Unit,
    onRemoveItemClick: (String) -> Unit
) {
    SubFlowHeader(
        eyebrow = if (editor.editingPlateId == null) "Novo modelo" else "Editar modelo",
        title = if (editor.editingPlateId == null) "Cadastrar prato" else "Editar prato",
        subtitle = "Combine itens por gramas, unidades ou peso total do prato.",
        onBackClick = onReturnToListClick
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LabeledFieldBlock(
            label = "Nome do prato",
            value = editor.nameInput,
            onValueChange = onEditorNameChange,
            placeholder = "Ex: Almoço de trabalho"
        )

        LabeledFieldBlock(
            label = "Peso total aproximado (opcional)",
            value = editor.totalWeightInput,
            onValueChange = onEditorTotalWeightChange,
            placeholder = "Ex: 450",
            helperText = "Distribui automaticamente itens marcados como \"Peso do prato\".",
            suffixText = "g",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Scale,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
            }
        )
    }

    PlateCalculationSummarySection(
        sectionLabel = "Composição do prato",
        calculation = editor.calculation,
        insulinSettings = insulinSettings,
        emptyText = "Adicione pelo menos um alimento abaixo para calcular os carboidratos.",
        onAdjustItemQuantity = onAdjustItemQuantity,
        onRemoveItemClick = onRemoveItemClick
    )

    ItemDraftBuilderPanel(
        eyebrow = "Adicionar ingrediente",
        title = "Novo alimento ao prato",
        draft = itemDraft,
        onFoodSourceTabSelected = onFoodSourceTabSelected,
        onSearchQueryChange = onSearchQueryChange,
        onFoodSelected = onFoodSelected,
        onCustomNameChange = onCustomNameChange,
        onCustomCarbsPer100gChange = onCustomCarbsPer100gChange,
        onMeasureModeSelected = onMeasureModeSelected,
        onDraftGramsChange = onDraftGramsChange,
        onDraftUnitCountChange = onDraftUnitCountChange,
        onDraftUnitNameChange = onDraftUnitNameChange,
        onDraftGramsPerUnitChange = onDraftGramsPerUnitChange,
        onAddDraftItemClick = onAddDraftItemClick
    )

    TactilePrimaryButton(
        onClick = onSaveEditorPlateClick,
        enabled = editor.canSave,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Outlined.BookmarkAdded,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (editor.editingPlateId == null) "Salvar prato" else "Salvar alterações")
    }
}

@Composable
private fun DailyMealSessionView(
    session: DailyMealSession,
    totalWeightInput: String,
    calculation: PlateCalculationResult,
    itemDraft: ItemDraftState,
    insulinSettings: InsulinSettings,
    isSavingToFeed: Boolean,
    onSaveDailyToFeedClick: () -> Unit,
    onReturnToListClick: () -> Unit,
    onDailyTotalWeightChange: (String) -> Unit,
    onResetDailyClick: () -> Unit,
    onOverwriteTemplateClick: () -> Unit,
    onFinishDailyClick: () -> Unit,
    onFoodSourceTabSelected: (FoodSourceTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFoodSelected: (BrazilianFoodItem) -> Unit,
    onCustomNameChange: (String) -> Unit,
    onCustomCarbsPer100gChange: (String) -> Unit,
    onMeasureModeSelected: (PlateItemMeasureMode) -> Unit,
    onDraftGramsChange: (String) -> Unit,
    onDraftUnitCountChange: (String) -> Unit,
    onDraftUnitNameChange: (String) -> Unit,
    onDraftGramsPerUnitChange: (String) -> Unit,
    onAddDraftItemClick: () -> Unit,
    onAdjustItemQuantity: (String, Double) -> Unit,
    onRemoveItemClick: (String) -> Unit
) {
    SubFlowHeader(
        eyebrow = "Refeição de hoje",
        title = session.plateName,
        subtitle = "Ajuste porções ou adicione extras sem alterar o prato salvo.",
        onBackClick = onReturnToListClick
    )

    LabeledFieldBlock(
        label = "Peso total do prato hoje (opcional)",
        value = totalWeightInput,
        onValueChange = onDailyTotalWeightChange,
        placeholder = "Ex: 450",
        suffixText = "g",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Scale,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
        }
    )

    PlateCalculationSummarySection(
        sectionLabel = "Itens de hoje",
        calculation = calculation,
        insulinSettings = insulinSettings,
        emptyText = "Todos os itens foram removidos. Adicione alimentos abaixo ou restaure o modelo.",
        onAdjustItemQuantity = onAdjustItemQuantity,
        onRemoveItemClick = onRemoveItemClick
    )

    TactileSecondaryButton(
        onClick = onSaveDailyToFeedClick,
        enabled = calculation.resolvedItems.isNotEmpty() && !isSavingToFeed,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Outlined.BookmarkAdd,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (isSavingToFeed) "Salvando no feed..." else "Salvar refeição no feed")
    }

    ItemDraftBuilderPanel(
        eyebrow = "Ajuste rápido",
        title = "Adicionar item extra para hoje",
        draft = itemDraft,
        onFoodSourceTabSelected = onFoodSourceTabSelected,
        onSearchQueryChange = onSearchQueryChange,
        onFoodSelected = onFoodSelected,
        onCustomNameChange = onCustomNameChange,
        onCustomCarbsPer100gChange = onCustomCarbsPer100gChange,
        onMeasureModeSelected = onMeasureModeSelected,
        onDraftGramsChange = onDraftGramsChange,
        onDraftUnitCountChange = onDraftUnitCountChange,
        onDraftUnitNameChange = onDraftUnitNameChange,
        onDraftGramsPerUnitChange = onDraftGramsPerUnitChange,
        onAddDraftItemClick = onAddDraftItemClick
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TactileSecondaryButton(
            onClick = onResetDailyClick,
            modifier = Modifier.weight(1f)
        ) {
            Text("Restaurar modelo")
        }
        TactileSecondaryButton(
            onClick = onOverwriteTemplateClick,
            modifier = Modifier.weight(1f)
        ) {
            Text("Atualizar salvo")
        }
    }

    TactilePrimaryButton(
        onClick = onFinishDailyClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Concluir refeição de hoje")
    }
}

@Composable
private fun PlateCalculationSummarySection(
    sectionLabel: String,
    calculation: PlateCalculationResult,
    insulinSettings: InsulinSettings,
    emptyText: String,
    onAdjustItemQuantity: (String, Double) -> Unit,
    onRemoveItemClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CarboPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                AnimatedCarbMetric(
                    grams = calculation.totalCarbsGrams,
                    label = "Carboidratos estimados",
                    unitSuffix = "g carb"
                )

                MonoStatusBadge(
                    text = "TOTAL ${formatDecimal(calculation.totalGrams)} g"
                )
            }

            if (calculation.missingTotalWeightForAutoItems) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "Informe um peso total maior que ${formatDecimal(calculation.explicitGramsTotal)} g para distribuir os itens sem peso individual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        HairlineSectionHeader(
            label = sectionLabel,
            trailing = {
                MonoStatusBadge(text = "${calculation.resolvedItems.size} itens")
            }
        )

        if (calculation.resolvedItems.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                calculation.resolvedItems.forEachIndexed { index, resolved ->
                    val item = resolved.item
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${describeItemPortion(resolved)} · ${formatDecimal(item.carbsPer100g)}g/100g",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (item.measureMode != PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MicroStepperButton(
                                    icon = Icons.Outlined.Remove,
                                    contentDescription = "Diminuir quantidade",
                                    onClick = { onAdjustItemQuantity(item.id, -1.0) }
                                )
                                MicroStepperButton(
                                    icon = Icons.Outlined.Add,
                                    contentDescription = "Aumentar quantidade",
                                    onClick = { onAdjustItemQuantity(item.id, 1.0) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${formatDecimal(resolved.carbsGrams)} g",
                            style = CarboMonoStyles.metricMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        IconButton(
                            onClick = { onRemoveItemClick(item.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remover item",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (index < calculation.resolvedItems.lastIndex) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = CarboTheme.colors.hairlineBorder.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }

        if (calculation.resolvedItems.isNotEmpty()) {
            RapidInsulinEstimateCard(
                totalCarbsGrams = calculation.totalCarbsGrams,
                insulinSettings = insulinSettings
            )
        }
    }
}

@Composable
private fun MicroStepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val carboColors = CarboTheme.colors

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = carboColors.panelSurface,
        border = BorderStroke(1.dp, carboColors.hairlineBorder),
        modifier = Modifier
            .size(32.dp)
            .tactilePress(interactionSource)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemDraftBuilderPanel(
    eyebrow: String,
    title: String,
    draft: ItemDraftState,
    onFoodSourceTabSelected: (FoodSourceTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFoodSelected: (BrazilianFoodItem) -> Unit,
    onCustomNameChange: (String) -> Unit,
    onCustomCarbsPer100gChange: (String) -> Unit,
    onMeasureModeSelected: (PlateItemMeasureMode) -> Unit,
    onDraftGramsChange: (String) -> Unit,
    onDraftUnitCountChange: (String) -> Unit,
    onDraftUnitNameChange: (String) -> Unit,
    onDraftGramsPerUnitChange: (String) -> Unit,
    onAddDraftItemClick: () -> Unit
) {
    CarboPanel {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = eyebrow.uppercase(Locale.getDefault()),
                style = CarboMonoStyles.eyebrow,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        CarboSegmentedControl(
            options = FoodSourceTab.entries,
            selectedOption = draft.sourceTab,
            optionLabel = { it.label },
            onOptionSelected = onFoodSourceTabSelected
        )

        when (draft.sourceTab) {
            FoodSourceTab.TACO -> {
                LabeledFieldBlock(
                    label = "Buscar na tabela TACO",
                    value = draft.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = "Ex: bife, arroz, feijão",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (draft.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = "Limpar busca",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                )

                if (draft.filteredFoods.isEmpty()) {
                    Text(
                        text = "Nenhum alimento encontrado na base TACO. Alterne para \"Outro alimento\" para cadastrar manualmente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        draft.filteredFoods.take(4).forEach { food ->
                            val isSelected = draft.selectedFood?.id == food.id
                            val interactionSource = remember { MutableInteractionSource() }
                            Surface(
                                onClick = { onFoodSelected(food) },
                                interactionSource = interactionSource,
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    CarboTheme.colors.recessedSurface
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        CarboTheme.colors.hairlineBorder
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactilePress(interactionSource)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                            text = "1 ${food.unitName} ≈ ${formatDecimal(food.unitGrams)} g",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${formatDecimal(food.carbsPer100g)}g/100g",
                                        style = CarboMonoStyles.metricSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FoodSourceTab.CUSTOM -> {
                LabeledFieldBlock(
                    label = "Nome do alimento",
                    value = draft.customNameInput,
                    onValueChange = onCustomNameChange,
                    placeholder = "Ex: Panqueca de frango"
                )
                LabeledFieldBlock(
                    label = "Carboidratos por 100 g",
                    value = draft.customCarbsPer100gInput,
                    onValueChange = onCustomCarbsPer100gChange,
                    placeholder = "Ex: 22",
                    suffixText = "g/100g",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "FORMA DE MEDIÇÃO",
                style = CarboMonoStyles.eyebrow,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlateItemMeasureMode.entries.forEach { mode ->
                    CarboPillChip(
                        label = mode.label,
                        selected = draft.measureMode == mode,
                        onClick = { onMeasureModeSelected(mode) }
                    )
                }
            }
        }

        when (draft.measureMode) {
            PlateItemMeasureMode.GRAMS -> {
                LabeledFieldBlock(
                    label = "Peso do item",
                    value = draft.gramsInput,
                    onValueChange = onDraftGramsChange,
                    placeholder = "Ex: 150",
                    suffixText = "g",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }

            PlateItemMeasureMode.UNITS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LabeledFieldBlock(
                        label = "Qtd",
                        value = draft.unitCountInput,
                        onValueChange = onDraftUnitCountChange,
                        placeholder = "2",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.85f)
                    )
                    LabeledFieldBlock(
                        label = "Unidade",
                        value = draft.unitNameInput,
                        onValueChange = onDraftUnitNameChange,
                        placeholder = "bife médio",
                        modifier = Modifier.weight(1.35f)
                    )
                    LabeledFieldBlock(
                        label = "g/unid.",
                        value = draft.gramsPerUnitInput,
                        onValueChange = onDraftGramsPerUnitChange,
                        placeholder = "100",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.95f)
                    )
                }

                val count = draft.unitCountInput.replace(',', '.').toDoubleOrNull() ?: 0.0
                val perUnit = draft.gramsPerUnitInput.replace(',', '.').toDoubleOrNull() ?: 0.0
                if (count > 0.0 && perUnit > 0.0) {
                    MonoStatusBadge(
                        text = "EQUIVALE A ${formatDecimal(count * perUnit)} g (${formatDecimal(count)} × ${draft.unitNameInput.ifBlank { "unid." }})"
                    )
                }
            }

            PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT -> {
                Text(
                    text = "Sem peso individual: este item receberá sua fração a partir do peso total do prato informado acima.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        TactilePrimaryButton(
            onClick = onAddDraftItemClick,
            enabled = draft.canAddItem,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Adicionar item")
        }
    }
}

@Composable
private fun FeedbackBanner(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(34.dp)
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

private fun describeItemPortion(resolved: ResolvedPlateItem): String {
    val item = resolved.item
    return when (item.measureMode) {
        PlateItemMeasureMode.GRAMS -> "${formatDecimal(resolved.resolvedGrams)} g"
        PlateItemMeasureMode.UNITS -> {
            val count = item.unitCount ?: 0.0
            val countLabel = if (count % 1.0 == 0.0) count.toInt().toString() else formatDecimal(count)
            "$countLabel ${item.unitName} (${formatDecimal(resolved.resolvedGrams)} g)"
        }
        PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT ->
            if (resolved.resolvedGrams > 0.0) {
                "~${formatDecimal(resolved.resolvedGrams)} g pelo peso total"
            } else {
                "Aguardando peso total"
            }
    }
}

private fun formatDecimal(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", value)

@Preview(name = "Lista de Pratos Salvos — Light", showBackground = true)
@Composable
private fun PlatesListPreview() {
    val samplePlate = SavedPlate(
        id = "1",
        name = "Almoço padrão",
        targetTotalWeightGrams = 430.0,
        items = listOf(
            PlateFoodItem(
                id = "a",
                name = "Arroz branco cozido",
                carbsPer100g = 28.1,
                measureMode = PlateItemMeasureMode.GRAMS,
                grams = 150.0
            ),
            PlateFoodItem(
                id = "b",
                name = "Feijão carioca cozido",
                carbsPer100g = 13.6,
                measureMode = PlateItemMeasureMode.UNITS,
                unitCount = 1.0,
                unitName = "concha média",
                gramsPerUnit = 86.0
            ),
            PlateFoodItem(
                id = "c",
                name = "Carne bovina grelhada",
                carbsPer100g = 0.0,
                measureMode = PlateItemMeasureMode.UNITS,
                unitCount = 2.0,
                unitName = "bifes médios",
                gramsPerUnit = 100.0
            )
        )
    )
    val calc = PlateNutritionCalculator.calculate(samplePlate)

    CarboViewerTheme {
        PlatesScreenContent(
            uiState = PlatesUiState(
                screenMode = PlatesScreenMode.LIST,
                savedPlates = listOf(SavedPlateCardUi(samplePlate, calc)),
                dailySession = DailyMealSession(
                    sourcePlateId = "1",
                    plateName = "Almoço padrão",
                    targetTotalWeightGrams = 430.0,
                    items = samplePlate.items
                )
            ),
            onOpenSettingsClick = {},
            onDismissFeedback = {},
            onStartCreatePlate = {},
            onStartEditPlate = {},
            onRepeatPlateClick = {},
            onDeletePlateClick = {},
            onOpenActiveDailyClick = {},
            onReturnToListClick = {},
            onEditorNameChange = {},
            onEditorTotalWeightChange = {},
            onSaveEditorPlateClick = {},
            onDailyTotalWeightChange = {},
            onResetDailyClick = {},
            onOverwriteTemplateClick = {},
            onFinishDailyClick = {},
            onFoodSourceTabSelected = {},
            onSearchQueryChange = {},
            onFoodSelected = {},
            onCustomNameChange = {},
            onCustomCarbsPer100gChange = {},
            onMeasureModeSelected = {},
            onDraftGramsChange = {},
            onDraftUnitCountChange = {},
            onDraftUnitNameChange = {},
            onDraftGramsPerUnitChange = {},
            onAddDraftItemClick = {},
            onAdjustItemQuantity = { _, _ -> },
            onRemoveItemClick = {}
        )
    }
}
