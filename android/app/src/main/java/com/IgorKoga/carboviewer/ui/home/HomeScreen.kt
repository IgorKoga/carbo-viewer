package com.IgorKoga.carboviewer.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Troubleshoot
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import com.IgorKoga.carboviewer.data.model.DetectedFood
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.model.MealHealthRating
import com.IgorKoga.carboviewer.ui.components.AnalysisSkeletonPanel
import com.IgorKoga.carboviewer.ui.components.AnimatedCarbMetric
import com.IgorKoga.carboviewer.ui.components.CarboPanel
import com.IgorKoga.carboviewer.ui.components.EditorialScreenHeader
import com.IgorKoga.carboviewer.ui.components.HairlineSectionHeader
import com.IgorKoga.carboviewer.ui.components.LabeledFieldBlock
import com.IgorKoga.carboviewer.ui.components.MonoStatusBadge
import com.IgorKoga.carboviewer.ui.components.RapidInsulinEstimateCard
import com.IgorKoga.carboviewer.ui.components.SaveMealToFeedDialog
import com.IgorKoga.carboviewer.ui.components.TactilePrimaryButton
import com.IgorKoga.carboviewer.ui.components.TactileSecondaryButton
import com.IgorKoga.carboviewer.ui.components.rememberHealthRatingVisuals
import com.IgorKoga.carboviewer.ui.components.tactilePress
import com.IgorKoga.carboviewer.ui.theme.BrandObsidian
import com.IgorKoga.carboviewer.ui.theme.CarboMonoStyles
import com.IgorKoga.carboviewer.ui.theme.CarboTheme
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme
import java.io.File
import java.util.Locale

/**
 * Composable conectado (stateful) da tela principal de análise por foto.
 */
@Composable
fun HomeScreen(
    onOpenSettingsClick: () -> Unit,
    onOpenFeedClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Atualiza chave configurada e fator de insulina sempre que o usuário volta das Configurações
    LaunchedEffect(Unit) {
        viewModel.refreshLocalPreferences()
    }

    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri: Uri? ->
        viewModel.onImageSelected(selectedUri)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val capturedUri = pendingCameraUri
        pendingCameraUri = null
        if (success && capturedUri != null) {
            viewModel.onImageSelected(capturedUri)
        }
    }

    HomeScreenContent(
        uiState = uiState,
        onOpenSettingsClick = onOpenSettingsClick,
        onOpenFeedClick = onOpenFeedClick,
        onTakePhotoClick = {
            try {
                val photoUri = createTempPlateImageUri(context)
                pendingCameraUri = photoUri
                takePictureLauncher.launch(photoUri)
            } catch (_: ActivityNotFoundException) {
                pendingCameraUri = null
                viewModel.onCameraError("Nenhum aplicativo de câmera disponível neste dispositivo.")
            } catch (_: Exception) {
                pendingCameraUri = null
                viewModel.onCameraError("Não foi possível iniciar a câmera.")
            }
        },
        onPickImageClick = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onAnalyzeClick = viewModel::analyzeSelectedImage,
        onMealWeightChange = viewModel::onMealWeightChange,
        onMealObservationChange = viewModel::onMealObservationChange,
        onEditDetectedFoodClick = viewModel::startEditingDetectedFood,
        onEditFoodNameChange = viewModel::onEditFoodNameChange,
        onEditFoodPortionChange = viewModel::onEditFoodPortionChange,
        onEditFoodCarbsChange = viewModel::onEditFoodCarbsChange,
        onDismissEditFoodDialog = viewModel::dismissEditFoodDialog,
        onConfirmEditFood = viewModel::confirmEditDetectedFood,
        onRemoveDetectedFoodClick = viewModel::removeDetectedFood,
        onSaveToFeedClick = viewModel::openSaveToFeedDialog,
        onFeedTitleInputChange = viewModel::onFeedTitleInputChange,
        onDismissSaveToFeedDialog = viewModel::dismissSaveToFeedDialog,
        onConfirmSaveToFeed = viewModel::confirmSaveToFeed,
        onClearClick = viewModel::clearSelection,
        modifier = modifier
    )
}

/**
 * Versão stateless de [HomeScreen] para `@Preview` e fluxo unidirecional (UDF).
 */
@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    onOpenSettingsClick: () -> Unit,
    onOpenFeedClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onPickImageClick: () -> Unit,
    onAnalyzeClick: () -> Unit,
    onMealWeightChange: (String) -> Unit,
    onMealObservationChange: (String) -> Unit,
    onEditDetectedFoodClick: (Int) -> Unit = {},
    onEditFoodNameChange: (String) -> Unit = {},
    onEditFoodPortionChange: (String) -> Unit = {},
    onEditFoodCarbsChange: (String) -> Unit = {},
    onDismissEditFoodDialog: () -> Unit = {},
    onConfirmEditFood: () -> Unit = {},
    onRemoveDetectedFoodClick: (Int) -> Unit = {},
    onSaveToFeedClick: () -> Unit,
    onFeedTitleInputChange: (String) -> Unit,
    onDismissSaveToFeedDialog: () -> Unit,
    onConfirmSaveToFeed: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLoading = uiState.analysisState is AnalysisResultState.Loading
    val hasOptionalDetails = uiState.mealWeightInput.isNotBlank() || uiState.mealObservationInput.isNotBlank()
    var optionalDetailsExpanded by rememberSaveable { mutableStateOf(hasOptionalDetails) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        EditorialScreenHeader(
            eyebrow = "CarboViewer",
            title = "Analisar refeição",
            subtitle = "Enquadre o prato ou selecione uma imagem para decompor os carboidratos.",
            onOpenSettingsClick = onOpenSettingsClick,
            showBrandMark = true,
            settingsEnabled = !isLoading
        )

        if (!uiState.hasConfiguredApiKey) {
            MissingApiKeyBanner(
                onConfigureClick = onOpenSettingsClick,
                enabled = !isLoading
            )
        }

        PlateViewfinderStage(
            selectedImageUri = uiState.selectedImageUri,
            onTakePhotoClick = onTakePhotoClick,
            onClearClick = onClearClick,
            enabled = !isLoading
        )

        // Bloco expansível discreto para manter o botão "Analisar prato" visível na primeira dobra
        OptionalMealDetailsSection(
            expanded = optionalDetailsExpanded,
            onToggleExpanded = { optionalDetailsExpanded = !optionalDetailsExpanded },
            mealWeightInput = uiState.mealWeightInput,
            mealObservationInput = uiState.mealObservationInput,
            onMealWeightChange = onMealWeightChange,
            onMealObservationChange = onMealObservationChange,
            enabled = !isLoading
        )

        // Barra de ações assimétrica: ação secundária compacta + CTA principal dominante
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileSecondaryButton(
                onClick = onPickImageClick,
                enabled = !isLoading,
                modifier = Modifier.weight(0.95f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Galeria")
            }

            TactilePrimaryButton(
                onClick = onAnalyzeClick,
                enabled = uiState.selectedImageUri != null && !isLoading,
                modifier = Modifier.weight(1.35f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Troubleshoot,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isLoading) "Analisando..." else "Analisar prato")
            }
        }

        AnalysisResultSection(
            analysisState = uiState.analysisState,
            insulinSettings = uiState.insulinSettings,
            isSavingToFeed = uiState.isSavingToFeed,
            isSavedToFeed = uiState.isSavedToFeed,
            feedSaveError = uiState.feedSaveError,
            onEditFoodClick = onEditDetectedFoodClick,
            onRemoveFoodClick = onRemoveDetectedFoodClick,
            onSaveToFeedClick = onSaveToFeedClick,
            onOpenFeedClick = onOpenFeedClick
        )

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (uiState.editingFoodIndex != null) {
        EditDetectedFoodDialog(
            nameInput = uiState.editFoodNameInput,
            portionInput = uiState.editFoodPortionInput,
            carbsInput = uiState.editFoodCarbsInput,
            onNameChange = onEditFoodNameChange,
            onPortionChange = onEditFoodPortionChange,
            onCarbsChange = onEditFoodCarbsChange,
            onDismiss = onDismissEditFoodDialog,
            onConfirm = onConfirmEditFood
        )
    }

    if (uiState.isSaveToFeedDialogOpen) {
        SaveMealToFeedDialog(
            titleInput = uiState.feedTitleInput,
            onTitleChange = onFeedTitleInputChange,
            isSaving = uiState.isSavingToFeed,
            onDismiss = onDismissSaveToFeedDialog,
            onConfirm = onConfirmSaveToFeed,
            description = "Somente os dados da refeição (carboidratos, classificação, alimentos e observações) ficam salvos localmente por até 90 dias, sem guardar a foto."
        )
    }
}

@Composable
private fun MissingApiKeyBanner(
    onConfigureClick: () -> Unit,
    enabled: Boolean
) {
    val carboColors = CarboTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = carboColors.warningContainer,
        border = BorderStroke(1.dp, carboColors.warning.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Key,
                contentDescription = null,
                tint = carboColors.warning,
                modifier = Modifier.size(19.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Chave de IA não configurada",
                    style = MaterialTheme.typography.labelLarge,
                    color = carboColors.onWarningContainer
                )
                Text(
                    text = "Configure sua chave Gemini, OpenAI ou Claude para analisar fotos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = carboColors.onWarningContainer
                )
            }
            TextButton(
                onClick = onConfigureClick,
                enabled = enabled
            ) {
                Text(
                    text = "Configurar",
                    style = MaterialTheme.typography.labelLarge,
                    color = carboColors.warning
                )
            }
        }
    }
}

@Composable
private fun OptionalMealDetailsSection(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    mealWeightInput: String,
    mealObservationInput: String,
    onMealWeightChange: (String) -> Unit,
    onMealObservationChange: (String) -> Unit,
    enabled: Boolean
) {
    val carboColors = CarboTheme.colors
    val activeSummary = remember(mealWeightInput, mealObservationInput) {
        buildList {
            if (mealWeightInput.isNotBlank()) add("${mealWeightInput}g")
            if (mealObservationInput.isNotBlank()) add("com observação")
        }.joinToString(" · ")
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = carboColors.panelSurface,
        border = BorderStroke(1.dp, carboColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled, onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = if (activeSummary.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Peso e observações (opcional)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (activeSummary.isNotEmpty()) {
                            Text(
                                text = activeSummary,
                                style = CarboMonoStyles.metricSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Recolher detalhes opcionais" else "Expandir detalhes opcionais",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(thickness = 1.dp, color = carboColors.hairlineBorder)

                    LabeledFieldBlock(
                        label = "Peso aproximado do prato",
                        value = mealWeightInput,
                        onValueChange = onMealWeightChange,
                        placeholder = "Ex: 400",
                        helperText = "Calibra a estimativa visual das porções na análise.",
                        enabled = enabled,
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
                            if (mealWeightInput.isNotEmpty() && enabled) {
                                IconButton(onClick = { onMealWeightChange("") }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Clear,
                                        contentDescription = "Limpar peso",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    )

                    LabeledFieldBlock(
                        label = "Observações do prato",
                        value = mealObservationInput,
                        onValueChange = onMealObservationChange,
                        placeholder = "Ex: feijão sob a farofa, 1 copo de suco",
                        helperText = "Informe ingredientes encobertos, bebidas ou acompanhamentos para incluir no cálculo.",
                        enabled = enabled,
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            keyboardType = KeyboardType.Text
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (mealObservationInput.isNotEmpty() && enabled) {
                                IconButton(onClick = { onMealObservationChange("") }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Clear,
                                        contentDescription = "Limpar observação",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * Palco óptico do prato com retículas de enquadramento nos cantos.
 */
@Composable
private fun PlateViewfinderStage(
    selectedImageUri: Uri?,
    onTakePhotoClick: () -> Unit,
    onClearClick: () -> Unit,
    enabled: Boolean
) {
    val carboColors = CarboTheme.colors
    val reticleColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    val stageShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(242.dp),
        shape = stageShape,
        color = carboColors.panelSurface,
        border = BorderStroke(1.dp, carboColors.hairlineBorder)
    ) {
        if (selectedImageUri != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Foto selecionada do prato",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(stageShape)
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    BrandObsidian.copy(alpha = 0.42f),
                                    Color.Transparent,
                                    BrandObsidian.copy(alpha = 0.48f)
                                )
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BrandObsidian.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "IMAGEM PRONTA",
                        style = CarboMonoStyles.eyebrow,
                        color = Color(0xFFF4F6F5),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                val clearInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onClearClick,
                    enabled = enabled,
                    interactionSource = clearInteraction,
                    shape = CircleShape,
                    color = BrandObsidian.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(40.dp)
                        .tactilePress(clearInteraction, enabled)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remover foto",
                            tint = Color(0xFFF4F6F5),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                val retakeInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onTakePhotoClick,
                    enabled = enabled,
                    interactionSource = retakeInteraction,
                    shape = RoundedCornerShape(12.dp),
                    color = BrandObsidian.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .tactilePress(retakeInteraction, enabled)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = Color(0xFFF4F6F5),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Nova foto",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFF4F6F5)
                        )
                    }
                }
            }
        } else {
            val captureInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        enabled = enabled,
                        interactionSource = captureInteraction,
                        indication = null,
                        onClick = onTakePhotoClick
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    val bracketLen = 18.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val w = size.width
                    val h = size.height

                    drawLine(reticleColor, Offset(0f, 0f), Offset(bracketLen, 0f), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(0f, 0f), Offset(0f, bracketLen), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(w, 0f), Offset(w - bracketLen, 0f), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(w, 0f), Offset(w, bracketLen), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(0f, h), Offset(bracketLen, h), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(0f, h), Offset(0f, h - bracketLen), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(w, h), Offset(w - bracketLen, h), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(w, h), Offset(w, h - bracketLen), stroke, StrokeCap.Round)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(26.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.CenterFocusWeak,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        MonoStatusBadge(text = "VISOR PRONTO")
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Capturar prato",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Fotografe de cima com boa iluminação para melhor leitura das porções.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.tactilePress(captureInteraction, enabled)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Abrir câmera",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }

                        Text(
                            text = "ou toque no visor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisResultSection(
    analysisState: AnalysisResultState,
    insulinSettings: InsulinSettings,
    isSavingToFeed: Boolean,
    isSavedToFeed: Boolean,
    feedSaveError: String?,
    onEditFoodClick: (Int) -> Unit,
    onRemoveFoodClick: (Int) -> Unit,
    onSaveToFeedClick: () -> Unit,
    onOpenFeedClick: () -> Unit
) {
    AnimatedContent(
        targetState = analysisState,
        transitionSpec = {
            fadeIn(tween(220)).togetherWith(fadeOut(tween(140)))
        },
        label = "analysis_result_state"
    ) { state ->
        when (state) {
            AnalysisResultState.Idle -> Unit

            AnalysisResultState.Loading -> {
                AnalysisSkeletonPanel()
            }

            is AnalysisResultState.Error -> {
                CarboPanel(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "FALHA NA ANÁLISE",
                                style = CarboMonoStyles.eyebrow,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            is AnalysisResultState.Success -> {
                AnalysisSuccessView(
                    response = state.response,
                    insulinSettings = insulinSettings,
                    isSavingToFeed = isSavingToFeed,
                    isSavedToFeed = isSavedToFeed,
                    feedSaveError = feedSaveError,
                    onEditFoodClick = onEditFoodClick,
                    onRemoveFoodClick = onRemoveFoodClick,
                    onSaveToFeedClick = onSaveToFeedClick,
                    onOpenFeedClick = onOpenFeedClick
                )
            }
        }
    }
}

@Composable
private fun AnalysisSuccessView(
    response: CarboAnalysisResponse,
    insulinSettings: InsulinSettings,
    isSavingToFeed: Boolean,
    isSavedToFeed: Boolean,
    feedSaveError: String?,
    onEditFoodClick: (Int) -> Unit,
    onRemoveFoodClick: (Int) -> Unit,
    onSaveToFeedClick: () -> Unit,
    onOpenFeedClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        CarboPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                AnimatedCarbMetric(
                    grams = response.totalCarbsGrams,
                    label = "Total estimado",
                    unitSuffix = "g carb"
                )

                response.confidence?.let { confidence ->
                    MonoStatusBadge(
                        text = "CONFIANÇA ${confidence.uppercase(Locale.getDefault())}",
                        highlighted = true
                    )
                }
            }

            response.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                HorizontalDivider(thickness = 1.dp, color = CarboTheme.colors.hairlineBorder)
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SaveMealToFeedBar(
            isSaving = isSavingToFeed,
            isSaved = isSavedToFeed,
            errorMessage = feedSaveError,
            onSaveClick = onSaveToFeedClick,
            onOpenFeedClick = onOpenFeedClick
        )

        response.resolvedHealthRating?.let { rating ->
            MealHealthAssessmentPanel(
                rating = rating,
                summary = response.healthSummary
            )
        }

        if (response.foods.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HairlineSectionHeader(
                    label = "Alimentos identificados",
                    trailing = {
                        MonoStatusBadge(text = "${response.foods.size} itens")
                    }
                )

                Text(
                    text = "Toque no lápis para corrigir carboidratos ou remover um item antes de salvar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val totalReference = response.totalCarbsGrams.coerceAtLeast(1.0)
                response.foods.forEachIndexed { index, food ->
                    FoodBreakdownRow(
                        food = food,
                        carbShare = (food.carbsGrams / totalReference).toFloat().coerceIn(0f, 1f),
                        onEditClick = { onEditFoodClick(index) },
                        onRemoveClick = { onRemoveFoodClick(index) }
                    )
                    if (index < response.foods.lastIndex) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = CarboTheme.colors.hairlineBorder.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }

        RapidInsulinEstimateCard(
            totalCarbsGrams = response.totalCarbsGrams,
            insulinSettings = insulinSettings
        )
    }
}

@Composable
private fun EditDetectedFoodDialog(
    nameInput: String,
    portionInput: String,
    carbsInput: String,
    onNameChange: (String) -> Unit,
    onPortionChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val isCarbsValid = carbsInput.replace(',', '.').toDoubleOrNull()?.let { it.isFinite() && it >= 0.0 } == true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarboTheme.colors.panelSurface,
        title = {
            Text(
                text = "Ajustar alimento",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledFieldBlock(
                    label = "Alimento",
                    value = nameInput,
                    onValueChange = onNameChange,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                LabeledFieldBlock(
                    label = "Porção",
                    value = portionInput,
                    onValueChange = onPortionChange,
                    placeholder = "Ex: 120g (3 colheres)"
                )
                LabeledFieldBlock(
                    label = "Carboidratos",
                    value = carbsInput,
                    onValueChange = onCarbsChange,
                    suffixText = "g",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = isCarbsValid
            ) {
                Text("Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun SaveMealToFeedBar(
    isSaving: Boolean,
    isSaved: Boolean,
    errorMessage: String?,
    onSaveClick: () -> Unit,
    onOpenFeedClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isSaved) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdded,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Salvo no feed",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                TactileSecondaryButton(
                    onClick = onOpenFeedClick,
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoStories,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver feed")
                }
            }
        } else {
            TactileSecondaryButton(
                onClick = onSaveClick,
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isSaving) "Salvando no feed..." else "Salvar refeição no feed")
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * Painel de classificação nutricional da refeição utilizando ícones vetoriais limpos
 * e os tokens semânticos do Design System (sem emojis).
 */
@Composable
private fun MealHealthAssessmentPanel(
    rating: MealHealthRating,
    summary: String?
) {
    val visuals = rememberHealthRatingVisuals(rating)
    val displaySummary = summary?.trim()?.takeIf { it.isNotEmpty() } ?: rating.defaultSummary

    CarboPanel(
        containerColor = visuals.containerColor,
        borderColor = visuals.borderColor,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = visuals.icon,
                contentDescription = null,
                tint = visuals.accentColor,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "QUALIDADE DA REFEIÇÃO",
                    style = CarboMonoStyles.eyebrow,
                    color = visuals.contentColor
                )
                Text(
                    text = rating.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = visuals.contentColor
                )
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = visuals.borderColor.copy(alpha = 0.7f)
        )

        Text(
            text = displaySummary,
            style = MaterialTheme.typography.bodySmall,
            color = visuals.contentColor
        )
    }
}

@Composable
private fun FoodBreakdownRow(
    food: DetectedFood,
    carbShare: Float,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
                    text = food.name,
                    style = MaterialTheme.typography.bodyLarge,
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
                text = "${formatGrams(food.carbsGrams)} g",
                style = CarboMonoStyles.metricMedium,
                color = if (food.carbsGrams > 0.0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            IconButton(
                onClick = onEditClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Ajustar ${food.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }

            IconButton(
                onClick = onRemoveClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remover ${food.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(CarboTheme.colors.recessedSurface)
        ) {
            if (carbShare > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(carbShare.coerceAtLeast(0.03f))
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

private fun createTempPlateImageUri(context: Context): Uri {
    val platesDir = File(context.cacheDir, "plates").apply { mkdirs() }
    val tempFile = File.createTempFile("plate_", ".jpg", platesDir)
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        tempFile
    )
}

private fun formatGrams(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", value)

@Preview(name = "Tela Inicial — Light", showBackground = true)
@Composable
private fun HomeScreenIdlePreview() {
    CarboViewerTheme(darkTheme = false) {
        HomeScreenContent(
            uiState = HomeUiState(hasConfiguredApiKey = false),
            onOpenSettingsClick = {},
            onOpenFeedClick = {},
            onTakePhotoClick = {},
            onPickImageClick = {},
            onAnalyzeClick = {},
            onMealWeightChange = {},
            onMealObservationChange = {},
            onSaveToFeedClick = {},
            onFeedTitleInputChange = {},
            onDismissSaveToFeedDialog = {},
            onConfirmSaveToFeed = {},
            onClearClick = {}
        )
    }
}

@Preview(name = "Resultado — Dark", showBackground = true)
@Composable
private fun HomeScreenSuccessDarkPreview() {
    CarboViewerTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreenContent(
                uiState = HomeUiState(
                    mealWeightInput = "400",
                    mealObservationInput = "Tem feijão por baixo da farofa",
                    analysisState = AnalysisResultState.Success(
                        CarboAnalysisResponse(
                            totalCarbsGrams = 56.0,
                            foods = listOf(
                                DetectedFood("Arroz branco cozido", "150g (4 colheres de sopa)", 42.0),
                                DetectedFood("Feijão carioca (observação)", "100g (1 concha média)", 14.0),
                                DetectedFood("Frango grelhado", "120g", 0.0)
                            ),
                            confidence = "alta",
                            notes = "Estimativa calibrada pelo peso total informado e observação do feijão.",
                            healthRating = "saudavel",
                            healthSummary = "Refeição equilibrada, com boa combinação de proteína magra, fibras do feijão e carboidratos."
                        )
                    ),
                    insulinSettings = InsulinSettings(
                        enabled = true,
                        insulinUnits = 1.0,
                        carbsGrams = 10.0
                    )
                ),
                onOpenSettingsClick = {},
                onOpenFeedClick = {},
                onTakePhotoClick = {},
                onPickImageClick = {},
                onAnalyzeClick = {},
                onMealWeightChange = {},
                onMealObservationChange = {},
                onSaveToFeedClick = {},
                onFeedTitleInputChange = {},
                onDismissSaveToFeedDialog = {},
                onConfirmSaveToFeed = {},
                onClearClick = {}
            )
        }
    }
}

@Preview(name = "Classificações de Saúde — Light", showBackground = true)
@Composable
private fun MealHealthRatingsPreview() {
    CarboViewerTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MealHealthAssessmentPanel(
                    rating = MealHealthRating.HEALTHY,
                    summary = "Boa presença de proteínas, fibras do feijão e porção equilibrada de arroz."
                )
                MealHealthAssessmentPanel(
                    rating = MealHealthRating.MODERATE,
                    summary = "Prato aceitável, porém com excesso de farofa e poucos vegetais."
                )
                MealHealthAssessmentPanel(
                    rating = MealHealthRating.UNHEALTHY,
                    summary = "Os 4 copos de refrigerante adicionam grande carga de açúcar simples à refeição."
                )
            }
        }
    }
}
