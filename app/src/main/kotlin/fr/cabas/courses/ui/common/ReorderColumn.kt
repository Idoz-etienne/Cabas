package fr.cabas.courses.ui.common

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import fr.cabas.core.Reorder
import fr.cabas.courses.R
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

    /** Vrai tant qu'elle suit le doigt ou rejoint sa place : elle reste au-dessus des autres. */
    var lifted by mutableStateOf(false)
        private set
    private var placed = false
    private var held = false
    private var velocity = 0f
    private var gliding: Job? = null

    fun place(coordinates: LayoutCoordinates) {
        val now = coordinates.positionInParent().y
        height = coordinates.size.height
        if (placed && now != top) {
            shift += top - now
            if (!held) glide()
        }
        top = now
        placed = true
    }

    fun hold() {
        gliding?.cancel()
        velocity = 0f
        held = true
        lifted = true
    }

    /** Le doigt est levé. */
    fun release() {
        held = false
        glide()
    }

    /** Reprend la vitesse du trajet en cours : changer de place en route ne donne pas d'à-coup. */
    private fun glide() {
        gliding?.cancel()
        gliding = scope.launch {
            animate(shift, 0f, velocity, spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.5f)) { value, speed ->
                shift = value
                velocity = speed
            }
            velocity = 0f
            lifted = false
        }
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

/** Durée d'appui avant de saisir une poignée qui se trouve sous le doigt quand on fait défiler la page. */
private const val HOLD_MS = 200L

/**
 * US-18 et US-23 : colonne dont les lignes se déplacent par leur poignée. Un trait montre où la ligne sera posée.
 * [row] reçoit le geste à placer sur la poignée. [scroll] est le défilement de la page, qui suit le doigt près des bords.
 * Avec [onTap], la poignée se saisit après un court appui : un mouvement rapide fait défiler la page, un simple toucher
 * appelle [onTap].
 */
@Composable
fun <K : Any> ReorderColumn(
    order: List<K>,
    scroll: ScrollState,
    onOrder: (List<K>) -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    shape: Shape = FieldShape,
    onTap: (() -> Unit)? = null,
    row: @Composable (key: K, handle: Modifier) -> Unit,
) {
    val state = remember { DragState<K>() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val latest by rememberUpdatedState(order)
    val save by rememberUpdatedState(onOrder)
    val tap by rememberUpdatedState(onTap)
    val target by remember { derivedStateOf { state.after(latest) } }
    var above by remember { mutableFloatStateOf(0f) }
    if (state.dragged != null) {
        ScrollNearEdges(
            finger = { state.finger + above - scroll.value },
            height = { scroll.viewportSize },
            scroll = scroll,
        ) { step ->
            // La valeur rendue par scrollBy compte deux fois les fractions de pixel : la ligne quitterait le doigt.
            val before = scroll.value
            scroll.scrollBy(step)
            val moved = scroll.value - before
            state.dragged?.let { state.rows[it] }?.let { it.shift += moved }
            state.finger += moved
        }
    }

    fun drop(key: K, cancelled: Boolean) {
        val changed = Reorder.move(latest, key, state.after(latest))
        state.dragged = null
        if (!cancelled && changed != latest) save(changed)
        state.rows[key]?.release()
    }

    // [above] : ce qui précède la colonne dans la page.
    Box(Modifier.onPlaced { above = it.positionInParent().y }.then(modifier)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            order.forEach { key ->
                key(key) {
                    val place = remember { Row(scope).also { state.rows[key] = it } }
                    Box(
                        Modifier
                            .zIndex(if (state.dragged == key) 2f else if (place.lifted) 1f else 0f)
                            .onPlaced(place::place)
                            .offset { IntOffset(0, place.shift.roundToInt()) }
                            .then(if (place.lifted) Modifier.lifted(shape) else Modifier),
                    ) {
                        row(
                            key,
                            Modifier.pointerInput(key) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    val onlyTouched = tap
                                    if (onlyTouched == null) down.consume() else if (!held(down.id, onlyTouched)) return@awaitEachGesture
                                    place.hold()
                                    // La poignée est au milieu de la ligne, plus haute qu'elle en gros texte.
                                    state.finger = place.top + place.shift + (place.height - size.height) / 2f + down.position.y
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
                    // Au milieu de l'intervalle entre deux lignes, et au-dessus de la première.
                    val gap = spacing.toPx() / 2
                    val y = target?.let { state.rows[it] }?.let { it.top + it.height + gap } ?: -gap
                    IntOffset(0, y.roundToInt() - 2.dp.roundToPx())
                },
            )
        }
    }
}

/** L'ordre affiché par une [ReorderColumn], et les mêmes déplacements sans glisser, pour la lecture d'écran. */
class ChosenOrder(val ids: List<Long>, val change: (List<Long>) -> Unit) {
    /** Vide en première place. */
    fun up(id: Long): (() -> Unit)? {
        val index = ids.indexOf(id)
        return { change(Reorder.move(ids, id, ids.getOrNull(index - 2))) }.takeIf { index > 0 }
    }

    /** Vide en dernière place. */
    fun down(id: Long): (() -> Unit)? {
        val index = ids.indexOf(id)
        return { change(Reorder.move(ids, id, ids[index + 1])) }.takeIf { index < ids.lastIndex }
    }
}

/** L'ordre choisi s'affiche sans attendre qu'il soit enregistré, et sans revenir en arrière entre deux enregistrements. */
@Composable
fun rememberChosenOrder(saved: List<Long>, onOrder: (List<Long>) -> Unit): ChosenOrder {
    var mine by remember { mutableStateOf<List<Long>?>(null) }
    return ChosenOrder(Reorder.show(saved, mine)) {
        mine = it
        onOrder(it)
    }
}

/** Vrai si le doigt reste posé sans bouger. Sinon le geste est laissé à la page, qui défile. */
suspend fun AwaitPointerEventScope.held(pointer: PointerId, onTap: () -> Unit): Boolean {
    var moved = 0f
    val given = withTimeoutOrNull(HOLD_MS) {
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == pointer } ?: break
            if (change.changedToUp()) {
                change.consume()
                onTap()
                break
            }
            moved += change.positionChange().getDistance()
            if (change.isConsumed || moved > viewConfiguration.touchSlop) break
        }
    }
    return given == null
}

/** La bordure la détache des autres en thème sombre, où l'ombre ne se voit pas. */
@Composable
fun Modifier.lifted(shape: Shape) = shadow(8.dp, shape)
    .background(CabasTheme.colors.card, shape)
    .border(1.dp, CabasTheme.colors.line, shape)

@Composable
fun DropLine(modifier: Modifier) =
    Box(modifier.fillMaxWidth().height(4.dp).background(CabasTheme.colors.accentLine, RoundedCornerShape(2.dp)))

val HandleWidth = 48.dp

/** Six points. [modifier] porte le geste reçu de [ReorderColumn]. */
@Composable
fun DragHandle(modifier: Modifier = Modifier) = Box(modifier.size(HandleWidth, 56.dp), contentAlignment = Alignment.Center) {
    Icon(painterResource(R.drawable.ic_drag), null, Modifier.size(16.dp, 20.dp), tint = CabasTheme.colors.secondary)
}

/** Sans voir l'écran, on ne peut pas viser la poignée : les mêmes gestes sont proposés par la lecture d'écran. */
@Composable
fun Modifier.moveActions(
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    other: CustomAccessibilityAction? = null,
): Modifier {
    val up = stringResource(R.string.move_up)
    val down = stringResource(R.string.move_down)
    val actions = listOfNotNull(
        other,
        onUp?.let { CustomAccessibilityAction(up) { it(); true } },
        onDown?.let { CustomAccessibilityAction(down) { it(); true } },
    )
    return semantics { customActions = actions }
}
