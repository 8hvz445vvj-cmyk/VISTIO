package cz.vistio.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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

/** Spodní lišta pro telefon. */
@Composable
fun BottomBar(selected: Section, onSelect: (Section) -> Unit) {
    Row(Modifier.fillMaxWidth().background(VistioColors.Card).padding(vertical = 4.dp)) {
        entries.forEach { entry ->
            val color = if (entry.section == selected) VistioColors.Accent else VistioColors.TextMuted
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(entry.section) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    painter = painterResource(entry.icon),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(22.dp),
                )
                Text(stringResource(entry.label), fontSize = 9.sp, color = color, maxLines = 1, softWrap = false)
            }
        }
    }
}
