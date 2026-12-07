package com.IgorKoga.carboviewer.ui.plates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.IgorKoga.carboviewer.data.model.BrazilianFoodItem
import com.IgorKoga.carboviewer.data.model.DailyMealSession
import com.IgorKoga.carboviewer.data.model.PlateCalculationResult
import com.IgorKoga.carboviewer.data.model.PlateFoodItem
import com.IgorKoga.carboviewer.data.model.PlateItemMeasureMode
import com.IgorKoga.carboviewer.data.model.PlateNutritionCalculator
import com.IgorKoga.carboviewer.data.model.ResolvedPlateItem
import com.IgorKoga.carboviewer.data.model.SavedPlate
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme
import java.util.Locale

/**
 * Aba intermediária "Meus Pratos": permite cadastrar refeições completas
 * (por gramas, unidades caseiras ou peso total do prato) e repeti-las no dia a dia
 * adicionando ou removendo itens sem precisar reescanear.
 */
@Composable
fun PlatesScreen(
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlatesViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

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
        onDeletePlateClick = viewModel::deleteSavedPlate,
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
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.feedbackMessage != null) {
            FeedbackBanner(
                message = uiState.feedbackMessage,
                onDismiss = onDismissFeedback
            )
        }

        when (uiState.screenMode) {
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Meus Pratos",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Cadastre pratos prontos para repetir sempre que precisar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onOpenSettingsClick) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Abrir configurações"
            )
        }
    }

    if (dailySession != null && dailyCalculation != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Refeição de hoje em aberto",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dailySession.plateName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${dailySession.items.size} itens • ${formatDecimal(dailyCalculation.totalGrams)} g",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${formatDecimal(dailyCalculation.totalCarbsGrams)} g carb",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Button(
                    onClick = onOpenActiveDailyClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Continuar ajustando refeição de hoje")
                }
            }
        }
    }

    Button(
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
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestaurantMenu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Nenhum prato cadastrado ainda",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Monte um prato informando os alimentos em gramas, unidades (ex: 2 bifes) ou o peso total. Depois é só repetir com um toque e ajustar o que mudou no dia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        savedPlates.forEach { cardUi ->
            SavedPlateCard(
                cardUi = cardUi,
                onRepeatClick = { onRepeatPlateClick(cardUi.plate.id) },
                onEditClick = { onStartEditPlate(cardUi.plate.id) },
                onDeleteClick = { onDeletePlateClick(cardUi.plate.id) }
            )
        }
    }
}

@Composable
private fun SavedPlateCard(
    cardUi: SavedPlateCardUi,
    onRepeatClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val plate = cardUi.plate
    val calc = cardUi.calculation

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plate.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${plate.items.size} itens • ${formatDecimal(calc.totalGrams)} g estimados",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${formatDecimal(calc.totalCarbsGrams)} g carb",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                calc.resolvedItems.take(4).forEach { resolved ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "• ${resolved.item.name} (${describeItemPortion(resolved)})",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${formatDecimal(resolved.carbsGrams)} g",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (calc.resolvedItems.size > 4) {
                    Text(
                        text = "+ ${calc.resolvedItems.size - 4} item(ns) no prato",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRepeatClick,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Repetir hoje")
                }

                OutlinedButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Editar prato",
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Excluir prato"
                    )
                }
            }
        }
    }
}

@Composable
private fun PlateEditorView(
    editor: PlateEditorState,
    itemDraft: ItemDraftState,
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
    SubScreenHeader(
        title = if (editor.editingPlateId == null) "Cadastrar prato" else "Editar prato",
        subtitle = "Monte os itens por gramas, unidades ou peso total do prato.",
        onBackClick = onReturnToListClick
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = editor.nameInput,
                onValueChange = onEditorNameChange,
                label = { Text("Nome do prato") },
                placeholder = { Text("Ex: Almoço de trabalho") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = editor.totalWeightInput,
                onValueChange = onEditorTotalWeightChange,
                label = { Text("Peso total aproximado do prato (opcional)") },
                placeholder = { Text("Ex: 450") },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Scale, contentDescription = null)
                },
                suffix = { Text("g") },
                supportingText = {
                    Text("Usado automaticamente para itens marcados como \"Peso do prato\".")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    PlateCalculationSummaryCard(
        title = "Resumo do prato",
        calculation = editor.calculation,
        emptyText = "Adicione pelo menos um alimento abaixo para calcular os carboidratos.",
        onAdjustItemQuantity = onAdjustItemQuantity,
        onRemoveItemClick = onRemoveItemClick
    )

    ItemDraftBuilderCard(
        title = "Adicionar alimento ao prato",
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

    Button(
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
    SubScreenHeader(
        title = session.plateName,
        subtitle = "Refeição de hoje: adicione, remova ou ajuste itens sem alterar o prato salvo.",
        onBackClick = onReturnToListClick
    )

    OutlinedTextField(
        value = totalWeightInput,
        onValueChange = onDailyTotalWeightChange,
        label = { Text("Peso total do prato hoje (opcional)") },
        placeholder = { Text("Ex: 450") },
        leadingIcon = {
            Icon(imageVector = Icons.Outlined.Scale, contentDescription = null)
        },
        suffix = { Text("g") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )

    PlateCalculationSummaryCard(
        title = "Itens da refeição de hoje",
        calculation = calculation,
        emptyText = "Todos os itens foram removidos. Adicione alimentos abaixo ou restaure o prato original.",
        onAdjustItemQuantity = onAdjustItemQuantity,
        onRemoveItemClick = onRemoveItemClick
    )

    ItemDraftBuilderCard(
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
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onResetDailyClick,
            modifier = Modifier.weight(1f)
        ) {
            Text("Restaurar modelo")
        }
        OutlinedButton(
            onClick = onOverwriteTemplateClick,
            modifier = Modifier.weight(1f)
        ) {
            Text("Atualizar salvo")
        }
    }

    Button(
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
private fun SubScreenHeader(
    title: String,
    subtitle: String,
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Voltar para lista de pratos"
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlateCalculationSummaryCard(
    title: String,
    calculation: PlateCalculationResult,
    emptyText: String,
    onAdjustItemQuantity: (String, Double) -> Unit,
    onRemoveItemClick: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Carboidratos estimados",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatDecimal(calculation.totalCarbsGrams)} g",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Total: ${formatDecimal(calculation.totalGrams)} g",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (calculation.missingTotalWeightForAutoItems) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = "Informe um peso total do prato maior que ${formatDecimal(calculation.explicitGramsTotal)} g para distribuir os itens sem peso individual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (calculation.resolvedItems.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                HorizontalDivider()
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                calculation.resolvedItems.forEach { resolved ->
                    val item = resolved.item
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${describeItemPortion(resolved)} • ${formatDecimal(item.carbsPer100g)}g/100g",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (item.measureMode != PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT) {
                            IconButton(
                                onClick = { onAdjustItemQuantity(item.id, -1.0) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Remove,
                                    contentDescription = "Diminuir quantidade",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onAdjustItemQuantity(item.id, 1.0) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Aumentar quantidade",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${formatDecimal(resolved.carbsGrams)} g",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = { onRemoveItemClick(item.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remover item",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemDraftBuilderCard(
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                FoodSourceTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = draft.sourceTab == tab,
                        onClick = { onFoodSourceTabSelected(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = FoodSourceTab.entries.size
                        ),
                        label = { Text(tab.label) }
                    )
                }
            }

            when (draft.sourceTab) {
                FoodSourceTab.TACO -> {
                    OutlinedTextField(
                        value = draft.searchQuery,
                        onValueChange = onSearchQueryChange,
                        label = { Text("Buscar alimento TACO (ex: bife, arroz, feijão)") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (draft.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Clear,
                                        contentDescription = "Limpar busca"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (draft.filteredFoods.isEmpty()) {
                        Text(
                            text = "Nenhum alimento encontrado na base TACO. Use \"Outro alimento\" se preferir cadastrar manualmente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            draft.filteredFoods.take(4).forEach { food ->
                                val isSelected = draft.selectedFood?.id == food.id
                                Surface(
                                    onClick = { onFoodSelected(food) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    },
                                    border = if (isSelected) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = food.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = "1 ${food.unitName} ≈ ${formatDecimal(food.unitGrams)}g",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${formatDecimal(food.carbsPer100g)}g / 100g",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                FoodSourceTab.CUSTOM -> {
                    OutlinedTextField(
                        value = draft.customNameInput,
                        onValueChange = onCustomNameChange,
                        label = { Text("Nome do alimento") },
                        placeholder = { Text("Ex: Panqueca de frango") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.customCarbsPer100gInput,
                        onValueChange = onCustomCarbsPer100gChange,
                        label = { Text("Carboidratos a cada 100 g") },
                        placeholder = { Text("Ex: 22") },
                        suffix = { Text("g/100g") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Text(
                text = "Como informar a quantidade",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PlateItemMeasureMode.entries.forEach { mode ->
                    FilterChip(
                        selected = draft.measureMode == mode,
                        onClick = { onMeasureModeSelected(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            when (draft.measureMode) {
                PlateItemMeasureMode.GRAMS -> {
                    OutlinedTextField(
                        value = draft.gramsInput,
                        onValueChange = onDraftGramsChange,
                        label = { Text("Peso do item") },
                        placeholder = { Text("Ex: 150") },
                        suffix = { Text("g") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                PlateItemMeasureMode.UNITS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.unitCountInput,
                            onValueChange = onDraftUnitCountChange,
                            label = { Text("Qtd") },
                            placeholder = { Text("Ex: 2") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.9f)
                        )
                        OutlinedTextField(
                            value = draft.unitNameInput,
                            onValueChange = onDraftUnitNameChange,
                            label = { Text("Unidade") },
                            placeholder = { Text("bife médio") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = draft.gramsPerUnitInput,
                            onValueChange = onDraftGramsPerUnitChange,
                            label = { Text("g/unid.") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val count = draft.unitCountInput.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val perUnit = draft.gramsPerUnitInput.replace(',', '.').toDoubleOrNull() ?: 0.0
                    if (count > 0.0 && perUnit > 0.0) {
                        Text(
                            text = "Equivale a ${formatDecimal(count * perUnit)} g (${formatDecimal(count)} × ${draft.unitNameInput.ifBlank { "unidade" }})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT -> {
                    Text(
                        text = "Sem peso individual: este item receberá sua parte do \"Peso total do prato\" informado acima.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onAddDraftItemClick,
                enabled = draft.canAddItem,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Adicionar item")
            }
        }
    }
}

@Composable
private fun FeedbackBanner(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Fechar aviso",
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

@Preview(name = "Lista de Pratos Salvos", showBackground = true)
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

@Preview(name = "Refeição de Hoje (Repetir e Ajustar)", showBackground = true)
@Composable
private fun DailyMealSessionPreview() {
    val arroz = BrazilianFoodItem(
        id = "arroz_branco_cozido",
        name = "Arroz branco cozido",
        category = "Cereais",
        carbsPer100g = 28.1,
        source = "TACO",
        unitName = "colher de sopa",
        unitGrams = 25.0
    )
    val bife = BrazilianFoodItem(
        id = "carne_bovina_grelhada",
        name = "Carne bovina grelhada",
        category = "Carnes",
        carbsPer100g = 0.0,
        source = "TACO",
        unitName = "bife médio",
        unitGrams = 100.0
    )
    val session = DailyMealSession(
        sourcePlateId = "1",
        plateName = "Almoço padrão",
        targetTotalWeightGrams = 450.0,
        items = listOf(
            PlateFoodItem(
                id = "a",
                name = "Carne bovina grelhada",
                carbsPer100g = 0.0,
                measureMode = PlateItemMeasureMode.UNITS,
                unitCount = 2.0,
                unitName = "bifes médios",
                gramsPerUnit = 100.0
            ),
            PlateFoodItem(
                id = "b",
                name = "Arroz branco cozido",
                carbsPer100g = 28.1,
                measureMode = PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT
            )
        )
    )

    CarboViewerTheme {
        PlatesScreenContent(
            uiState = PlatesUiState(
                screenMode = PlatesScreenMode.DAILY_SESSION,
                dailySession = session,
                dailySessionTotalWeightInput = "450",
                itemDraft = ItemDraftState(
                    filteredFoods = listOf(arroz, bife),
                    selectedFood = bife,
                    measureMode = PlateItemMeasureMode.UNITS,
                    unitCountInput = "2",
                    unitNameInput = "bife médio",
                    gramsPerUnitInput = "100"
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
