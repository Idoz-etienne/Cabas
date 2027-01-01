package fr.cabas.courses.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.core.CategoryProducts
import fr.cabas.courses.R
import fr.cabas.courses.data.ProductRepository
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.common.SearchField
import fr.cabas.courses.ui.common.bandGap
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** En dessous, tout se voit d'un coup d'œil : pas de recherche. */
private const val SEARCH_FROM = 11

/** US-24 : ranger ou oublier les produits qui n'ont pas de catégorie. */
@Composable
fun NoCategoryScreen(repository: ProductRepository, appScope: CoroutineScope, onBack: () -> Unit, onOpenProduct: (String) -> Unit) {
    val messenger = LocalMessenger.current
    val colors = CabasTheme.colors
    val products by repository.unclassified.collectAsStateWithLifecycle(initialValue = null)
    var typed by rememberSaveable { mutableStateOf("") }
    Screen {
        Header(stringResource(R.string.no_category_title), onBack)
        val all = products ?: return@Screen
        val searchable = all.size >= SEARCH_FROM || typed.isNotEmpty()
        val shown = remember(all, typed) { CategoryProducts.find(all.map { it.product }, null, typed) }
        val stores = remember(all) { all.associate { it.product.key to it.stores } }
        val margin = Modifier.padding(horizontal = ScreenMargin)
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 72.dp),
        ) {
            item(key = "aide") {
                Text(
                    stringResource(if (all.isEmpty()) R.string.no_category_empty else R.string.no_category_help),
                    margin.padding(top = 4.dp + bandGap(), bottom = 14.dp),
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    color = colors.secondary,
                )
            }
            if (searchable) {
                stickyHeader(key = "recherche") {
                    Box(Modifier.background(colors.background).then(margin).padding(top = 6.dp, bottom = 10.dp)) {
                        SearchField(stringResource(R.string.products_search), typed, { typed = it })
                    }
                }
            }
            if (shown.isEmpty() && typed.isNotBlank()) {
                item(key = "rien") { Text(stringResource(R.string.products_none_found), margin, color = colors.secondary) }
            }
            itemsIndexed(shown, key = { _, product -> product.key }) { index, product ->
                ProductRow(
                    product.name,
                    first = index == 0,
                    last = index == shown.lastIndex,
                    action = stringResource(R.string.product_forget),
                    actionLabel = stringResource(R.string.product_forget_label, product.name),
                    onAction = { appScope.launch { repository.forget(product, messenger, appScope) } },
                    onOpen = { onOpenProduct(product.key) },
                    modifier = Modifier.animateItem().then(margin),
                    note = stores[product.key]?.takeIf { it.isNotEmpty() }
                        ?.let { stringResource(R.string.in_the_list, it.joinToString(", ")) },
                )
            }
        }
    }
}
