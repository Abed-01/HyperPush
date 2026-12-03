package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Theme S2-C Sculpted Depth Tokens
val LightCanvas = Color(0xFFF0F1F5)
val LightCard = Color(0xFFFFFFFF)
val LightCardGradientStart = Color(0xFFFFFFFF)
val LightCardGradientEnd = Color(0xFFF6F7FA)
val LightCardBorder = Color(0x0D000000) // subtle hairline
val LightPrimaryText = Color(0xFF0B0B0F)
val LightMutedText = Color(0xFF6B6E78)
val LightSubtleSurface = Color(0xFFE9EBF0)
val LightDivider = Color(0x0E000000)
val LightHeroStart = Color(0xFF16161C)
val LightHeroEnd = Color(0xFF060608)
val LightHeroBorder = Color(0x16FFFFFF)

// Dark Theme S2-C Sculpted Obsidian Tokens
val DarkCanvas = Color(0xFF09090C)
val DarkCard = Color(0xFF141419)
val DarkCardGradientStart = Color(0xFF17171D)
val DarkCardGradientEnd = Color(0xFF101014)
val DarkCardBorder = Color(0x13FFFFFF) // Color.White at 7.5% alpha
val DarkPrimaryText = Color(0xFFFFFFFF)
val DarkMutedText = Color(0xFF8C8E99)
val DarkSubtleSurface = Color(0xFF1E1E26)
val DarkDivider = Color(0x14FFFFFF)
val DarkHeroStart = Color(0xFF1C1C23)
val DarkHeroEnd = Color(0xFF0B0B0F)
val DarkHeroBorder = Color(0x21FFFFFF)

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
    val cardGradientStart: Color,
    val cardGradientEnd: Color,
    val cardBorder: Color,
    val cardShadowSpot: Color,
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
    cardGradientStart = LightCardGradientStart,
    cardGradientEnd = LightCardGradientEnd,
    cardBorder = LightCardBorder,
    cardShadowSpot = Color(0x18000000),
    primaryText = LightPrimaryText,
    mutedText = LightMutedText,
    subtleSurface = LightSubtleSurface,
    divider = LightDivider,
    heroStart = LightHeroStart,
    heroEnd = LightHeroEnd,
    heroBorder = LightHeroBorder,
    switchTrackOn = LightPrimaryText,
    switchTrackOff = Color(0xFFD6D8E0),
    switchThumbOn = Color(0xFFFFFFFF),
    switchThumbOff = Color(0xFFFFFFFF),
    pillSelectedBg = LightPrimaryText,
    pillSelectedText = Color(0xFFFFFFFF),
    chartTrack = Color(0xFFE7E9EF),
    chartBarActive = LightPrimaryText,
    chartBarMuted = Color(0xFFC4C6D0),
    navBarBackground = Color(0xF5FFFFFF),
    navBarBorder = Color(0x12000000)
)

val DarkHyperPushColors = HyperPushColors(
    isDark = true,
    canvas = DarkCanvas,
    card = DarkCard,
    cardGradientStart = DarkCardGradientStart,
    cardGradientEnd = DarkCardGradientEnd,
    cardBorder = DarkCardBorder,
    cardShadowSpot = Color(0x66000000),
    primaryText = DarkPrimaryText,
    mutedText = DarkMutedText,
    subtleSurface = DarkSubtleSurface,
    divider = DarkDivider,
    heroStart = DarkHeroStart,
    heroEnd = DarkHeroEnd,
    heroBorder = DarkHeroBorder,
    switchTrackOn = DarkPrimaryText,
    switchTrackOff = Color(0xFF2A2A34),
    switchThumbOn = Color(0xFF09090C),
    switchThumbOff = Color(0xFF9C9EA8),
    pillSelectedBg = DarkPrimaryText,
    pillSelectedText = Color(0xFF09090C),
    chartTrack = Color(0xFF21212A),
    chartBarActive = DarkPrimaryText,
    chartBarMuted = Color(0xFF4B4B57),
    navBarBackground = Color(0xF5141419),
    navBarBorder = Color(0x16FFFFFF)
)
