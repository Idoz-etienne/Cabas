package fr.cabas.courses.ui.common

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first

/** Vitesse du défilement quand le doigt est tout au bord, en dp par seconde. */
private const val FULL_SPEED = 420f

/** Temps pour atteindre la vitesse voulue, en secondes : le défilement démarre en douceur. */
private const val RAMP = 0.25f

/** Une image en retard ne fait pas bondir la page. */
private const val LONGEST_FRAME = 0.032f

/**
 * Fait défiler tant que le doigt reste près du haut ou du bas, d'autant plus vite qu'il est proche du bord. Saisir un élément
 * déjà près du bord ne fait rien défiler : il faut d'abord aller vers ce bord.
 * [finger] et [height] : hauteurs dans la zone visible. [by] défile du nombre de pixels donné.
 */
@Composable
fun ScrollNearEdges(finger: () -> Float, height: () -> Int, scroll: ScrollableState, by: suspend (Float) -> Unit) {
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        val edge = with(density) { 56.dp.toPx() }
        val slack = with(density) { 8.dp.toPx() }
        val full = with(density) { FULL_SPEED.dp.toPx() }
        var highest = finger()
        var lowest = highest

        fun goal(): Float {
            val y = finger()
            highest = minOf(highest, y)
            lowest = maxOf(lowest, y)
            val wanted = edgeSpeed(y, height().toFloat(), edge)
            return when {
                wanted < 0 && scroll.canScrollBackward && y < lowest - slack -> wanted * full
                wanted > 0 && scroll.canScrollForward && y > highest + slack -> wanted * full
                else -> 0f
            }
        }

        while (true) {
            snapshotFlow(::goal).first { it != 0f }
            var speed = 0f
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val seconds = ((now - last) / 1e9f).coerceIn(0f, LONGEST_FRAME)
                last = now
                val goal = goal()
                if (goal == 0f) break
                val change = full * seconds / RAMP
                speed += (goal - speed).coerceIn(-change, change)
                by(speed * seconds)
            }
        }
    }
}

/** De -1, tout en haut, à 1, tout en bas. Nul loin des bords. */
internal fun edgeSpeed(y: Float, height: Float, edge: Float): Float = when {
    y < edge -> -((edge - y) / edge).coerceAtMost(1f)
    y > height - edge -> ((y - height + edge) / edge).coerceAtMost(1f)
    else -> 0f
}
