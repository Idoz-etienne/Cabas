package fr.cabas.courses.ui.category

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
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
import fr.cabas.courses.ui.common.explain
import fr.cabas.courses.ui.theme.PastelNames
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
