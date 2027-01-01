package fr.cabas.courses.ui.common

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.cabas.courses.ui.theme.CabasTheme

/** Marge en haut du contenu, pour qu'il ne touche pas le bandeau. Elle défile avec lui. */
@Composable
internal fun bandGap(): Dp = if (CabasTheme.colors.decor == null) 0.dp else 12.dp

/** US-25 : bandeau derrière l'en-tête, prolongé sous la barre d'état et jusqu'aux bords du téléphone. */
@Composable
fun Modifier.band(): Modifier {
    val color = CabasTheme.colors.decor?.band ?: return this
    val insets = WindowInsets.safeDrawing
    return drawBehind {
        val top = insets.getTop(this).toFloat()
        bleed(insets) { left, width -> drawRect(color, Offset(left, -top), Size(width, size.height + top)) }
    }
}

/** US-25 : bord clair du comptoir, en bas du contenu, derrière les cartes. */
@Composable
fun Modifier.counterEdge(): Modifier {
    val color = CabasTheme.colors.decor?.counterEdge ?: return this
    val insets = WindowInsets.safeDrawing
    return drawBehind {
        val height = 12.dp.toPx()
        bleed(insets) { left, width -> drawRect(color, Offset(left, size.height - height), Size(width, height)) }
    }
}

/** US-25 : comptoir derrière le pied d'écran, jusqu'au bas du téléphone. */
@Composable
fun Modifier.counter(): Modifier {
    val color = CabasTheme.colors.decor?.counter ?: return this
    val insets = WindowInsets.safeDrawing
    return drawBehind {
        bleed(insets) { left, width -> drawRect(color, Offset(left, 0f), Size(width, size.height)) }
    }
}

/** En mode paysage, le contenu évite l'appareil photo, mais pas le décor. */
private inline fun DrawScope.bleed(insets: WindowInsets, draw: DrawScope.(left: Float, width: Float) -> Unit) {
    val left = insets.getLeft(this, layoutDirection)
    draw(-left.toFloat(), size.width + left + insets.getRight(this, layoutDirection))
}
