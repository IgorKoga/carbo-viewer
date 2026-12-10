package com.IgorKoga.carboviewer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.IgorKoga.carboviewer.data.model.InsulinSettings
import com.IgorKoga.carboviewer.data.model.MealHealthRating
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.IgorKoga.carboviewer.ui.theme.BrandApertureLight
import com.IgorKoga.carboviewer.ui.theme.BrandObsidian
import com.IgorKoga.carboviewer.ui.theme.CarboMonoStyles
import com.IgorKoga.carboviewer.ui.theme.CarboTheme
import com.IgorKoga.carboviewer.ui.theme.EmeraldDarkAccent
import java.util.Locale

/**
 * Modificador de feedback tátil baseado em física de mola (Spring).
 * Ao pressionar, reduz sutilmente a escala (0.975x) e desloca 1dp para simular clique físico.
 */
fun Modifier.tactilePress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactile_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Emblema geométrico oficial do CarboViewer (espelha exatamente o novo ícone do app):
 * abertura "C" (prato + lente óptica) + arco de escala em Esmeralda Botânico + ponto focal.
 */
@Composable
fun CarboBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.30f),
        color = BrandObsidian,
        border = BorderStroke(1.dp, Color(0xFF24302B))
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Abertura C externa (260° a partir de 50°)
            val outerRadius = w * 0.30f
            drawArc(
                color = BrandApertureLight,
                startAngle = 50f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(cx - outerRadius, cy - outerRadius),
                size = Size(outerRadius * 2f, outerRadius * 2f),
                style = Stroke(width = w * 0.095f, cap = StrokeCap.Round)
            )

            // Arco ativo de medição em Esmeralda Botânico
            val innerRadius = w * 0.18f
            drawArc(
                color = EmeraldDarkAccent,
                startAngle = -48f,
                sweepAngle = 96f,
                useCenter = false,
                topLeft = Offset(cx - innerRadius, cy - innerRadius),
                size = Size(innerRadius * 2f, innerRadius * 2f),
                style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
            )

            // Ponto focal central
            drawCircle(
                color = EmeraldDarkAccent,
                radius = w * 0.048f,
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * Cabeçalho editorial assimétrico alinhado à esquerda (sem títulos centralizados).
 * Exibe a marca/eyebrow técnico em JetBrains Mono, título Outfit e botão circular de ajustes.
 */
@Composable
fun EditorialScreenHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBrandMark: Boolean = false,
    settingsEnabled: Boolean = true
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showBrandMark) {
                    CarboBrandMark(size = 24.dp)
                }
                Text(
                    text = eyebrow.uppercase(Locale.getDefault()),
                    style = CarboMonoStyles.eyebrow,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        CircularHeaderAction(
            icon = Icons.Outlined.Settings,
            contentDescription = "Abrir configurações",
            onClick = onOpenSettingsClick,
            enabled = settingsEnabled
        )
    }
}

/**
 * Cabeçalho para sub-fluxos (Editor de prato, Sessão diária, Configurações).
 */
@Composable
fun SubFlowHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularHeaderAction(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Voltar",
            onClick = onBackClick
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = eyebrow.uppercase(Locale.getDefault()),
                style = CarboMonoStyles.eyebrow,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Botão circular minimalista com borda 1dp e física tátil para ações no cabeçalho.
 */
@Composable
fun CircularHeaderAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val carboColors = CarboTheme.colors

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = carboColors.panelSurface,
        border = BorderStroke(1.dp, carboColors.hairlineBorder),
        modifier = modifier
            .size(44.dp)
            .tactilePress(interactionSource, enabled)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Painel arquitetônico do CarboViewer:
 * - Borda fina de 1dp (hairline) + linha superior sutil de refração ("Liquid Glass edge").
 * - Usado apenas quando há necessidade real de elevação ou agrupamento funcional.
 */
@Composable
fun CarboPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color = CarboTheme.colors.panelSurface,
    borderColor: Color = CarboTheme.colors.hairlineBorder,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val innerHighlight = CarboTheme.colors.innerGlassHighlight

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawLine(
                        color = innerHighlight,
                        start = Offset(x = 24f, y = 1f),
                        end = Offset(x = size.width - 24f, y = 1f),
                        strokeWidth = 1.5f
                    )
                }
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

/**
 * Cabeçalho de seção com divisória fina superior (anti-overuse de cards).
 * Separa blocos de dados através de espaço negativo e tipografia monoespaçada.
 */
@Composable
fun HairlineSectionHeader(
    label: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = CarboTheme.colors.hairlineBorder
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(Locale.getDefault()),
                style = CarboMonoStyles.eyebrow,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            trailing?.invoke()
        }
    }
}

/**
 * Botão primário com altura confortável (52dp), cantos precisos (16dp) e física de clique tátil.
 */
@Composable
fun TactilePrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        modifier = modifier
            .height(52.dp)
            .tactilePress(interactionSource, enabled),
        content = content
    )
}

/**
 * Botão secundário neutro com borda 1dp e resposta tátil consistente.
 */
@Composable
fun TactileSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val carboColors = CarboTheme.colors

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) carboColors.hairlineBorder else carboColors.hairlineBorder.copy(alpha = 0.5f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = carboColors.panelSurface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = modifier
            .height(52.dp)
            .tactilePress(interactionSource, enabled),
        content = content
    )
}

/**
 * Bloco de formulário calibrado (Regra 6):
 * Rótulo sempre ACIMA do campo, espaçamento fixo de 6dp e texto auxiliar discreto abaixo.
 */
@Composable
fun LabeledFieldBlock(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    helperText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    suffixText: String? = null
) {
    val carboColors = CarboTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            placeholder = if (placeholder.isNotEmpty()) {
                {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                }
            } else null,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            suffix = suffixText?.let { unit ->
                {
                    Text(
                        text = unit,
                        style = CarboMonoStyles.metricSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = if (keyboardOptions.keyboardType == androidx.compose.ui.text.input.KeyboardType.Decimal ||
                    keyboardOptions.keyboardType == androidx.compose.ui.text.input.KeyboardType.Number
                ) {
                    com.IgorKoga.carboviewer.ui.theme.JetBrainsMonoFontFamily
                } else {
                    com.IgorKoga.carboviewer.ui.theme.OutfitFontFamily
                }
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = carboColors.panelSurface,
                unfocusedContainerColor = carboColors.recessedSurface,
                disabledContainerColor = carboColors.recessedSurface.copy(alpha = 0.5f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = carboColors.hairlineBorder,
                disabledBorderColor = carboColors.hairlineBorder.copy(alpha = 0.4f),
                cursorColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (!helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Leitura numérica animada em JetBrains Mono tabular para totais de carboidratos.
 * Transiciona suavemente com mola quando os valores mudam.
 */
@Composable
fun AnimatedCarbMetric(
    grams: Double,
    modifier: Modifier = Modifier,
    label: String = "Carboidratos estimados",
    unitSuffix: String = "g",
    accentValue: Boolean = true
) {
    val animatedGrams by animateFloatAsState(
        targetValue = grams.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "carb_metric_anim"
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label.uppercase(Locale.getDefault()),
            style = CarboMonoStyles.eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = String.format(Locale.getDefault(), "%.1f", animatedGrams),
                style = CarboMonoStyles.metricHero,
                color = if (accentValue) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                text = unitSuffix,
                style = CarboMonoStyles.metricMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }
    }
}

/**
 * Badge monoespaçado limpo (peso total, confiança, status).
 */
@Composable
fun MonoStatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val container = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        CarboTheme.colors.recessedSurface
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val border = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    } else {
        CarboTheme.colors.hairlineBorder
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = container,
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = text,
            style = CarboMonoStyles.metricSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/**
 * Controle segmentado com cápsula deslizante por física de mola.
 * Substitui o SegmentedButton padrão por uma interação fluida e tátil.
 */
@Composable
fun <T> CarboSegmentedControl(
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val carboColors = CarboTheme.colors
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(carboColors.recessedSurface)
            .border(1.dp, carboColors.hairlineBorder, RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMedium
            ),
            label = "segment_slide"
        )

        // Cápsula ativa deslizante
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(carboColors.panelSurface)
                .border(1.dp, carboColors.hairlineBorder, RoundedCornerShape(10.dp))
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "segment_text_color"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Tab) { onOptionSelected(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = optionLabel(option),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

/**
 * Chip tátil minimalista com borda 1dp e estado selecionado no acento único esmeralda.
 */
@Composable
fun CarboPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val carboColors = CarboTheme.colors

    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            carboColors.panelSurface
        },
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            carboColors.hairlineBorder
        },
        label = "chip_border"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "chip_fg"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.tactilePress(interactionSource)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
        )
    }
}

/**
 * Bloco de Skeleton Shimmer (Regra 5 — substitui spinners genéricos por esqueletos
 * proporcionais ao conteúdo final da análise).
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp)
) {
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val highlightColor = CarboTheme.colors.panelSurface

    val transition = rememberInfiniteTransition(label = "shimmer_transition")
    val translateX by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(translateX, 0f),
        end = Offset(translateX + 260f, 120f)
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

/**
 * Esqueleto de carregamento específico para a resposta nutricional da IA.
 */
@Composable
fun AnalysisSkeletonPanel(modifier: Modifier = Modifier) {
    CarboPanel(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerBox(modifier = Modifier.width(120.dp).height(12.dp))
                ShimmerBox(modifier = Modifier.width(110.dp).height(36.dp), shape = RoundedCornerShape(10.dp))
            }
            ShimmerBox(modifier = Modifier.width(96.dp).height(28.dp), shape = RoundedCornerShape(10.dp))
        }

        HorizontalDivider(thickness = 1.dp, color = CarboTheme.colors.hairlineBorder)

        Text(
            text = "IDENTIFICANDO ALIMENTOS E PORÇÕES",
            style = CarboMonoStyles.eyebrow,
            color = MaterialTheme.colorScheme.primary
        )

        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShimmerBox(modifier = Modifier.width(150.dp).height(14.dp))
                    ShimmerBox(modifier = Modifier.width(100.dp).height(11.dp))
                }
                ShimmerBox(modifier = Modifier.width(56.dp).height(18.dp))
            }
        }
    }
}

/**
 * Estado vazio composto com alinhamento editorial e instrução concreta.
 */
@Composable
fun EditorialEmptyState(
    eyebrow: String,
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    CarboPanel(
        modifier = modifier,
        containerColor = CarboTheme.colors.recessedSurface
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = eyebrow.uppercase(Locale.getDefault()),
                    style = CarboMonoStyles.eyebrow,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        action?.invoke()
    }
}

/**
 * Tokens visuais (ícone vetorial + cores semânticas) para os três níveis de [MealHealthRating],
 * mantendo o Design System técnico sem uso de emojis na interface.
 */
data class HealthRatingVisuals(
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val accentColor: Color,
    val borderColor: Color
)

@Composable
fun rememberHealthRatingVisuals(rating: MealHealthRating): HealthRatingVisuals {
    val carboColors = CarboTheme.colors
    return when (rating) {
        MealHealthRating.HEALTHY -> HealthRatingVisuals(
            icon = Icons.Outlined.CheckCircle,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            accentColor = MaterialTheme.colorScheme.primary,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        )

        MealHealthRating.MODERATE -> HealthRatingVisuals(
            icon = Icons.Outlined.WarningAmber,
            containerColor = carboColors.warningContainer,
            contentColor = carboColors.onWarningContainer,
            accentColor = carboColors.warning,
            borderColor = carboColors.warning.copy(alpha = 0.30f)
        )

        MealHealthRating.UNHEALTHY -> HealthRatingVisuals(
            icon = Icons.Outlined.ErrorOutline,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            accentColor = MaterialTheme.colorScheme.error,
            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.32f)
        )
    }
}

/**
 * Seção compartilhada de estimativa de insulina rápida reutilizada nas abas
 * "Foto", "Meus Pratos" e "Gramas" sempre que o recurso estiver ativo nas Configurações.
 */
@Composable
fun RapidInsulinEstimateCard(
    totalCarbsGrams: Double,
    insulinSettings: InsulinSettings,
    modifier: Modifier = Modifier
) {
    val estimatedUnits = insulinSettings.calculateRapidInsulinUnits(totalCarbsGrams) ?: return
    val animatedUnits by animateFloatAsState(
        targetValue = estimatedUnits.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "shared_rapid_insulin_units"
    )
    val ratioBadge = insulinSettings.formatRatioBadge()
    val unitsFactorText = InsulinSettings.formatCompactDecimal(
        insulinSettings.insulinUnits ?: InsulinSettings.DEFAULT_INSULIN_UNITS
    )
    val carbsFactorText = InsulinSettings.formatCompactDecimal(insulinSettings.carbsGrams ?: 0.0)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                            text = String.format(Locale.getDefault(), "%.1f", animatedUnits.toDouble()),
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
                    text = "${String.format(Locale.getDefault(), "%.1f", totalCarbsGrams)} g ÷ $carbsFactorText g × $unitsFactorText un = ${String.format(Locale.getDefault(), "%.1f", estimatedUnits)} un",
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

/**
 * Diálogo padronizado para registrar uma refeição (da aba Foto, Pratos ou Gramas)
 * no Feed Particular de 90 dias.
 */
@Composable
fun SaveMealToFeedDialog(
    titleInput: String,
    onTitleChange: (String) -> Unit,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    description: String = "Os dados da refeição (carboidratos, itens e estimativa de insulina) ficam salvos localmente por até 90 dias, sem guardar fotos."
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarboTheme.colors.panelSurface,
        title = {
            Text(
                text = "Salvar no feed particular",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LabeledFieldBlock(
                    label = "Nome da refeição",
                    value = titleInput,
                    onValueChange = onTitleChange,
                    placeholder = "Ex: Almoço de terça",
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Salvando..." else "Salvar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancelar")
            }
        }
    )
}
