package cz.vistio.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import cz.vistio.ui.LocalTouchUi

object VistioColors {
    val Background = Color(0xFF08060F)
    val Card = Color(0xFF15111F)
    val CardFocused = Color(0xFF2B2142)
    val Accent = Color(0xFF8B3DFF)
    val AccentSoft = Color(0xFF4A17A6)
    val Pink = Color(0xFFB06CFF)
    val Live = Color(0xFFE5213D)
    val Blue = Color(0xFF3B82F6)
    val Text = Color(0xFFF5F5FA)
    val TextMuted = Color(0xFFA6A6C0)
}

object VistioDimens {
    val ScreenHorizontal: Dp
        @Composable @ReadOnlyComposable get() = if (LocalTouchUi.current) 16.dp else 32.dp
    val ScreenVertical: Dp
        @Composable @ReadOnlyComposable get() = if (LocalTouchUi.current) 16.dp else 27.dp
    /** Na dotykových zařízeních jsou rohy výrazněji zaoblené. */
    val CardCorner: Dp
        @Composable @ReadOnlyComposable get() = if (LocalTouchUi.current) 22.dp else 14.dp
    val Gap = 16.dp
}

@Composable
fun VistioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = VistioColors.Accent,
            secondary = VistioColors.Blue,
            background = VistioColors.Background,
            surface = VistioColors.Background,
            onBackground = VistioColors.Text,
            onSurface = VistioColors.Text,
        ),
    ) {
        // Výchozí barva textu i mimo ovládací prvky (jinak by byla černá).
        CompositionLocalProvider(LocalContentColor provides VistioColors.Text, content = content)
    }
}
