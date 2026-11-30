package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Strict Monochrome Black & White Palette (exact match to ZakiPanel)
object V2ZakiColors {
    // Light Mode
    val LightBg = Color(0xFFF3F3F5)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurface2 = Color(0xFFF7F7F9)
    val LightFg = Color(0xFF0B0B0D)
    val LightMuted = Color(0xFF767680)
    val LightBorder = Color(0xFFE6E6EA)
    val LightTrack = Color(0xFFECECF0)
    val LightDepth1 = Color(0xFFD4D4D8)
    val LightDepth2 = Color(0xFFB8B8BE)
    val LightDepth3 = Color(0xFF9A9AA2)

    // Dark Mode
    val DarkBg = Color(0xFF09090B)
    val DarkSurface = Color(0xFF131317)
    val DarkSurface2 = Color(0xFF1B1B20)
    val DarkFg = Color(0xFFFFFFFF)
    val DarkMuted = Color(0xFF8A8A94)
    val DarkBorder = Color(0xFF232329)
    val DarkTrack = Color(0xFF24242B)
    val DarkDepth1 = Color(0xFF3B3B44)
    val DarkDepth2 = Color(0xFF27272E)
    val DarkDepth3 = Color(0xFF18181D)
}

private val LightColor = lightColorScheme(
    primary = V2ZakiColors.LightFg,
    onPrimary = Color.White,
    primaryContainer = V2ZakiColors.LightTrack,
    onPrimaryContainer = V2ZakiColors.LightFg,
    secondary = V2ZakiColors.LightFg,
    onSecondary = Color.White,
    secondaryContainer = V2ZakiColors.LightSurface2,
    onSecondaryContainer = V2ZakiColors.LightFg,
    tertiary = V2ZakiColors.LightFg,
    onTertiary = Color.White,
    tertiaryContainer = V2ZakiColors.LightTrack,
    onTertiaryContainer = V2ZakiColors.LightFg,
    error = V2ZakiColors.LightFg,
    onError = Color.White,
    errorContainer = V2ZakiColors.LightTrack,
    onErrorContainer = V2ZakiColors.LightFg,
    background = V2ZakiColors.LightBg,
    onBackground = V2ZakiColors.LightFg,
    surface = V2ZakiColors.LightSurface,
    onSurface = V2ZakiColors.LightFg,
    surfaceVariant = V2ZakiColors.LightSurface2,
    onSurfaceVariant = V2ZakiColors.LightMuted,
    outline = V2ZakiColors.LightMuted,
    outlineVariant = V2ZakiColors.LightBorder,
    inverseSurface = V2ZakiColors.LightFg,
    inverseOnSurface = Color.White,
    inversePrimary = Color.White,
    scrim = Color.Black,
    surfaceTint = V2ZakiColors.LightFg,
    surfaceContainerLowest = V2ZakiColors.LightSurface,
    surfaceContainerLow = V2ZakiColors.LightSurface2,
    surfaceContainer = V2ZakiColors.LightTrack,
    surfaceContainerHigh = V2ZakiColors.LightBorder,
    surfaceContainerHighest = V2ZakiColors.LightBorder,
)

private val DarkColor = darkColorScheme(
    primary = V2ZakiColors.DarkFg,
    onPrimary = V2ZakiColors.DarkBg,
    primaryContainer = V2ZakiColors.DarkSurface2,
    onPrimaryContainer = V2ZakiColors.DarkFg,
    secondary = V2ZakiColors.DarkFg,
    onSecondary = V2ZakiColors.DarkBg,
    secondaryContainer = V2ZakiColors.DarkSurface2,
    onSecondaryContainer = V2ZakiColors.DarkFg,
    tertiary = V2ZakiColors.DarkFg,
    onTertiary = V2ZakiColors.DarkBg,
    tertiaryContainer = V2ZakiColors.DarkTrack,
    onTertiaryContainer = V2ZakiColors.DarkFg,
    error = V2ZakiColors.DarkFg,
    onError = V2ZakiColors.DarkBg,
    errorContainer = V2ZakiColors.DarkSurface2,
    onErrorContainer = V2ZakiColors.DarkFg,
    background = V2ZakiColors.DarkBg,
    onBackground = V2ZakiColors.DarkFg,
    surface = V2ZakiColors.DarkSurface,
    onSurface = V2ZakiColors.DarkFg,
    surfaceVariant = V2ZakiColors.DarkSurface2,
    onSurfaceVariant = V2ZakiColors.DarkMuted,
    outline = V2ZakiColors.DarkMuted,
    outlineVariant = V2ZakiColors.DarkBorder,
    inverseSurface = V2ZakiColors.DarkFg,
    inverseOnSurface = V2ZakiColors.DarkBg,
    inversePrimary = V2ZakiColors.DarkBg,
    scrim = Color.Black,
    surfaceTint = V2ZakiColors.DarkFg,
    surfaceContainerLowest = V2ZakiColors.DarkBg,
    surfaceContainerLow = V2ZakiColors.DarkSurface,
    surfaceContainer = V2ZakiColors.DarkSurface2,
    surfaceContainerHigh = V2ZakiColors.DarkTrack,
    surfaceContainerHighest = V2ZakiColors.DarkBorder,
)

// Monochrome semantic compatibility tokens (kept for internal module compilation)
val colorPing = Color(0xFFFFFFFF)
val colorPingRed = Color(0xFF8A8A94)
val colorConfigType = Color(0xFF8A8A94)
val colorFabActive = Color(0xFFFFFFFF)
val colorFabInactiveLight = Color(0xFF767680)
val colorFabInactiveDark = Color(0xFF8A8A94)
val dividerColorLight = V2ZakiColors.LightBorder
val dividerColorDark = V2ZakiColors.DarkBorder

object ThemeManager {
    // "1" = Light, "2" = Dark (default Dark, matching ZakiPanel)
    private fun readSavedMode(): String = runCatching {
        val raw = MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "2")
        if (raw == "1") "1" else "2"
    }.getOrDefault("2")

    private val _themeMode = MutableStateFlow(readSavedMode())
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(false)
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    fun setThemeMode(mode: String) {
        val normalized = if (mode == "1") "1" else "2"
        MmkvManager.encodeSettings(AppConfig.PREF_UI_MODE_NIGHT, normalized)
        _themeMode.value = normalized
    }

    fun toggleTheme() {
        val next = if (_themeMode.value == "1") "2" else "1"
        setThemeMode(next)
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, false)
        _dynamicColorEnabled.value = false
    }

    fun refresh() {
        _themeMode.value = readSavedMode()
        _dynamicColorEnabled.value = false
    }
}

@Composable
fun resolveDarkTheme(): Boolean {
    val mode by ThemeManager.themeMode.collectAsState()
    return mode != "1"
}

val LocalDarkTheme = compositionLocalOf { true }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveDarkTheme(),
    content: @Composable () -> Unit
) {
    // Strictly monochrome: never override with Material You dynamic colors
    val colorScheme = if (darkTheme) DarkColor else LightColor
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalAppNotification provides AppNotificationManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppNotificationBridge()
                content()
            }
        }
    }
}
