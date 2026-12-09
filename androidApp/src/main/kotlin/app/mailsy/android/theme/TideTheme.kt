package app.mailsy.android.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import app.mailsy.shared.model.AppThemeMode
import kotlin.math.abs

@Immutable
data class TidePalette(
    val isDark: Boolean,
    val background: Color,
    val surfaceCard: Color,
    val surfaceRaised: Color,
    val surfaceInput: Color,
    val surfaceSelected: Color,
    val border: Color,
    val borderSubtle: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val accentBadgeBg: Color,
    val live: Color,
    val onLive: Color,
    val liveRingBg: Color,
    val codeBannerBg: Color,
    val codeBannerBorder: Color,
    val codeBannerLabel: Color,
    val unreadDot: Color,
    val textPrimary: Color,
    val textRead: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val destructiveBg: Color,
    val destructiveText: Color,
    val avatarInk: Color,
)

val TideDarkPalette = TidePalette(
    isDark = true,
    background = Color(0xFF0A0F11),
    surfaceCard = Color(0xFF12181B),
    surfaceRaised = Color(0xFF172024),
    surfaceInput = Color(0xFF0C1113),
    surfaceSelected = Color(0xFF202D32),
    border = Color(0xFF222E33),
    borderSubtle = Color(0xFF1A2327),
    accent = Color(0xFF1E7A86),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFF8BD2DC),
    accentBadgeBg = Color(0xFF184A52),
    live = Color(0xFFC4EBDD),
    onLive = Color(0xFF07130F),
    liveRingBg = Color(0xFF1A2929),
    codeBannerBg = Color(0xFF0E262B),
    codeBannerBorder = Color(0xFF1C444B),
    codeBannerLabel = Color(0xFF8BB5BC),
    unreadDot = Color(0xFF1E8E9B),
    textPrimary = Color(0xFFF0F6F8),
    textRead = Color(0xFFB8C6CB),
    textSecondary = Color(0xFF8C9BA1),
    textMuted = Color(0xFF6B7B81),
    destructiveBg = Color(0xFF4B1D21),
    destructiveText = Color(0xFFF08A8E),
    avatarInk = Color(0xFF0B0D14),
)

val TideLightPalette = TidePalette(
    isDark = false,
    background = Color(0xFFF2F6F7),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFE4ECEE),
    surfaceInput = Color(0xFFF6F9FA),
    surfaceSelected = Color(0xFFD5E3E7),
    border = Color(0xFFD4DFE3),
    borderSubtle = Color(0xFFE2EBEF),
    accent = Color(0xFF1E7A86),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFF1E7A86),
    accentBadgeBg = Color(0xFF1E7A86),
    live = Color(0xFFC4EBDD),
    onLive = Color(0xFF07130F),
    liveRingBg = Color(0xFFD8EFE6),
    codeBannerBg = Color(0xFFE1F2F4),
    codeBannerBorder = Color(0xFFB5DDE2),
    codeBannerLabel = Color(0xFF1A616B),
    unreadDot = Color(0xFF1E7A86),
    textPrimary = Color(0xFF10191C),
    textRead = Color(0xFF3E4D52),
    textSecondary = Color(0xFF526065),
    textMuted = Color(0xFF7B8A8F),
    destructiveBg = Color(0xFFF9DADA),
    destructiveText = Color(0xFFB3343C),
    avatarInk = Color(0xFF0B0D14),
)

val LocalTidePalette = staticCompositionLocalOf { TideDarkPalette }

object TideAvatarColors {
    private val palette = listOf(
        Color(0xFFC5CBD9), // GitHub silver-blue
        Color(0xFFF2926F), // Figma coral
        Color(0xFFA596FF), // Stripe violet
        Color(0xFF7FB2F0), // Linear sky
        Color(0xFFE2C178), // Vercel amber
        Color(0xFF78BDB0), // Sage teal
        Color(0xFFD9D4CB), // Warm stone
    )

    fun forDomain(domain: String): Color {
        return when (domain.lowercase()) {
            "github.com" -> palette[0]
            "figma.com" -> palette[1]
            "stripe.com" -> palette[2]
            "linear.app" -> palette[3]
            "vercel.com" -> palette[4]
            else -> palette[abs(domain.lowercase().hashCode()) % palette.size]
        }
    }
}

@Composable
fun MailsyTideTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) TideDarkPalette else TideLightPalette
    val colorScheme = if (useDark) {
        darkColorScheme(
            background = palette.background,
            surface = palette.background,
            surfaceContainerLow = palette.surfaceCard,
            surfaceContainer = palette.surfaceRaised,
            surfaceContainerHigh = palette.surfaceSelected,
            primary = palette.accent,
            onPrimary = palette.onAccent,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
        )
    } else {
        lightColorScheme(
            background = palette.background,
            surface = palette.background,
            surfaceContainerLow = palette.surfaceCard,
            surfaceContainer = palette.surfaceRaised,
            surfaceContainerHigh = palette.surfaceSelected,
            primary = palette.accent,
            onPrimary = palette.onAccent,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
        )
    }

    CompositionLocalProvider(LocalTidePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
