package com.flokin.employeeapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.*

private val DarkColorScheme = darkColorScheme(
    primary   = Purple80,
    secondary = PurpleGrey80,
    tertiary  = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary   = Purple40,
    secondary = PurpleGrey40,
    tertiary  = Pink40
)

/**
 * Theme utama aplikasi EmployeeApp
 * Mendukung light mode dan dark mode secara otomatis
 */
@Composable
fun EmployeeAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(), // Ikuti setting sistem
    content: @Composable () -> Unit
) {
    // Pilih warna berdasarkan mode theme
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary    = Primary80,
            secondary  = Secondary80,
            error      = ErrorDark,
            background = SurfaceDark,
            surface    = SurfaceDark
        )
    } else {
        lightColorScheme(
            primary    = Primary40,
            secondary  = Secondary40,
            error      = ErrorLight,
            background = SurfaceLight,
            surface    = SurfaceLight
        )
    }

    // Aplikasikan MaterialTheme dengan colorScheme yang sudah ditentukan
    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography(),
        content     = content
    )
}
