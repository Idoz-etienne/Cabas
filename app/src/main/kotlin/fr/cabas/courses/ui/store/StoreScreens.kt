package fr.cabas.courses.ui.store

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.core.NameCheck
import fr.cabas.core.Names
import fr.cabas.core.StoreNames
import fr.cabas.courses.R
import fr.cabas.courses.data.StoreRepository
import fr.cabas.courses.data.StoreSummary
import fr.cabas.courses.ui.common.BigButton
import fr.cabas.courses.ui.common.ConfirmDialog
import fr.cabas.courses.ui.common.FormColumn
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LabeledField
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Messenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.TextLink
import fr.cabas.courses.ui.common.rememberAutoSave
import fr.cabas.courses.ui.common.saveOnBlur
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** US-01 */
@Composable
fun NewStoreScreen(repository: StoreRepository, onBack: () -> Unit, onCreated: (Long) -> Unit) {
    val messenger = LocalMessenger.current
    val scope = rememberCoroutineScope()
    val stores by repository.stores.collectAsStateWithLifecycle(initialValue = emptyList())
    var name by rememberSaveable { mutableStateOf("") }
    var leaving by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    var focused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!focused) focus.requestFocus()
        focused = true
    }

    fun leave() {
        if (name.isBlank()) onBack() else leaving = true
    }

    fun save() {
        if (saving) return
        saving = true
        scope.launch {
            val (id, check) = repository.create(name)
            if (id != null) {
                onCreated(id)
            } else {
                messenger.explain(check)
                saving = false
            }
        }
    }

    BackHandler { leave() }
    Screen {
        Header(stringResource(R.string.new_store), ::leave)
        FormColumn {
            LabeledField(
                stringResource(R.string.field_name),
                name,
                { name = it },
                Modifier.focusRequester(focus),
                placeholder = stringResource(R.string.store_name_hint),
                onDone = ::save,
            )
            BigButton(
                stringResource(R.string.save),
                ::save,
                dimmed = StoreNames.check(name, stores.map { it.name }) !is NameCheck.Valid,
            )
        }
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

/** US-03 */
@Composable
fun EditStoreScreen(
    repository: StoreRepository,
    id: Long,
    appScope: CoroutineScope,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
) {
    val store by remember(id) { repository.store(id) }.collectAsStateWithLifecycle(initialValue = null)
    // Garde le dernier état connu : après la suppression, la page s'efface sans clignoter.
    val last = remember { arrayOfNulls<StoreSummary>(1) }
    store?.let { last[0] = it }
    Screen {
        last[0]?.let { EditStore(it, repository, appScope, onBack, onDeleted) }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.EditStore(
    store: StoreSummary,
    repository: StoreRepository,
    appScope: CoroutineScope,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
) {
    val messenger = LocalMessenger.current
    val focus = LocalFocusManager.current
    var deleting by rememberSaveable { mutableStateOf(false) }
    val name = rememberAutoSave(store.name, appScope) { raw ->
        val before = store.name
        if (Names.clean(raw) == before) return@rememberAutoSave before
        when (val check = repository.rename(store.id, raw)) {
            is NameCheck.Valid -> {
                messenger.show(R.string.name_changed) { appScope.launch { repository.rename(store.id, before) } }
                check.name
            }
            else -> {
                messenger.explain(check)
                before
            }
        }
    }

    fun leave() {
        name.flush()
        onBack()
    }

    BackHandler { leave() }
    Header(store.name, ::leave)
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
        TextLink(
            stringResource(R.string.delete_store),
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
            title = stringResource(R.string.delete_store_title, store.name),
            body = if (store.total == 0) {
                stringResource(R.string.delete_store_empty)
            } else {
                pluralStringResource(R.plurals.delete_store_body, store.total, store.total, store.toBuy)
            },
            confirm = stringResource(R.string.delete),
            cancel = stringResource(R.string.keep),
            onConfirm = {
                deleting = false
                appScope.launch { repository.delete(store.id) }
                onDeleted()
            },
            onCancel = { deleting = false },
        )
    }
}

private fun Messenger.explain(check: NameCheck) = when (check) {
    NameCheck.Empty -> show(R.string.store_name_empty)
    is NameCheck.Taken -> show(R.string.name_taken, check.existing)
    is NameCheck.Valid -> Unit
}
