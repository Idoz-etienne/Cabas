package fr.cabas.courses.ui.category

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.cabas.courses.R
import fr.cabas.courses.ui.common.CategoryDrawings
import fr.cabas.courses.ui.common.CategoryIcon
import fr.cabas.courses.ui.common.FieldShape
import fr.cabas.courses.ui.common.card
import fr.cabas.courses.ui.theme.CabasTheme
import fr.cabas.courses.ui.theme.PastelNames

private const val COLUMNS = 6

/** US-14 : l'icône et la couleur d'une catégorie. [folded] : le choix se déplie en touchant « Changer ». */
@Composable
fun LookPicker(icon: String, color: String, folded: Boolean, onPick: (icon: String, color: String) -> Unit) {
    val colors = CabasTheme.colors
    var open by rememberSaveable { mutableStateOf(!folded) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.look), fontSize = 14.sp, color = colors.secondary)
        if (folded) Current(icon, color, open) { open = !open }
        if (open) {
            Column(Modifier.card().padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Grid(CategoryDrawings.keys.toList(), icon, { CategoryDrawings.getValue(it).label }, { onPick(it, color) }) {
                    CategoryIcon(it, color, size = 40.dp)
                }
                HorizontalDivider(color = colors.line)
                Grid(PastelNames, color, ::colorLabel, { onPick(icon, it) }) { CategoryIcon(null, it, size = 28.dp) }
            }
        }
    }
}

@Composable
private fun Current(icon: String, color: String, open: Boolean, onFlip: () -> Unit) {
    val colors = CabasTheme.colors
    val focus = LocalFocusManager.current
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(300))
    val label = stringResource(R.string.look)
    val state = stringResource(if (open) R.string.unfolded else R.string.folded)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(FieldShape)
            .background(colors.card)
            .border(1.dp, colors.line, FieldShape)
            .clickable(role = Role.Button) {
                focus.clearFocus()
                onFlip()
            }
            .semantics {
                contentDescription = label
                stateDescription = state
            }
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CategoryIcon(icon, color, size = 40.dp)
        Text(stringResource(R.string.look_change), Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_unfold), null, Modifier.rotate(turn), tint = colors.text)
    }
}

@Composable
private fun Grid(
    values: List<String>,
    selected: String,
    label: (String) -> Int,
    onPick: (String) -> Unit,
    picture: @Composable (String) -> Unit,
) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(GAP)) {
        values.chunked(COLUMNS).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                line.forEach { value ->
                    val name = stringResource(label(value))
                    val chosen = value == selected
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(FieldShape)
                            .border(2.dp, if (chosen) CabasTheme.colors.text else Color.Transparent, FieldShape)
                            .selectable(chosen, role = Role.RadioButton) { if (!chosen) onPick(value) }
                            .semantics { contentDescription = name }
                            .heightIn(min = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) { picture(value) }
                }
                repeat(COLUMNS - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private val GAP: Dp = 4.dp

@StringRes
private fun colorLabel(name: String): Int = when (name) {
    "bleu" -> R.string.color_bleu
    "peche" -> R.string.color_peche
    "jaune" -> R.string.color_jaune
    "rose" -> R.string.color_rose
    "aqua" -> R.string.color_aqua
    "sable" -> R.string.color_sable
    "mauve" -> R.string.color_mauve
    "vert" -> R.string.color_vert
    else -> R.string.color_lavande
}
