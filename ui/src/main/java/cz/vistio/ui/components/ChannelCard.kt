package cz.vistio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.ProviderId
import cz.vistio.ui.theme.VistioColors

fun providerColor(id: ProviderId): Color = when (id) {
    ProviderId.CT -> Color(0xFF2456D6)
    ProviderId.NOVA -> Color(0xFF0F8C8C)
    ProviderId.PRIMA -> Color(0xFFB92A60)
}

/** Dlaždice kanálu. Názvy píšeme textem, loga stanic nepoužíváme. */
@Composable
fun ChannelCard(
    channel: LiveChannel,
    subtitle: String,
    favorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FocusCard(onClick = onClick, onLongClick = onLongClick, modifier = modifier.height(112.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(providerColor(channel.provider), VistioColors.Card))),
        ) {
            if (favorite) {
                Text("★", fontSize = 16.sp, color = VistioColors.Text, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
            }
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(channel.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color(0xFFD5DEEC))
            }
        }
    }
}
