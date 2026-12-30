package cz.vistio.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import cz.vistio.ui.theme.VistioColors

@Composable
fun Chip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean = false) {
    FocusCard(
        onClick = onClick,
        modifier = modifier,
        containerColor = if (selected) Color(0xFF12665E) else VistioColors.Card,
    ) {
        Text(label, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
    }
}
