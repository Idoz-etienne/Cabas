package fr.cabas.courses.ui.category

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.core.Category
import fr.cabas.core.Reorder
import fr.cabas.courses.R
import fr.cabas.courses.data.CategoryRepository
import fr.cabas.courses.data.ProductRepository
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.CategoryIcon
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.common.card
import fr.cabas.courses.ui.common.isBigText
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** US-14, US-23 et US-24 */
@Composable
fun CategoriesScreen(
    repository: CategoryRepository,
    products: ProductRepository,
    appScope: CoroutineScope,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onOpen: (Long) -> Unit,
    onNoCategory: () -> Unit,
) {
    val messenger = LocalMessenger.current
    val categories by repository.categories.collectAsStateWithLifecycle(initialValue = null)
    val sizes by repository.sizes.collectAsStateWithLifecycle(initialValue = emptyMap())
    val unclassified by products.unclassified.collectAsStateWithLifecycle(initialValue = null)
    Screen {
        Header(stringResource(R.string.categories), onBack, stringResource(R.string.new_category_link), onNew)
        val list = categories ?: return@Screen
        val scroll = rememberScrollState()
        // Une catégorie créée arrive à la fin : on la montre au retour.
        var seen by rememberSaveable { mutableIntStateOf(list.size) }
        LaunchedEffect(list.size) {
            if (list.size > seen) {
                withFrameNanos {}
                scroll.animateScrollTo(scroll.maxValue)
            }
            seen = list.size
        }
        // L'ordre choisi s'affiche sans attendre qu'il soit enregistré.
        var chosen by remember(list) { mutableStateOf(list.map { it.id }) }
        val byId = list.associateBy { it.id }

        fun reorder(order: List<Long>) {
            chosen = order
            appScope.launch { repository.setOrder(order) }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(start = ScreenMargin, end = ScreenMargin, top = 8.dp, bottom = 72.dp),
        ) {
            ReorderColumn(chosen, scroll, ::reorder, Modifier.card()) { id, handle ->
                val category = byId.getValue(id)
                val index = chosen.indexOf(id)
                CategoryRow(
                    category,
                    sizes[id] ?: 0,
                    last = index == chosen.lastIndex,
                    onOpen = { onOpen(id) },
                    onUp = { reorder(Reorder.move(chosen, id, chosen.getOrNull(index - 2))) }.takeIf { index > 0 },
                    onDown = { reorder(Reorder.move(chosen, id, chosen[index + 1])) }.takeIf { index < chosen.lastIndex },
                ) {
                    Box(handle.testTag("poignee-$id").size(48.dp, 56.dp), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_drag), null, Modifier.size(16.dp, 20.dp), tint = CabasTheme.colors.secondary)
                    }
                }
            }
            unclassified?.size?.let { count ->
                NoCategoryRow(count) { if (count > 0) onNoCategory() else messenger.show(R.string.no_category_empty) }
            }
        }
    }
}

/** US-24. Grisée quand il n'y a rien à ranger. */
@Composable
private fun NoCategoryRow(products: Int, onOpen: () -> Unit) {
    val colors = CabasTheme.colors
    val shade = Modifier.alpha(if (products > 0) 1f else 0.5f)
    Row(
        Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .card()
            .clip(CardShape)
            .clickable(role = Role.Button, onClick = onOpen)
            .heightIn(min = 58.dp)
            .padding(start = 16.dp, end = 19.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(painterResource(R.drawable.ic_no_category), null, shade.size(36.dp), tint = colors.secondary)
        Text(
            stringResource(R.string.no_category_products),
            shade.weight(1f),
            fontSize = 17.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            if (products > 0) products.toString() else stringResource(R.string.no_category_count_none),
            fontSize = 14.sp,
            color = colors.secondary,
        )
        Icon(painterResource(R.drawable.ic_next), null, shade, tint = colors.secondary)
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    products: Int,
    last: Boolean,
    onOpen: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    handle: @Composable () -> Unit,
) {
    val colors = CabasTheme.colors
    val up = stringResource(R.string.move_up)
    val down = stringResource(R.string.move_down)
    // Sans voir l'écran, on ne peut pas viser la poignée : les mêmes gestes sont proposés par la lecture d'écran.
    val actions = listOfNotNull(
        onUp?.let { CustomAccessibilityAction(up) { it(); true } },
        onDown?.let { CustomAccessibilityAction(down) { it(); true } },
    )
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(CardShape)
                    .clickable(role = Role.Button, onClick = onOpen)
                    .semantics { customActions = actions }
                    .heightIn(min = 58.dp)
                    .padding(start = 16.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CategoryIcon(category, size = 36.dp)
                val name = @Composable { Text(category.name, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Medium) }
                val count = @Composable {
                    Text(pluralStringResource(R.plurals.product_count, products, products), fontSize = 14.sp, color = colors.secondary)
                }
                if (isBigText()) {
                    Column(Modifier.weight(1f)) {
                        name()
                        count()
                    }
                } else {
                    Box(Modifier.weight(1f)) { name() }
                    count()
                }
            }
            handle()
        }
        if (!last) HorizontalDivider(Modifier.fillMaxWidth(), color = colors.chip)
    }
}
