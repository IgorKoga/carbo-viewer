package com.IgorKoga.carboviewer.ui.calculator

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Search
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
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.model.MealCompositionPreset
import com.IgorKoga.carboviewer.data.model.MealItemEntry
import com.IgorKoga.carboviewer.ui.components.AnimatedCarbMetric
import com.IgorKoga.carboviewer.ui.components.CarboPanel
import com.IgorKoga.carboviewer.ui.components.CarboPillChip
import com.IgorKoga.carboviewer.ui.components.CarboSegmentedControl
import com.IgorKoga.carboviewer.ui.components.EditorialScreenHeader
import com.IgorKoga.carboviewer.ui.components.HairlineSectionHeader
import com.IgorKoga.carboviewer.ui.components.LabeledFieldBlock
import com.IgorKoga.carboviewer.ui.components.MonoStatusBadge
import com.IgorKoga.carboviewer.ui.components.RapidInsulinEstimateCard
import com.IgorKoga.carboviewer.ui.components.SaveMealToFeedDialog
import com.IgorKoga.carboviewer.ui.components.TactilePrimaryButton
import com.IgorKoga.carboviewer.ui.components.TactileSecondaryButton
import com.IgorKoga.carboviewer.ui.components.tactilePress
import com.IgorKoga.carboviewer.ui.theme.CarboMonoStyles
import com.IgorKoga.carboviewer.ui.theme.CarboTheme
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme
import java.util.Locale

/**
 * Tela de estimativa de carboidratos por gramas usando a base brasileira TACO/TBCA.
 */
@Composable
fun CalculatorScreen(
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalculatorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshInsulinSettings()
    }

    CalculatorScreenContent(
        uiState = uiState,
        onOpenSettingsClick = onOpenSettingsClick,
        onModeSelected = viewModel::onModeSelected,
        onTotalWeightChange = viewModel::onTotalWeightChange,
        onPresetSelected = viewModel::onPresetSelected,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onFoodSelected = viewModel::onFoodSelected,
        onFoodGramsChange = viewModel::onFoodGramsChange,
        onAddFoodClick = viewModel::addSelectedFoodToMeal,
        onRemoveEntryClick = viewModel::removeCustomEntry,
        onClearMealClick = viewModel::clearCustomMeal,
        onOpenSaveToFeedDialog = viewModel::openSaveToFeedDialog,
        onFeedTitleChange = viewModel::onFeedTitleChange,
        onDismissSaveToFeedDialog = viewModel::dismissSaveToFeedDialog,
        onConfirmSaveToFeed = viewModel::confirmSaveToFeed,
        onDismissFeedback = viewModel::dismissFeedback,
        modifier = modifier
    )
}

@Composable
fun CalculatorScreenContent(
    uiState: CalculatorUiState,
    onOpenSettingsClick: () -> Unit,
    onModeSelected: (CalculatorMode) -> Unit,
    onTotalWeightChange: (String) -> Unit,
    onPresetSelected: (MealCompositionPreset) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFoodSelected: (BrazilianFoodItem) -> Unit,
    onFoodGramsChange: (String) -> Unit,
    onAddFoodClick: () -> Unit,
    onRemoveEntryClick: (String) -> Unit,
    onClearMealClick: () -> Unit,
    onOpenSaveToFeedDialog: () -> Unit = {},
    onFeedTitleChange: (String) -> Unit = {},
    onDismissSaveToFeedDialog: () -> Unit = {},
    onConfirmSaveToFeed: () -> Unit = {},
    onDismissFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        EditorialScreenHeader(
            eyebrow = "Base TACO / TBCA",
            title = "Cálculo por gramas",
            subtitle = "Estime offline pelo peso total ou some cada alimento com precisão.",
            onOpenSettingsClick = onOpenSettingsClick
        )

        uiState.feedbackMessage?.let { message ->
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
                        text = message,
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

        CarboSegmentedControl(
            options = CalculatorMode.entries,
            selectedOption = uiState.mode,
            optionLabel = { it.label },
            onOptionSelected = onModeSelected
        )

        AnimatedContent(
            targetState = uiState.mode,
            transitionSpec = {
                fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
            },
            label = "calculator_mode"
        ) { mode ->
            when (mode) {
                CalculatorMode.BY_TOTAL_WEIGHT -> {
                    TotalWeightSection(
                        totalWeightInput = uiState.totalWeightInput,
                        selectedPreset = uiState.selectedPreset,
                        onTotalWeightChange = onTotalWeightChange,
                        onPresetSelected = onPresetSelected
                    )
                }

                CalculatorMode.BY_FOOD_ITEMS -> {
                    FoodBuilderSection(
                        searchQuery = uiState.searchQuery,
                        filteredFoods = uiState.filteredFoods,
                        selectedFood = uiState.selectedFood,
                        foodGramsInput = uiState.foodGramsInput,
                        onSearchQueryChange = onSearchQueryChange,
                        onFoodSelected = onFoodSelected,
                        onFoodGramsChange = onFoodGramsChange,
                        onAddFoodClick = onAddFoodClick
                    )
                }
            }
        }

        ResultSummarySection(
            mode = uiState.mode,
            totalCarbsGrams = uiState.totalCarbsGrams,
            totalMealGrams = uiState.totalMealGrams,
            entries = uiState.activeEntries,
            insulinSettings = uiState.insulinSettings,
            isSavingToFeed = uiState.isSavingToFeed,
            onSaveToFeedClick = onOpenSaveToFeedDialog,
            onRemoveEntryClick = onRemoveEntryClick,
            onClearMealClick = onClearMealClick
        )

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (uiState.isSaveToFeedDialogOpen) {
        SaveMealToFeedDialog(
            titleInput = uiState.feedTitleInput,
            onTitleChange = onFeedTitleChange,
            isSaving = uiState.isSavingToFeed,
            onDismiss = onDismissSaveToFeedDialog,
            onConfirm = onConfirmSaveToFeed
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TotalWeightSection(
    totalWeightInput: String,
    selectedPreset: MealCompositionPreset,
    onTotalWeightChange: (String) -> Unit,
    onPresetSelected: (MealCompositionPreset) -> Unit
) {
    CarboPanel {
        LabeledFieldBlock(
            label = "Peso aproximado da refeição",
            value = totalWeightInput,
            onValueChange = onTotalWeightChange,
            placeholder = "Ex: 400",
            suffixText = "g",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Scale,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
            },
            trailingIcon = {
                if (totalWeightInput.isNotEmpty()) {
                    IconButton(onClick = { onTotalWeightChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = "Limpar peso",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PERFIL DA REFEIÇÃO",
                style = CarboMonoStyles.eyebrow,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealCompositionPreset.entries.forEach { preset ->
                    CarboPillChip(
                        label = preset.title,
                        selected = selectedPreset == preset,
                        onClick = { onPresetSelected(preset) }
                    )
                }
            }

            Text(
                text = selectedPreset.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FoodBuilderSection(
    searchQuery: String,
    filteredFoods: List<BrazilianFoodItem>,
    selectedFood: BrazilianFoodItem?,
    foodGramsInput: String,
    onSearchQueryChange: (String) -> Unit,
    onFoodSelected: (BrazilianFoodItem) -> Unit,
    onFoodGramsChange: (String) -> Unit,
    onAddFoodClick: () -> Unit
) {
    CarboPanel {
        LabeledFieldBlock(
            label = "Buscar na base brasileira TACO",
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = "Ex: arroz, feijão, pão francês",
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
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

        if (filteredFoods.isEmpty()) {
            Text(
                text = "Nenhum alimento encontrado na base TACO para \"$searchQuery\".",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                filteredFoods.take(5).forEach { food ->
                    val isSelected = selectedFood?.id == food.id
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
                                    text = "${food.category} · ${food.source}",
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            LabeledFieldBlock(
                label = "Quantidade",
                value = foodGramsInput,
                onValueChange = onFoodGramsChange,
                placeholder = "100",
                suffixText = "g",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )

            TactilePrimaryButton(
                onClick = onAddFoodClick,
                enabled = selectedFood != null &&
                    (foodGramsInput.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Adicionar")
            }
        }
    }
}

@Composable
private fun ResultSummarySection(
    mode: CalculatorMode,
    totalCarbsGrams: Double,
    totalMealGrams: Double,
    entries: List<MealItemEntry>,
    insulinSettings: InsulinSettings,
    isSavingToFeed: Boolean,
    onSaveToFeedClick: () -> Unit,
    onRemoveEntryClick: (String) -> Unit,
    onClearMealClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CarboPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                AnimatedCarbMetric(
                    grams = totalCarbsGrams,
                    label = "Carboidratos da refeição",
                    unitSuffix = "g carb"
                )

                MonoStatusBadge(
                    text = "PESO ${formatDecimal(totalMealGrams)} g",
                    highlighted = totalMealGrams > 0.0
                )
            }
        }

        if (entries.isNotEmpty()) {
            TactileSecondaryButton(
                onClick = onSaveToFeedClick,
                enabled = !isSavingToFeed,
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

            RapidInsulinEstimateCard(
                totalCarbsGrams = totalCarbsGrams,
                insulinSettings = insulinSettings
            )
        }

        HairlineSectionHeader(
            label = "Composição estimada",
            trailing = {
                if (mode == CalculatorMode.BY_FOOD_ITEMS && entries.isNotEmpty()) {
                    TextButton(onClick = onClearMealClick) {
                        Text(
                            text = "Limpar",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else if (entries.isNotEmpty()) {
                    MonoStatusBadge(text = "${entries.size} itens")
                }
            }
        )

        if (entries.isEmpty()) {
            Text(
                text = if (mode == CalculatorMode.BY_TOTAL_WEIGHT) {
                    "Informe o peso aproximado da refeição em gramas para calcular."
                } else {
                    "Selecione e adicione alimentos acima para somar o total de carboidratos."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val referenceCarbs = totalCarbsGrams.coerceAtLeast(1.0)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                entries.forEachIndexed { index, entry ->
                    val share = (entry.carbsGrams / referenceCarbs).toFloat().coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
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
                                    text = entry.food.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${formatDecimal(entry.grams)} g · ${formatDecimal(entry.food.carbsPer100g)}g/100g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = "${formatDecimal(entry.carbsGrams)} g",
                                style = CarboMonoStyles.metricMedium,
                                color = if (entry.carbsGrams > 0.0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )

                            if (mode == CalculatorMode.BY_FOOD_ITEMS) {
                                IconButton(
                                    onClick = { onRemoveEntryClick(entry.food.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remover alimento",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(CarboTheme.colors.recessedSurface)
                        ) {
                            if (share > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(share.coerceAtLeast(0.03f))
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }

                    if (index < entries.lastIndex) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = CarboTheme.colors.hairlineBorder.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatDecimal(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", value)

@Preview(name = "Cálculo por Peso Total — Light", showBackground = true)
@Composable
private fun CalculatorTotalWeightPreview() {
    val arroz = BrazilianFoodItem("arroz_branco_cozido", "Arroz branco cozido", "Cereais", 28.1, "TACO")
    val feijao = BrazilianFoodItem("feijao_carioca_cozido", "Feijão carioca cozido", "Leguminosas", 13.6, "TACO")
    val carne = BrazilianFoodItem("carne_bovina_grelhada", "Carne bovina grelhada", "Carnes", 0.0, "TACO")

    CarboViewerTheme {
        CalculatorScreenContent(
            uiState = CalculatorUiState(
                mode = CalculatorMode.BY_TOTAL_WEIGHT,
                totalWeightInput = "400",
                estimatedEntries = listOf(
                    MealItemEntry(arroz, 160.0),
                    MealItemEntry(feijao, 80.0),
                    MealItemEntry(carne, 100.0)
                )
            ),
            onOpenSettingsClick = {},
            onModeSelected = {},
            onTotalWeightChange = {},
            onPresetSelected = {},
            onSearchQueryChange = {},
            onFoodSelected = {},
            onFoodGramsChange = {},
            onAddFoodClick = {},
            onRemoveEntryClick = {},
            onClearMealClick = {}
        )
    }
}
