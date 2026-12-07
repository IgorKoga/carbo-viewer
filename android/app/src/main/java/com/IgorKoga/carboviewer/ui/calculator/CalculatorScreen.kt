package com.IgorKoga.carboviewer.ui.calculator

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeleteOutline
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
import com.IgorKoga.carboviewer.data.model.MealCompositionPreset
import com.IgorKoga.carboviewer.data.model.MealItemEntry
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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CalculatorHeader(onOpenSettingsClick = onOpenSettingsClick)

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            CalculatorMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = uiState.mode == mode,
                    onClick = { onModeSelected(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = CalculatorMode.entries.size
                    ),
                    label = { Text(mode.label) }
                )
            }
        }

        when (uiState.mode) {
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

        ResultSummaryCard(
            mode = uiState.mode,
            totalCarbsGrams = uiState.totalCarbsGrams,
            totalMealGrams = uiState.totalMealGrams,
            entries = uiState.activeEntries,
            onRemoveEntryClick = onRemoveEntryClick,
            onClearMealClick = onClearMealClick
        )
    }
}

@Composable
private fun CalculatorHeader(onOpenSettingsClick: () -> Unit) {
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
                text = "Cálculo por Gramas",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Base nutricional brasileira (TACO / TBCA).",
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TotalWeightSection(
    totalWeightInput: String,
    selectedPreset: MealCompositionPreset,
    onTotalWeightChange: (String) -> Unit,
    onPresetSelected: (MealCompositionPreset) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = totalWeightInput,
                onValueChange = onTotalWeightChange,
                label = { Text("Peso aproximado da refeição") },
                placeholder = { Text("Ex: 400") },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Scale, contentDescription = null)
                },
                suffix = { Text("g") },
                trailingIcon = {
                    if (totalWeightInput.isNotEmpty()) {
                        IconButton(onClick = { onTotalWeightChange("") }) {
                            Icon(imageVector = Icons.Outlined.Clear, contentDescription = "Limpar")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Tipo de refeição",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MealCompositionPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { onPresetSelected(preset) },
                        label = { Text(preset.title) }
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text("Buscar alimento (ex: arroz, feijão, pão)") },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(imageVector = Icons.Outlined.Clear, contentDescription = "Limpar busca")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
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
                                        text = "${food.category} • ${food.source}",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = foodGramsInput,
                    onValueChange = onFoodGramsChange,
                    label = { Text("Quantidade") },
                    suffix = { Text("g") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = onAddFoodClick,
                    enabled = selectedFood != null &&
                        (foodGramsInput.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0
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
}

@Composable
private fun ResultSummaryCard(
    mode: CalculatorMode,
    totalCarbsGrams: Double,
    totalMealGrams: Double,
    entries: List<MealItemEntry>,
    onRemoveEntryClick: (String) -> Unit,
    onClearMealClick: () -> Unit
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
                        text = "Carboidratos da refeição",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatDecimal(totalCarbsGrams)} g",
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
                        text = "Total: ${formatDecimal(totalMealGrams)} g",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (entries.isEmpty()) {
                Text(
                    text = if (mode == CalculatorMode.BY_TOTAL_WEIGHT) {
                        "Informe o peso aproximado da refeição em gramas para calcular."
                    } else {
                        "Adicione alimentos acima para calcular o total de carboidratos."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Composição estimada",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (mode == CalculatorMode.BY_FOOD_ITEMS) {
                        TextButton(onClick = onClearMealClick) {
                            Text("Limpar prato")
                        }
                    }
                }

                entries.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.food.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${formatDecimal(entry.grams)} g (${formatDecimal(entry.food.carbsPer100g)}g/100g)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${formatDecimal(entry.carbsGrams)} g",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (mode == CalculatorMode.BY_FOOD_ITEMS) {
                            IconButton(onClick = { onRemoveEntryClick(entry.food.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remover alimento"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDecimal(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", value)

@Preview(name = "Cálculo por Peso Total", showBackground = true)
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
