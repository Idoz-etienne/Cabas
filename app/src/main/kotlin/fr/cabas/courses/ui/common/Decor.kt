package fr.cabas.courses.ui.common

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.cabas.courses.ui.theme.CabasTheme

/** Les deux vagues, dessinées pour 390 de large et 70 de haut, puis étirées à la largeur de l'écran. */
private val BackWave = PathParser().parsePathString("M0 18C70 -4 130 0 195 16S320 38 390 14V70H0Z").toPath()
private val FrontWave = PathParser().parsePathString("M0 40C70 24 130 28 195 42S320 58 390 38V70H0Z").toPath()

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

/** US-25 : vagues en bas du contenu, derrière les cartes. */
@Composable
fun Modifier.waves(): Modifier {
    val decor = CabasTheme.colors.decor ?: return this
    val insets = WindowInsets.safeDrawing
    return drawBehind {
        bleed(insets) { left, width ->
            translate(left, size.height - 70.dp.toPx()) {
                scale(width / 390f, 1.dp.toPx(), Offset.Zero) {
                    drawPath(BackWave, decor.waveBack)
                    drawPath(FrontWave, decor.waveFront)
                }
            }
        }
    }
}

/** US-25 : la vague de devant se prolonge derrière le pied d'écran. */
@Composable
fun Modifier.underWaves(): Modifier {
    val color = CabasTheme.colors.decor?.waveFront ?: return this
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
