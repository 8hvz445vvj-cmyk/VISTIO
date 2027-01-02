package cz.vistio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.ProviderId
import cz.vistio.ui.LocalTouchUi
import cz.vistio.ui.R
import cz.vistio.ui.components.FocusCard
import cz.vistio.ui.components.LiveBadge
import cz.vistio.ui.components.Pivot
import cz.vistio.ui.components.ProgressLine
import cz.vistio.ui.components.clockTime
import cz.vistio.ui.components.progressOf
import cz.vistio.ui.components.providerColor
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

/** Domů: velký náhled vybraného kanálu a pod ním řady kanálů. */
@Composable
fun HomeScreen(data: Channels, autoFocus: Boolean, openGuide: () -> Unit) {
    val recent = data.byIds(data.history).take(10)
    val favorites = data.byIds(data.favorites)
    val main = data.byIds(listOf("ct-1", "ct-2", "nova-nova", "prima-prima", "ct-24", "ct-sport"))
    val shelves = buildList {
        add(
            if (favorites.isEmpty()) Shelf("main", stringResource(R.string.row_main), main, compact = true)
            else Shelf("favorites", stringResource(R.string.row_favorites), favorites, compact = true),
        )
        add(Shelf("now", stringResource(R.string.row_now), data.all))
        if (recent.isNotEmpty()) add(Shelf("recent", stringResource(R.string.row_recent), recent))
        ProviderId.entries.forEach { id ->
            add(Shelf(id.name, stringResource(providerLabel(id)), data.all.filter { it.provider == id }))
        }
    }
    var selected by rememberSaveable { mutableStateOf(recent.firstOrNull()?.id.orEmpty()) }
    val featured = data.all.firstOrNull { it.id == selected } ?: recent.firstOrNull() ?: data.all.firstOrNull() ?: return

    if (LocalTouchUi.current) {
        ChannelShelves(shelves, data, autoFocus) { Hero(featured, data, openGuide) }
    } else {
        Column(Modifier.fillMaxSize().padding(top = VistioDimens.ScreenVertical)) {
            Hero(featured, data, openGuide)
            // Vybraná řada zůstává nahoře pod náhledem, obsah se posouvá pod ní.
            Pivot(start = 40.dp) {
                ChannelShelves(shelves, data, autoFocus, onFocused = { selected = it.id }) {}
            }
        }
    }
}

@Composable
private fun Hero(channel: LiveChannel, data: Channels, openGuide: () -> Unit) {
    val show = data.current(channel.id)
    val next = data.next(channel.id)
    val tint = providerColor(channel.provider)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(222.dp)
            // Pozadí je jen kreslený přechod, žádné obrázky: Stick nic nestahuje ani nedekóduje.
            .drawBehind {
                // Přechod končí uvnitř náhledu, aby na okrajích nevznikla ostrá hrana.
                val glow = Offset(size.width * 0.64f, size.height / 2)
                scale(scaleX = 2.4f, scaleY = 1f, pivot = glow) {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(tint.copy(alpha = 0.75f), Color.Transparent),
                            center = glow,
                            radius = size.height / 2,
                        ),
                        radius = size.height / 2,
                        center = glow,
                    )
                }
                drawCircle(
                    Color(0x558B3DFF),
                    radius = size.height * 0.9f,
                    center = Offset(size.width * 0.9f, size.height * 0.9f),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            .padding(horizontal = VistioDimens.ScreenHorizontal),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LiveBadge()
            Text(
                channel.name + "  ·  " + stringResource(providerLabel(channel.provider)),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = VistioColors.TextMuted,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
        Text(
            show?.title ?: channel.name,
            fontSize = 34.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp).widthIn(max = 620.dp),
        )
        if (show != null) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${clockTime(show.start)} – ${clockTime(show.end)}", fontSize = 14.sp)
                ProgressLine(progressOf(show, data.now), Modifier.padding(start = 14.dp).width(220.dp))
            }
        }
        Text(
            next?.let { stringResource(R.string.hero_next, clockTime(it.start), it.title) }
                ?: stringResource(R.string.hero_text),
            fontSize = 13.sp,
            color = VistioColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HeroButton(stringResource(R.string.hero_play), VistioColors.Accent) { data.open(channel, data.all) }
            HeroButton(stringResource(R.string.hero_info), Color(0x33FFFFFF), openGuide)
        }
    }
}

@Composable
private fun HeroButton(label: String, color: Color, onClick: () -> Unit) {
    FocusCard(onClick = onClick, containerColor = color) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp))
    }
}
