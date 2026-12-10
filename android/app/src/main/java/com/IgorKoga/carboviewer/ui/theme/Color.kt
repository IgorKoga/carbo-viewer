package com.IgorKoga.carboviewer.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Sistema cromático calibrado do CarboViewer.
 *
 * Diretrizes aplicadas:
 * - Base estritamente neutra da família Mineral Zinc (sem misturar cinzas quentes e frios).
 * - Proibição de preto puro (#000000): o fundo escuro usa grafite fosco (#0F1211).
 * - Acento único controlado (Esmeralda Botânico com saturação < 78%): sem concorrência
 *   de múltiplas cores saturadas, sem roxo/neon e sem lavagens esverdeadas no fundo.
 */

// ---------------------------------------------------------------------------
// Light Mode — Mineral Canvas + Superfícies Puras + Esmeralda Botânico
// ---------------------------------------------------------------------------
val ZincLightCanvas = Color(0xFFF7F8F7)
val ZincLightSurface = Color(0xFFFFFFFF)
val ZincLightSurfaceLow = Color(0xFFF2F4F3)
val ZincLightSurfaceContainer = Color(0xFFECEFEE)
val ZincLightSurfaceHigh = Color(0xFFE4E8E6)

val ZincLightInk = Color(0xFF111413)
val ZincLightInkMuted = Color(0xFF555E5A)
val ZincLightOutline = Color(0xFF88928D)
val ZincLightHairline = Color(0xFFE1E5E3)

val EmeraldLightAccent = Color(0xFF0E6B4E)
val EmeraldLightOnAccent = Color(0xFFFFFFFF)
val EmeraldLightTint = Color(0xFFE6F4EE)
val EmeraldLightOnTint = Color(0xFF083D2C)

val CharcoalLightSecondary = Color(0xFF232826)
val CharcoalLightOnSecondary = Color(0xFFF7F8F7)
val CharcoalLightSecondaryContainer = Color(0xFFE9ECEA)
val CharcoalLightOnSecondaryContainer = Color(0xFF1B201E)

val CrimsonLightError = Color(0xFFB42318)
val CrimsonLightOnError = Color(0xFFFFFFFF)
val CrimsonLightErrorContainer = Color(0xFFFEF3F2)
val CrimsonLightOnErrorContainer = Color(0xFF7A271A)

val AmberLightWarning = Color(0xFFB54708)
val AmberLightWarningContainer = Color(0xFFFFFAEB)
val AmberLightOnWarningContainer = Color(0xFF7A2E0E)

// ---------------------------------------------------------------------------
// Dark Mode — Grafite Fosco + Superfícies Elevadas + Sálvia Esmeralda
// ---------------------------------------------------------------------------
val ZincDarkCanvas = Color(0xFF0F1211)
val ZincDarkSurface = Color(0xFF161A18)
val ZincDarkSurfaceLow = Color(0xFF131715)
val ZincDarkSurfaceContainer = Color(0xFF1C211F)
val ZincDarkSurfaceHigh = Color(0xFF242B28)

val ZincDarkInk = Color(0xFFF1F3F2)
val ZincDarkInkMuted = Color(0xFF939E99)
val ZincDarkOutline = Color(0xFF5E6964)
val ZincDarkHairline = Color(0xFF262D2A)

val EmeraldDarkAccent = Color(0xFF4AC296)
val EmeraldDarkOnAccent = Color(0xFF07261C)
val EmeraldDarkTint = Color(0xFF132D24)
val EmeraldDarkOnTint = Color(0xFFC5EEDF)

val CharcoalDarkSecondary = Color(0xFFD5DDD9)
val CharcoalDarkOnSecondary = Color(0xFF141817)
val CharcoalDarkSecondaryContainer = Color(0xFF222826)
val CharcoalDarkOnSecondaryContainer = Color(0xFFE3E8E6)

val CrimsonDarkError = Color(0xFFF07167)
val CrimsonDarkOnError = Color(0xFF440B07)
val CrimsonDarkErrorContainer = Color(0xFF2D1614)
val CrimsonDarkOnErrorContainer = Color(0xFFFCDAD7)

val AmberDarkWarning = Color(0xFFF5B85B)
val AmberDarkWarningContainer = Color(0xFF2B2214)
val AmberDarkOnWarningContainer = Color(0xFFFDE6C2)

// ---------------------------------------------------------------------------
// Reflexo sutil ("Liquid Glass" 1px inner edge) e tokens de marca
// ---------------------------------------------------------------------------
val GlassHighlightLight = Color(0xCCFFFFFF)
val GlassHighlightDark = Color(0x18FFFFFF)
val BrandApertureLight = Color(0xFFF4F6F5)
val BrandObsidian = Color(0xFF111514)
