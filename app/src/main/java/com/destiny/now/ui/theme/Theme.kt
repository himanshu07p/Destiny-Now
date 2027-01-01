package com.destiny.now.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.destiny.now.data.prefs.CardDensity
import com.destiny.now.data.prefs.MotionMode
import com.destiny.now.data.prefs.SettingsState
import com.destiny.now.data.prefs.ThemeMode

val LocalCardDensity = staticCompositionLocalOf { CardDensity.COZY }
val LocalMotionMode = staticCompositionLocalOf { MotionMode.EXPRESSIVE }
val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalAdhdMode = staticCompositionLocalOf { true }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DestinyNowTheme(
    settings: SettingsState = SettingsState(),
    content: @Composable () -> Unit
) {
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val baseScheme = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        settings.useCustomColor -> schemeFromSeed(parseHexColor(settings.customSeedHex), darkTheme)
        else -> schemeFor(settings.accentPalette, darkTheme)
    }

    val colorScheme = if (darkTheme && settings.amoledBlack) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0C),
            surfaceContainer = Color(0xFF111216),
            surfaceContainerHigh = Color(0xFF191A20),
            surfaceContainerHighest = Color(0xFF22232A)
        )
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            window?.setBackgroundDrawable(ColorDrawable(colorScheme.background.toArgb()))
        }
    }

    val motionScheme = when (settings.motionMode) {
        MotionMode.EXPRESSIVE -> MotionScheme.expressive()
        MotionMode.CALM -> MotionScheme.standard()
    }

    CompositionLocalProvider(
        LocalCardDensity provides settings.cardDensity,
        LocalMotionMode provides settings.motionMode,
        LocalHapticsEnabled provides settings.hapticsEnabled,
        LocalAdhdMode provides settings.adhdMode
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = DestinyShapes,
            typography = buildTypography(settings.appFont),
            content = content
        )
    }
}
