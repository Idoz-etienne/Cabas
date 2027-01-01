package fr.cabas.courses.ui.list

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.cabas.core.Category
import fr.cabas.core.ListGroup
import fr.cabas.core.ListItem
import fr.cabas.courses.R
import fr.cabas.courses.data.CheckWays
import fr.cabas.courses.ui.common.BigButton
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.CategoryIcon
import fr.cabas.courses.ui.common.FieldShape
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.common.bandGap
import fr.cabas.courses.ui.common.cardPaint
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.Job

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

internal fun rowsOf(groups: List<ListGroup>, unfolded: List<Long>): List<ListRow> = buildList {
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

/** Toute la liste, avec ce qui la précède et la suit. */
@Composable
internal fun ListRows(
    rows: List<ListRow>,
    listState: LazyListState,
    drag: ItemDragState,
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
            contentPadding = PaddingValues(start = ScreenMargin, end = ScreenMargin, top = 2.dp + bandGap(), bottom = 20.dp),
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
