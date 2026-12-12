package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// =========================================================================
// ORGÁNICO MODERNO — MODO CLARO (Tonos terrosos cálidos y limpios)
// =========================================================================
val OrganicLightBackground = Color(0xFFF7F2EA)
val OrganicLightSurface = Color(0xFFFFFDF9)
val OrganicLightSurfaceElevated = Color(0xFFF2EBE0)
val OrganicLightNavPill = Color(0xFFEFE7DA)
val OrganicLightBorder = Color(0xFFD9CEBC)
val OrganicLightBorderSubtle = Color(0xFFE8DFD1)

// Acento primario (Terracota cálida y moderna)
val OrganicLightTerracotta = Color(0xFF8C422B)
val OrganicLightTerracottaSoft = Color(0xFFA65339)
val OrganicLightTerracottaContainer = Color(0xFFF6E6DF)
val OrganicLightOnTerracotta = Color(0xFFFFFDF9)

// Acento secundario (Oliva orgánica)
val OrganicLightOlive = Color(0xFF556B2F)
val OrganicLightOliveSoft = Color(0xFF475B25)
val OrganicLightOliveContainer = Color(0xFFE9F0DC)

// Tarjeta Hero (Espresso cálido)
val OrganicLightHeroSurface = Color(0xFF3A3528)
val OrganicLightHeroSurfaceAccent = Color(0xFF4A4232)
val OrganicLightHeroText = Color(0xFFEFE7DA)
val OrganicLightHeroSubtext = Color(0xFFCEC4B2)
val OrganicLightHeroBorder = Color(0xFF574E3D)
val OrganicLightHeroCta = Color(0xFFB85B3C)

// Estados semánticos
val OrganicLightSuccess = Color(0xFF2E6F40)
val OrganicLightSuccessSoft = Color(0xFF245933)
val OrganicLightSuccessContainer = Color(0xFFDCFCE7)

val OrganicLightWarning = Color(0xFFB45309)
val OrganicLightWarningSoft = Color(0xFF9A4407)
val OrganicLightWarningContainer = Color(0xFFFEF3C7)

val OrganicLightDanger = Color(0xFFB91C1C)
val OrganicLightDangerSoft = Color(0xFF991B1B)
val OrganicLightDangerContainer = Color(0xFFFEE2E2)

val OrganicLightTextPrimary = Color(0xFF231F1A)
val OrganicLightTextSecondary = Color(0xFF5E564B)
val OrganicLightTextMuted = Color(0xFF877D6F)

// =========================================================================
// ORGÁNICO MODERNO — VERSIÓN OSCURA ALTERNATIVA (Calidez nocturna sin grises fríos)
// =========================================================================
val OrganicDarkBackground = Color(0xFF1A1713)
val OrganicDarkSurface = Color(0xFF24201B)
val OrganicDarkSurfaceElevated = Color(0xFF2E2923)
val OrganicDarkNavPill = Color(0xFF3A332A)
val OrganicDarkBorder = Color(0xFF3F382E)
val OrganicDarkBorderSubtle = Color(0xFF302B24)

// Acento primario nocturno (Terracota luminosa)
val OrganicDarkTerracotta = Color(0xFFE08E73)
val OrganicDarkTerracottaSoft = Color(0xFFECA58D)
val OrganicDarkTerracottaContainer = Color(0xFF3F261D)
val OrganicDarkOnTerracotta = Color(0xFF1F1612)

// Acento secundario nocturno (Oliva suave)
val OrganicDarkOlive = Color(0xFF9DB674)
val OrganicDarkOliveSoft = Color(0xFFB3CA8D)
val OrganicDarkOliveContainer = Color(0xFF28321C)

// Tarjeta Hero nocturna (Espresso tostado profundo)
val OrganicDarkHeroSurface = Color(0xFF2E2923)
val OrganicDarkHeroSurfaceAccent = Color(0xFF3D362D)
val OrganicDarkHeroText = Color(0xFFF2EBE0)
val OrganicDarkHeroSubtext = Color(0xFFC4B9A7)
val OrganicDarkHeroBorder = Color(0xFF4F463B)
val OrganicDarkHeroCta = Color(0xFFE08E73)

// Estados semánticos nocturnos
val OrganicDarkSuccess = Color(0xFF56B874)
val OrganicDarkSuccessSoft = Color(0xFF7AD094)
val OrganicDarkSuccessContainer = Color(0xFF1A3122)

val OrganicDarkWarning = Color(0xFFF2B14B)
val OrganicDarkWarningSoft = Color(0xFFF7CA7E)
val OrganicDarkWarningContainer = Color(0xFF362712)

val OrganicDarkDanger = Color(0xFFE96B6B)
val OrganicDarkDangerSoft = Color(0xFFF39393)
val OrganicDarkDangerContainer = Color(0xFF3A1B1B)

val OrganicDarkTextPrimary = Color(0xFFF2EBE0)
val OrganicDarkTextSecondary = Color(0xFFB9AFA0)
val OrganicDarkTextMuted = Color(0xFF887E70)

@Immutable
data class RentaFacilColors(
    val isDark: Boolean,
    val background: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val navPill: Color,
    val cardBorder: Color,
    val cardBorderSubtle: Color,
    // Primary Brand Accent (Terracotta)
    val terracotta: Color,
    val terracottaSoft: Color,
    val terracottaContainer: Color,
    val onTerracotta: Color,
    // Secondary Brand Accent (Olive)
    val olive: Color,
    val oliveSoft: Color,
    val oliveContainer: Color,
    // Hero Espresso Card
    val heroSurface: Color,
    val heroSurfaceAccent: Color,
    val heroText: Color,
    val heroSubtext: Color,
    val heroBorder: Color,
    val heroCta: Color,
    // Semantic Status (kept aliased as emerald/cyan/gold/coral for seamless screen coherence)
    val emerald: Color,          // Éxito / Pagado (#2E6F40 light, #56B874 dark)
    val emeraldSoft: Color,
    val emeraldContainer: Color,
    val cyan: Color,             // Acento Oliva secundario (#556B2F light, #9DB674 dark)
    val cyanSoft: Color,
    val cyanContainer: Color,
    val gold: Color,             // Advertencia / Parcial (#B45309 light, #F2B14B dark)
    val goldSoft: Color,
    val goldContainer: Color,
    val coral: Color,            // Alerta / Vencido (#B91C1C light, #E96B6B dark)
    val coralSoft: Color,
    val coralContainer: Color,
    // Typography
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    // Subtle warm ambient light
    val glowTopStart: Color,
    val glowTopEnd: Color
)

val LightRentaFacilColors = RentaFacilColors(
    isDark = false,
    background = OrganicLightBackground,
    cardSurface = OrganicLightSurface,
    cardElevated = OrganicLightSurfaceElevated,
    navPill = OrganicLightNavPill,
    cardBorder = OrganicLightBorder,
    cardBorderSubtle = OrganicLightBorderSubtle,
    terracotta = OrganicLightTerracotta,
    terracottaSoft = OrganicLightTerracottaSoft,
    terracottaContainer = OrganicLightTerracottaContainer,
    onTerracotta = OrganicLightOnTerracotta,
    olive = OrganicLightOlive,
    oliveSoft = OrganicLightOliveSoft,
    oliveContainer = OrganicLightOliveContainer,
    heroSurface = OrganicLightHeroSurface,
    heroSurfaceAccent = OrganicLightHeroSurfaceAccent,
    heroText = OrganicLightHeroText,
    heroSubtext = OrganicLightHeroSubtext,
    heroBorder = OrganicLightHeroBorder,
    heroCta = OrganicLightHeroCta,
    emerald = OrganicLightSuccess,
    emeraldSoft = OrganicLightSuccessSoft,
    emeraldContainer = OrganicLightSuccessContainer,
    cyan = OrganicLightOlive,
    cyanSoft = OrganicLightOliveSoft,
    cyanContainer = OrganicLightOliveContainer,
    gold = OrganicLightWarning,
    goldSoft = OrganicLightWarningSoft,
    goldContainer = OrganicLightWarningContainer,
    coral = OrganicLightDanger,
    coralSoft = OrganicLightDangerSoft,
    coralContainer = OrganicLightDangerContainer,
    textPrimary = OrganicLightTextPrimary,
    textSecondary = OrganicLightTextSecondary,
    textMuted = OrganicLightTextMuted,
    glowTopStart = Color(0x188C422B),
    glowTopEnd = Color(0x14556B2F)
)

val DarkRentaFacilColors = RentaFacilColors(
    isDark = true,
    background = OrganicDarkBackground,
    cardSurface = OrganicDarkSurface,
    cardElevated = OrganicDarkSurfaceElevated,
    navPill = OrganicDarkNavPill,
    cardBorder = OrganicDarkBorder,
    cardBorderSubtle = OrganicDarkBorderSubtle,
    terracotta = OrganicDarkTerracotta,
    terracottaSoft = OrganicDarkTerracottaSoft,
    terracottaContainer = OrganicDarkTerracottaContainer,
    onTerracotta = OrganicDarkOnTerracotta,
    olive = OrganicDarkOlive,
    oliveSoft = OrganicDarkOliveSoft,
    oliveContainer = OrganicDarkOliveContainer,
    heroSurface = OrganicDarkHeroSurface,
    heroSurfaceAccent = OrganicDarkHeroSurfaceAccent,
    heroText = OrganicDarkHeroText,
    heroSubtext = OrganicDarkHeroSubtext,
    heroBorder = OrganicDarkHeroBorder,
    heroCta = OrganicDarkHeroCta,
    emerald = OrganicDarkSuccess,
    emeraldSoft = OrganicDarkSuccessSoft,
    emeraldContainer = OrganicDarkSuccessContainer,
    cyan = OrganicDarkOlive,
    cyanSoft = OrganicDarkOliveSoft,
    cyanContainer = OrganicDarkOliveContainer,
    gold = OrganicDarkWarning,
    goldSoft = OrganicDarkWarningSoft,
    goldContainer = OrganicDarkWarningContainer,
    coral = OrganicDarkDanger,
    coralSoft = OrganicDarkDangerSoft,
    coralContainer = OrganicDarkDangerContainer,
    textPrimary = OrganicDarkTextPrimary,
    textSecondary = OrganicDarkTextSecondary,
    textMuted = OrganicDarkTextMuted,
    glowTopStart = Color(0x22E08E73),
    glowTopEnd = Color(0x189DB674)
)

val LocalRentaFacilColors = staticCompositionLocalOf { LightRentaFacilColors }
