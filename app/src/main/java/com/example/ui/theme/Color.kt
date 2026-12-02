package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Theme Monochrome Tokens
val LightCanvas = Color(0xFFF4F4F6)
val LightCard = Color(0xFFFFFFFF)
val LightCardBorder = Color(0x0D000000) // rgba(0, 0, 0, 0.05)
val LightPrimaryText = Color(0xFF0B0B0D)
val LightMutedText = Color(0xFF71717A)
val LightSubtleSurface = Color(0xFFEAEAEF)
val LightDivider = Color(0x0F000000)
val LightHeroStart = Color(0xFF16161A)
val LightHeroEnd = Color(0xFF050506)
val LightHeroBorder = Color(0x14FFFFFF)

// Dark Theme Monochrome Tokens
val DarkCanvas = Color(0xFF09090B)
val DarkCard = Color(0xFF141417)
val DarkCardBorder = Color(0x12FFFFFF) // #FFFFFF at 7% alpha
val DarkPrimaryText = Color(0xFFFFFFFF)
val DarkMutedText = Color(0xFF8B8B96)
val DarkSubtleSurface = Color(0xFF1E1E24)
val DarkDivider = Color(0x14FFFFFF)
val DarkHeroStart = Color(0xFF1D1D22)
val DarkHeroEnd = Color(0xFF0D0D10)
val DarkHeroBorder = Color(0x21FFFFFF) // #FFFFFF at 13% alpha

// Hero Always-Obsidian Foreground Tokens
val HeroTextPrimary = Color(0xFFFFFFFF)
val HeroTextMuted = Color(0xFFA1A1AA)
val HeroTrack = Color(0x29FFFFFF)
val HeroPillSurface = Color(0x1AFFFFFF)
val HeroSheen = Color(0x1CFFFFFF)

@Immutable
data class HyperPushColors(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val cardBorder: Color,
    val primaryText: Color,
    val mutedText: Color,
    val subtleSurface: Color,
    val divider: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroBorder: Color,
    val switchTrackOn: Color,
    val switchTrackOff: Color,
    val switchThumbOn: Color,
    val switchThumbOff: Color,
    val pillSelectedBg: Color,
    val pillSelectedText: Color,
    val chartTrack: Color,
    val chartBarActive: Color,
    val chartBarMuted: Color,
    val navBarBackground: Color,
    val navBarBorder: Color
)

val LightHyperPushColors = HyperPushColors(
    isDark = false,
    canvas = LightCanvas,
    card = LightCard,
    cardBorder = LightCardBorder,
    primaryText = LightPrimaryText,
    mutedText = LightMutedText,
    subtleSurface = LightSubtleSurface,
    divider = LightDivider,
    heroStart = LightHeroStart,
    heroEnd = LightHeroEnd,
    heroBorder = LightHeroBorder,
    switchTrackOn = LightPrimaryText,
    switchTrackOff = Color(0xFFDCDCE2),
    switchThumbOn = Color(0xFFFFFFFF),
    switchThumbOff = Color(0xFFFFFFFF),
    pillSelectedBg = LightPrimaryText,
    pillSelectedText = Color(0xFFFFFFFF),
    chartTrack = Color(0xFFECECF1),
    chartBarActive = LightPrimaryText,
    chartBarMuted = Color(0xFFC8C8D2),
    navBarBackground = Color(0xF5FFFFFF),
    navBarBorder = Color(0x12000000)
)

val DarkHyperPushColors = HyperPushColors(
    isDark = true,
    canvas = DarkCanvas,
    card = DarkCard,
    cardBorder = DarkCardBorder,
    primaryText = DarkPrimaryText,
    mutedText = DarkMutedText,
    subtleSurface = DarkSubtleSurface,
    divider = DarkDivider,
    heroStart = DarkHeroStart,
    heroEnd = DarkHeroEnd,
    heroBorder = DarkHeroBorder,
    switchTrackOn = DarkPrimaryText,
    switchTrackOff = Color(0xFF2B2B33),
    switchThumbOn = Color(0xFF09090B),
    switchThumbOff = Color(0xFF9E9EA9),
    pillSelectedBg = DarkPrimaryText,
    pillSelectedText = Color(0xFF09090B),
    chartTrack = Color(0xFF222228),
    chartBarActive = DarkPrimaryText,
    chartBarMuted = Color(0xFF4B4B55),
    navBarBackground = Color(0xF5141417),
    navBarBorder = Color(0x16FFFFFF)
)
