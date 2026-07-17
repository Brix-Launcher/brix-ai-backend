package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = PrimaryButton,
    secondary = SecondaryBackground,
    tertiary = SuccessColor,
    background = MainBackground,
    surface = ElevatedSurface,
    onPrimary = PrimaryButtonText,
    onBackground = PrimaryText,
    onSurface = SecondaryText
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Color(0xFF111111),
    secondary = Color(0xFFEEEEEE),
    tertiary = SuccessColor,
    background = Color(0xFFF9F9F9),
    surface = Color.White,
    onPrimary = Color.White,
    onBackground = Color(0xFF111111),
    onSurface = Color(0xFF444444)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Default to true for the premium "Sophisticated Dark" look
  dynamicColor: Boolean = false, // Disabled to preserve the bespoke custom Pure Black theme
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
