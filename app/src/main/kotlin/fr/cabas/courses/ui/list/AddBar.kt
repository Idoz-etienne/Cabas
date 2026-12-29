package fr.cabas.courses.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import fr.cabas.courses.R
import fr.cabas.courses.ui.common.ButtonShape
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.theme.CabasTheme

/** US-04 : fixe en pied d'écran. Le clavier reste ouvert pour enchaîner les produits. */
@Composable
fun AddBar(onAdd: (name: String, quantity: String) -> Unit) {
    val colors = CabasTheme.colors
    val name = rememberTextFieldState()
    val quantity = rememberTextFieldState()
    var focused by remember { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }
    // La colonne suit la taille de texte du téléphone, sans écraser le nom.
    val quantityWidth = (88 * LocalDensity.current.fontScale.coerceIn(1f, 1.3f)).dp

    fun submit() {
        if (name.text.isNotBlank()) {
            onAdd(name.text.toString(), quantity.text.toString())
            name.clearText()
            quantity.clearText()
        }
        nameFocus.requestFocus()
    }

    Column {
        HorizontalDivider(color = colors.line)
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
                Modifier.weight(1f).padding(start = 14.dp).focusRequester(nameFocus),
                KeyboardCapitalization.Sentences,
            )
            VerticalDivider(Modifier.height(32.dp), color = colors.line)
            BarField(
                quantity,
                stringResource(R.string.quantity),
                16.sp,
                ::submit,
                Modifier.width(quantityWidth).padding(start = 10.dp, end = 6.dp),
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
