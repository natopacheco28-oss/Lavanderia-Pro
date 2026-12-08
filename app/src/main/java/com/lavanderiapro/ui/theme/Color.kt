package com.lavanderiapro.ui.theme

import androidx.compose.ui.graphics.Color

// ═══════════════════════════════════════════════════════════════════
//  Paleta Barber Pro — Lavandería Pro
// ═══════════════════════════════════════════════════════════════════
val BpGraphite = Color(0xFF20232B)
val BpDeepBlue = Color(0xFF263A5B)
val BpElectricBlue = Color(0xFF4778E8)
val BpTurquoise = Color(0xFF24B8A6)
val BpGold = Color(0xFFD6A84B)
val BpLightBg = Color(0xFFF4F6FA)
val BpWhite = Color(0xFFFFFFFF)
val BpSuccess = Color(0xFF20A675)
val BpWarning = Color(0xFFF0A33B)
val BpErrorRed = Color(0xFFDF5B63)
val BpTextPrimary = Color(0xFF202534)
val BpTextSecondary = Color(0xFF788195)

// Contenedores derivados de la paleta (indicados en la especificación)
val BpInfoContainer = Color(0xFFDCE7FC)
val BpDeepBlueOnInfo = Color(0xFF263A5B)
val BpTurquoiseContainer = Color(0xFFD3F4EF)
val BpTurquoiseOnContainer = Color(0xFF0E5B52)
val BpGoldContainer = Color(0xFFF8ECD3)
val BpGoldOnContainer = Color(0xFF5B4315)
val BpSurfaceVariant = Color(0xFFEDF1F8)
val BpOutline = Color(0xFFD5DBE6)
val BpOutlineVariant = Color(0xFFE8ECF3)

// Estado "no-show" de la familia Barber Pro (reservado en esta app)
val BpNoShow = Color(0xFF8B5CF6)

// Acentos suaves para fondos de insignias (mismos colores con alfa)
val BpWarningSoft = Color(0x1FF0A33B)
val BpSuccessSoft = Color(0x1F20A675)
val BpInfoSoft = Color(0x1F4778E8)
val BpNeutralSoft = Color(0x1F788195)
val BpErrorSoft = Color(0x1FDF5B63)
val BpGoldSoft = Color(0x1FD6A84B)

/**
 * Orden oficial de colores para gráficas y leyendas.
 * No reordenar: la especificación del sistema de diseño lo fija.
 */
val BpChartColors = listOf(
    BpElectricBlue,
    BpTurquoise,
    BpGold,
    BpSuccess,
    BpWarning,
    BpDeepBlue,
    BpNoShow,
    BpErrorRed,
)
