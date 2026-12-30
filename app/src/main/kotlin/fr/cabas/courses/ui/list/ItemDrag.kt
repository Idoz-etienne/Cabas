package fr.cabas.courses.ui.list

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import fr.cabas.core.ListItem
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.DropLine
import fr.cabas.courses.ui.common.HandleWidth
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.common.held
import fr.cabas.courses.ui.common.lifted
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Où un produit sera posé : après [after], ou en tête de [category]. Sans catégorie : en haut de la liste. */
data class ItemDrop(val category: Long?, val after: Long?)

/**
 * US-19 et US-20 : le produit saisi quitte la liste et suit le doigt par-dessus. Le geste est suivi par le cadre de la liste,
 * car sa ligne d'origine peut disparaître pendant le défilement.
 */
@Stable
class ItemDragState(private val list: LazyListState) {
    internal var rows by mutableStateOf<List<ListRow>>(emptyList())

    /** Produit soulevé. Sa ligne reste vide jusqu'à ce qu'il soit posé. */
    var item by mutableStateOf<ListItem?>(null)
        internal set

    /** Faux quand le produit rejoint sa place, doigt levé. */
    internal var following by mutableStateOf(false)
    internal var finger by mutableFloatStateOf(0f)
    internal var top by mutableFloatStateOf(0f)

    private val info get() = list.layoutInfo

    /** Haut d'une ligne visible, dans le cadre. */
    private fun LazyListItemInfo.top() = (offset + info.beforeContentPadding).toFloat()

    internal fun topOf(id: Long): Float? = info.visibleItemsInfo.firstOrNull { it.key == id }?.top()

    /** Le produit à acheter à cette hauteur. */
    internal fun at(y: Float): ListItem? {
        val key = info.visibleItemsInfo.firstOrNull { y >= it.top() && y < it.top() + it.size }?.key
        return rows.firstNotNullOfOrNull { row -> (row as? ListRow.Product)?.item?.takeIf { it.id == key && !it.checked } }
    }

    /** La dernière ligne dépassée par le doigt : un titre, ou un produit à acheter dépassé de moitié. */
    private fun passed(): ListRow? {
        val visible = info.visibleItemsInfo.associateBy { it.key }
        val stops = rows.filter { it is ListRow.Title || it is ListRow.Product && !it.item.checked && it.item.id != item?.id }
        val seen = stops.filter { it.key in visible }
        val last = seen.lastOrNull { row ->
            val shown = visible.getValue(row.key)
            finger > shown.top() + if (row is ListRow.Title) 0 else shown.size / 2
        }
        // Rien au-dessus à l'écran : la ligne qui précède, cachée par le défilement.
        return last ?: stops.takeWhile { it.key !in visible }.lastOrNull().takeIf { seen.isNotEmpty() }
    }

    private fun category(product: ListRow.Product): Long? = product.card.takeIf { it != 0L }

    internal val drop: ItemDrop?
        get() = when (val row = passed()) {
            is ListRow.Title -> ItemDrop(row.category.id, null)
            is ListRow.Product -> ItemDrop(category(row), row.item.id)
            // Au-dessus de tout : en tête de la première catégorie, ou des produits sans catégorie.
            null -> when (val first = rows.firstOrNull()) {
                is ListRow.Title -> ItemDrop(first.category.id, null)
                is ListRow.Product -> ItemDrop(category(first), null)
                null -> null
            }
        }

    /** Vrai pour la catégorie où le produit arriverait, si ce n'est pas déjà la sienne. */
    fun entering(category: Long): Boolean {
        val moved = item?.takeIf { following } ?: return false
        return drop?.category == category && rows.none { it is ListRow.Product && it.item.id == moved.id && it.card == category }
    }

    /** Hauteur du trait d'arrivée. */
    internal val line: Float
        get() {
            val row = passed() ?: rows.firstOrNull() ?: return 0f
            val shown = info.visibleItemsInfo.firstOrNull { it.key == row.key } ?: return 0f
            val above = row is ListRow.Product && passed() == null
            return shown.top() + if (above) 0 else shown.size
        }

    /** Les produits à acheter de la même carte. */
    internal fun neighbours(id: Long): List<Long> {
        val card = rows.filterIsInstance<ListRow.Product>().firstOrNull { it.item.id == id }?.card
        return rows.filterIsInstance<ListRow.Product>().filter { it.card == card && !it.item.checked }.map { it.item.id }
    }

    /** Vrai si [drop] laisse [id] où il est. */
    internal fun same(id: Long, drop: ItemDrop): Boolean {
        val product = rows.filterIsInstance<ListRow.Product>().firstOrNull { it.item.id == id } ?: return true
        val mates = neighbours(id)
        return category(product) == drop.category && mates.getOrNull(mates.indexOf(id) - 1) == drop.after
    }
}

/**
 * [onDrop] rend le travail à attendre avant que le produit rejoigne sa place, ou rien s'il y retourne.
 * [lifted] dessine le produit soulevé.
 */
@Composable
internal fun ItemDragBox(
    state: ItemDragState,
    list: LazyListState,
    rows: List<ListRow>,
    onTap: () -> Unit,
    onDrop: (ListItem, ItemDrop) -> Job?,
    modifier: Modifier,
    lifted: @Composable (ListItem, Modifier) -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    state.rows = rows
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val tap by rememberUpdatedState(onTap)
    val dropped by rememberUpdatedState(onDrop)

    fun release(item: ListItem, cancelled: Boolean) {
        val drop = state.drop
        state.following = false
        val before = state.rows
        val saving = if (cancelled || drop == null || state.same(item.id, drop)) null else dropped(item, drop)
        scope.launch {
            if (saving != null) {
                saving.join()
                withTimeoutOrNull(500) { snapshotFlow { state.rows }.first { it != before } }
                // La liste a besoin d'une image pour connaître la nouvelle place.
                repeat(2) { withFrameNanos {} }
            }
            state.topOf(item.id)?.let { place -> animate(state.top, place, animationSpec = tween(200)) { value, _ -> state.top = value } }
            state.item = null
        }
    }

    Box(
        modifier.pointerInput(state) {
            val end = size.width - ScreenMargin.toPx()
            val handle = end - HandleWidth.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (state.item != null || down.position.x !in handle..end) return@awaitEachGesture
                if (state.at(down.position.y) == null || !held(down.id) { tap() }) return@awaitEachGesture
                // La liste a pu changer pendant l'appui.
                val item = state.at(down.position.y) ?: return@awaitEachGesture
                state.finger = down.position.y
                state.top = state.topOf(item.id) ?: return@awaitEachGesture
                state.item = item
                state.following = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                var finished = false
                try {
                    while (true) {
                        // Avant la liste, qui défilerait.
                        val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                        val change = changes.firstOrNull { it.id == down.id } ?: break
                        val dy = change.position.y - state.finger
                        changes.forEach { it.consume() }
                        if (change.changedToUpIgnoreConsumed()) {
                            finished = true
                            break
                        }
                        state.finger += dy
                        state.top += dy
                    }
                } finally {
                    release(item, cancelled = !finished)
                }
            }
        },
    ) {
        content()
        state.item?.let { item ->
            // La ligne d'origine reste seule lue par la lecture d'écran.
            lifted(item, Modifier.clearAndSetSemantics {}.padding(horizontal = ScreenMargin).offset { IntOffset(0, state.top.roundToInt()) }.lifted(CardShape))
            if (state.following) {
                DropLine(Modifier.padding(horizontal = ScreenMargin).offset { IntOffset(0, state.line.roundToInt() - 2.dp.roundToPx()) })
            }
        }
    }
    ScrollNearEdges(state, list)
}

/** Fait défiler la liste tant que le doigt reste près du haut ou du bas. */
@Composable
private fun ScrollNearEdges(state: ItemDragState, list: LazyListState) {
    if (!state.following) return
    val density = LocalDensity.current
    val direction by remember {
        derivedStateOf {
            val edge = with(density) { 56.dp.toPx() }
            when {
                state.finger < edge && list.canScrollBackward -> -1
                state.finger > list.layoutInfo.viewportSize.height - edge && list.canScrollForward -> 1
                else -> 0
            }
        }
    }
    LaunchedEffect(direction) {
        val step = with(density) { 7.dp.toPx() } * direction
        while (direction != 0) {
            withFrameNanos {}
            list.scrollBy(step)
        }
    }
}
