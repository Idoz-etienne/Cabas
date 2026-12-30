package fr.cabas.courses.ui.list

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.cabas.core.Slide
import fr.cabas.courses.R
import fr.cabas.courses.ui.theme.CabasTheme
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** US-21 : écart d'un produit que l'on glisse. */
@Stable
internal class SlideState(private val scope: CoroutineScope) {
    private val shift = Animatable(0f)
    private var width by mutableFloatStateOf(0f)
    private var returning: Job? = null

    val distance: Float get() = shift.value
    val moving by derivedStateOf { shift.value != 0f }
    val toRight by derivedStateOf { shift.value > 0f }

    /** Le produit changera si le doigt se lève maintenant. */
    val enough by derivedStateOf { Slide.changes(shift.value, width) }

    lateinit var gesture: Modifier
        private set

    fun listen(checked: () -> Boolean, onChange: () -> Unit) {
        gesture = Modifier.pointerInput(this) {
            var total = 0f
            detectHorizontalDragGestures(
                onDragStart = {
                    returning?.cancel()
                    width = size.width.toFloat()
                    total = 0f
                },
                onDragEnd = {
                    if (Slide.changes(Slide.limit(total, checked()), width)) onChange()
                    comeBack()
                },
                onDragCancel = ::comeBack,
            ) { change, amount ->
                change.consume()
                total += amount
                val place = Slide.limit(total, checked())
                scope.launch { shift.snapTo(place) }
            }
        }
    }

    private fun comeBack() {
        returning = scope.launch { shift.animateTo(0f, tween(200)) }
    }
}

@Composable
internal fun rememberSlide(checked: Boolean, onChange: () -> Unit): SlideState {
    val scope = rememberCoroutineScope()
    val now by rememberUpdatedState(checked)
    val change by rememberUpdatedState(onChange)
    return remember { SlideState(scope).apply { listen({ now }, { change() }) } }
}

/**
 * Sans le réglage, glisser un produit ne fait rien : sinon, lever le doigt au bout du geste le cocherait.
 * La marge laisse passer un toucher un peu tremblant.
 */
internal val IgnoreSlides = Modifier.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (abs(change.position.x - down.position.x) > 24.dp.toPx()) change.consume()
            if (!change.pressed) break
        }
    }
}

/** Ce que le produit découvre en glissant : ce qu'il va devenir. Vert dès que c'est assez loin pour le cocher. */
@Composable
internal fun SlideBackground(slide: SlideState, modifier: Modifier) {
    val colors = CabasTheme.colors
    val taken = slide.toRight
    val green = taken && slide.enough
    val ink = if (green) colors.onAccent else colors.text
    Row(
        modifier
            .clearAndSetSemantics {}
            .background(if (green) colors.done else colors.chip)
            .graphicsLayer { alpha = (abs(slide.distance) / 110.dp.toPx()).coerceAtMost(1f) }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, if (taken) Alignment.Start else Alignment.End),
    ) {
        Icon(painterResource(if (taken) R.drawable.ic_taken else R.drawable.ic_back_to_buy), null, tint = ink)
        Text(stringResource(if (taken) R.string.slide_taken else R.string.slide_to_buy), color = ink, fontWeight = FontWeight.Bold)
    }
}
