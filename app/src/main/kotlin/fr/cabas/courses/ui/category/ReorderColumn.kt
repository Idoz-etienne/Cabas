package fr.cabas.courses.ui.category

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import fr.cabas.core.Reorder
import fr.cabas.courses.ui.common.FieldShape
import fr.cabas.courses.ui.theme.CabasTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Une ligne : sa place dans la colonne et son écart, quand elle suit le doigt ou rejoint sa nouvelle place. */
private class Row(private val scope: CoroutineScope) {
    var top = 0f
    var height = 0
    var shift by mutableFloatStateOf(0f)
    private var placed = false
    private var gliding: Job? = null

    fun place(coordinates: LayoutCoordinates) {
        val now = coordinates.positionInParent().y
        height = coordinates.size.height
        if (placed && now != top) {
            shift += top - now
            glide()
        }
        top = now
        placed = true
    }

    fun hold() {
        gliding?.cancel()
    }

    fun glide() {
        gliding?.cancel()
        gliding = scope.launch { animate(shift, 0f, animationSpec = tween(300)) { value, _ -> shift = value } }
    }
}

@Stable
private class DragState<K : Any> {
    val rows = mutableMapOf<K, Row>()
    var dragged by mutableStateOf<K?>(null)

    /** Position du doigt dans la colonne. */
    var finger by mutableFloatStateOf(0f)

    fun after(order: List<K>): K? = order.lastOrNull { key ->
        key != dragged && rows[key]?.let { finger > it.top + it.height / 2 } == true
    }
}

/**
 * US-23 : colonne dont les lignes se déplacent par leur poignée. Un trait montre où la ligne sera posée.
 * [row] reçoit le geste à placer sur la poignée. [scroll] est le défilement de la page, qui suit le doigt près des bords.
 */
@Composable
fun <K : Any> ReorderColumn(
    order: List<K>,
    scroll: ScrollState,
    onOrder: (List<K>) -> Unit,
    modifier: Modifier = Modifier,
    row: @Composable (key: K, handle: Modifier) -> Unit,
) {
    val state = remember { DragState<K>() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val latest by rememberUpdatedState(order)
    val save by rememberUpdatedState(onOrder)
    val target by remember { derivedStateOf { state.after(latest) } }
    FollowFinger(state, scroll)

    fun drop(key: K, cancelled: Boolean) {
        val after = state.after(latest)
        state.dragged = null
        state.rows[key]?.glide()
        val changed = Reorder.move(latest, key, after)
        if (!cancelled && changed != latest) save(changed)
    }

    Box(modifier) {
        Column {
            order.forEach { key ->
                key(key) {
                    val place = remember { Row(scope).also { state.rows[key] = it } }
                    val dragged = state.dragged == key
                    Box(
                        Modifier
                            .zIndex(if (dragged) 1f else 0f)
                            .onPlaced(place::place)
                            .offset { IntOffset(0, place.shift.roundToInt()) }
                            .then(if (dragged) Modifier.lifted() else Modifier),
                    ) {
                        row(
                            key,
                            Modifier.pointerInput(key) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    down.consume()
                                    place.hold()
                                    // La poignée est au milieu de la ligne, plus haute qu'elle en gros texte.
                                    state.finger = place.top + (place.height - size.height) / 2f + down.position.y
                                    state.dragged = key
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    var finished = false
                                    try {
                                        finished = drag(down.id) {
                                            val dy = it.positionChange().y
                                            it.consume()
                                            place.shift += dy
                                            state.finger += dy
                                        }
                                    } finally {
                                        drop(key, cancelled = !finished)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
        if (state.dragged != null) {
            // Par-dessus la ligne soulevée, qui le cacherait.
            DropLine(
                Modifier.offset {
                    val y = target?.let { state.rows[it] }?.let { it.top + it.height } ?: 0f
                    IntOffset(0, y.roundToInt() - 2.dp.roundToPx())
                },
            )
        }
    }
}

/** La bordure la détache des autres en thème sombre, où l'ombre ne se voit pas. */
@Composable
private fun Modifier.lifted() = shadow(8.dp, FieldShape)
    .background(CabasTheme.colors.card, FieldShape)
    .border(1.dp, CabasTheme.colors.line, FieldShape)

@Composable
private fun DropLine(modifier: Modifier) =
    Box(modifier.fillMaxWidth().height(4.dp).background(CabasTheme.colors.accentLine, RoundedCornerShape(2.dp)))

/** Fait défiler la page tant que le doigt reste près du haut ou du bas. */
@Composable
private fun <K : Any> FollowFinger(state: DragState<K>, scroll: ScrollState) {
    val density = LocalDensity.current
    val dragged = state.dragged ?: return
    val direction by remember {
        derivedStateOf {
            val edge = with(density) { 56.dp.toPx() }
            val y = state.finger - scroll.value
            when {
                y < edge && scroll.canScrollBackward -> -1
                y > scroll.viewportSize - edge && scroll.canScrollForward -> 1
                else -> 0
            }
        }
    }
    LaunchedEffect(dragged, direction) {
        val step = with(density) { 7.dp.toPx() } * direction
        while (direction != 0) {
            withFrameNanos {}
            val moved = scroll.scrollBy(step)
            state.rows[dragged]?.let { it.shift += moved }
            state.finger += moved
        }
    }
}
