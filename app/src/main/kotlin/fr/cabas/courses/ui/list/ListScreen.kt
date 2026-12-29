package fr.cabas.courses.ui.list

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.core.AddDecision
import fr.cabas.core.ListItem
import fr.cabas.core.ShoppingList
import fr.cabas.courses.R
import fr.cabas.courses.data.HelpPreference
import fr.cabas.courses.data.ItemRepository
import fr.cabas.courses.data.StoreRepository
import fr.cabas.courses.ui.common.BigButton
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.ConfirmDialog
import fr.cabas.courses.ui.common.FieldShape
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Rien ne bouge sous le doigt tant que les appuis s'enchaînent. */
private const val SETTLE_MS = 900L

/** US-04, US-05 et US-07 */
@Composable
fun ListScreen(
    stores: StoreRepository,
    repository: ItemRepository,
    help: HelpPreference,
    storeId: Long,
    onBack: () -> Unit,
    onEditStore: () -> Unit,
    onOpenItem: (Long) -> Unit,
) {
    val messenger = LocalMessenger.current
    val scope = rememberCoroutineScope()
    val store by remember(storeId) { stores.store(storeId) }.collectAsStateWithLifecycle(initialValue = null)
    val listState = rememberLazyListState()
    var shown by remember { mutableStateOf<List<ListItem>?>(null) }
    var settling by remember { mutableStateOf(emptySet<Long>()) }
    val settleJob = remember { arrayOfNulls<Job>(1) }
    var reveal by remember { mutableStateOf<Reveal?>(null) }
    var clearing by rememberSaveable { mutableStateOf(false) }
    var hint by rememberSaveable { mutableStateOf(!help.longPressKnown) }
    // L'aide s'efface sous les yeux, au retour de la page du produit.
    LifecycleResumeEffect(Unit) {
        if (help.longPressKnown) hint = false
        onPauseOrDispose {}
    }

    LaunchedEffect(storeId) {
        combine(repository.items(storeId), snapshotFlow { settling }) { items, waiting ->
            ShoppingList.order(items, waiting)
        }.collect { next ->
            // Sans cela, la liste suivrait le premier produit visible quand il descend.
            if (shown?.map { it.id } != next.map { it.id }) {
                listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            }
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
        scope.launch { repository.setChecked(item.id, check) }
    }

    fun add(name: String, quantity: String) {
        scope.launch {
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

    val items = shown
    val checked = items.orEmpty().count { it.checked }
    val allTaken = !items.isNullOrEmpty() && items.all { it.checked && it.id !in settling }

    Screen(footer = { AddBar(::add) }) {
        Header(store?.name.orEmpty(), onBack, stringResource(R.string.edit), onEditStore)
        if (!items.isNullOrEmpty()) LongPressHint(hint)
        when {
            items == null -> Unit
            items.isEmpty() -> Text(
                stringResource(R.string.list_empty),
                Modifier.fillMaxWidth().padding(horizontal = 44.dp, vertical = 64.dp),
                color = CabasTheme.colors.secondary,
                textAlign = TextAlign.Center,
            )
            else -> Items(
                items,
                listState,
                allTaken,
                checked,
                reveal,
                onToggle = ::toggle,
                onOpen = {
                    help.longPressKnown = true
                    onOpenItem(it.id)
                },
                onClear = { if (checked == 0) messenger.show(R.string.clear_none_why) else clearing = true },
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (clearing && checked > 0) {
        ConfirmDialog(
            title = pluralStringResource(R.plurals.clear_title, checked, checked),
            body = pluralStringResource(R.plurals.clear_body, checked, store?.name.orEmpty()),
            confirm = stringResource(R.string.delete),
            cancel = stringResource(R.string.keep),
            onConfirm = {
                clearing = false
                scope.launch { repository.deleteChecked(storeId) }
            },
            onCancel = { clearing = false },
        )
    }
}

@Composable
private fun LongPressHint(visible: Boolean) {
    AnimatedVisibility(
        visible,
        exit = fadeOut(tween(300, delayMillis = 300)) + shrinkVertically(tween(300, delayMillis = 450)),
    ) {
        Text(
            stringResource(R.string.long_press_hint),
            Modifier
                .padding(start = ScreenMargin, end = ScreenMargin, bottom = 12.dp)
                .fillMaxWidth()
                .background(CabasTheme.colors.chip, FieldShape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            fontSize = 15.sp,
        )
    }
}

/** Produit à montrer après un ajout. Une nouvelle instance relance l'animation. */
private class Reveal(val id: Long)

@Composable
private fun Items(
    items: List<ListItem>,
    listState: LazyListState,
    allTaken: Boolean,
    checked: Int,
    reveal: Reveal?,
    onToggle: (ListItem) -> Unit,
    onOpen: (ListItem) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier,
) {
    val colors = CabasTheme.colors
    val margin = with(LocalDensity.current) { 80.dp.roundToPx() }
    val ids = items.map { it.id }
    LaunchedEffect(reveal, reveal != null && reveal.id in ids) {
        val index = ids.indexOf(reveal?.id ?: return@LaunchedEffect)
        if (index < 0) return@LaunchedEffect
        val lazyIndex = index + if (allTaken) 1 else 0
        val info = listState.layoutInfo
        val visible = info.visibleItemsInfo.firstOrNull { it.key == reveal.id }
        val whole = visible != null && visible.offset >= 0 && visible.offset + visible.size <= info.viewportEndOffset - info.afterContentPadding
        if (!whole) listState.animateScrollToItem(lazyIndex, -margin)
    }
    LazyColumn(
        modifier.fillMaxSize().cardBehindItems(listState, colors.card, colors.dark),
        state = listState,
        contentPadding = PaddingValues(start = ScreenMargin, end = ScreenMargin, top = 2.dp, bottom = 20.dp),
    ) {
        if (allTaken) item(key = "fini") { AllTaken(Modifier.animateItem()) }
        itemsIndexed(items, key = { _, item -> item.id }) { _, item ->
            ItemRow(
                item,
                bounce = reveal?.takeIf { it.id == item.id },
                onToggle = { onToggle(item) },
                onOpen = { onOpen(item) },
                modifier = Modifier.animateItem(),
            )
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

/** Une seule carte derrière tous les produits, qui bougent librement par-dessus. */
private fun Modifier.cardBehindItems(state: LazyListState, color: Color, dark: Boolean) = drawBehind {
    val info = state.layoutInfo
    val rows = info.visibleItemsInfo.filter { it.key is Long }
    if (rows.isEmpty()) return@drawBehind
    val radius = 16.dp.toPx()
    val before = info.beforeContentPadding
    val shift = if (info.visibleItemsInfo.any { it.key == "fini" }) 1 else 0
    val firstShown = rows.first().index == shift
    val lastShown = info.visibleItemsInfo.any { it.key == "supprimer" }
    val top = before + rows.minOf { it.offset } - if (firstShown) 0f else 2 * radius
    val bottom = before + rows.maxOf { it.offset + it.size } + if (lastShown) 0f else 2 * radius
    val side = ScreenMargin.toPx()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        val shadow = if (dark) Color.Black.copy(alpha = 0.4f) else colorShadow
        setShadowLayer(2.dp.toPx(), 0f, 1.dp.toPx(), shadow.toArgb())
    }
    clipRect {
        drawContext.canvas.nativeCanvas.drawRoundRect(side, top, size.width - side, bottom, radius, radius, paint)
    }
}

private val colorShadow = Color(0x292F3A4F)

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
    bounce: Reveal?,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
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
    Row(
        modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.card)
            // Toute la ligne coche. L'appui long, avec sa vibration, ouvre la page du produit.
            .combinedClickable(
                role = Role.Checkbox,
                onLongClickLabel = stringResource(R.string.edit),
                onLongClick = onOpen,
                onClick = onToggle,
            )
            .semantics { toggleableState = ToggleableState(item.checked) }
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckBox(item.checked)
        Row(
            Modifier
                .weight(1f)
                .padding(start = 2.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                item.name,
                Modifier.weight(1f),
                color = textColor,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                textDecoration = decoration,
            )
            if (item.quantity.isNotEmpty()) {
                Text(
                    item.quantity,
                    Modifier.widthIn(max = 112.dp),
                    color = colors.secondary,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.End,
                    textDecoration = decoration,
                )
            }
        }
    }
}

@Composable
private fun CheckBox(checked: Boolean) {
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
