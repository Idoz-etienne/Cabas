package fr.cabas.courses.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.cabas.core.Category
import fr.cabas.courses.ui.theme.CabasTheme
import fr.cabas.courses.ui.theme.edge
import fr.cabas.courses.ui.theme.pastel

/** Gommette ronde d'une catégorie. Le nom est toujours écrit à côté : rien à dire de plus à la lecture d'écran. */
@Composable
fun CategoryIcon(category: Category, modifier: Modifier = Modifier, size: Dp = 32.dp) =
    CategoryIcon(category.icon, category.color, modifier, size)

/** Sans [icon] : la couleur seule. */
@Composable
fun CategoryIcon(icon: String?, color: String, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    val fill = pastel(color)
    val ink = CabasTheme.colors.onAccent
    val drawing = remember(icon) { CategoryDrawings[icon]?.let { PathParser().parsePathString(it.path).toPath() } }
    Canvas(modifier.size(size)) {
        val unit = this.size.width / 24
        drawCircle(fill, 9.5f * unit)
        drawCircle(fill.edge(), 9.5f * unit, style = Stroke(1.4f * unit))
        if (drawing == null) return@Canvas
        withTransform({
            scale(unit, unit, Offset.Zero)
            translate(3.6f, 3.6f)
            scale(0.7f, 0.7f, Offset.Zero)
        }) {
            drawPath(drawing, ink, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
