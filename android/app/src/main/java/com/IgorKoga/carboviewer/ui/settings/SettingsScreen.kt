package com.IgorKoga.carboviewer.ui.settings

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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.IgorKoga.carboviewer.data.model.AiProvider
import com.IgorKoga.carboviewer.data.model.AiSettings
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme

/**
 * Tela dedicada de Configurações (conectada ao [SettingsViewModel]).
 *
 * Fica separada da tela principal para manter o uso diário limpo e focado
 * na foto do prato, concentrando aqui a escolha do provedor de IA, chave de API
 * e diagnóstico do backend Rust.
 */
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    SettingsScreenContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onProviderSelected = viewModel::onProviderSelected,
        onModelChange = viewModel::onModelChange,
        onApiKeyChange = viewModel::onApiKeyChange,
        onSaveClick = viewModel::saveSettings,
        onClearApiKeyClick = viewModel::clearApiKey,
        onTestBackendClick = viewModel::checkBackendHealth,
        modifier = modifier
    )
}

/**
 * Versão stateless de [SettingsScreen] para facilitar `@Preview`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    onBackClick: () -> Unit,
    onProviderSelected: (AiProvider) -> Unit,
    onModelChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onClearApiKeyClick: () -> Unit,
    onTestBackendClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Configurações") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AiSettingsSectionCard(
                uiState = uiState,
                onProviderSelected = onProviderSelected,
                onModelChange = onModelChange,
                onApiKeyChange = onApiKeyChange,
                onSaveClick = onSaveClick,
                onClearApiKeyClick = onClearApiKeyClick
            )

            BackendInfoSectionCard(
                isTesting = uiState.isTestingBackend,
                healthMessage = uiState.backendHealthMessage,
                onTestClick = onTestBackendClick
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiSettingsSectionCard(
    uiState: SettingsUiState,
    onProviderSelected: (AiProvider) -> Unit,
    onModelChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onClearApiKeyClick: () -> Unit
) {
    var showApiKey by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Inteligência Artificial e Chave de API",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (uiState.savedSettings.hasApiKey) {
                        "Chave ativa (${uiState.savedSettings.provider.displayName}): ${uiState.savedSettings.maskedApiKey()}"
                    } else {
                        "Nenhuma chave de API salva neste dispositivo."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            Text(
                text = "Escolha o provedor",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AiProvider.entries.forEach { provider ->
                    FilterChip(
                        selected = uiState.selectedProvider == provider,
                        onClick = { onProviderSelected(provider) },
                        label = { Text(provider.displayName) }
                    )
                }
            }

            OutlinedTextField(
                value = uiState.modelInput,
                onValueChange = onModelChange,
                label = { Text("Modelo (opcional)") },
                placeholder = {
                    Text(uiState.selectedProvider.defaultModel.ifBlank { "Ex: nome-do-modelo" })
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.apiKeyInput,
                onValueChange = onApiKeyChange,
                label = { Text("Chave de API") },
                placeholder = { Text(uiState.selectedProvider.apiKeyHint) },
                singleLine = true,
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
                                    contentDescription = "Limpar campo"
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
                                contentDescription = if (showApiKey) {
                                    "Ocultar chave"
                                } else {
                                    "Mostrar chave"
                                }
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "A chave fica salva apenas neste aparelho e é enviada ao backend Rust no cabeçalho X-AI-Api-Key quando você analisa um prato.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            uiState.statusMessage?.let { message ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onSaveClick,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Salvar")
                }

                if (uiState.savedSettings.hasApiKey) {
                    TextButton(onClick = onClearApiKeyClick) {
                        Text(
                            text = "Remover chave",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackendInfoSectionCard(
    isTesting: Boolean,
    healthMessage: String?,
    onTestClick: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Dns,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Backend Rust",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "Endpoint padrão configurado no Emulador: http://10.0.2.2:3000/",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            OutlinedButton(
                onClick = onTestClick,
                enabled = !isTesting,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Testando conexão...")
                } else {
                    Text("Testar conexão (GET /health)")
                }
            }

            healthMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(name = "Tela de Configurações", showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    CarboViewerTheme {
        SettingsScreenContent(
            uiState = SettingsUiState(
                selectedProvider = AiProvider.GEMINI,
                modelInput = "gemini-2.5-flash",
                apiKeyInput = "AIzaSyDemoKey1234",
                savedSettings = AiSettings(
                    provider = AiProvider.GEMINI,
                    model = "gemini-2.5-flash",
                    apiKey = "AIzaSyDemoKey1234"
                ),
                statusMessage = "Configurações salvas neste dispositivo."
            ),
            onBackClick = {},
            onProviderSelected = {},
            onModelChange = {},
            onApiKeyChange = {},
            onSaveClick = {},
            onClearApiKeyClick = {},
            onTestBackendClick = {}
        )
    }
}
