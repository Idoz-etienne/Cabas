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

/** Dessins au trait, dans un carré de 24. Les noms sont enregistrés en base : ne pas les changer. */
private val drawings = mapOf(
    "verre" to "M6.5 8h11l-1.3 12.5H7.8zM7 13h10M12.5 8L14 3.5h3.5",
    "bocal" to
        "M7.5 3.5h9V7h-9zM8 7C6.5 8 6 9 6 10.5V18.5A2 2 0 0 0 8 20.5h8a2 2 0 0 0 2-2v-8C18 9 17.5 8 16 7M6 12" +
            "h12M6 16.5h12",
    "savon" to
        "M6 12.5h12a3 3 0 0 1 3 3v1.5a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3v-1.5a3 3 0 0 1 3-3zM9 4.5" +
            "a2.3 2.3 0 1 0 0 4.6a2.3 2.3 0 1 0 0-4.6zM15.5 6.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z",
    "croix" to "M9.5 4h5v5.5H20v5h-5.5V20h-5v-5.5H4v-5h5.5z",
    "pomme" to
        "M12 8c-2-1.6-6.5-1-6.5 4 0 4 2.5 7.5 4.7 7.5.8 0 1.2-.4 1.8-.4s1 .4 1.8.4" +
            "c2.2 0 4.7-3.5 4.7-7.5 0-5-4.5-5.6-6.5-4zM12 8c0-2 .8-3.6 2.8-4.2",
    "pain" to
        "M4 10a4 4 0 0 1 4-4.5h8a4 4 0 0 1 4 4.5c0 1-.7 1.7-1.5 2V19h-13v-7C4.7 11.7 4 11 4 10zM10 10.5v4" +
            "M14 10.5v4",
    "poulet" to
        "M15.5 7.7C14.2 6.6 12.5 6 10.7 6 6 6 3 9.7 3 14c0 2.8 1.7 4.5 4.5 4.5H15" +
            "c3.2 0 5-1.9 5-4.5 0-1.1-.3-2.1-.8-3M9 18.5c-1-3.7 1-6.5 4-6.5 1 0 1.9.3 2.6.9M14.8 12.2L19 7" +
            "M17.3 5.6l3.3 2.7",
    "saucisson" to
        "M5.8 14.2l8.4-8.4a2.8 2.8 0 0 1 4 4l-8.4 8.4a2.8 2.8 0 0 1-4-4zM18.2 5.8L20.5 3.5M5.8 18.2L3.5 20.5" +
            "M9.8 12l2.2 2.2M13 8.8l2.2 2.2",
    "plat" to "M4 16.5a8 8 0 0 1 16 0zM3 19.5h18M12 8.5V6.5M10.8 6.5h2.4M7.5 14a5 5 0 0 1 2.8-2.7",
    "poisson" to "M3 12c3-5.5 9.5-6.5 13.5-1.5L21 7v10l-4.5-3.5c-4 5-10.5 4-13.5-1.5zM8 11h.01",
    "fromage" to "M3.5 12.5L15.5 5c3 .6 5 3.5 5 7.5zM3.5 12.5v7h17v-7M9 16h.01M14.5 16.5h.01",
    "lait" to
        "M9.5 3.5h5M10.3 3.5v4L7.5 11.5V19A1.5 1.5 0 0 0 9 20.5h6a1.5 1.5 0 0 0 1.5-1.5v-7.5l-2.8-4v-4" +
            "M7.5 14.5h9",
    "flocon" to "M12 3.5v17M4.7 7.8l14.6 8.4M19.3 7.8L4.7 16.2M9.5 5l2.5 2.2L14.5 5M9.5 19l2.5-2.2 2.5 2.2",
)

/** Gommette ronde d'une catégorie. Le nom est toujours écrit à côté : rien à dire de plus à la lecture d'écran. */
@Composable
fun CategoryIcon(category: Category, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    val fill = pastel(category.color)
    val ink = CabasTheme.colors.onAccent
    val drawing = remember(category.icon) { drawings[category.icon]?.let { PathParser().parsePathString(it).toPath() } }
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
