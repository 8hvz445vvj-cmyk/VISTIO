package cz.vistio.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import cz.vistio.ui.R
import cz.vistio.ui.Section
import cz.vistio.ui.theme.VistioColors
import cz.vistio.ui.theme.VistioDimens

private data class MenuEntry(val section: Section, @StringRes val label: Int, @DrawableRes val icon: Int)

private val entries = listOf(
    MenuEntry(Section.HOME, R.string.menu_home, R.drawable.ic_home),
    MenuEntry(Section.SEARCH, R.string.menu_search, R.drawable.ic_search),
    MenuEntry(Section.GUIDE, R.string.menu_guide, R.drawable.ic_guide),
    MenuEntry(Section.SHOWS, R.string.menu_shows, R.drawable.ic_shows),
    MenuEntry(Section.CATEGORIES, R.string.menu_categories, R.drawable.ic_categories),
    MenuEntry(Section.FAVORITES, R.string.menu_favorites, R.drawable.ic_star),
    MenuEntry(Section.HISTORY, R.string.menu_history, R.drawable.ic_history),
    MenuEntry(Section.SETTINGS, R.string.menu_settings, R.drawable.ic_settings),
)

/** Levé menu: stále otevřené s popisky. */
@Composable
fun SideMenu(
    selected: Section,
    selectedRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onSelect: (Section) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(196.dp)
            .fillMaxHeight()
            .background(Brush.verticalGradient(listOf(Color(0xFF120B22), Color(0xFF08060F), Color(0xFF1B0B38))))
            .onFocusChanged { onFocusChange(it.hasFocus) }
            .focusRestorer(selectedRequester)
            .focusGroup()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = VistioDimens.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_vistio_mark),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.padding(start = 4.dp).size(34.dp),
            )
            Text(stringResource(R.string.app_title), fontSize = 22.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.height(8.dp))
        entries.forEach { entry ->
            val isSelected = entry.section == selected
            FocusCard(
                onClick = { onSelect(entry.section) },
                containerColor = if (isSelected) VistioColors.AccentSoft else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isSelected) Modifier.focusRequester(selectedRequester) else Modifier),
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(entry.icon),
                        contentDescription = null,
                        tint = if (isSelected) Color.White else VistioColors.TextMuted,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(entry.label), fontSize = 14.sp, maxLines = 1, softWrap = false,
                        color = if (isSelected) Color.White else VistioColors.TextMuted)
                }
            }
        }
    }
}

/** Spodní lišta pro telefon: čtyři hlavní místa a pod „Více“ zbytek. */
@Composable
fun BottomBar(selected: Section, onSelect: (Section) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val main = listOf(Section.HOME, Section.GUIDE, Section.SEARCH, Section.FAVORITES)
    val more = entries.filter { it.section !in main }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .background(VistioColors.Card, RoundedCornerShape(28.dp))
            .padding(6.dp),
    ) {
        if (open) {
            more.forEach { entry ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (entry.section == selected) VistioColors.AccentSoft else Color.Transparent)
                        .clickable {
                            open = false
                            onSelect(entry.section)
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(entry.icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(stringResource(entry.label), fontSize = 15.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            main.forEach { section ->
                val entry = entries.first { it.section == section }
                BarItem(entry.icon, entry.label, !open && section == selected, Modifier.weight(1f)) {
                    open = false
                    onSelect(section)
                }
            }
            BarItem(R.drawable.ic_categories, R.string.menu_more, open || selected !in main, Modifier.weight(1f)) {
                open = !open
            }
        }
    }
}

@Composable
private fun BarItem(@DrawableRes icon: Int, @StringRes label: Int, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = if (active) Color.White else VistioColors.TextMuted,
            modifier = Modifier
                .background(if (active) VistioColors.Accent else Color.Transparent, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .size(20.dp),
        )
        Text(stringResource(label), fontSize = 11.sp, maxLines = 1, softWrap = false,
            color = if (active) Color.White else VistioColors.TextMuted)
    }
}
