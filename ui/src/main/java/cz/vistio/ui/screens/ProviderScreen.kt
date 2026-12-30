package cz.vistio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.ProviderInfo
import cz.vistio.ui.R
import cz.vistio.ui.components.ScreenHeader
import cz.vistio.ui.components.rememberFocusMemory
import cz.vistio.ui.theme.VistioDimens

@Composable
fun ProviderScreen(
    provider: ProviderInfo,
    channels: List<LiveChannel>,
    autoFocus: Boolean,
    onChannel: (LiveChannel) -> Unit,
) {
    val focus = rememberFocusMemory(defaultKey = channels.firstOrNull()?.id.orEmpty(), autoFocus = autoFocus)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = VistioDimens.ScreenHorizontal, vertical = VistioDimens.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(provider.displayName, stringResource(R.string.provider_description))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(VistioDimens.Gap),
            verticalArrangement = Arrangement.spacedBy(VistioDimens.Gap),
        ) {
            items(channels, key = { it.id }) { channel ->
                Tile(
                    title = channel.name,
                    subtitle = stringResource(R.string.live_subtitle),
                    focus = focus,
                    focusKey = channel.id,
                    onClick = { onChannel(channel) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
