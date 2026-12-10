package com.IgorKoga.carboviewer.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.model.ThemeMode
import com.IgorKoga.carboviewer.ui.components.CarboPanel
import com.IgorKoga.carboviewer.ui.components.CarboPillChip
import com.IgorKoga.carboviewer.ui.components.CarboSegmentedControl
import com.IgorKoga.carboviewer.ui.components.HairlineSectionHeader
import com.IgorKoga.carboviewer.ui.components.LabeledFieldBlock
import com.IgorKoga.carboviewer.ui.components.ShimmerBox
import com.IgorKoga.carboviewer.ui.components.SubFlowHeader
import com.IgorKoga.carboviewer.ui.components.TactilePrimaryButton
import com.IgorKoga.carboviewer.ui.components.TactileSecondaryButton
import com.IgorKoga.carboviewer.ui.theme.CarboMonoStyles
import com.IgorKoga.carboviewer.ui.theme.CarboTheme
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme

/**
 * Tela dedicada de Configurações (aparência, cálculo de insulina rápida, BYOK e diagnóstico).
 */
@Composable
fun SettingsScreen(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    SettingsScreenContent(
        uiState = uiState,
        themeMode = themeMode,
        onThemeModeSelected = onThemeModeSelected,
        onBackClick = onBackClick,
        onInsulinToggleRequested = viewModel::onInsulinToggleRequested,
        onDismissInsulinWarning = viewModel::onDismissInsulinWarning,
        onConfirmEnableInsulin = viewModel::onConfirmEnableInsulin,
        onInsulinUnitsChange = viewModel::onInsulinUnitsChange,
        onInsulinCarbsChange = viewModel::onInsulinCarbsChange,
        onSaveInsulinClick = viewModel::saveInsulinSettings,
        onProviderSelected = viewModel::onProviderSelected,
        onModelChange = viewModel::onModelChange,
        onApiKeyChange = viewModel::onApiKeyChange,
        onCustomBaseUrlChange = viewModel::onCustomBaseUrlChange,
        onSaveClick = viewModel::saveSettings,
        onClearApiKeyClick = viewModel::clearApiKey,
        onTestConnectionClick = viewModel::testAiConnection,
        modifier = modifier
    )
}

@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    onBackClick: () -> Unit,
    onInsulinToggleRequested: (Boolean) -> Unit = {},
    onDismissInsulinWarning: () -> Unit = {},
    onConfirmEnableInsulin: () -> Unit = {},
    onInsulinUnitsChange: (String) -> Unit = {},
    onInsulinCarbsChange: (String) -> Unit = {},
    onSaveInsulinClick: () -> Unit = {},
    onProviderSelected: (AiProvider) -> Unit,
    onModelChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onCustomBaseUrlChange: (String) -> Unit = {},
    onSaveClick: () -> Unit,
    onClearApiKeyClick: () -> Unit,
    onTestConnectionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.showInsulinWarningDialog) {
        InsulinSafetyWarningDialog(
            onDismiss = onDismissInsulinWarning,
            onConfirm = onConfirmEnableInsulin
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            SubFlowHeader(
                eyebrow = "Preferências · BYOK",
                title = "Configurações",
                subtitle = "Escolha o tema, configure o fator de insulina rápida, seu provedor de IA e teste a conexão.",
                onBackClick = onBackClick
            )

            ThemeSettingsSection(
                themeMode = themeMode,
                onThemeModeSelected = onThemeModeSelected
            )

            InsulinSettingsSection(
                uiState = uiState,
                onToggleRequested = onInsulinToggleRequested,
                onUnitsChange = onInsulinUnitsChange,
                onCarbsChange = onInsulinCarbsChange,
                onSaveClick = onSaveInsulinClick
            )

            AiSettingsSection(
                uiState = uiState,
                onProviderSelected = onProviderSelected,
                onModelChange = onModelChange,
                onApiKeyChange = onApiKeyChange,
                onCustomBaseUrlChange = onCustomBaseUrlChange,
                onSaveClick = onSaveClick,
                onClearApiKeyClick = onClearApiKeyClick
            )

            DirectConnectionDiagnosticsSection(
                provider = uiState.selectedProvider,
                isTesting = uiState.isTestingConnection,
                statusMessage = uiState.connectionStatusMessage,
                onTestClick = onTestConnectionClick
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ThemeSettingsSection(
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit
) {
    CarboPanel {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column {
                Text(
                    text = "APARÊNCIA",
                    style = CarboMonoStyles.eyebrow,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Tema do aplicativo",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        CarboSegmentedControl(
            options = ThemeMode.entries,
            selectedOption = themeMode,
            optionLabel = { it.label },
            onOptionSelected = onThemeModeSelected
        )

        Text(
            text = when (themeMode) {
                ThemeMode.SYSTEM -> "Acompanha automaticamente as configurações de tema do Android."
                ThemeMode.LIGHT -> "Modo claro Mineral Zinc ativo permanentemente."
                ThemeMode.DARK -> "Modo escuro Grafite Fosco ativo permanentemente."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Seção para ativar e configurar o fator de sensibilidade (unidades de insulina rápida
 * por gramas de carboidrato, ex.: 1 un para 10 g).
 */
@Composable
private fun InsulinSettingsSection(
    uiState: SettingsUiState,
    onToggleRequested: (Boolean) -> Unit,
    onUnitsChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onSaveClick: () -> Unit
) {
    val carboColors = CarboTheme.colors
    val isActive = uiState.savedInsulinSettings.isActive
    val savedRatioBadge = uiState.savedInsulinSettings.formatRatioBadge()

    val previewUnits = InsulinSettings.parsePositiveDecimal(uiState.insulinUnitsInput)
    val previewCarbs = InsulinSettings.parsePositiveDecimal(uiState.insulinCarbsInput)

    CarboPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Vaccines,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "INSULINA RÁPIDA",
                        style = CarboMonoStyles.eyebrow,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Fator de sensibilidade",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Switch(
                checked = uiState.insulinEnabled,
                onCheckedChange = onToggleRequested,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = carboColors.recessedSurface,
                    uncheckedBorderColor = carboColors.hairlineBorder
                )
            )
        }

        // Indicador de status do cálculo na tela principal
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = carboColors.recessedSurface,
            border = BorderStroke(1.dp, carboColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when {
                            isActive && savedRatioBadge != null -> "ATIVO · $savedRatioBadge CARB"
                            uiState.insulinEnabled -> "AGUARDANDO CONFIGURAÇÃO"
                            else -> "CÁLCULO DESATIVADO"
                        },
                        style = CarboMonoStyles.eyebrow,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = when {
                            isActive -> "Exibido abaixo dos alimentos identificados na tela principal."
                            uiState.insulinEnabled -> "Preencha sua proporção abaixo e salve para ativar na tela principal."
                            else -> "Ative acima e informe sua proporção (ex.: 1 un para 10 g) para exibir na tela principal."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.insulinEnabled,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LabeledFieldBlock(
                        label = "Unidades",
                        value = uiState.insulinUnitsInput,
                        onValueChange = onUnitsChange,
                        placeholder = "1",
                        suffixText = "un",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )

                    LabeledFieldBlock(
                        label = "Para carboidratos",
                        value = uiState.insulinCarbsInput,
                        onValueChange = onCarbsChange,
                        placeholder = "Ex: 10",
                        suffixText = "g",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.15f)
                    )
                }

                Text(
                    text = if (previewUnits != null && previewCarbs != null) {
                        val u = InsulinSettings.formatCompactDecimal(previewUnits)
                        val c = InsulinSettings.formatCompactDecimal(previewCarbs)
                        "Proporção configurada: $u un de insulina rápida para cada $c g de carboidrato."
                    } else {
                        "Informe quantas unidades de insulina rápida você utiliza por gramas de carboidrato (ex.: 1 un para 10 g)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                uiState.insulinErrorMessage?.let { errorMsg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                uiState.insulinStatusMessage?.let { message ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                TactilePrimaryButton(
                    onClick = onSaveClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Salvar fator de sensibilidade")
                }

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
                        text = "O cálculo serve apenas como base de apoio. Não confie puramente no aplicativo para definir sua dose.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Diálogo obrigatório exibido ao ativar o cálculo de insulina rápida, alertando o usuário
 * a não confiar puramente no cálculo do aplicativo e utilizá-lo apenas como referência base.
 */
@Composable
private fun InsulinSafetyWarningDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = CarboTheme.colors.panelSurface,
        icon = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Aviso importante",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "O cálculo de insulina rápida do CarboViewer serve apenas como base de apoio para o seu cálculo.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Não confie puramente no resultado exibido pelo aplicativo para aplicar insulina. A estimativa de carboidratos por foto possui margem de erro e fatores individuais (como glicemia atual, insulina ativa e atividade física) não são considerados. Siga sempre a orientação do seu médico ou endocrinologista.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancelar",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Entendi e ativar",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiSettingsSection(
    uiState: SettingsUiState,
    onProviderSelected: (AiProvider) -> Unit,
    onModelChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onCustomBaseUrlChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onClearApiKeyClick: () -> Unit
) {
    var showApiKey by remember { mutableStateOf(false) }
    val carboColors = CarboTheme.colors
    val hasKey = uiState.savedSettings.hasApiKey

    CarboPanel {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column {
                Text(
                    text = "PROVEDOR MULTIMODAL",
                    style = CarboMonoStyles.eyebrow,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Inteligência Artificial e Chave",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Indicador de status da credencial ativa
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = carboColors.recessedSurface,
            border = BorderStroke(1.dp, carboColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasKey) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (hasKey) {
                            "CHAVE ATIVA · ${uiState.savedSettings.provider.displayName.uppercase()}"
                        } else {
                            "NENHUMA CHAVE SALVA"
                        },
                        style = CarboMonoStyles.eyebrow,
                        color = if (hasKey) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = if (hasKey) {
                            uiState.savedSettings.maskedApiKey()
                        } else {
                            "Insira sua chave pessoal abaixo para habilitar a análise por foto."
                        },
                        style = if (hasKey) CarboMonoStyles.metricSmall else MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PROVEDOR",
                style = CarboMonoStyles.eyebrow,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiProvider.entries.forEach { provider ->
                    CarboPillChip(
                        label = provider.displayName,
                        selected = uiState.selectedProvider == provider,
                        onClick = { onProviderSelected(provider) }
                    )
                }
            }
        }

        LabeledFieldBlock(
            label = "Modelo (opcional)",
            value = uiState.modelInput,
            onValueChange = onModelChange,
            placeholder = uiState.selectedProvider.defaultModel.ifBlank { "Ex: nome-do-modelo" }
        )

        if (uiState.selectedProvider.suggestedModels.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.selectedProvider.suggestedModels.forEach { suggested ->
                    CarboPillChip(
                        label = suggested,
                        selected = uiState.modelInput.trim().equals(suggested, ignoreCase = true),
                        onClick = { onModelChange(suggested) }
                    )
                }
            }
        }

        if (uiState.selectedProvider == AiProvider.CUSTOM) {
            LabeledFieldBlock(
                label = "URL do endpoint (compatível com OpenAI)",
                value = uiState.customBaseUrlInput,
                onValueChange = onCustomBaseUrlChange,
                placeholder = "Ex: https://openrouter.ai/api/v1/chat/completions",
                helperText = "Informe a URL completa do endpoint de chat/completions do provedor."
            )
        }

        LabeledFieldBlock(
            label = "Chave de API",
            value = uiState.apiKeyInput,
            onValueChange = onApiKeyChange,
            placeholder = uiState.selectedProvider.apiKeyHint,
            helperText = "Salva apenas neste celular e enviada diretamente via HTTPS para a API do provedor escolhido.",
            visualTransformation = if (showApiKey) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                Row {
                    if (uiState.apiKeyInput.isNotEmpty()) {
                        IconButton(onClick = { onApiKeyChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = "Limpar campo",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(
                            imageVector = if (showApiKey) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = if (showApiKey) "Ocultar chave" else "Mostrar chave",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        )

        uiState.statusMessage?.let { message ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactilePrimaryButton(
                onClick = onSaveClick,
                modifier = Modifier.weight(1f)
            ) {
                Text("Salvar credenciais")
            }

            if (hasKey) {
                TextButton(
                    onClick = onClearApiKeyClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "Remover",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectConnectionDiagnosticsSection(
    provider: AiProvider,
    isTesting: Boolean,
    statusMessage: String?,
    onTestClick: () -> Unit
) {
    val carboColors = CarboTheme.colors

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HairlineSectionHeader(
            label = "Conexão direta no celular",
            trailing = {
                Icon(
                    imageVector = Icons.Outlined.CloudDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = carboColors.recessedSurface,
            border = BorderStroke(1.dp, carboColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "As fotos são analisadas diretamente pelo celular na API ${provider.displayName}, sem servidor intermediário.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp)
            )
        }

        TactileSecondaryButton(
            onClick = onTestClick,
            enabled = !isTesting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (isTesting) {
                    "Validando conexão com ${provider.displayName}..."
                } else {
                    "Testar conexão com ${provider.displayName}"
                }
            )
        }

        if (isTesting) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                shape = RoundedCornerShape(12.dp)
            )
        } else {
            statusMessage?.let { message ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = carboColors.panelSurface,
                    border = BorderStroke(1.dp, carboColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Preview(name = "Configurações — Light", showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    CarboViewerTheme {
        SettingsScreenContent(
            uiState = SettingsUiState(
                selectedProvider = AiProvider.GEMINI,
                modelInput = "gemini-4-hydrogen",
                apiKeyInput = "AIzaSyDemoKey1234",
                savedSettings = AiSettings(
                    provider = AiProvider.GEMINI,
                    model = "gemini-4-hydrogen",
                    apiKey = "AIzaSyDemoKey1234"
                ),
                statusMessage = "Configurações salvas neste dispositivo.",
                insulinEnabled = true,
                insulinUnitsInput = "1",
                insulinCarbsInput = "10",
                savedInsulinSettings = InsulinSettings(
                    enabled = true,
                    insulinUnits = 1.0,
                    carbsGrams = 10.0
                )
            ),
            onBackClick = {},
            onProviderSelected = {},
            onModelChange = {},
            onApiKeyChange = {},
            onSaveClick = {},
            onClearApiKeyClick = {},
            onTestConnectionClick = {}
        )
    }
}
