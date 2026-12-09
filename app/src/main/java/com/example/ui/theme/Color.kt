package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Theme v4.0 Sculpted Depth Tokens
val LightCanvas = Color(0xFFE6E9F0)
val LightCard = Color(0xFFFFFFFF)
val LightCardGradientStart = Color(0xFFFFFFFF)
val LightCardGradientEnd = Color(0xFFF6F7FA)
val LightCardBorder = Color(0x0F0F172A) // subtle hairline
val LightPrimaryText = Color(0xFF0B0B0D)
val LightMutedText = Color(0xFF7E808D)
val LightSubtleSurface = Color(0xFFE7E9F0) // SoftWell
val LightIconWellOn = Color(0xFFEEF0F6)
val LightIconWellOff = Color(0xFFF1F2F7)
val LightIconOffTint = Color(0xFF8C8E9A)
val LightDivider = Color(0xFF0F172A).copy(alpha = 0.06f)
val LightHeroStart = Color(0xFF17171C)
val LightHeroMid = Color(0xFF070709)
val LightHeroEnd = Color(0xFF121216)
val LightHeroBorder = Color(0x1FFFFFFF)

// Dark Theme v4.0 Sculpted Obsidian & Ceramic Depth Tokens
val DarkCanvas = Color(0xFF0B0D12)
val DarkCard = Color(0xFF151A24)
val DarkCardGradientStart = Color(0xFF1A202C)
val DarkCardGradientEnd = Color(0xFF12161F)
val DarkCardBorder = Color(0x17FFFFFF) // White @ 9%
val DarkPrimaryText = Color(0xFFF4F6FA)
val DarkMutedText = Color(0xFF8B92A5)
val DarkSubtleSurface = Color(0xFF1D2332) // SoftWell
val DarkIconWellOn = Color(0xFF232B3D)
val DarkIconWellOff = Color(0xFF191F2C)
val DarkIconOffTint = Color(0xFF7D8599)
val DarkDivider = Color.White.copy(alpha = 0.08f)
val DarkHeroStart = Color(0xFF121722)
val DarkHeroMid = Color(0xFF090C12)
val DarkHeroEnd = Color(0xFF0D111A)
val DarkHeroBorder = Color(0x1FFFFFFF) // White @ 12%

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
    val iconWellOn: Color,
    val iconWellOff: Color,
    val iconOffTint: Color,
    val divider: Color,
    val heroStart: Color,
    val heroMid: Color,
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
    cardShadowSpot = Color(0x140F172A),
    primaryText = LightPrimaryText,
    mutedText = LightMutedText,
    subtleSurface = LightSubtleSurface,
    iconWellOn = LightIconWellOn,
    iconWellOff = LightIconWellOff,
    iconOffTint = LightIconOffTint,
    divider = LightDivider,
    heroStart = LightHeroStart,
    heroMid = LightHeroMid,
    heroEnd = LightHeroEnd,
    heroBorder = LightHeroBorder,
    switchTrackOn = LightPrimaryText,
    switchTrackOff = Color(0xFFD4D6DF),
    switchThumbOn = Color(0xFFFFFFFF),
    switchThumbOff = Color(0xFFFFFFFF),
    pillSelectedBg = LightPrimaryText,
    pillSelectedText = Color(0xFFFFFFFF),
    chartTrack = Color(0xFFE5E7EE),
    chartBarActive = LightPrimaryText,
    chartBarMuted = Color(0xFFC4C6D0),
    navBarBackground = Color(0xF0FFFFFF),
    navBarBorder = Color(0x120F172A)
)

val DarkHyperPushColors = HyperPushColors(
    isDark = true,
    canvas = DarkCanvas,
    card = DarkCard,
    cardGradientStart = DarkCardGradientStart,
    cardGradientEnd = DarkCardGradientEnd,
    cardBorder = DarkCardBorder,
    cardShadowSpot = Color(0x9E000000),
    primaryText = DarkPrimaryText,
    mutedText = DarkMutedText,
    subtleSurface = DarkSubtleSurface,
    iconWellOn = DarkIconWellOn,
    iconWellOff = DarkIconWellOff,
    iconOffTint = DarkIconOffTint,
    divider = DarkDivider,
    heroStart = DarkHeroStart,
    heroMid = DarkHeroMid,
    heroEnd = DarkHeroEnd,
    heroBorder = DarkHeroBorder,
    switchTrackOn = DarkPrimaryText,
    switchTrackOff = Color(0xFF2C2C35),
    switchThumbOn = Color(0xFF09090B),
    switchThumbOff = Color(0xFF9C9EA8),
    pillSelectedBg = DarkPrimaryText,
    pillSelectedText = Color(0xFF09090B),
    chartTrack = Color(0xFF21212A),
    chartBarActive = DarkPrimaryText,
    chartBarMuted = Color(0xFF4B4B57),
    navBarBackground = Color(0xEB15151A),
    navBarBorder = Color(0x1CFFFFFF)
)
