package cz.vistio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.ProviderId
import cz.vistio.ui.R
import cz.vistio.ui.components.providerColor
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

@Composable
fun HomeScreen(data: Channels, autoFocus: Boolean) {
    val recent = data.byIds(data.history)
    val favorites = data.byIds(data.favorites)
    val shelves = buildList {
        if (recent.isNotEmpty()) add(Shelf("recent", stringResource(R.string.row_recent), recent))
        if (favorites.isNotEmpty()) add(Shelf("favorites", stringResource(R.string.menu_favorites), favorites))
        ProviderId.entries.asReversed().forEach { id ->
            add(Shelf(id.name, stringResource(providerLabel(id)), data.all.filter { it.provider == id }))
        }
    }
    val featured = recent.firstOrNull() ?: data.all.firstOrNull()

    ChannelShelves(shelves, data, autoFocus) {
        if (featured != null) {
            Column(
                modifier = Modifier
                    .padding(horizontal = VistioDimens.ScreenHorizontal)
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(providerColor(featured.provider), VistioColors.Card)),
                        RoundedCornerShape(VistioDimens.CardCorner),
                    )
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.hero_label), fontSize = 13.sp, color = VistioColors.Text)
                Text(featured.name, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = VistioColors.Text)
                Text(
                    data.nowPlaying[featured.id] ?: stringResource(R.string.hero_text),
                    fontSize = 14.sp,
                    color = VistioColors.Text,
                    maxLines = 1,
                )
            }
        }
    }
}
