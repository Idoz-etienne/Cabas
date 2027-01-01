package fr.cabas.courses.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.cabas.core.Category
import fr.cabas.core.KnownProduct
import fr.cabas.core.ListItem
import fr.cabas.courses.R
import fr.cabas.courses.ui.common.ButtonShape
import fr.cabas.courses.ui.common.CategoryIcon
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.theme.CabasTheme

/** Saisie en cours, partagée entre la barre d'ajout et les suggestions affichées au-dessus. */
@Stable
class AddBarState(val name: TextFieldState, val quantity: TextFieldState) {
    internal val nameFocus = FocusRequester()
    internal val quantityFocus = FocusRequester()
    internal var typingName by mutableStateOf(false)
    private var picked by mutableStateOf<String?>(null)

    /** Ce qu'il faut compléter. Vide si le nom vient d'une suggestion ou si l'on saisit la quantité. */
    val search: String get() = name.text.toString().takeIf { typingName && it != picked }.orEmpty()

    /** US-13 : remplit le nom sans ajouter le produit, pour laisser saisir la quantité. */
    fun pick(product: KnownProduct) {
        picked = product.name
        name.setTextAndPlaceCursorAtEnd(product.name)
        quantityFocus.requestFocus()
    }

    internal fun clear() {
        picked = null
        name.clearText()
        quantity.clearText()
    }
}

@Composable
fun rememberAddBarState(): AddBarState {
    val name = rememberTextFieldState()
    val quantity = rememberTextFieldState()
    return remember { AddBarState(name, quantity) }
}

/** US-04 : fixe en pied d'écran. Le clavier reste ouvert pour enchaîner les produits. */
@Composable
fun AddBar(state: AddBarState, onAdd: (name: String, quantity: String) -> Unit) {
    val colors = CabasTheme.colors
    val name = state.name
    val quantity = state.quantity
    var focused by remember { mutableStateOf(false) }
    // La colonne suit la taille de texte du téléphone, sans écraser le nom.
    val quantityWidth = (88 * LocalDensity.current.fontScale.coerceIn(1f, 1.3f)).dp

    fun submit() {
        if (name.text.isNotBlank()) {
            onAdd(name.text.toString(), quantity.text.toString())
            state.clear()
        }
        state.nameFocus.requestFocus()
    }

    Column {
        if (colors.decor == null) HorizontalDivider(color = colors.line)
        Row(
            Modifier
                .padding(horizontal = ScreenMargin, vertical = 12.dp)
                .background(colors.card, ButtonShape)
                .border(if (focused) 2.dp else 1.dp, if (focused) colors.text else colors.line, ButtonShape)
                .onFocusChanged { focused = it.hasFocus }
                .heightIn(min = 56.dp)
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarField(
                name,
                stringResource(R.string.add_product),
                18.sp,
                ::submit,
                Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
                    .focusRequester(state.nameFocus)
                    .onFocusChanged { state.typingName = it.isFocused },
                KeyboardCapitalization.Sentences,
            )
            VerticalDivider(Modifier.height(32.dp), color = colors.line)
            BarField(
                quantity,
                stringResource(R.string.quantity),
                16.sp,
                ::submit,
                Modifier.width(quantityWidth).padding(start = 10.dp, end = 6.dp).focusRequester(state.quantityFocus),
                KeyboardCapitalization.None,
            )
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.button)
                    .clickable(role = Role.Button, onClick = ::submit),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.add), tint = colors.onButton)
            }
        }
    }
}

/** Une suggestion et ce que la liste ouverte en contient déjà. */
class SuggestionRow(val product: KnownProduct, val category: Category?, val inList: ListItem?)

/** US-13 : posées juste au-dessus de la barre d'ajout, par-dessus la liste. */
@Composable
fun SuggestionPanel(rows: List<SuggestionRow>, onPick: (KnownProduct) -> Unit, modifier: Modifier = Modifier) {
    if (rows.isEmpty()) return
    val colors = CabasTheme.colors
    Column(
        modifier
            .padding(horizontal = ScreenMargin, vertical = 4.dp)
            .fillMaxWidth()
            .shadow(8.dp, ButtonShape)
            .background(colors.card, ButtonShape)
            .border(1.dp, colors.line, ButtonShape)
            .clip(ButtonShape)
            .verticalScroll(rememberScrollState()),
    ) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = colors.chip)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onPick(row.product) }
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (row.category != null) CategoryIcon(row.category) else Spacer(Modifier.size(32.dp))
                Text(row.product.name, Modifier.weight(1f), fontSize = 18.sp, lineHeight = 24.sp)
                if (row.inList != null) {
                    Text(
                        stringResource(if (row.inList.checked) R.string.suggestion_taken else R.string.suggestion_in_list),
                        color = colors.secondary,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun BarField(
    state: TextFieldState,
    label: String,
    size: TextUnit,
    onDone: () -> Unit,
    modifier: Modifier,
    capitalization: KeyboardCapitalization,
) {
    val colors = CabasTheme.colors
    BasicTextField(
        state,
        modifier.semantics { contentDescription = label },
        textStyle = TextStyle(color = colors.text, fontSize = size),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(capitalization = capitalization, imeAction = ImeAction.Done),
        onKeyboardAction = { onDone() },
        cursorBrush = SolidColor(colors.text),
        decorator = { field ->
            Box(Modifier.heightIn(min = 54.dp), contentAlignment = Alignment.CenterStart) {
                if (state.text.isEmpty()) {
                    Text(
                        label,
                        color = colors.secondary,
                        fontSize = size,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                field()
            }
        },
    )
}
