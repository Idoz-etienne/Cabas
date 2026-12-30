package fr.cabas.courses.ui.category

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.core.Category
import fr.cabas.core.CategoryProducts
import fr.cabas.core.KnownProduct
import fr.cabas.core.NameCheck
import fr.cabas.core.Names
import fr.cabas.core.PlaceDecision
import fr.cabas.courses.R
import fr.cabas.courses.data.CategoryRepository
import fr.cabas.courses.data.ItemRepository
import fr.cabas.courses.data.ProductRepository
import fr.cabas.courses.ui.common.ConfirmDialog
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LabeledField
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.common.SearchField
import fr.cabas.courses.ui.common.TextLink
import fr.cabas.courses.ui.common.explain
import fr.cabas.courses.ui.common.rememberAutoSave
import fr.cabas.courses.ui.common.saveOnBlur
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Au-delà de 12 produits, on n'en montre d'abord que 10. */
private const val SHORT = 10

/** Place du champ de recherche dans la page. */
private const val SEARCH = 2

/** US-14 et US-15 */
@Composable
fun EditCategoryScreen(
    repository: CategoryRepository,
    items: ItemRepository,
    products: ProductRepository,
    id: Long,
    appScope: CoroutineScope,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
) {
    val categories by repository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    val known by items.known.collectAsStateWithLifecycle(initialValue = null)
    // Garde le dernier état connu : après la suppression, la page s'efface sans clignoter.
    val last = remember { arrayOfNulls<Category>(1) }
    categories.firstOrNull { it.id == id }?.let { last[0] = it }
    Screen {
        EditCategory(
            last[0] ?: return@Screen,
            categories,
            known ?: return@Screen,
            repository,
            products,
            appScope,
            onBack,
            onOpenProduct,
        )
    }
}

@Composable
private fun ColumnScope.EditCategory(
    category: Category,
    categories: List<Category>,
    known: List<KnownProduct>,
    repository: CategoryRepository,
    products: ProductRepository,
    appScope: CoroutineScope,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
) {
    val messenger = LocalMessenger.current
    val focus = LocalFocusManager.current
    val colors = CabasTheme.colors
    val listState = rememberLazyListState()
    var deleting by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var unfolded by rememberSaveable { mutableStateOf(false) }
    var moving by remember { mutableStateOf<PlaceDecision.Move?>(null) }
    val all = remember(known, category.id) { CategoryProducts.find(known, category.id, "") }
    val found = remember(known, category.id, typed) { CategoryProducts.find(known, category.id, typed) }
    val decision = remember(known, category.id, typed) { CategoryProducts.decide(known, category.id, typed) }
    val filtered = typed.isNotBlank()
    val shown = if (filtered || unfolded || found.size <= SHORT + 2) found else found.take(SHORT)

    val name = rememberAutoSave(category.name, appScope) { raw ->
        val before = category.name
        if (Names.clean(raw) == before) return@rememberAutoSave before
        when (val check = repository.rename(category.id, raw)) {
            is NameCheck.Valid -> {
                messenger.show(R.string.name_changed) { appScope.launch { repository.rename(category.id, before) } }
                check.name
            }
            else -> {
                messenger.explain(check, R.string.category_name_empty)
                before
            }
        }
    }

    // Le champ remonte en haut de la page : ses résultats restent visibles au-dessus du clavier.
    LaunchedEffect(searching, typed) {
        if (!searching) return@LaunchedEffect
        // Le clavier qui s'ouvre fait aussi défiler la page et peut interrompre ce mouvement : on recommence.
        repeat(3) {
            launch { listState.animateScrollToItem(SEARCH) }.join()
            if (listState.firstVisibleItemIndex == SEARCH) return@LaunchedEffect
            withFrameNanos {}
        }
    }

    fun leave() {
        name.flush()
        onBack()
    }

    fun place(product: String) {
        typed = ""
        appScope.launch {
            val undo = products.place(product, category.id)
            messenger.show(R.string.product_added, product, category.name) { appScope.launch { undo() } }
        }
    }

    BackHandler { leave() }
    Header(category.name, ::leave)
    // Les marges sont dans les lignes : le champ épinglé doit couvrir toute la largeur, ombres comprises.
    val margin = Modifier.padding(horizontal = ScreenMargin)
    LazyColumn(
        Modifier.weight(1f),
        listState,
        contentPadding = PaddingValues(bottom = 72.dp),
    ) {
        item(key = "nom") {
            Column(margin.padding(top = 8.dp)) {
                LabeledField(
                    stringResource(R.string.field_name),
                    name.text,
                    { name.text = it },
                    Modifier.saveOnBlur(name),
                    onDone = {
                        name.flush()
                        focus.clearFocus()
                    },
                )
            }
        }
        item(key = "icone") {
            Column(margin.padding(top = 20.dp)) {
                LookPicker(category.icon, category.color, folded = true) { icon, color ->
                    appScope.launch {
                        repository.setLook(category.id, icon, color)
                        messenger.show(R.string.look_changed) {
                            appScope.launch { repository.setLook(category.id, category.icon, category.color) }
                        }
                    }
                }
            }
        }
        stickyHeader(key = "recherche") {
            Column(
                Modifier.background(colors.background).then(margin).padding(top = 16.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    when {
                        !filtered -> pluralStringResource(R.plurals.products_in_category, all.size, all.size)
                        found.isEmpty() -> stringResource(R.string.products_none_found)
                        else -> pluralStringResource(R.plurals.products_found, found.size, found.size, all.size)
                    },
                    fontSize = 14.sp,
                    color = colors.secondary,
                )
                SearchField(
                    stringResource(R.string.products_search_or_add),
                    typed,
                    { typed = it },
                    Modifier.onFocusChanged { searching = it.isFocused },
                )
            }
        }
        val folded = found.size - shown.size
        val proposes = decision !is PlaceDecision.Nothing
        itemsIndexed(shown, key = { _, product -> product.key }) { index, product ->
            ProductRow(
                product.name,
                first = index == 0,
                last = index == shown.lastIndex && folded == 0 && !proposes,
                action = stringResource(R.string.product_remove),
                actionLabel = stringResource(R.string.product_remove_label, product.name),
                onAction = { appScope.launch { products.forget(product, messenger, appScope) } },
                onOpen = { onOpenProduct(product.key) },
                modifier = Modifier.animateItem().then(margin),
            )
        }
        if (folded > 0) {
            item(key = "suite") {
                MoreRow(pluralStringResource(R.plurals.products_show_more, folded, folded), margin) { unfolded = true }
            }
        }
        if (proposes) {
            item(key = "ajout") {
                PlaceRow(decision, categories, first = shown.isEmpty(), margin) {
                    focus.clearFocus()
                    when (decision) {
                        is PlaceDecision.Add -> place(decision.name)
                        is PlaceDecision.Move -> moving = decision
                        PlaceDecision.Nothing -> Unit
                    }
                }
            }
        }
        if (searching || filtered) {
            // De quoi garder le champ en haut, même avec peu de résultats.
            item(key = "place") { Spacer(Modifier.fillParentMaxHeight(0.8f)) }
        } else {
            item(key = "supprimer") {
                TextLink(
                    stringResource(R.string.delete_category),
                    onClick = {
                        focus.clearFocus()
                        if (category.provided) messenger.show(R.string.delete_category_locked) else deleting = true
                    },
                    modifier = margin.padding(top = 20.dp).fillMaxWidth().wrapContentWidth(),
                    color = if (category.provided) colors.secondary else colors.danger,
                    dimmed = category.provided,
                )
            }
        }
    }
    moving?.let { move ->
        ConfirmDialog(
            title = stringResource(R.string.product_move_title, move.product.name),
            body = stringResource(
                R.string.product_move_body,
                categories.firstOrNull { it.id == move.from }?.name.orEmpty(),
                category.name,
            ),
            confirm = stringResource(R.string.product_move_confirm),
            cancel = stringResource(R.string.product_move_cancel),
            onConfirm = {
                moving = null
                place(move.product.name)
            },
            onCancel = { moving = null },
            danger = false,
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.delete_title, category.name),
            body = if (all.isEmpty()) {
                stringResource(R.string.delete_category_empty)
            } else {
                pluralStringResource(R.plurals.delete_category_body, all.size, all.size)
            },
            confirm = stringResource(R.string.delete),
            cancel = stringResource(R.string.keep),
            onConfirm = {
                deleting = false
                appScope.launch { repository.delete(category.id) }
                onBack()
            },
            onCancel = { deleting = false },
        )
    }
}
