package fr.cabas.courses.ui.list

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.core.AddDecision
import fr.cabas.core.Category
import fr.cabas.core.ListGroup
import fr.cabas.core.ListItem
import fr.cabas.core.ShoppingList
import fr.cabas.core.Suggestions
import fr.cabas.courses.R
import fr.cabas.courses.data.CategoryRepository
import fr.cabas.courses.data.CheckPreference
import fr.cabas.courses.data.CheckWays
import fr.cabas.courses.data.HelpPreference
import fr.cabas.courses.data.ItemRepository
import fr.cabas.courses.data.StoreRepository
import fr.cabas.courses.ui.common.BigButton
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.CategoryIcon
import fr.cabas.courses.ui.common.ConfirmDialog
import fr.cabas.courses.ui.common.DragHandle
import fr.cabas.courses.ui.common.FieldShape
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.common.cardPaint
import fr.cabas.courses.ui.common.isBigText
import fr.cabas.courses.ui.common.moveActions
import fr.cabas.courses.ui.theme.CabasTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Rien ne bouge sous le doigt tant que les appuis s'enchaînent. */
private const val SETTLE_MS = 900L

/** Déplacement qui attend une réponse, parce qu'il change la catégorie du produit. */
private data class Move(val item: ListItem, val drop: ItemDrop)

/** US-04, US-05, US-07, US-10, US-12, US-13, US-19 à US-22. [saving] vit plus longtemps que l'écran : aucun appui n'est perdu si on le quitte aussitôt. */
@Composable
fun ListScreen(
    stores: StoreRepository,
    repository: ItemRepository,
    categoryRepository: CategoryRepository,
    help: HelpPreference,
    check: CheckPreference,
    storeId: Long,
    saving: CoroutineScope,
    onBack: () -> Unit,
    onEditStore: () -> Unit,
    onOpenItem: (Long) -> Unit,
) {
    val messenger = LocalMessenger.current
    val ways by check.ways.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val store by remember(storeId) { stores.store(storeId) }.collectAsStateWithLifecycle(initialValue = null)
    val listState = rememberLazyListState()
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
        saving.launch { repository.setChecked(item.id, check) }
    }

    fun add(name: String, quantity: String) {
        saving.launch {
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

    fun move(item: ListItem, drop: ItemDrop) = saving.launch { repository.move(item.id, drop.category, drop.after) }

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
        Header(store?.name.orEmpty(), onBack, stringResource(R.string.edit), onEditStore)
        when {
            groups == null || items == null -> Unit
            items.isEmpty() -> Text(
                stringResource(R.string.list_empty),
                Modifier.fillMaxWidth().padding(horizontal = 44.dp, vertical = 64.dp),
                color = CabasTheme.colors.secondary,
                textAlign = TextAlign.Center,
            )
            else -> Items(
                rowsOf(groups, unfolded),
                listState,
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
                saving.launch { repository.deleteChecked(storeId) }
            },
            onCancel = { clearing = false },
        )
    }
}

@Composable
private fun LongPressHint(modifier: Modifier) {
    Text(
        stringResource(R.string.long_press_hint),
        modifier
            .padding(bottom = 12.dp)
            .fillMaxWidth()
            .background(CabasTheme.colors.chip, FieldShape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        fontSize = 15.sp,
    )
}

/** Produit à montrer après un ajout. Une nouvelle instance relance l'animation. */
private class Reveal(val id: Long)

/** Ce qui change la place des lignes. */
private fun List<ListGroup>.layout() = map { group -> Triple(group.category?.id, group.done, group.items.map { it.id }) }

/** Une ligne à l'écran : titre de catégorie ou produit. */
internal sealed interface ListRow {
    val key: Any

    /** Avec un titre : sauf tout en haut, il s'écarte de la catégorie précédente. */
    data class Title(val category: Category, val done: Boolean, val open: Boolean, val first: Boolean) : ListRow {
        override val key get() = "categorie-${category.id}"
    }

    /** [first] et [last] : bords de la carte de sa catégorie. */
    data class Product(val item: ListItem, val card: Long, val first: Boolean, val last: Boolean) : ListRow {
        override val key get() = item.id
    }
}

private fun rowsOf(groups: List<ListGroup>, unfolded: List<Long>): List<ListRow> = buildList {
    groups.forEach { group ->
        val category = group.category
        val open = !group.done || category?.id in unfolded
        if (category != null) add(ListRow.Title(category, group.done, open, first = isEmpty()))
        if (open) {
            group.items.forEachIndexed { index, item ->
                add(ListRow.Product(item, category?.id ?: 0, index == 0, index == group.items.lastIndex))
            }
        }
    }
}

@Composable
private fun Items(
    rows: List<ListRow>,
    listState: LazyListState,
    allTaken: Boolean,
    checked: Int,
    reveal: Reveal?,
    hint: Boolean,
    ways: CheckWays,
    onToggle: (ListItem) -> Unit,
    onTouchedForNothing: (ListItem) -> Unit,
    onOpen: (ListItem) -> Unit,
    onFold: (Long) -> Unit,
    onHandleTouched: () -> Unit,
    onDrop: (ListItem, ItemDrop) -> Job?,
    onClear: () -> Unit,
    modifier: Modifier,
) {
    val colors = CabasTheme.colors
    val margin = with(LocalDensity.current) { 80.dp.roundToPx() }
    // Lignes placées avant le premier produit ou titre.
    val before = (if (hint) 1 else 0) + (if (allTaken) 1 else 0)
    val keys = rows.map { it.key }
    LaunchedEffect(reveal, reveal != null && reveal.id in keys) {
        val index = keys.indexOf(reveal?.id ?: return@LaunchedEffect)
        if (index < 0) return@LaunchedEffect
        val lazyIndex = index + before
        val info = listState.layoutInfo
        val visible = info.visibleItemsInfo.firstOrNull { it.key == reveal.id }
        val whole = visible != null && visible.offset >= 0 && visible.offset + visible.size <= info.viewportEndOffset - info.afterContentPadding
        if (!whole) listState.animateScrollToItem(lazyIndex, -margin)
    }
    val drag = remember { ItemDragState(listState) }
    ItemDragBox(
        drag,
        listState,
        rows,
        onHandleTouched,
        onDrop,
        modifier,
        lifted = { item, place -> ItemRow(item, ways, null, {}, {}, {}, null, null, place) },
    ) {
        LazyColumn(
            Modifier.fillMaxSize().testTag("produits").cardsBehindProducts(listState, rows, colors.card, colors.dark),
            state = listState,
            contentPadding = PaddingValues(start = ScreenMargin, end = ScreenMargin, top = 2.dp, bottom = 20.dp),
        ) {
            if (hint) item(key = "aide") { LongPressHint(Modifier.animateItem()) }
            if (allTaken) item(key = "fini") { AllTaken(Modifier.animateItem()) }
            items(rows, key = { it.key }, contentType = { it::class }) { row ->
                when (row) {
                    is ListRow.Title -> CategoryTitle(row, drag.entering(row.category.id), { onFold(row.category.id) }, Modifier.animateItem())
                    is ListRow.Product -> {
                        val id = row.item.id
                        val mates = if (row.item.checked) emptyList() else drag.neighbours(id)
                        val index = mates.indexOf(id)
                        val category = row.card.takeIf { it != 0L }
                        val lifted = drag.item?.id == id

                        fun place(after: Long?) {
                            onDrop(row.item, ItemDrop(category, after))
                        }
                        ItemRow(
                            row.item,
                            ways,
                            bounce = reveal?.takeIf { it.id == id },
                            onToggle = { onToggle(row.item) },
                            onTouchedForNothing = { onTouchedForNothing(row.item) },
                            onOpen = { onOpen(row.item) },
                            onUp = { place(mates.getOrNull(index - 2)) }.takeIf { index > 0 },
                            onDown = { place(mates[index + 1]) }.takeIf { index in 0 until mates.lastIndex },
                            // Posée par le doigt, elle est déjà à sa place : elle n'y glisse pas une seconde fois.
                            modifier = if (lifted) Modifier.alpha(0f) else Modifier.animateItem(),
                        )
                    }
                }
            }
            item(key = "supprimer") {
                BigButton(
                    if (checked == 0) {
                        stringResource(R.string.clear_none)
                    } else {
                        pluralStringResource(R.plurals.clear_checked, checked, checked)
                    },
                    onClear,
                    Modifier.animateItem().padding(top = 18.dp),
                    background = Color.Transparent,
                    color = if (checked == 0) colors.secondary else colors.danger,
                    dimmed = checked == 0,
                    border = colors.line,
                )
            }
        }
    }
}

/** US-10 et US-12 : le titre d'une catégorie terminée se touche pour déplier ses produits. */
@Composable
private fun CategoryTitle(row: ListRow.Title, target: Boolean, onFold: () -> Unit, modifier: Modifier) {
    val colors = CabasTheme.colors
    val turn by animateFloatAsState(if (row.open) 180f else 0f, tween(300))
    val state = stringResource(if (row.open) R.string.unfolded else R.string.folded)
    Row(
        modifier
            .padding(top = if (row.first) 0.dp else 14.dp)
            .fillMaxWidth()
            .clip(FieldShape)
            .background(if (target) colors.accent else Color.Transparent)
            .then(
                if (row.done) {
                    Modifier
                        .clickable(role = Role.Button, onClick = onFold)
                        .semantics { stateDescription = state }
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) { heading() }
            .heightIn(min = 48.dp)
            .padding(start = 6.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val color = when {
            target -> colors.onAccent
            row.done -> colors.secondary
            else -> colors.text
        }
        CategoryIcon(row.category, Modifier.alpha(if (row.done) 0.6f else 1f))
        Text(row.category.name, Modifier.weight(1f), color = color, fontWeight = FontWeight.Bold)
        if (row.done) {
            Image(painterResource(R.drawable.ic_done), null, Modifier.size(20.dp))
            Text(stringResource(R.string.category_done), color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Icon(painterResource(R.drawable.ic_unfold), null, Modifier.rotate(turn), tint = color)
        }
    }
}

/** Une seule carte derrière les produits d'une même catégorie, qui bougent librement par-dessus. */
private fun Modifier.cardsBehindProducts(
    state: LazyListState,
    rows: List<ListRow>,
    color: Color,
    dark: Boolean,
): Modifier {
    val products = rows.filterIsInstance<ListRow.Product>().associateBy { it.key }
    return drawBehind {
        val info = state.layoutInfo
        val radius = 16.dp.toPx()
        val side = ScreenMargin.toPx()
        val paint = cardPaint(color, dark)
        val cards = info.visibleItemsInfo
            .mapNotNull { shown -> products[shown.key]?.let { it to shown } }
            .groupBy { (product, _) -> product.card }
        clipRect {
            cards.values.forEach { visible ->
                // Le début ou la fin d'une carte hors de l'écran ne montre pas d'angle arrondi.
                val top = visible.minOf { it.second.offset } - if (visible.any { it.first.first }) 0f else 2 * radius
                val bottom = visible.maxOf { it.second.offset + it.second.size } + if (visible.any { it.first.last }) 0f else 2 * radius
                val start = info.beforeContentPadding
                drawContext.canvas.nativeCanvas
                    .drawRoundRect(side, start + top, size.width - side, start + bottom, radius, radius, paint)
            }
        }
    }
}

@Composable
private fun AllTaken(modifier: Modifier) {
    val colors = CabasTheme.colors
    val scale = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, pop) }
    Row(
        modifier
            .padding(bottom = 14.dp)
            .fillMaxWidth()
            .background(colors.accent, CardShape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Image(
            painterResource(R.drawable.ic_done),
            null,
            Modifier.size(40.dp).graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
        )
        Column {
            Text(
                stringResource(R.string.all_taken),
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onAccent,
            )
            Text(stringResource(R.string.back_home), fontSize = 15.sp, color = colors.onAccent)
        }
    }
}

private val pop = keyframes<Float> {
    durationMillis = 350
    0.6f at 0
    1.18f at 210
    1f at 350
}

@Composable
private fun ItemRow(
    item: ListItem,
    ways: CheckWays,
    bounce: Reveal?,
    onToggle: () -> Unit,
    onTouchedForNothing: () -> Unit,
    onOpen: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    modifier: Modifier,
) {
    val colors = CabasTheme.colors
    val textColor = if (item.checked) colors.secondary else colors.text
    val decoration = if (item.checked) TextDecoration.LineThrough else null
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bounce) {
        if (bounce == null) return@LaunchedEffect
        scale.snapTo(0.94f)
        scale.animateTo(1f, keyframes {
            durationMillis = 380
            0.94f at 0
            1.03f at 266
            1f at 380
        })
    }
    val slide = rememberSlide(item.checked, onToggle)
    // En glissant seulement, la lecture d'écran garde un moyen de cocher.
    val checkLabel = stringResource(if (item.checked) R.string.uncheck else R.string.check)
    val otherWay = if (ways.touch) null else CustomAccessibilityAction(checkLabel) { onToggle(); true }
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.card)
            .then(if (ways.slide) slide.gesture else IgnoreSlides),
    ) {
        if (slide.moving) SlideBackground(slide, Modifier.matchParentSize())
        Row(
            Modifier.offset { IntOffset(slide.distance.roundToInt(), 0) }.clip(CardShape).background(colors.card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                // Toute la ligne coche, sauf la poignée. L'appui long, avec sa vibration, ouvre la page du produit.
                Modifier
                    .weight(1f)
                    .combinedClickable(
                        role = Role.Checkbox,
                        onLongClickLabel = stringResource(R.string.edit),
                        onLongClick = onOpen,
                        onClick = if (ways.touch) onToggle else onTouchedForNothing,
                    )
                    .moveActions(onUp, onDown, otherWay)
                    .semantics { toggleableState = ToggleableState(item.checked) }
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckBox(item.checked, boxed = ways.touch)
                Row(
                    Modifier
                        .weight(1f)
                        .padding(start = 2.dp, end = if (item.checked) 16.dp else 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val name = @Composable { place: Modifier ->
                        Text(item.name, place, color = textColor, fontSize = 18.sp, lineHeight = 24.sp, textDecoration = decoration)
                    }
                    val quantity = @Composable { place: Modifier, align: TextAlign ->
                        if (item.quantity.isNotEmpty()) {
                            Text(
                                item.quantity,
                                place,
                                color = colors.secondary,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                textAlign = align,
                                textDecoration = decoration,
                            )
                        }
                    }
                    // En gros texte, la quantité à côté couperait les noms en plein mot.
                    if (isBigText()) {
                        Column(Modifier.weight(1f)) {
                            name(Modifier)
                            quantity(Modifier, TextAlign.Start)
                        }
                    } else {
                        name(Modifier.weight(1f))
                        quantity(Modifier.widthIn(max = 112.dp), TextAlign.End)
                    }
                }
            }
            if (!item.checked) DragHandle(Modifier.testTag("deplacer-${item.name}"))
        }
    }
}

@Composable
private fun CheckBox(checked: Boolean, boxed: Boolean) {
    val colors = CabasTheme.colors
    val scale = remember { Animatable(1f) }
    val before = remember { booleanArrayOf(checked) }
    LaunchedEffect(checked) {
        if (checked && !before[0]) {
            scale.snapTo(0.6f)
            scale.animateTo(1f, pop)
        }
        before[0] = checked
    }
    // En glissant seulement, il n'y a rien à toucher : la case n'apparaît que cochée.
    if (!boxed && !checked) {
        Spacer(Modifier.width(16.dp))
        return
    }
    Box(
        Modifier.size(width = 52.dp, height = 56.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Image(
                painterResource(R.drawable.ic_checked),
                null,
                Modifier.size(28.dp).graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            )
        } else {
            Box(Modifier.size(28.dp).border(2.dp, colors.secondary, RoundedCornerShape(8.dp)))
        }
    }
}
