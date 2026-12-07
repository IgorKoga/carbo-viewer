package com.IgorKoga.carboviewer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.IgorKoga.carboviewer.ui.calculator.CalculatorScreen
import com.IgorKoga.carboviewer.ui.home.HomeScreen
import com.IgorKoga.carboviewer.ui.plates.PlatesScreen
import com.IgorKoga.carboviewer.ui.settings.SettingsScreen
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme

/**
 * Activity principal (ponto de entrada) do aplicativo Android.
 *
 * Em apps modernos feitos com Jetpack Compose, normalmente existe apenas UMA Activity
 * (`Single-Activity Architecture`), e todas as telas são funções `@Composable`
 * renderizadas dentro de `setContent { ... }`.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Permite que o app desenhe de ponta a ponta (atrás das barras de status e navegação)
        enableEdgeToEdge()

        setContent {
            CarboViewerTheme {
                CarboViewerApp()
            }
        }
    }
}

private enum class MainTab(val label: String) {
    PHOTO("Foto"),
    PLATES("Meus Pratos"),
    BY_GRAMS("Por Gramas")
}

/**
 * Composable raiz que controla a navegação entre:
 * - As três abas principais ([HomeScreen], [PlatesScreen] e [CalculatorScreen]) com barra inferior Material 3.
 * - A seção dedicada de Configurações ([SettingsScreen]).
 */
@Composable
private fun CarboViewerApp() {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.PHOTO) }
    var isSettingsOpen by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = isSettingsOpen) {
        isSettingsOpen = false
    }

    Crossfade(targetState = isSettingsOpen, label = "root_navigation") { showSettings ->
        if (showSettings) {
            SettingsScreen(
                onBackClick = { isSettingsOpen = false }
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == MainTab.PHOTO,
                            onClick = { selectedTab = MainTab.PHOTO },
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = "Analisar por foto"
                                )
                            },
                            label = { Text(MainTab.PHOTO.label) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.PLATES,
                            onClick = { selectedTab = MainTab.PLATES },
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.RestaurantMenu,
                                    contentDescription = "Pratos salvos e repetição diária"
                                )
                            },
                            label = { Text(MainTab.PLATES.label) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == MainTab.BY_GRAMS,
                            onClick = { selectedTab = MainTab.BY_GRAMS },
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Scale,
                                    contentDescription = "Calcular por gramas (TACO)"
                                )
                            },
                            label = { Text(MainTab.BY_GRAMS.label) }
                        )
                    }
                }
            ) { innerPadding ->
                when (selectedTab) {
                    MainTab.PHOTO -> HomeScreen(
                        onOpenSettingsClick = { isSettingsOpen = true },
                        modifier = Modifier.padding(innerPadding)
                    )

                    MainTab.PLATES -> PlatesScreen(
                        onOpenSettingsClick = { isSettingsOpen = true },
                        modifier = Modifier.padding(innerPadding)
                    )

                    MainTab.BY_GRAMS -> CalculatorScreen(
                        onOpenSettingsClick = { isSettingsOpen = true },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
