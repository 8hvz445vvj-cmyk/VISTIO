package cz.vistio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.domain.LiveChannel
import cz.vistio.domain.Programme
import cz.vistio.domain.onAirIndex
import cz.vistio.ui.R
import cz.vistio.ui.components.Chip
import cz.vistio.ui.components.FocusCard
import cz.vistio.ui.components.FocusMemory
import cz.vistio.ui.components.Keyboard
import cz.vistio.ui.components.ScreenHeader
import cz.vistio.ui.components.rememberFocusMemory
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class GuideActions(
    val user: String,
    val saveUser: (String) -> Unit,
    /** Vrátí program, nebo null, když se ho nepodařilo stáhnout. */
    val load: suspend (LiveChannel, LocalDate) -> List<Programme>?,
    val openWebGuide: (LiveChannel) -> Unit,
)

private val clock = DateTimeFormatter.ofPattern("H:mm")

@Composable
fun GuideScreen(data: Channels, guide: GuideActions, autoFocus: Boolean) {
    val withGuide = data.all.filter { it.guideCode != null }
    var selectedId by rememberSaveable { mutableStateOf(withGuide.firstOrNull()?.id.orEmpty()) }
    var dayOffset by rememberSaveable { mutableStateOf(0) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val focus = rememberFocusMemory(defaultKey = "channel:$selectedId", autoFocus = autoFocus)
    val channel = withGuide.firstOrNull { it.id == selectedId } ?: return

    val needsUser = !channel.guideCode.orEmpty().startsWith("nova:")
    if (editing || (needsUser && guide.user.isEmpty())) {
        GuideSetup(guide, data, focus, onSelect = {
            selectedId = it
            editing = false
        }) {
            editing = false
        }
        return
    }

    val date = LocalDate.now().plusDays(dayOffset.toLong())
    // Prázdný pár = načítá se.
    val result by produceState<Pair<Boolean, List<Programme>?>>(false to null, selectedId, date, guide.user) {
        value = false to null
        value = true to guide.load(channel, date)
    }

    Column(Modifier.fillMaxSize().padding(vertical = VistioDimens.ScreenVertical)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(withGuide, key = { it.id }) {
                Chip(it.name, onClick = { selectedId = it.id }, selected = it.id == selectedId,
                    modifier = focus.modifier("channel:${it.id}"))
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Chip(stringResource(R.string.guide_today), onClick = { dayOffset = 0 }, selected = dayOffset == 0,
                    modifier = focus.modifier("today"))
            }
            item {
                Chip(stringResource(R.string.guide_tomorrow), onClick = { dayOffset = 1 }, selected = dayOffset == 1,
                    modifier = focus.modifier("tomorrow"))
            }
            item { WebGuideChips(guide, data, focus) }
            item {
                Chip(stringResource(R.string.guide_change_user), onClick = { editing = true }, modifier = focus.modifier("user"))
            }
        }
        val (done, programmes) = result
        when {
            !done -> Message(stringResource(R.string.guide_loading))
            programmes == null -> Message(stringResource(if (needsUser) R.string.guide_error else R.string.guide_error_nova))
            programmes.isEmpty() -> Message(stringResource(R.string.guide_only_today))
            else -> ProgrammeList(programmes, channel, data, focus)
        }
    }
}

@Composable
private fun ProgrammeList(programmes: List<Programme>, channel: LiveChannel, data: Channels, focus: FocusMemory) {
    val live = onAirIndex(programmes, LocalDateTime.now())
    val state = rememberLazyListState()
    LaunchedEffect(programmes) { state.scrollToItem(maxOf(live, 0)) }
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(programmes) { index, show ->
            val onAir = index == live && show.start.toLocalDate() >= LocalDate.now().minusDays(1)
            FocusCard(
                onClick = { data.open(channel, data.all) },
                modifier = Modifier.fillMaxWidth().then(focus.modifier("show:$index")),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        show.start.format(clock),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (onAir) VistioColors.Accent else VistioColors.TextMuted,
                        modifier = Modifier.width(52.dp),
                    )
                    Column {
                        Text(
                            if (onAir) stringResource(R.string.guide_on_air, show.title) else show.title,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (show.detail.isNotEmpty()) {
                            Text(show.detail, fontSize = 12.sp, color = VistioColors.TextMuted,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/** Programy stanic, pro které nemáme povolený zdroj dat: otevře se jejich web. */
@Composable
private fun WebGuideChips(guide: GuideActions, data: Channels, focus: FocusMemory) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("nova-nova" to R.string.guide_web_nova, "prima-prima" to R.string.guide_web_prima).forEach { (id, label) ->
            data.all.firstOrNull { it.id == id }?.let { channel ->
                Chip(stringResource(label), onClick = { guide.openWebGuide(channel) }, modifier = focus.modifier("web:$id"))
            }
        }
    }
}

@Composable
private fun GuideSetup(
    guide: GuideActions,
    data: Channels,
    focus: FocusMemory,
    onSelect: (String) -> Unit,
    onDone: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(guide.user) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = VistioDimens.ScreenHorizontal, vertical = VistioDimens.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(stringResource(R.string.menu_guide), stringResource(R.string.guide_setup)) }
        item { WebGuideChips(guide, data, focus) }
        data.all.firstOrNull { it.id == "nova-nova" }?.let { nova ->
            item {
                Chip(stringResource(R.string.guide_show_nova), onClick = { onSelect(nova.id) },
                    modifier = focus.modifier("nova-guide"))
            }
        }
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

@Composable
private fun Message(text: String) {
    Text(text, color = VistioColors.TextMuted, modifier = Modifier.padding(horizontal = VistioDimens.ScreenHorizontal, vertical = 16.dp))
}
