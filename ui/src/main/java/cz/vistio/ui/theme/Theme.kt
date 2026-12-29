package cz.vistio.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object VistioColors {
    val Background = Color(0xFF0B0F17)
    val Card = Color(0xFF151B27)
    val CardFocused = Color(0xFF212B3D)
    val Accent = Color(0xFF2DD4BF)
    val Blue = Color(0xFF3B82F6)
    val Text = Color(0xFFF2F5F9)
    val TextMuted = Color(0xFF9AA6B8)
}

object VistioDimens {
    val ScreenHorizontal = 48.dp
    val ScreenVertical = 27.dp
    val CardCorner = 12.dp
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
        content = content,
    )
}
