package fr.cabas.courses.ui.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.core.AddDecision
import fr.cabas.core.ListGroup
import fr.cabas.core.ListItem
import fr.cabas.core.ShoppingList
import fr.cabas.core.Suggestions
import fr.cabas.courses.R
import fr.cabas.courses.data.CategoryRepository
import fr.cabas.courses.data.CheckPreference
import fr.cabas.courses.data.HelpPreference
import fr.cabas.courses.data.ItemRepository
import fr.cabas.courses.data.StoreRepository
import fr.cabas.courses.ui.common.ConfirmDialog
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Rien ne bouge sous le doigt tant que les appuis s'enchaînent. */
private const val SETTLE_MS = 900L

/** Déplacement qui attend une réponse, parce qu'il change la catégorie du produit. */
private data class Move(val item: ListItem, val drop: ItemDrop)

/** US-04, US-05, US-07, US-10, US-12, US-13, US-19 à US-22. [appScope] vit plus longtemps que l'écran : aucun appui n'est perdu si on le quitte aussitôt. */
@Composable
fun ListScreen(
    stores: StoreRepository,
    repository: ItemRepository,
    categoryRepository: CategoryRepository,
    help: HelpPreference,
    check: CheckPreference,
    storeId: Long,
    appScope: CoroutineScope,
    onBack: () -> Unit,
    onEditStore: () -> Unit,
    onOpenItem: (Long) -> Unit,
) {
    val messenger = LocalMessenger.current
    val ways by check.ways.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val store by remember(storeId) { stores.store(storeId) }.collectAsStateWithLifecycle(initialValue = null)
    val listState = rememberLazyListState()
    val drag = remember { ItemDragState(listState) }
    var shown by remember { mutableStateOf<List<ListGroup>?>(null) }
    /** Catégories terminées que l'on a dépliées. Elles se replient d'elles-mêmes la fois suivante. */
    var unfolded by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var settling by remember { mutableStateOf(emptySet<Long>()) }
    val settleJob = remember { arrayOfNulls<Job>(1) }
    var reveal by remember { mutableStateOf<Reveal?>(null) }
    var moving by remember { mutableStateOf<Move?>(null) }
    var clearing by rememberSaveable { mutableStateOf(false) }
    var hint by rememberSaveable { mutableStateOf(!help.longPressKnown) }
    // L'aide s'efface sous les yeux, au retour de la page du produit.
    LifecycleResumeEffect(Unit) {
        if (help.longPressKnown) hint = false
        onPauseOrDispose {}
    }

    LaunchedEffect(storeId) {
        combine(repository.items(storeId), categoryRepository.categories, snapshotFlow { settling }) { items, categories, waiting ->
            ShoppingList.group(items, categories, waiting)
        }.collect { next ->
            // Sans cela, la liste suivrait le premier produit visible quand il descend.
            if (shown?.layout() != next.layout()) {
                listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            }
            unfolded = unfolded.filter { id -> next.any { it.done && it.category?.id == id } }
            shown = next
        }
    }

    fun toggle(item: ListItem) {
        val check = !item.checked
        settling = if (check) settling + item.id else settling - item.id
        settleJob[0]?.cancel()
        settleJob[0] = scope.launch {
            delay(SETTLE_MS)
            settling = emptySet()
        }
        appScope.launch { repository.setChecked(item.id, check) }
    }

    fun add(name: String, quantity: String) {
        appScope.launch {
            val (decision, id) = repository.add(storeId, name, quantity)
            when (decision) {
                is AddDecision.AlreadyToBuy -> messenger.show(R.string.already_in_list, decision.item.name)
                is AddDecision.BackToBuy -> {
                    settling = settling - decision.item.id
                    messenger.show(R.string.back_to_buy, decision.item.name)
                }
                else -> Unit
            }
            if (id != null) reveal = Reveal(id)
        }
    }

    fun fold(category: Long) {
        unfolded = if (category in unfolded) unfolded - category else unfolded + category
    }

    fun move(item: ListItem, drop: ItemDrop) = appScope.launch { repository.move(item.id, drop.category, drop.after) }

    val groups = shown
    val items = groups?.flatMap { it.items }
    val checked = items.orEmpty().count { it.checked }
    val allTaken = !items.isNullOrEmpty() && items.all { it.checked && it.id !in settling }

    val bar = rememberAddBarState()
    val known by repository.known.collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by categoryRepository.categories.collectAsStateWithLifecycle(initialValue = emptyList())
    val suggestions = remember(bar.search, known, categories, items) {
        Suggestions.find(bar.search, known).map { product ->
            SuggestionRow(
                product,
                categories.firstOrNull { it.id == product.categoryId },
                items?.firstOrNull { it.key == product.key },
            )
        }
    }

    Screen(
        footer = { AddBar(bar, ::add) },
        aboveFooter = { SuggestionPanel(suggestions, bar::pick, Modifier.align(Alignment.BottomCenter)) },
    ) {
        Box {
            Header(store?.name.orEmpty(), onBack, stringResource(R.string.edit), onEditStore)
            LeaveZone(drag, Modifier.matchParentSize())
        }
        when {
            groups == null || items == null -> Unit
            items.isEmpty() -> Text(
                stringResource(R.string.list_empty),
                Modifier.fillMaxWidth().padding(horizontal = 44.dp, vertical = 64.dp),
                color = CabasTheme.colors.secondary,
                textAlign = TextAlign.Center,
            )
            else -> ListRows(
                rowsOf(groups, unfolded),
                listState,
                drag,
                allTaken,
                checked,
                reveal,
                hint,
                ways,
                onToggle = ::toggle,
                onTouchedForNothing = { messenger.show(if (it.checked) R.string.slide_to_uncheck else R.string.slide_to_check) },
                onOpen = {
                    help.longPressKnown = true
                    onOpenItem(it.id)
                },
                onFold = ::fold,
                onHandleTouched = { messenger.show(R.string.drag_hint) },
                onDrop = { item, drop ->
                    val from = groups.firstOrNull { group -> group.items.any { it.id == item.id } }?.category?.id
                    if (from == drop.category) {
                        move(item, drop)
                    } else {
                        moving = Move(item, drop)
                        null
                    }
                },
                onClear = { if (checked == 0) messenger.show(R.string.clear_none_why) else clearing = true },
                modifier = Modifier.weight(1f),
            )
        }
    }

    moving?.let { (item, drop) ->
        val target = categories.firstOrNull { it.id == drop.category }
        ConfirmDialog(
            title = if (target != null) {
                stringResource(R.string.move_title, item.name, target.name)
            } else {
                stringResource(R.string.move_out_title, item.name)
            },
            body = stringResource(R.string.move_body),
            confirm = if (target != null) stringResource(R.string.move_confirm, target.name) else stringResource(R.string.move_out_confirm),
            cancel = stringResource(R.string.move_cancel),
            onConfirm = {
                moving = null
                move(item, drop)
            },
            onCancel = { moving = null },
            danger = false,
        )
    }

    if (clearing && checked > 0) {
        ConfirmDialog(
            title = pluralStringResource(R.plurals.clear_title, checked, checked),
            body = pluralStringResource(R.plurals.clear_body, checked, store?.name.orEmpty()),
            confirm = stringResource(R.string.delete),
            cancel = stringResource(R.string.keep),
            onConfirm = {
                clearing = false
                appScope.launch { repository.deleteChecked(storeId) }
            },
            onCancel = { clearing = false },
        )
    }
}

/** Ce qui change la place des lignes. */
private fun List<ListGroup>.layout() = map { group -> Triple(group.category?.id, group.done, group.items.map { it.id }) }
