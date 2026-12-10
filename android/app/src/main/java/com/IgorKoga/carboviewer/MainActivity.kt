package com.IgorKoga.carboviewer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.IgorKoga.carboviewer.data.local.ThemeSettingsStorage
import com.IgorKoga.carboviewer.data.model.ThemeMode
import com.IgorKoga.carboviewer.ui.calculator.CalculatorScreen
import com.IgorKoga.carboviewer.ui.components.tactilePress
import com.IgorKoga.carboviewer.ui.feed.FeedScreen
import com.IgorKoga.carboviewer.ui.home.HomeScreen
import com.IgorKoga.carboviewer.ui.plates.PlatesScreen
import com.IgorKoga.carboviewer.ui.settings.SettingsScreen
import com.IgorKoga.carboviewer.ui.theme.CarboTheme
import com.IgorKoga.carboviewer.ui.theme.CarboViewerTheme

/**
 * Activity principal (Single-Activity Architecture) do CarboViewer.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Permite desenho edge-to-edge atrás das barras de status e navegação
        enableEdgeToEdge()

        val themeStorage = ThemeSettingsStorage(applicationContext)

        setContent {
            var themeMode by remember { mutableStateOf(themeStorage.load()) }
            val useDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            CarboViewerTheme(darkTheme = useDarkTheme) {
                CarboViewerApp(
                    themeMode = themeMode,
                    onThemeModeSelected = { selected ->
                        themeMode = selected
                        themeStorage.save(selected)
                    }
                )
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val contentDescription: String,
    val icon: ImageVector
) {
    PHOTO(
        label = "Foto",
        contentDescription = "Analisar prato por foto",
        icon = Icons.Outlined.PhotoCamera
    ),
    FEED(
        label = "Feed",
        contentDescription = "Feed particular de refeições salvas",
        icon = Icons.Outlined.AutoStories
    ),
    PLATES(
        label = "Pratos",
        contentDescription = "Pratos salvos e repetição diária",
        icon = Icons.Outlined.RestaurantMenu
    ),
    BY_GRAMS(
        label = "Gramas",
        contentDescription = "Calcular por gramas usando base TACO",
        icon = Icons.Outlined.Scale
    )
}

/**
 * Composable raiz que orquestra as 4 abas principais com Floating Pill Dock
 * e a tela dedicada de Configurações.
 */
@Composable
private fun CarboViewerApp(
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.PHOTO) }
    var isSettingsOpen by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = isSettingsOpen) {
        isSettingsOpen = false
    }

    AnimatedContent(
        targetState = isSettingsOpen,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220)))
                .togetherWith(fadeOut(tween(160)))
        },
        label = "root_navigation"
    ) { showSettings ->
        if (showSettings) {
            SettingsScreen(
                themeMode = themeMode,
                onThemeModeSelected = onThemeModeSelected,
                onBackClick = { isSettingsOpen = false }
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    FloatingNavigationDock(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )
                }
            ) { innerPadding ->
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
                    },
                    label = "tab_content"
                ) { tab ->
                    when (tab) {
                        MainTab.PHOTO -> HomeScreen(
                            onOpenSettingsClick = { isSettingsOpen = true },
                            onOpenFeedClick = { selectedTab = MainTab.FEED },
                            modifier = Modifier.padding(innerPadding)
                        )

                        MainTab.FEED -> FeedScreen(
                            onOpenSettingsClick = { isSettingsOpen = true },
                            onGoToPhotoClick = { selectedTab = MainTab.PHOTO },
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
}

/**
 * Barra de navegação flutuante em cápsula (Floating Pill Dock) com borda de 1dp,
 * reflexo superior sutil ("Liquid Glass edge") e feedback tátil em mola.
 */
@Composable
private fun FloatingNavigationDock(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit
) {
    val carboColors = CarboTheme.colors

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = carboColors.dockSurface,
            border = BorderStroke(1.dp, carboColors.hairlineBorder),
            shadowElevation = if (carboColors.isDark) 0.dp else 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawLine(
                            color = carboColors.innerGlassHighlight,
                            start = Offset(40f, 1f),
                            end = Offset(size.width - 40f, 1f),
                            strokeWidth = 1.5f
                        )
                    }
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    DockTabItem(
                        tab = tab,
                        selected = tab == selectedTab,
                        onClick = { onTabSelected(tab) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DockTabItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    val pillColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dock_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dock_pill_fg"
    )

    Column(
        modifier = modifier
            .height(54.dp)
            .tactilePress(interactionSource)
            .clip(RoundedCornerShape(22.dp))
            .background(pillColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.contentDescription,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
