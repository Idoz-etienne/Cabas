package fr.cabas.courses.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.cabas.core.Category
import fr.cabas.courses.R
import fr.cabas.courses.ui.theme.CabasTheme

/** US-11 : liste déroulante dans la page, dans l'ordre des catégories, avec « Aucune » en tête. */
@Composable
fun CategoryPicker(
    label: String,
    categories: List<Category>,
    current: Category?,
    onPick: (Category?) -> Unit,
    modifier: Modifier = Modifier,
    startOpen: Boolean = false,
) {
    val colors = CabasTheme.colors
    val focus = LocalFocusManager.current
    var open by rememberSaveable { mutableStateOf(startOpen) }
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(300))
    val whole = remember { BringIntoViewRequester() }
    val state = stringResource(if (open) R.string.unfolded else R.string.folded)
    LaunchedEffect(open) { if (open) whole.bringIntoView() }
    Column(modifier.bringIntoViewRequester(whole), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 14.sp, color = colors.secondary)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(FieldShape)
                .background(colors.card)
                .border(1.dp, if (open) colors.text else colors.line, FieldShape)
                .clickable(role = Role.DropdownList) {
                    focus.clearFocus()
                    open = !open
                }
                .semantics {
                    contentDescription = label
                    stateDescription = state
                }
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (current != null) CategoryIcon(current)
            Text(current?.name ?: stringResource(R.string.category_none), Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_unfold), null, Modifier.rotate(turn), tint = colors.text)
        }
        if (open) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .shadow(8.dp, FieldShape)
                    .background(colors.card, FieldShape)
                    .border(1.dp, colors.line, FieldShape)
                    .clip(FieldShape)
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
            ) {
                (listOf(null) + categories).forEachIndexed { index, category ->
                    if (index > 0) HorizontalDivider(color = colors.chip)
                    Choice(category, category?.id == current?.id) {
                        open = false
                        if (category?.id != current?.id) onPick(category)
                    }
                }
            }
        }
    }
}

@Composable
private fun Choice(category: Category?, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) CabasTheme.colors.chip else CabasTheme.colors.card)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (category != null) CategoryIcon(category) else Spacer(Modifier.size(32.dp))
        Text(
            category?.name ?: stringResource(R.string.category_none),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
