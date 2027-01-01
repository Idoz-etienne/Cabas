package fr.cabas.courses.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import fr.cabas.core.Names
import fr.cabas.courses.R
import fr.cabas.courses.ui.theme.CabasTheme

val ButtonShape = RoundedCornerShape(14.dp)
val CardShape = RoundedCornerShape(16.dp)
val FieldShape = RoundedCornerShape(12.dp)
val ScreenMargin = 20.dp

/** Cadre commun : fond, bords du téléphone, clavier et barre de message au-dessus du pied d'écran. */
@Composable
fun Screen(
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
    aboveFooter: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(CabasTheme.colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        Box(Modifier.weight(1f).counterEdge()) {
            Column(Modifier.fillMaxSize(), content = content)
            MessageBar(Modifier.align(Alignment.BottomCenter))
            aboveFooter()
        }
        Column(Modifier.counter().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) {
            footer()
        }
    }
}

/** Texte agrandi dans les réglages du téléphone : ce qui tenait côte à côte passe l'un sous l'autre. */
@Composable
fun isBigText(): Boolean = LocalDensity.current.fontScale > 1.2f

/** En-tête identique partout sauf à l'accueil : retour, puis titre et action. */
@Composable
fun Header(title: String, onBack: () -> Unit, action: String? = null, onAction: () -> Unit = {}) {
    val colors = CabasTheme.colors
    // Une action longue couperait le titre en plein mot.
    val actionBelow = isBigText() && action.orEmpty().length > 12
    val backColor = if (colors.decor == null) colors.secondary else colors.text
    Column(
        Modifier
            .fillMaxWidth()
            .band()
            .padding(horizontal = ScreenMargin)
            .padding(top = 8.dp, bottom = 8.dp)
            .semantics { paneTitle = title },
    ) {
        Row(
            Modifier
                .clip(FieldShape)
                .clickable(role = Role.Button, onClick = onBack)
                .heightIn(min = 48.dp)
                .padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(painterResource(R.drawable.ic_back), null, tint = backColor)
            Text(stringResource(R.string.back), color = backColor)
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                title,
                Modifier.weight(1f).semantics { heading() },
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (action != null && !actionBelow) TextLink(action, onAction, inset = 0)
        }
        if (action != null && actionBelow) TextLink(action, onAction, inset = 0)
    }
}

/** [dimmed] : voir [BigButton]. */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = CabasTheme.colors.text,
    weight: FontWeight = FontWeight.Medium,
    decoration: TextDecoration? = null,
    inset: Int = 12,
    dimmed: Boolean = false,
) {
    Box(
        modifier
            .alpha(if (dimmed) 0.6f else 1f)
            .clip(FieldShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = inset.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = color, fontWeight = weight, textDecoration = decoration)
    }
}

/** [dimmed] : le bouton paraît indisponible, mais le toucher explique pourquoi. */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = CabasTheme.colors.button,
    color: Color = CabasTheme.colors.onButton,
    dimmed: Boolean = false,
    border: Color = Color.Transparent,
    icon: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .alpha(if (dimmed) 0.45f else 1f)
            .clip(ButtonShape)
            .background(background)
            .border(1.dp, border, ButtonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        icon?.invoke()
        Text(text, color = color, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
fun Modifier.card(): Modifier = shadow(1.dp, CardShape).background(CabasTheme.colors.card, CardShape)

@Composable
fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    onDone: () -> Unit = {},
) {
    val colors = CabasTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 14.sp, color = colors.secondary)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
            textStyle = TextStyle(color = colors.text, fontSize = 16.sp),
            placeholder = { Text(placeholder, color = colors.secondary) },
            singleLine = true,
            shape = FieldShape,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            colors = fieldColors(),
        )
    }
}

@Composable
fun fieldColors(): TextFieldColors {
    val colors = CabasTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        focusedBorderColor = colors.text,
        unfocusedBorderColor = colors.line,
        cursorColor = colors.text,
    )
}

/** Contenu d'une page de formulaire. */
@Composable
fun ColumnScope.FormColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(PaddingValues(start = ScreenMargin, end = ScreenMargin, top = 8.dp + bandGap(), bottom = 72.dp)),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        content = content,
    )
}

/** [danger] : rien ne se perd quand il est faux, le bouton n'est pas rouge. */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    cancel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    danger: Boolean = true,
) {
    val colors = CabasTheme.colors
    // Le clavier ne doit pas rester ouvert derrière la question.
    val focus = LocalFocusManager.current
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .background(colors.card, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            Text(
                title,
                Modifier.semantics { heading() },
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(body, Modifier.padding(top = 10.dp, bottom = 20.dp), color = colors.secondary)
            BigButton(
                confirm,
                onClick = {
                    focus.clearFocus()
                    onConfirm()
                },
                background = if (danger) colors.danger else colors.button,
                color = if (danger) colors.onDanger else colors.onButton,
            )
            BigButton(
                cancel,
                onClick = onCancel,
                modifier = Modifier.padding(top = 10.dp),
                background = colors.chip,
                color = colors.text,
            )
        }
    }
}

/** Quitter une création en cours de saisie. */
@Composable
fun LeaveDialog(name: String, onLeave: () -> Unit, onStay: () -> Unit) = ConfirmDialog(
    title = stringResource(R.string.leave_title),
    body = stringResource(R.string.leave_body, Names.clean(name)),
    confirm = stringResource(R.string.leave_confirm),
    cancel = stringResource(R.string.leave_cancel),
    onConfirm = onLeave,
    onCancel = onStay,
)

/** Garde la dernière valeur connue : après une suppression, la page s'efface sans clignoter. */
@Composable
fun <T : Any> rememberLast(value: T?): T? {
    val last = remember { mutableListOf<T>() }
    if (value != null) {
        last.clear()
        last += value
    }
    return last.firstOrNull()
}
