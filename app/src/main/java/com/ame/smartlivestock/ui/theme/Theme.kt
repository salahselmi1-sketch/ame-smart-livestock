package com.ame.smartlivestock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ame.smartlivestock.data.Severity

private val Light = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF0B3D0E),
    secondary = Color(0xFF8D6E63),
    secondaryContainer = Color(0xFFEFE3D6),
    tertiary = Color(0xFF00838F),
    tertiaryContainer = Color(0xFFB2EBF2),
    background = Color(0xFFF7F9F4),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE8EEE3),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF81C784),
    onPrimary = Color(0xFF0B3D0E),
    primaryContainer = Color(0xFF1B4D1F),
    onPrimaryContainer = Color(0xFFC8E6C9),
    secondary = Color(0xFFBCAAA4),
    secondaryContainer = Color(0xFF4E3B33),
    tertiary = Color(0xFF4DD0E1),
    tertiaryContainer = Color(0xFF004F56),
    background = Color(0xFF101410),
    surface = Color(0xFF171C17),
    surfaceVariant = Color(0xFF242B24),
)

@Composable
fun AmeTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}

fun severityColor(s: Severity): Color = when (s) {
    Severity.LOW -> Color(0xFF607D8B)
    Severity.MEDIUM -> Color(0xFFF9A825)
    Severity.HIGH -> Color(0xFFEF6C00)
    Severity.CRITICAL -> Color(0xFFC62828)
}
