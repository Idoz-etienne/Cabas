package fr.cabas.courses.ui.category

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.core.Category
import fr.cabas.core.KnownProduct
import fr.cabas.core.NameCheck
import fr.cabas.core.Names
import fr.cabas.core.ProductKey
import fr.cabas.courses.R
import fr.cabas.courses.data.CategoryRepository
import fr.cabas.courses.data.ItemRepository
import fr.cabas.courses.data.ProductRepository
import fr.cabas.courses.ui.common.CategoryPicker
import fr.cabas.courses.ui.common.FormColumn
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LabeledField
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.explain
import fr.cabas.courses.ui.common.rememberAutoSave
import fr.cabas.courses.ui.common.saveOnBlur
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * US-15 et US-24 : un produit, pour tous les magasins.
 * [placing] : on vient le ranger. Les catégories sont déjà dépliées, et en choisir une ramène à la page précédente.
 */
@Composable
fun ProductScreen(
    products: ProductRepository,
    items: ItemRepository,
    categoryRepository: CategoryRepository,
    initialKey: String,
    placing: Boolean,
    appScope: CoroutineScope,
    onBack: () -> Unit,
) {
    // Corriger le nom peut changer la forme de comparaison, qui identifie le produit.
    var key by rememberSaveable { mutableStateOf(initialKey) }
    val known by items.known.collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by categoryRepository.categories.collectAsStateWithLifecycle(initialValue = null)
    val last = remember { arrayOfNulls<KnownProduct>(1) }
    known.firstOrNull { it.key == key }?.let { last[0] = it }
    Screen {
        val product = last[0] ?: return@Screen
        EditProduct(product, categories ?: return@Screen, products, placing, appScope, { key }, { key = it }, onBack)
    }
}

@Composable
private fun ColumnScope.EditProduct(
    product: KnownProduct,
    categories: List<Category>,
    products: ProductRepository,
    placing: Boolean,
    appScope: CoroutineScope,
    currentKey: () -> String,
    onKey: (String) -> Unit,
    onBack: () -> Unit,
) {
    val messenger = LocalMessenger.current
    val focus = LocalFocusManager.current
    val name = rememberAutoSave(product.name, appScope) { raw ->
        if (Names.clean(raw) == product.name) return@rememberAutoSave product.name
        val (check, undo) = products.rename(product.key, raw)
        if (check is NameCheck.Valid && undo != null) {
            onKey(ProductKey.of(check.name))
            messenger.show(R.string.name_changed) {
                appScope.launch {
                    undo()
                    onKey(product.key)
                }
            }
            check.name
        } else {
            messenger.explain(check, R.string.product_name_empty)
            product.name
        }
    }

    fun leave() {
        name.flush()
        onBack()
    }

    fun pick(category: Category?) {
        appScope.launch {
            // Un nom corrigé juste avant change la clé du produit : on attend qu'il soit enregistré.
            name.settle()
            val undo = products.setCategory(currentKey(), category?.id)
            if (placing && category != null) {
                messenger.show(R.string.product_placed, name.text, category.name) { appScope.launch { undo() } }
            } else {
                messenger.show(R.string.category_changed) { appScope.launch { undo() } }
            }
        }
        if (placing && category != null) onBack()
    }

    BackHandler { leave() }
    Header(stringResource(R.string.product), ::leave)
    FormColumn {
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
        CategoryPicker(
            stringResource(R.string.category_everywhere),
            categories,
            categories.firstOrNull { it.id == product.categoryId },
            onPick = ::pick,
            startOpen = placing,
        )
    }
}
