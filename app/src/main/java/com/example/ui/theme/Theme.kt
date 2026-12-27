package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.AppColorPalette
import com.example.core.ThemeMode

private val EmeraldLightScheme = lightColorScheme(
    primary = InkEmerald,
    onPrimary = Color.White,
    primaryContainer = InkEmeraldContainer,
    onPrimaryContainer = OnInkEmeraldContainer,
    secondary = WarmAmber,
    onSecondary = Color.White,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = OnWarmAmberContainer,
    tertiary = SlateAccent,
    onTertiary = Color.White,
    tertiaryContainer = SlateAccentContainer,
    background = PaperBackground,
    onBackground = InkTextPrimary,
    surface = PaperSurface,
    onSurface = InkTextPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkTextSecondary,
    surfaceContainerLow = PaperBackground,
    surfaceContainer = PaperSurfaceContainer,
    surfaceContainerHigh = PaperSurfaceContainerHigh,
    outline = PaperOutline,
    outlineVariant = PaperOutlineVariant,
    error = StatusError,
    errorContainer = StatusErrorContainer
)

private val EmeraldDarkScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = EmeraldDarkOnPrimary,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = EmeraldDarkOnContainer,
    secondary = AmberDarkSecondary,
    onSecondary = Color(0xFF422C00),
    secondaryContainer = AmberDarkContainer,
    onSecondaryContainer = AmberDarkOnContainer,
    tertiary = Color(0xFF9AC0CE),
    background = ObsidianBackground,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLow = ObsidianBackground,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceContainerHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
)

private val RoyalBlueLightScheme = EmeraldLightScheme.copy(
    primary = Color(0xFF1B4F9C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF06204A),
    secondary = Color(0xFF2B6CB0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEBFF),
    onSecondaryContainer = Color(0xFF092A4D),
    tertiary = Color(0xFF4F607E),
    background = Color(0xFFF6F8FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFEAEEF6),
    surfaceContainerLow = Color(0xFFF6F8FC),
    surfaceContainer = Color(0xFFEEF2F9),
    surfaceContainerHigh = Color(0xFFE4E9F3),
    outline = Color(0xFFC5CDD9),
    outlineVariant = Color(0xFFDFE5EF)
)

private val RoyalBlueDarkScheme = EmeraldDarkScheme.copy(
    primary = Color(0xFF8FB8FF),
    onPrimary = Color(0xFF072552),
    primaryContainer = Color(0xFF1B4F9C),
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = Color(0xFF8CC5FF),
    onSecondary = Color(0xFF072A4D),
    secondaryContainer = Color(0xFF19426C),
    onSecondaryContainer = Color(0xFFD8ECFF),
    tertiary = Color(0xFFAEC0DE),
    background = Color(0xFF0F141C),
    surface = Color(0xFF151C26),
    surfaceVariant = Color(0xFF202936),
    surfaceContainerLow = Color(0xFF0F141C),
    surfaceContainer = Color(0xFF1A222E),
    surfaceContainerHigh = Color(0xFF232D3C),
    outline = Color(0xFF394658),
    outlineVariant = Color(0xFF26303E)
)

private val BurgundyLightScheme = EmeraldLightScheme.copy(
    primary = Color(0xFF8B1E3F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E2),
    onPrimaryContainer = Color(0xFF3C0718),
    secondary = Color(0xFFB36A3E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE5D4),
    onSecondaryContainer = Color(0xFF3D1E0B),
    tertiary = Color(0xFF6E4F5E),
    background = Color(0xFFFCF7F8),
    surface = Color.White,
    surfaceVariant = Color(0xFFF4EAEC),
    surfaceContainerLow = Color(0xFFFCF7F8),
    surfaceContainer = Color(0xFFF7EEF0),
    surfaceContainerHigh = Color(0xFFEEE3E6),
    outline = Color(0xFFD8C6CA),
    outlineVariant = Color(0xFFEBDDE0)
)

private val BurgundyDarkScheme = EmeraldDarkScheme.copy(
    primary = Color(0xFFFF9DB4),
    onPrimary = Color(0xFF4F0B22),
    primaryContainer = Color(0xFF8B1E3F),
    onPrimaryContainer = Color(0xFFFFDCE5),
    secondary = Color(0xFFF0B48A),
    onSecondary = Color(0xFF4A250C),
    secondaryContainer = Color(0xFF61361A),
    onSecondaryContainer = Color(0xFFFFDFC8),
    tertiary = Color(0xFFD3B4C2),
    background = Color(0xFF171113),
    surface = Color(0xFF20181B),
    surfaceVariant = Color(0xFF2D2226),
    surfaceContainerLow = Color(0xFF171113),
    surfaceContainer = Color(0xFF251C20),
    surfaceContainerHigh = Color(0xFF31252A),
    outline = Color(0xFF4A3A40),
    outlineVariant = Color(0xFF35282D)
)

private val PurpleLightScheme = EmeraldLightScheme.copy(
    primary = Color(0xFF5B2D8B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEBDCFF),
    onPrimaryContainer = Color(0xFF250747),
    secondary = Color(0xFF8B4C9C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6DFFF),
    onSecondaryContainer = Color(0xFF330C3E),
    tertiary = Color(0xFF5E5676),
    background = Color(0xFFF9F7FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFEFECF5),
    surfaceContainerLow = Color(0xFFF9F7FC),
    surfaceContainer = Color(0xFFF3EFF8),
    surfaceContainerHigh = Color(0xFFE9E4F2),
    outline = Color(0xFFCEC6DB),
    outlineVariant = Color(0xFFE3DCEE)
)

private val PurpleDarkScheme = EmeraldDarkScheme.copy(
    primary = Color(0xFFCFAEFF),
    onPrimary = Color(0xFF35115C),
    primaryContainer = Color(0xFF5B2D8B),
    onPrimaryContainer = Color(0xFFECDDFF),
    secondary = Color(0xFFE2A8F2),
    onSecondary = Color(0xFF42144F),
    secondaryContainer = Color(0xFF5A256A),
    onSecondaryContainer = Color(0xFFF7E0FF),
    tertiary = Color(0xFFC3BADB),
    background = Color(0xFF141118),
    surface = Color(0xFF1B1722),
    surfaceVariant = Color(0xFF272131),
    surfaceContainerLow = Color(0xFF141118),
    surfaceContainer = Color(0xFF201B29),
    surfaceContainerHigh = Color(0xFF2B2436),
    outline = Color(0xFF443B52),
    outlineVariant = Color(0xFF30283B)
)

private val ForestLightScheme = EmeraldLightScheme.copy(
    primary = Color(0xFF1E5E3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2EEDB),
    onPrimaryContainer = Color(0xFF072816),
    secondary = Color(0xFFA67C1E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDC2),
    onSecondaryContainer = Color(0xFF312100),
    tertiary = Color(0xFF4F6657),
    background = Color(0xFFF7FAF7),
    surface = Color.White,
    surfaceVariant = Color(0xFFECF1EC),
    surfaceContainerLow = Color(0xFFF7FAF7),
    surfaceContainer = Color(0xFFF0F4F0),
    surfaceContainerHigh = Color(0xFFE5EBE5),
    outline = Color(0xFFC7D3C8),
    outlineVariant = Color(0xFFDEE7DE)
)

private val ForestDarkScheme = EmeraldDarkScheme.copy(
    primary = Color(0xFF8CD9AB),
    onPrimary = Color(0xFF08381E),
    primaryContainer = Color(0xFF1E5E3A),
    onPrimaryContainer = Color(0xFFD3F0DE),
    secondary = Color(0xFFE8C56B),
    onSecondary = Color(0xFF3C2B00),
    secondaryContainer = Color(0xFF563F04),
    onSecondaryContainer = Color(0xFFFFE59E),
    tertiary = Color(0xFFACC6B4),
    background = Color(0xFF101612),
    surface = Color(0xFF161E19),
    surfaceVariant = Color(0xFF212B25),
    surfaceContainerLow = Color(0xFF101612),
    surfaceContainer = Color(0xFF1B241E),
    surfaceContainerHigh = Color(0xFF243029),
    outline = Color(0xFF394A40),
    outlineVariant = Color(0xFF27342C)
)

private val ObsidianLightScheme = EmeraldLightScheme.copy(
    primary = Color(0xFF263238),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE3E7),
    onPrimaryContainer = Color(0xFF11181C),
    secondary = Color(0xFF546E7A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2EAEE),
    onSecondaryContainer = Color(0xFF1A252B),
    tertiary = Color(0xFF607D8B),
    background = Color(0xFFF6F7F8),
    surface = Color.White,
    surfaceVariant = Color(0xFFECEFF1),
    surfaceContainerLow = Color(0xFFF6F7F8),
    surfaceContainer = Color(0xFFEFF1F3),
    surfaceContainerHigh = Color(0xFFE5E8EB),
    outline = Color(0xFFC5CCD1),
    outlineVariant = Color(0xFFDEE3E6)
)

private val ObsidianDarkScheme = EmeraldDarkScheme.copy(
    primary = Color(0xFFC5D2D9),
    onPrimary = Color(0xFF1B252B),
    primaryContainer = Color(0xFF37474F),
    onPrimaryContainer = Color(0xFFE8EEF1),
    secondary = Color(0xFFB0BEC5),
    onSecondary = Color(0xFF202A30),
    secondaryContainer = Color(0xFF2D3A41),
    onSecondaryContainer = Color(0xFFDCE4E8),
    tertiary = Color(0xFF9FB0B8),
    background = Color(0xFF111314),
    surface = Color(0xFF181B1D),
    surfaceVariant = Color(0xFF24282B),
    surfaceContainerLow = Color(0xFF111314),
    surfaceContainer = Color(0xFF1D2124),
    surfaceContainerHigh = Color(0xFF282D31),
    outline = Color(0xFF3E454A),
    outlineVariant = Color(0xFF2B3135)
)

fun AppColorPalette.swatchColor(): Color = when (this) {
    AppColorPalette.EMERALD -> InkEmerald
    AppColorPalette.ROYAL_BLUE -> Color(0xFF1B4F9C)
    AppColorPalette.BURGUNDY -> Color(0xFF8B1E3F)
    AppColorPalette.PURPLE -> Color(0xFF5B2D8B)
    AppColorPalette.FOREST -> Color(0xFF1E5E3A)
    AppColorPalette.OBSIDIAN -> Color(0xFF263238)
}

fun AppColorPalette.accentColor(): Color = when (this) {
    AppColorPalette.EMERALD -> WarmAmber
    AppColorPalette.ROYAL_BLUE -> Color(0xFF2B6CB0)
    AppColorPalette.BURGUNDY -> Color(0xFFB36A3E)
    AppColorPalette.PURPLE -> Color(0xFF8B4C9C)
    AppColorPalette.FOREST -> Color(0xFFA67C1E)
    AppColorPalette.OBSIDIAN -> Color(0xFF546E7A)
}

private fun lightColorSchemeFor(palette: AppColorPalette): ColorScheme = when (palette) {
    AppColorPalette.EMERALD -> EmeraldLightScheme
    AppColorPalette.ROYAL_BLUE -> RoyalBlueLightScheme
    AppColorPalette.BURGUNDY -> BurgundyLightScheme
    AppColorPalette.PURPLE -> PurpleLightScheme
    AppColorPalette.FOREST -> ForestLightScheme
    AppColorPalette.OBSIDIAN -> ObsidianLightScheme
}

private fun darkColorSchemeFor(palette: AppColorPalette): ColorScheme = when (palette) {
    AppColorPalette.EMERALD -> EmeraldDarkScheme
    AppColorPalette.ROYAL_BLUE -> RoyalBlueDarkScheme
    AppColorPalette.BURGUNDY -> BurgundyDarkScheme
    AppColorPalette.PURPLE -> PurpleDarkScheme
    AppColorPalette.FOREST -> ForestDarkScheme
    AppColorPalette.OBSIDIAN -> ObsidianDarkScheme
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun SmartDocEditorTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPalette: AppColorPalette = AppColorPalette.EMERALD,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) {
        darkColorSchemeFor(colorPalette)
    } else {
        lightColorSchemeFor(colorPalette)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
