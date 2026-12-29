package fr.cabas.courses.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.cabas.core.Category
import fr.cabas.core.KnownProduct
import fr.cabas.core.PlaceDecision
import fr.cabas.courses.R
import fr.cabas.courses.data.ProductRepository
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.Messenger
import fr.cabas.courses.ui.common.cardSlice
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** « Retirer » et « Oublier » font la même chose : tout de suite, avec de quoi revenir en arrière. */
internal suspend fun ProductRepository.forget(product: KnownProduct, messenger: Messenger, scope: CoroutineScope) {
    val undo = forget(product.key)
    messenger.show(R.string.product_forgotten, product.name) { scope.launch { undo() } }
}

/** [first] et [last] : bords de la carte qui contient les produits. */
@Composable
internal fun ProductRow(
    name: String,
    first: Boolean,
    last: Boolean,
    action: String,
    actionLabel: String,
    onAction: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    val colors = CabasTheme.colors
    Column(modifier.cardSlice(first, last)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .weight(1f)
                    .clip(CardShape)
                    .clickable(role = Role.Button, onClick = onOpen)
                    .heightIn(min = 52.dp)
                    .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(name, fontSize = 18.sp, lineHeight = 24.sp)
                if (note != null) Text(note, fontSize = 14.sp, color = colors.secondary)
            }
            Box(
                Modifier
                    .clip(CardShape)
                    .clickable(role = Role.Button, onClick = onAction)
                    .semantics { contentDescription = actionLabel }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(action, fontSize = 14.sp, color = colors.secondary)
            }
        }
        if (!last) HorizontalDivider(color = colors.chip)
    }
}

@Composable
internal fun MoreRow(text: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .cardSlice(first = false, last = true)
            .clip(CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        Text(text, fontWeight = FontWeight.Medium)
        Icon(painterResource(R.drawable.ic_unfold), null, tint = CabasTheme.colors.text)
    }
}

/** Propose d'ajouter le produit cherché, ou de le déplacer s'il est rangé ailleurs. */
@Composable
internal fun PlaceRow(decision: PlaceDecision, categories: List<Category>, first: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = CabasTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .cardSlice(first, last = true)
            .clip(CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(32.dp).background(colors.button, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_add), null, Modifier.size(16.dp), tint = colors.onButton)
        }
        Column {
            when (decision) {
                is PlaceDecision.Add -> Text(stringResource(R.string.product_add, decision.name), fontWeight = FontWeight.Medium)
                is PlaceDecision.Move -> {
                    Text(stringResource(R.string.product_move, decision.product.name), fontWeight = FontWeight.Medium)
                    val from = categories.firstOrNull { it.id == decision.from }?.name.orEmpty()
                    Text(stringResource(R.string.product_move_from, from), fontSize = 14.sp, color = colors.secondary)
                }
                PlaceDecision.Nothing -> Unit
            }
        }
    }
}
