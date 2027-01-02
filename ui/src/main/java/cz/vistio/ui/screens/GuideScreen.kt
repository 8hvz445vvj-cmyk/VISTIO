package cz.vistio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.ui.LocalTouchUi
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.OnAir
import cz.vistio.domain.Programme
import cz.vistio.domain.ProviderId
import cz.vistio.ui.R
import cz.vistio.ui.components.Chip
import cz.vistio.ui.components.FocusCard
import cz.vistio.ui.components.FocusMemory
import cz.vistio.ui.components.Keyboard
import cz.vistio.ui.components.Pivot
import cz.vistio.ui.components.ProgressLine
import cz.vistio.ui.components.ScreenHeader
import cz.vistio.ui.components.clockTime
import cz.vistio.ui.components.progressOf
import cz.vistio.ui.components.providerColor
import cz.vistio.ui.components.rememberFocusMemory
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens
import java.time.LocalDate
import java.time.ZoneId

data class GuideActions(
    val user: String,
    val saveUser: (String) -> Unit,
    /** Vrátí program, nebo null, když se ho nepodařilo stáhnout. */
    val load: suspend (LiveChannel, LocalDate) -> List<Programme>?,
    val openWebGuide: (LiveChannel) -> Unit,
)

/** Program všech kanálů pod sebou: vlevo kanál, vpravo co běží a co bude. */
@Composable
fun GuideScreen(data: Channels, guide: GuideActions, autoFocus: Boolean) {
    var tomorrow by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val focus = rememberFocusMemory(defaultKey = "today", autoFocus = autoFocus)

    if (editing) {
        GuideSetup(guide, focus) { editing = false }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = VistioDimens.ScreenVertical, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(key = "header") {
            Column(
                Modifier.padding(horizontal = VistioDimens.ScreenHorizontal),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.menu_guide), fontSize = 34.sp, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Chip(stringResource(R.string.guide_today), onClick = { tomorrow = false }, selected = !tomorrow,
                        modifier = focus.modifier("today"))
                    Chip(stringResource(R.string.guide_tomorrow), onClick = { tomorrow = true }, selected = tomorrow,
                        modifier = focus.modifier("tomorrow"))
                    Chip(stringResource(R.string.guide_change_user), onClick = { editing = true },
                        modifier = focus.modifier("user"))
                }
            }
        }
        items(data.all, key = { it.id }) { channel ->
            GuideRow(channel, data, guide, tomorrow, focus) { editing = true }
        }
    }
}

@Composable
private fun GuideRow(
    channel: LiveChannel,
    data: Channels,
    guide: GuideActions,
    tomorrow: Boolean,
    focus: FocusMemory,
    onNeedName: () -> Unit,
) {
    val ct = channel.provider == ProviderId.CT
    // Zítřejší program zveřejňuje jen ČT; dnešní už aplikace má.
    val later by produceState(emptyList<OnAir>(), channel.id, tomorrow, guide.user) {
        value = emptyList()
        if (tomorrow && ct && guide.user.isNotEmpty()) {
            value = guide.load(channel, LocalDate.now().plusDays(1)).orEmpty().toOnAir()
        }
    }
    val shows = if (tomorrow) later else data.shows[channel.id].orEmpty().filter { it.end > data.now }

    Row(Modifier.fillMaxWidth().padding(start = VistioDimens.ScreenHorizontal), verticalAlignment = Alignment.CenterVertically) {
        FocusCard(
            onClick = { data.open(channel, data.all) },
            modifier = Modifier.width(if (LocalTouchUi.current) 92.dp else 132.dp).height(84.dp).then(focus.modifier("tile:${channel.id}")),
        ) {
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.linearGradient(listOf(providerColor(channel.provider), Color(0xFF15152A)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(channel.name, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(8.dp))
            }
        }
        Pivot(start = 10.dp) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (shows.isEmpty()) {
                    item {
                        val needsName = ct && tomorrow && guide.user.isEmpty()
                        val web = !ct
                        FocusCard(
                            onClick = {
                                when {
                                    needsName -> onNeedName()
                                    web -> guide.openWebGuide(channel)
                                    else -> data.open(channel, data.all)
                                }
                            },
                            modifier = Modifier.width(320.dp).height(84.dp).then(focus.modifier("none:${channel.id}")),
                        ) {
                            Text(
                                stringResource(
                                    when {
                                        needsName -> R.string.guide_need_name
                                        web -> R.string.guide_web
                                        else -> R.string.guide_none
                                    },
                                ),
                                fontSize = 14.sp,
                                color = VistioColors.TextMuted,
                                modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp),
                            )
                        }
                    }
                } else {
                    itemsIndexed(shows) { index, show ->
                        ShowCard(show, data, Modifier.then(focus.modifier("show:${channel.id}:$index"))) {
                            data.open(channel, data.all)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShowCard(show: OnAir, data: Channels, modifier: Modifier, onClick: () -> Unit) {
    val onAir = data.now >= show.start && data.now < show.end
    FocusCard(
        onClick = onClick,
        containerColor = if (onAir) VistioColors.AccentSoft else VistioColors.Card,
        modifier = modifier.width(if (onAir) 280.dp else 210.dp).height(84.dp),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                if (onAir) stringResource(R.string.guide_now, clockTime(show.start), clockTime(show.end)) else clockTime(show.start),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (onAir) Color.White else VistioColors.Accent,
            )
            Text(show.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = if (onAir) 1 else 2,
                overflow = TextOverflow.Ellipsis)
            if (onAir) ProgressLine(progressOf(show, data.now), Modifier.fillMaxWidth())
        }
    }
}

private fun List<Programme>.toOnAir(): List<OnAir> = mapIndexed { i, show ->
    fun millis(p: Programme) = p.start.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val start = millis(show)
    OnAir(show.title, start, getOrNull(i + 1)?.let { millis(it) } ?: (start + 7_200_000L))
}

@Composable
private fun GuideSetup(guide: GuideActions, focus: FocusMemory, onDone: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(guide.user) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = VistioDimens.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(stringResource(R.string.menu_guide), stringResource(R.string.guide_setup)) }
        item { Text(stringResource(R.string.guide_user, name), fontSize = 18.sp) }
        item { Keyboard(name, { name = it.trim() }, focus, Modifier.width(420.dp)) }
        item {
            Chip(
                stringResource(R.string.guide_save),
                onClick = {
                    guide.saveUser(name)
                    onDone()
                },
                modifier = focus.modifier("save"),
            )
        }
    }
}
