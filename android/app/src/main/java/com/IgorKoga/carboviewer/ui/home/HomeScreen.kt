package com.IgorKoga.carboviewer.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.IgorKoga.carboviewer.data.model.CarboAnalysisResponse
import com.IgorKoga.carboviewer.data.model.DetectedFood
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme
import java.io.File
import java.util.Locale

/**
 * Composable "conectado" (stateful) da tela principal.
 *
 * Mantém a tela limpa e focada na análise do prato. A configuração de chave de API
 * e provedor de IA fica isolada na seção de Configurações (ícone de engrenagem).
 */
@Composable
fun HomeScreen(
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel()
) {
    // Converte o StateFlow do ViewModel em um State observado pelo Compose.
    // Sempre que `uiState` mudar, o Compose redesenha apenas o que mudou.
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Guarda a URI temporária da foto enquanto o app nativo de câmera está aberto.
    // `rememberSaveable` garante que a URI não se perca se o sistema recriar a Activity.
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    // Launcher oficial do Android para escolher uma imagem da galeria.
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri: Uri? ->
        viewModel.onImageSelected(selectedUri)
    }

    // Launcher oficial do Android para abrir a câmera do sistema e salvar na URI temporária.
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
 * Composable "puro" (stateless) que apenas recebe os dados e callbacks.
 *
 * Separar `HomeScreen` (com ViewModel) de `HomeScreenContent` (sem ViewModel)
 * permite usar `@Preview` no Android Studio facilmente para testar vários estados.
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
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        HeaderSection(
            onOpenSettingsClick = onOpenSettingsClick,
            enabled = !isLoading
        )

        PlateImageCard(
            selectedImageUri = uiState.selectedImageUri,
            onTakePhotoClick = onTakePhotoClick,
            onClearClick = onClearClick,
            enabled = !isLoading
        )

        OutlinedTextField(
            value = uiState.mealWeightInput,
            onValueChange = onMealWeightChange,
            enabled = !isLoading,
            label = { Text("Peso aproximado da refeição (opcional)") },
            placeholder = { Text("Ex: 400") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Scale,
                    contentDescription = null
                )
            },
            suffix = { Text("g") },
            trailingIcon = {
                if (uiState.mealWeightInput.isNotEmpty() && !isLoading) {
                    IconButton(onClick = { onMealWeightChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = "Limpar peso"
                        )
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        ActionButtonsSection(
            hasSelectedImage = uiState.selectedImageUri != null,
            isLoading = isLoading,
            onPickImageClick = onPickImageClick,
            onAnalyzeClick = onAnalyzeClick
        )

        AnalysisResultSection(analysisState = uiState.analysisState)
    }
}

@Composable
private fun HeaderSection(
    onOpenSettingsClick: () -> Unit,
    enabled: Boolean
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
                text = "CarboViewer",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Envie a foto de um prato para estimar os carboidratos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onOpenSettingsClick, enabled = enabled) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Abrir configurações"
            )
        }
    }
}

@Composable
private fun PlateImageCard(
    selectedImageUri: Uri?,
    onTakePhotoClick: () -> Unit,
    onClearClick: () -> Unit,
    enabled: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (selectedImageUri != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                // AsyncImage (da biblioteca Coil) carrega a URI da foto de forma assíncrona
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Foto selecionada do prato",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                )

                IconButton(
                    onClick = onClearClick,
                    enabled = enabled,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remover foto",
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Restaurant,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Nenhuma foto selecionada",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Fotografe seu prato ou escolha uma imagem da galeria.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onTakePhotoClick, enabled = enabled) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir câmera")
                }
            }
        }
    }
}

@Composable
private fun ActionButtonsSection(
    hasSelectedImage: Boolean,
    isLoading: Boolean,
    onPickImageClick: () -> Unit,
    onAnalyzeClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onPickImageClick,
            enabled = !isLoading,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Escolher foto")
        }

        Button(
            onClick = onAnalyzeClick,
            enabled = hasSelectedImage && !isLoading,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Analisar")
        }
    }
}

@Composable
private fun AnalysisResultSection(analysisState: AnalysisResultState) {
    when (analysisState) {
        AnalysisResultState.Idle -> Unit

        AnalysisResultState.Loading -> {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Column {
                        Text(
                            text = "Analisando prato...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Aguarde alguns segundos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        is AnalysisResultState.Error -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = analysisState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        is AnalysisResultState.Success -> {
            AnalysisSuccessCard(response = analysisState.response)
        }
    }
}

@Composable
private fun AnalysisSuccessCard(response: CarboAnalysisResponse) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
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
                        text = "Total estimado de carboidratos",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatGrams(response.totalCarbsGrams)} g",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                response.confidence?.let { confidence ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Confiança: $confidence",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (response.foods.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Alimentos identificados",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                response.foods.forEach { food ->
                    FoodItemRow(food = food)
                }
            }

            response.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                HorizontalDivider()
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FoodItemRow(food: DetectedFood) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
                text = "Porção: ${food.estimatedPortion}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "${formatGrams(food.carbsGrams)} g",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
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

@Preview(name = "Tela Inicial", showBackground = true)
@Composable
private fun HomeScreenIdlePreview() {
    CarboViewerTheme {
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

@Preview(name = "Resultado da Análise", showBackground = true)
@Composable
private fun HomeScreenSuccessPreview() {
    CarboViewerTheme {
        HomeScreenContent(
            uiState = HomeUiState(
                mealWeightInput = "400",
                analysisState = AnalysisResultState.Success(
                    CarboAnalysisResponse(
                        totalCarbsGrams = 56.0,
                        foods = listOf(
                            DetectedFood("Arroz branco", "150g", 42.0),
                            DetectedFood("Feijão carioca", "100g", 14.0),
                            DetectedFood("Frango grelhado", "120g", 0.0)
                        ),
                        confidence = "alta",
                        notes = null
                    )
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
