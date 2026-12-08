package com.IgorKoga.carboviewer.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Troubleshoot
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import com.IgorKoga.carboviewer.data.model.DetectedFood
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.ui.components.AnalysisSkeletonPanel
import com.IgorKoga.carboviewer.ui.components.AnimatedCarbMetric
import com.IgorKoga.carboviewer.ui.components.CarboPanel
import com.IgorKoga.carboviewer.ui.components.EditorialScreenHeader
import com.IgorKoga.carboviewer.ui.components.HairlineSectionHeader
import com.IgorKoga.carboviewer.ui.components.LabeledFieldBlock
import com.IgorKoga.carboviewer.ui.components.MonoStatusBadge
import com.IgorKoga.carboviewer.ui.components.TactilePrimaryButton
import com.IgorKoga.carboviewer.ui.components.TactileSecondaryButton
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
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Atualiza o fator de insulina sempre que o usuário volta das Configurações
    LaunchedEffect(Unit) {
        viewModel.refreshInsulinSettings()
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
    onTakePhotoClick: () -> Unit,
    onPickImageClick: () -> Unit,
    onAnalyzeClick: () -> Unit,
    onMealWeightChange: (String) -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLoading = uiState.analysisState is AnalysisResultState.Loading

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        EditorialScreenHeader(
            eyebrow = "CarboViewer",
            title = "Analisar refeição",
            subtitle = "Enquadre o prato ou selecione uma imagem para decompor os carboidratos.",
            onOpenSettingsClick = onOpenSettingsClick,
            showBrandMark = true,
            settingsEnabled = !isLoading
        )

        PlateViewfinderStage(
            selectedImageUri = uiState.selectedImageUri,
            onTakePhotoClick = onTakePhotoClick,
            onClearClick = onClearClick,
            enabled = !isLoading
        )

        LabeledFieldBlock(
            label = "Peso aproximado do prato (opcional)",
            value = uiState.mealWeightInput,
            onValueChange = onMealWeightChange,
            placeholder = "Ex: 400",
            helperText = "O peso total calibra a estimativa visual das porções no backend.",
            enabled = !isLoading,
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
                if (uiState.mealWeightInput.isNotEmpty() && !isLoading) {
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
            insulinSettings = uiState.insulinSettings
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * Palco óptico do prato com retículas de enquadramento nos cantos.
 * Alinhamento assimétrico editorial no estado vazio e visualização full-bleed quando há imagem.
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
            .height(256.dp),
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

                // Degradê discreto superior e inferior para leitura legível dos controles sobre a foto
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

                // Badge técnico superior esquerdo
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

                // Ação de remover foto no canto superior direito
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

                // Atalho para refotografar no canto inferior direito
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
                // Retículas ópticas minimalistas nos 4 cantos do visor
                Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    val bracketLen = 18.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val w = size.width
                    val h = size.height

                    // Top-left
                    drawLine(reticleColor, Offset(0f, 0f), Offset(bracketLen, 0f), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(0f, 0f), Offset(0f, bracketLen), stroke, StrokeCap.Round)
                    // Top-right
                    drawLine(reticleColor, Offset(w, 0f), Offset(w - bracketLen, 0f), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(w, 0f), Offset(w, bracketLen), stroke, StrokeCap.Round)
                    // Bottom-left
                    drawLine(reticleColor, Offset(0f, h), Offset(bracketLen, h), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(0f, h), Offset(0f, h - bracketLen), stroke, StrokeCap.Round)
                    // Bottom-right
                    drawLine(reticleColor, Offset(w, h), Offset(w - bracketLen, h), stroke, StrokeCap.Round)
                    drawLine(reticleColor, Offset(w, h), Offset(w, h - bracketLen), stroke, StrokeCap.Round)
                }

                // Composição assimétrica interna: identidade técnica no topo-esquerdo, ação na base
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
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
    insulinSettings: InsulinSettings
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
                    insulinSettings = insulinSettings
                )
            }
        }
    }
}

@Composable
private fun AnalysisSuccessView(
    response: CarboAnalysisResponse,
    insulinSettings: InsulinSettings
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Bloco principal de métrica: único painel elevado da seção de carboidratos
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

        // Decomposição dos alimentos usando linhas hairline e espaço negativo (anti-overuse de cards)
        if (response.foods.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HairlineSectionHeader(
                    label = "Alimentos identificados",
                    trailing = {
                        MonoStatusBadge(text = "${response.foods.size} itens")
                    }
                )

                val totalReference = response.totalCarbsGrams.coerceAtLeast(1.0)
                response.foods.forEachIndexed { index, food ->
                    FoodBreakdownRow(
                        food = food,
                        carbShare = (food.carbsGrams / totalReference).toFloat().coerceIn(0f, 1f)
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

        // Cálculo opcional de insulina rápida abaixo dos alimentos identificados
        // (exibido somente quando ativado e configurado nas Configurações)
        val estimatedInsulinUnits = insulinSettings.calculateRapidInsulinUnits(response.totalCarbsGrams)
        if (estimatedInsulinUnits != null) {
            RapidInsulinEstimateSection(
                totalCarbsGrams = response.totalCarbsGrams,
                estimatedUnits = estimatedInsulinUnits,
                insulinSettings = insulinSettings
            )
        }
    }
}

/**
 * Seção de estimativa de insulina rápida exibida abaixo dos alimentos identificados
 * quando o recurso está ativado e configurado nas Configurações.
 */
@Composable
private fun RapidInsulinEstimateSection(
    totalCarbsGrams: Double,
    estimatedUnits: Double,
    insulinSettings: InsulinSettings
) {
    val animatedUnits by animateFloatAsState(
        targetValue = estimatedUnits.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "rapid_insulin_units"
    )
    val ratioBadge = insulinSettings.formatRatioBadge()
    val unitsFactorText = InsulinSettings.formatCompactDecimal(
        insulinSettings.insulinUnits ?: InsulinSettings.DEFAULT_INSULIN_UNITS
    )
    val carbsFactorText = InsulinSettings.formatCompactDecimal(insulinSettings.carbsGrams ?: 0.0)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HairlineSectionHeader(
            label = "Insulina rápida estimada",
            trailing = ratioBadge?.let { badge ->
                { MonoStatusBadge(text = badge, highlighted = true) }
            }
        )

        CarboPanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "BASE DE CÁLCULO",
                        style = CarboMonoStyles.eyebrow,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatGrams(animatedUnits.toDouble()),
                            style = CarboMonoStyles.metricHero,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "un",
                            style = CarboMonoStyles.metricMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Vaccines,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CarboTheme.colors.recessedSurface,
                border = BorderStroke(1.dp, CarboTheme.colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${formatGrams(totalCarbsGrams)} g ÷ $carbsFactorText g × $unitsFactorText un = ${formatGrams(estimatedUnits)} un",
                    style = CarboMonoStyles.metricSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }

            HorizontalDivider(thickness = 1.dp, color = CarboTheme.colors.hairlineBorder)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(15.dp)
                )
                Text(
                    text = "Estimativa apenas como base para o seu cálculo. Não confie puramente no aplicativo e siga sempre a orientação médica.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FoodBreakdownRow(
    food: DetectedFood,
    carbShare: Float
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

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "${formatGrams(food.carbsGrams)} g",
                style = CarboMonoStyles.metricMedium,
                color = if (food.carbsGrams > 0.0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        // Barra proporcional ultrafina de contribuição de carboidratos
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

/**
 * Cria um arquivo temporário na pasta `cache/plates` do app e retorna sua URI segura
 * via [FileProvider] para o app de câmera salvar a foto capturada.
 */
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
            uiState = HomeUiState(),
            onOpenSettingsClick = {},
            onTakePhotoClick = {},
            onPickImageClick = {},
            onAnalyzeClick = {},
            onMealWeightChange = {},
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
                    analysisState = AnalysisResultState.Success(
                        CarboAnalysisResponse(
                            totalCarbsGrams = 56.0,
                            foods = listOf(
                                DetectedFood("Arroz branco cozido", "150g (4 colheres de sopa)", 42.0),
                                DetectedFood("Feijão carioca", "100g (1 concha média)", 14.0),
                                DetectedFood("Frango grelhado", "120g", 0.0)
                            ),
                            confidence = "alta",
                            notes = "Estimativa calibrada pelo peso total informado."
                        )
                    ),
                    insulinSettings = InsulinSettings(
                        enabled = true,
                        insulinUnits = 1.0,
                        carbsGrams = 10.0
                    )
                ),
                onOpenSettingsClick = {},
                onTakePhotoClick = {},
                onPickImageClick = {},
                onAnalyzeClick = {},
                onMealWeightChange = {},
                onClearClick = {}
            )
        }
    }
}
