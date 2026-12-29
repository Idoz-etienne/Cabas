package fr.cabas.courses.ui.common

import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import fr.cabas.courses.ui.theme.CabasTheme

private val colorShadow = Color(0x292F3A4F)

/** Fond d'une carte et son ombre. */
fun DrawScope.cardPaint(color: Color, dark: Boolean) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color.toArgb()
    val shadow = if (dark) Color.Black.copy(alpha = 0.4f) else colorShadow
    setShadowLayer(2.dp.toPx(), 0f, 1.dp.toPx(), shadow.toArgb())
}

/** Une ligne d'une longue liste, qui forme une seule carte avec ses voisines. */
@Composable
fun Modifier.cardSlice(first: Boolean, last: Boolean): Modifier {
    val color = CabasTheme.colors.card
    val dark = CabasTheme.colors.dark
    return drawBehind {
        val radius = 16.dp.toPx()
        val around = 4.dp.toPx()
        val top = if (first) 0f else -2 * radius
        val bottom = size.height + if (last) 0f else 2 * radius
        clipRect(-around, if (first) -around else 0f, size.width + around, size.height + if (last) around else 0f) {
            drawContext.canvas.nativeCanvas.drawRoundRect(0f, top, size.width, bottom, radius, radius, cardPaint(color, dark))
        }
    }
}
