package cz.vistio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import cz.vistio.domain.LiveChannel
import cz.vistio.ui.R
import cz.vistio.ui.components.ChannelCard
import cz.vistio.ui.components.ChannelTile
import cz.vistio.ui.components.FocusCard
import cz.vistio.ui.components.LiveBadge
import cz.vistio.ui.components.ProgressLine
import cz.vistio.ui.components.clockTime
import cz.vistio.ui.components.progressOf
import cz.vistio.ui.components.providerColor
import cz.vistio.ui.theme.VistioColors

/** Domů pro telefon a tablet: velká karta, dlaždice kanálů a mřížka toho, co právě běží. */
@Composable
internal fun TouchHome(data: Channels, openGuide: () -> Unit) {
    val recent = data.byIds(data.history).take(10)
    val favorites = data.byIds(data.favorites)
    val quick = favorites.ifEmpty { data.byIds(listOf("ct-1", "ct-2", "nova-nova", "prima-prima", "ct-24", "ct-sport")) }
    val featured = recent.firstOrNull() ?: data.all.firstOrNull() ?: return

    val narrow = LocalConfiguration.current.screenWidthDp < 720

    // Počet sloupců se přizpůsobí šířce: telefon jeden až dva, tablet tři a víc.
    LazyVerticalGrid(
        columns = GridCells.Adaptive(220.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Na širokém displeji je logo už v postranním menu.
        if (narrow) item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_vistio_mark), contentDescription = null, tint = Color.Unspecified,
                    modifier = Modifier.size(30.dp))
                Text(stringResource(R.string.app_title), fontSize = 22.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(start = 8.dp))
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { TouchHero(featured, data, openGuide) }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Title(stringResource(if (favorites.isEmpty()) R.string.row_main else R.string.row_favorites))
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quick, key = { it.id }) { channel ->
                    ChannelTile(channel, onClick = { data.open(channel, quick) },
                        onLongClick = { data.toggleFavorite(channel) }, modifier = Modifier.width(112.dp))
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { Title(stringResource(R.string.row_now)) }
        items(data.all, key = { it.id }) { channel ->
            ChannelCard(
                channel = channel,
                show = data.current(channel.id),
                now = data.now,
                favorite = channel.id in data.favorites,
                onClick = { data.open(channel, data.all) },
                onLongClick = { data.toggleFavorite(channel) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Title(text: String) {
    Text(text, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun TouchHero(channel: LiveChannel, data: Channels, openGuide: () -> Unit) {
    val show = data.current(channel.id)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 210.dp)
            .background(
                Brush.linearGradient(listOf(providerColor(channel.provider), Color(0xFF2A1060), Color(0xFF120B22))),
                RoundedCornerShape(30.dp),
            )
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LiveBadge()
            Text(channel.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
        }
        Text(show?.title ?: channel.name, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (show != null) {
            Text("${clockTime(show.start)} – ${clockTime(show.end)}", fontSize = 13.sp, color = Color(0xFFD5D0EA))
            ProgressLine(progressOf(show, data.now), Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroAction(stringResource(R.string.hero_play), VistioColors.Accent) { data.open(channel, data.all) }
            HeroAction(stringResource(R.string.hero_info), Color(0x33FFFFFF), openGuide)
        }
    }
}

@Composable
private fun HeroAction(label: String, color: Color, onClick: () -> Unit) {
    FocusCard(onClick = onClick, containerColor = color) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 13.dp))
    }
}
