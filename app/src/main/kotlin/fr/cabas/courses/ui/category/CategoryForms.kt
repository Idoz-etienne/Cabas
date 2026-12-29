package fr.cabas.courses.ui.category

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.core.Category
import fr.cabas.core.NameCheck
import fr.cabas.core.Names
import fr.cabas.core.UniqueNames
import fr.cabas.courses.R
import fr.cabas.courses.data.CategoryRepository
import fr.cabas.courses.ui.common.BigButton
import fr.cabas.courses.ui.common.CategoryDrawings
import fr.cabas.courses.ui.common.ConfirmDialog
import fr.cabas.courses.ui.common.FormColumn
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LabeledField
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.TextLink
import fr.cabas.courses.ui.common.explain
import fr.cabas.courses.ui.common.rememberAutoSave
import fr.cabas.courses.ui.common.saveOnBlur
import fr.cabas.courses.ui.theme.CabasTheme
import fr.cabas.courses.ui.theme.PastelNames
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** US-14 */
@Composable
fun NewCategoryScreen(repository: CategoryRepository, onBack: () -> Unit) {
    val categories by repository.categories.collectAsStateWithLifecycle(initialValue = null)
    Screen {
        NewCategory(categories ?: return@Screen, repository, onBack)
    }
}

@Composable
private fun ColumnScope.NewCategory(categories: List<Category>, repository: CategoryRepository, onBack: () -> Unit) {
    val messenger = LocalMessenger.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    // Une proposition différente à chaque création, pour ne pas se retrouver avec des catégories jumelles.
    var icon by rememberSaveable { mutableStateOf(CategoryDrawings.keys.elementAt(categories.size % CategoryDrawings.size)) }
    var color by rememberSaveable { mutableStateOf(PastelNames[categories.size % PastelNames.size]) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    fun leave() {
        if (name.isBlank()) onBack() else leaving = true
    }

    fun save() {
        if (saving) return
        saving = true
        scope.launch {
            val (id, check) = repository.create(name, icon, color)
            if (id != null) {
                onBack()
            } else {
                messenger.explain(check, R.string.category_name_empty)
                saving = false
            }
        }
    }

    BackHandler { leave() }
    Header(stringResource(R.string.new_category), ::leave)
    FormColumn {
        LabeledField(
            stringResource(R.string.field_name),
            name,
            { name = it },
            placeholder = stringResource(R.string.category_name_hint),
            onDone = { focus.clearFocus() },
        )
        LookPicker(icon, color, folded = false) { newIcon, newColor ->
            focus.clearFocus()
            icon = newIcon
            color = newColor
        }
        BigButton(
            stringResource(R.string.save),
            ::save,
            dimmed = UniqueNames.check(name, categories.map { it.name }) !is NameCheck.Valid,
        )
    }
    if (leaving) {
        ConfirmDialog(
            title = stringResource(R.string.leave_title),
            body = stringResource(R.string.leave_body, Names.clean(name)),
            confirm = stringResource(R.string.leave_confirm),
            cancel = stringResource(R.string.leave_cancel),
            onConfirm = onBack,
            onCancel = { leaving = false },
        )
    }
}

/** US-14 */
@Composable
fun EditCategoryScreen(repository: CategoryRepository, id: Long, appScope: CoroutineScope, onBack: () -> Unit) {
    val categories by repository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    val sizes by repository.sizes.collectAsStateWithLifecycle(initialValue = emptyMap())
    // Garde le dernier état connu : après la suppression, la page s'efface sans clignoter.
    val last = remember { arrayOfNulls<Category>(1) }
    categories.firstOrNull { it.id == id }?.let { last[0] = it }
    Screen {
        EditCategory(last[0] ?: return@Screen, sizes[id] ?: 0, repository, appScope, onBack)
    }
}

@Composable
private fun ColumnScope.EditCategory(
    category: Category,
    products: Int,
    repository: CategoryRepository,
    appScope: CoroutineScope,
    onBack: () -> Unit,
) {
    val messenger = LocalMessenger.current
    val focus = LocalFocusManager.current
    var deleting by rememberSaveable { mutableStateOf(false) }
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

    fun leave() {
        name.flush()
        onBack()
    }

    BackHandler { leave() }
    Header(category.name, ::leave)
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
        LookPicker(category.icon, category.color, folded = true) { icon, color ->
            appScope.launch {
                repository.setLook(category.id, icon, color)
                messenger.show(R.string.look_changed) {
                    appScope.launch { repository.setLook(category.id, category.icon, category.color) }
                }
            }
        }
        TextLink(
            stringResource(R.string.delete_category),
            onClick = {
                focus.clearFocus()
                if (category.provided) messenger.show(R.string.delete_category_locked) else deleting = true
            },
            modifier = Modifier.fillMaxWidth().wrapContentWidth(),
            color = if (category.provided) CabasTheme.colors.secondary else CabasTheme.colors.danger,
            dimmed = category.provided,
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.delete_title, category.name),
            body = if (products == 0) {
                stringResource(R.string.delete_category_empty)
            } else {
                pluralStringResource(R.plurals.delete_category_body, products, products)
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
