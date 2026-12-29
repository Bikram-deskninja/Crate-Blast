package com.bikramdeskninja.cratejam.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Unified "Sunset Foundry" cohesive visual theme:
 * Warm espresso-slate industrial deck, brushed brass accents, caution-amber highlights,
 * warm ivory text, and matte-enamel tactical toy colors matching the A-minor groove & foley SFX.
 */
object TacticalColors {
    // Warm Sunset Foundry backdrops (rich, sunlit-industrial, zero neon purple clash)
    val BgTop = Color(0xFF33272A)
    val BgCharcoal = Color(0xFF231D24)
    val BgBottom = Color(0xFF171319)
    val BgDeepPanel = Color(0xFF2E2832)
    val BgPanelHighlight = Color(0xFF3D3542)
    val Gunmetal = Color(0xFF36303B)
    val GunmetalLight = Color(0xFF47404F)
    val SteelBorder = Color(0xFF695E73)
    val BrassBorder = Color(0xFFC99B3B)
    val ConveyorDark = Color(0xFF1B1F22)
    val ConveyorStripe = Color(0xFF282E33)

    // Warm Industrial Pop Accents
    val HazardGold = Color(0xFFFFB703)
    val HazardGoldDeep = Color(0xFFAD7400)
    val HazardAmber = Color(0xFFFB8500)
    val TacticalGreen = Color(0xFF22C55E)
    val TacticalGreenDeep = Color(0xFF147D3B)
    val CrimsonRed = Color(0xFFF03A47)
    val CrimsonRedDeep = Color(0xFF9E1C28)
    val ElectricBlue = Color(0xFF2196F3)
    val ElectricBlueDeep = Color(0xFF0D5AA6)
    val CrispWhite = Color(0xFFFFF8EC) // Warm ivory
    val MutedSteel = Color(0xFFC2B7A8) // Warm stone-gray
}

val DisplayFont = FontFamily(
    Font(R.font.chakra_petch, FontWeight.Normal),
    Font(R.font.chakra_petch, FontWeight.Bold)
)

val BodyFont = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.SemiBold)
)

private val TacticalDarkScheme = darkColorScheme(
    primary = TacticalColors.HazardGold,
    onPrimary = Color(0xFF261700),
    secondary = TacticalColors.ElectricBlue,
    onSecondary = Color(0xFF001C33),
    tertiary = TacticalColors.TacticalGreen,
    onTertiary = Color(0xFF042612),
    background = TacticalColors.BgCharcoal,
    onBackground = TacticalColors.CrispWhite,
    surface = TacticalColors.BgDeepPanel,
    onSurface = TacticalColors.CrispWhite,
    surfaceVariant = TacticalColors.Gunmetal,
    onSurfaceVariant = TacticalColors.MutedSteel,
    outline = TacticalColors.SteelBorder,
    error = TacticalColors.CrimsonRed,
    onError = Color.White
)

private val TacticalTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = 1.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.8.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.6.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun CrateJamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TacticalDarkScheme,
        typography = TacticalTypography,
        content = content
    )
}
