package cz.vistio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.OnAir
import cz.vistio.domain.ProviderId
import cz.vistio.ui.R
import cz.vistio.ui.theme.VistioColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun providerColor(id: ProviderId): Color = when (id) {
    ProviderId.CT -> Color(0xFF1F55D8)
    ProviderId.NOVA -> Color(0xFF6D28D9)
    ProviderId.PRIMA -> Color(0xFFC01F5C)
}

fun clockTime(millis: Long): String = SimpleDateFormat("H:mm", Locale.ROOT).format(Date(millis))

fun progressOf(show: OnAir, now: Long): Float =
    ((now - show.start).toFloat() / maxOf(show.end - show.start, 1L)).coerceIn(0f, 1f)

/** Tenký ukazatel, jak daleko pořad je. */
@Composable
fun ProgressLine(fraction: Float, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(2.dp)
    Box(modifier.height(3.dp).clip(shape).background(Color(0x40FFFFFF))) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(VistioColors.Pink))
    }
}

@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.badge_on_air),
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        color = Color.White,
        modifier = modifier
            .background(VistioColors.Live, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Dlaždice kanálu s právě běžícím pořadem. Názvy píšeme textem, loga stanic nepoužíváme. */
@Composable
fun ChannelCard(
    channel: LiveChannel,
    show: OnAir?,
    now: Long,
    favorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FocusCard(onClick = onClick, onLongClick = onLongClick, modifier = modifier.height(132.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(providerColor(channel.provider), Color(0xFF12121F)))),
        ) {
            if (favorite) {
                Text("★", fontSize = 16.sp, color = Color(0xFFFFD166), modifier = Modifier.align(Alignment.TopEnd).padding(10.dp))
            }
            Text(
                channel.name,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp, end = 30.dp),
            )
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE608080F))))
                    .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    show?.title ?: stringResource(R.string.live_now),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (show != null) {
                    Text("${clockTime(show.start)} – ${clockTime(show.end)}", fontSize = 11.sp, color = Color(0xFFC9C9DD))
                    ProgressLine(progressOf(show, now), Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/** Barva dlaždice konkrétního kanálu, ať se dá poznat na první pohled. */
private fun tileColor(channel: LiveChannel): Color = when (channel.id) {
    "ct-1" -> Color(0xFFB3121F)
    "ct-2" -> Color(0xFFC96A08)
    "ct-24" -> Color(0xFF0B57C2)
    "ct-sport" -> Color(0xFF1C8A1C)
    else -> providerColor(channel.provider)
}

@Composable
fun ChannelTile(channel: LiveChannel, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    FocusCard(onClick = onClick, onLongClick = onLongClick, modifier = modifier.height(66.dp)) {
        Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tileColor(channel), Color(0xFF1A1030)))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                channel.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(6.dp),
            )
        }
    }
}
