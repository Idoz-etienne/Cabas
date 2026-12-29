package fr.cabas.courses.ui.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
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
import fr.cabas.core.ListItem
import fr.cabas.core.NameCheck
import fr.cabas.core.Names
import fr.cabas.courses.R
import fr.cabas.courses.data.CategoryRepository
import fr.cabas.courses.data.ItemRepository
import fr.cabas.courses.data.StoreRepository
import fr.cabas.courses.ui.common.CategoryPicker
import fr.cabas.courses.ui.common.ConfirmDialog
import fr.cabas.courses.ui.common.FormColumn
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LabeledField
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.TextLink
import fr.cabas.courses.ui.common.rememberAutoSave
import fr.cabas.courses.ui.common.saveOnBlur
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** US-06 et US-11 */
@Composable
fun ItemScreen(
    stores: StoreRepository,
    repository: ItemRepository,
    categoryRepository: CategoryRepository,
    storeId: Long,
    itemId: Long,
    appScope: CoroutineScope,
    onBack: () -> Unit,
) {
    val items by remember(storeId) { repository.items(storeId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by categoryRepository.categories.collectAsStateWithLifecycle(initialValue = null)
    val store by remember(storeId) { stores.store(storeId) }.collectAsStateWithLifecycle(initialValue = null)
    // Garde le dernier état connu : après la suppression, la page s'efface sans clignoter.
    val last = remember { arrayOfNulls<ListItem>(1) }
    items.firstOrNull { it.id == itemId }?.let { last[0] = it }
    Screen {
        val item = last[0] ?: return@Screen
        EditItem(item, store?.name.orEmpty(), categories ?: return@Screen, repository, appScope, onBack)
    }
}

@Composable
private fun ColumnScope.EditItem(
    item: ListItem,
    storeName: String,
    categories: List<Category>,
    repository: ItemRepository,
    appScope: CoroutineScope,
    onBack: () -> Unit,
) {
    val messenger = LocalMessenger.current
    val focus = LocalFocusManager.current
    var deleting by rememberSaveable { mutableStateOf(false) }
    val name = rememberAutoSave(item.name, appScope) { raw ->
        val before = item.name
        if (Names.clean(raw) == before) return@rememberAutoSave before
        when (val check = repository.rename(item.id, raw)) {
            is NameCheck.Valid -> {
                messenger.show(R.string.name_changed) { appScope.launch { repository.rename(item.id, before) } }
                return@rememberAutoSave check.name
            }
            NameCheck.Empty -> messenger.show(R.string.product_name_empty)
            is NameCheck.Taken -> messenger.show(R.string.already_in_list, check.existing)
        }
        before
    }
    val quantity = rememberAutoSave(item.quantity, appScope) { raw ->
        val before = item.quantity
        val after = raw.trim()
        if (after != before) {
            repository.setQuantity(item.id, after)
            messenger.show(R.string.quantity_changed) { appScope.launch { repository.setQuantity(item.id, before) } }
        }
        after
    }

    fun leave() {
        name.flush()
        quantity.flush()
        onBack()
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
        LabeledField(
            stringResource(R.string.quantity_optional),
            quantity.text,
            { quantity.text = it },
            Modifier.saveOnBlur(quantity),
            placeholder = stringResource(R.string.quantity_hint),
            onDone = {
                quantity.flush()
                focus.clearFocus()
            },
        )
        CategoryPicker(
            stringResource(R.string.category_everywhere),
            categories,
            categories.firstOrNull { it.id == item.categoryId },
            onPick = { picked ->
                val before = item.categoryId
                appScope.launch {
                    repository.setCategory(item.id, picked?.id)
                    messenger.show(R.string.category_changed) {
                        appScope.launch { repository.setCategory(item.id, before) }
                    }
                }
            },
        )
        TextLink(
            stringResource(R.string.delete_item),
            onClick = {
                focus.clearFocus()
                deleting = true
            },
            modifier = Modifier.fillMaxWidth().wrapContentWidth(),
            color = CabasTheme.colors.danger,
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.delete_item_title, item.name),
            body = if (item.quantity.isEmpty()) {
                stringResource(R.string.delete_item_body, storeName)
            } else {
                stringResource(R.string.delete_item_body_quantity, storeName, item.quantity)
            },
            confirm = stringResource(R.string.delete),
            cancel = stringResource(R.string.keep),
            onConfirm = {
                deleting = false
                appScope.launch { repository.delete(item.id) }
                onBack()
            },
            onCancel = { deleting = false },
        )
    }
}
