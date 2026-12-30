package fr.cabas.courses.ui.settings

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.courses.R
import fr.cabas.courses.data.CheckPreference
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.CategoryIcon
import fr.cabas.courses.ui.common.FieldShape
import fr.cabas.courses.ui.common.FormColumn
import fr.cabas.courses.ui.common.Header
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.card
import fr.cabas.courses.ui.theme.CabasTheme
import kotlin.math.roundToInt

private const val LENGTH_MS = 1500

/** Les gestes, groupés par page. Chacun se joue une fois à l'ouverture, puis quand on touche sa carte. */
@Composable
fun GuideScreen(check: CheckPreference, onBack: () -> Unit) {
    val ways by check.ways.collectAsStateWithLifecycle()
    Screen {
        Header(stringResource(R.string.guide), onBack)
        FormColumn {
            Column(verticalArrangement = Arrangement.spacedBy(40.dp)) {
                Group(R.string.guide_group_home) {
                    Step(R.string.guide_stores, R.string.guide_stores_body) { StorePicture(it) }
                }
                Group(R.string.guide_group_list) {
                    Step(R.string.guide_add, R.string.guide_add_body) { AddPicture(it) }
                    // Seulement les façons de cocher choisies dans les réglages.
                    if (ways.touch) Step(R.string.guide_check, R.string.guide_check_body) { CheckPicture(it) }
                    if (ways.slide) Step(R.string.guide_slide, R.string.guide_slide_body) { SlidePicture(it, ways.touch) }
                    Step(R.string.guide_edit, R.string.guide_edit_body) { EditPicture(it, ways.touch) }
                    Step(R.string.guide_move, R.string.guide_move_body) { ItemPicture(it, ways.touch) }
                    Step(R.string.guide_clear, R.string.guide_clear_body) { ClearPicture(it) }
                }
                Group(R.string.guide_group_categories) {
                    Step(R.string.guide_categories, R.string.guide_categories_body) { CategoryPicture(it) }
                }
            }
        }
    }
}

/** Les gestes d'une même page de l'app. */
@Composable
private fun Group(@StringRes title: Int, steps: @Composable () -> Unit) {
    Column {
        Text(
            stringResource(title),
            Modifier.padding(bottom = 14.dp).semantics { heading() },
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
        )
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) { steps() }
    }
}

/** [picture] reçoit le temps écoulé, en millisecondes. Son état final se comprend sans animation. */
@Composable
private fun Step(@StringRes title: Int, @StringRes body: Int, picture: @Composable (Float) -> Unit) {
    var plays by remember { mutableIntStateOf(0) }
    val time = remember { Animatable(0f) }
    LaunchedEffect(plays) {
        time.snapTo(0f)
        time.animateTo(LENGTH_MS.toFloat(), tween(LENGTH_MS, easing = LinearEasing))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .card()
            .clip(CardShape)
            .clickable(onClickLabel = stringResource(R.string.guide_replay)) { plays++ }
            .padding(16.dp),
    ) {
        Box(Modifier.clearAndSetSemantics {}) { picture(time.value) }
        Text(
            stringResource(title),
            Modifier.padding(top = 12.dp),
            fontSize = 17.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(stringResource(body), color = CabasTheme.colors.secondary)
    }
}

@Composable
private fun AddPicture(time: Float) {
    val colors = CabasTheme.colors
    val name = stringResource(R.string.guide_sample_name)
    val quantity = stringResource(R.string.guide_sample_quantity)
    Picture {
        Text(name.take((progress(time, 0, 400) * name.length).toInt()), Modifier.weight(1f).padding(start = 14.dp))
        VerticalDivider(Modifier.height(28.dp), color = colors.line)
        Box(Modifier.padding(horizontal = 10.dp)) {
            // Garde la largeur finale pendant la frappe.
            Text(quantity, color = colors.secondary.copy(alpha = 0f))
            Text(quantity.take((progress(time, 400, 600) * quantity.length).toInt()), color = colors.secondary)
        }
        Box(
            Modifier.padding(end = 6.dp).size(40.dp).background(colors.button, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_add), null, tint = colors.onButton)
            Finger(time)
        }
    }
}

@Composable
private fun CheckPicture(time: Float) {
    val colors = CabasTheme.colors
    val checked = time >= TOUCH_MS
    Box(contentAlignment = Alignment.CenterStart) {
        Picture {
            SampleBox(if (checked) progress(time, TOUCH_MS, TOUCH_MS + 300) else null)
            Text(
                stringResource(R.string.guide_sample_name),
                Modifier.weight(1f),
                color = if (checked) colors.secondary else colors.text,
                textDecoration = if (checked) TextDecoration.LineThrough else null,
            )
            Text(
                stringResource(R.string.guide_sample_quantity),
                Modifier.padding(end = 12.dp),
                fontSize = 14.sp,
                color = colors.secondary,
            )
        }
        Finger(time, 100.dp)
    }
}

/** Le produit glisse vers la droite et découvre « Pris ». */
@Composable
private fun SlidePicture(time: Float, boxed: Boolean) {
    val colors = CabasTheme.colors
    Box(Modifier.clip(FieldShape).background(colors.done), contentAlignment = Alignment.CenterStart) {
        Row(
            Modifier.padding(start = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(painterResource(R.drawable.ic_taken), null, tint = colors.onAccent)
            Text(stringResource(R.string.slide_taken), color = colors.onAccent, fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier.offset { IntOffset((150.dp.toPx() * progress(time, 600, 1200)).roundToInt(), 0) },
            contentAlignment = Alignment.CenterStart,
        ) {
            Picture {
                if (boxed) SampleBox(null)
                Text(stringResource(R.string.guide_sample_name), Modifier.weight(1f).padding(start = if (boxed) 0.dp else 16.dp))
            }
            Finger(time, 90.dp, leaves = 1200)
        }
    }
}

@Composable
private fun EditPicture(time: Float, boxed: Boolean) {
    val colors = CabasTheme.colors
    val opened = progress(time, LONG_MS, LENGTH_MS)
    Box(contentAlignment = Alignment.CenterStart) {
        Picture {
            if (boxed) SampleBox(null)
            Text(stringResource(R.string.guide_sample_name), Modifier.padding(start = if (boxed) 0.dp else 16.dp))
            Box(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.CenterEnd) {
                Text(
                    stringResource(R.string.guide_sample_opened),
                    Modifier
                        .graphicsLayer { pop(opened) }
                        .background(colors.accent, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    color = colors.onAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Finger(time, 70.dp, long = true)
    }
}

@Composable
private fun ClearPicture(time: Float) {
    Box(contentAlignment = Alignment.Center) {
        Picture {
            Text(
                pluralStringResource(R.plurals.clear_checked, 3, 3),
                Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 6.dp),
                color = CabasTheme.colors.danger,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
        Finger(time)
    }
}

@Composable
private fun StorePicture(time: Float) = DragPicture(time) {
    Text(stringResource(R.string.guide_sample_store), Modifier.weight(1f).padding(start = 16.dp), fontWeight = FontWeight.Medium)
}

@Composable
private fun ItemPicture(time: Float, boxed: Boolean) = DragPicture(time) {
    if (boxed) SampleBox(null)
    Text(stringResource(R.string.guide_sample_name), Modifier.weight(1f).padding(start = if (boxed) 0.dp else 16.dp))
}

@Composable
private fun CategoryPicture(time: Float) = DragPicture(time) {
    CategoryIcon("pomme", "vert", Modifier.padding(horizontal = 12.dp))
    Text(stringResource(R.string.guide_sample_category), Modifier.weight(1f))
}

/** La ligne se soulève, suit le doigt vers le haut puis vers le bas, et se repose. */
@Composable
private fun DragPicture(time: Float, content: @Composable RowScope.() -> Unit) {
    val colors = CabasTheme.colors
    val lifted = progress(time, 300, 600) * (1 - progress(time, 1200, LENGTH_MS))
    Picture(
        Modifier.graphicsLayer {
            translationY = (progress(time, 600, 1200) * 10 - 5).dp.toPx() * lifted
            scaleX = 1f + 0.02f * lifted
            scaleY = 1f + 0.02f * lifted
        },
    ) {
        content()
        Box(Modifier.size(48.dp, 52.dp), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_drag), null, Modifier.size(16.dp, 20.dp), tint = colors.secondary)
            Finger(time, leaves = 1200)
        }
    }
}

@Composable
private fun Picture(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val colors = CabasTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.background, FieldShape)
            .border(1.dp, colors.line, FieldShape)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Case cochée quand [checked] n'est pas nul : c'est l'avancement de son rebond. */
@Composable
private fun SampleBox(checked: Float?) {
    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
        if (checked == null) {
            Box(Modifier.size(28.dp).border(2.dp, CabasTheme.colors.secondary, RoundedCornerShape(8.dp)))
        } else {
            Image(
                painterResource(R.drawable.ic_checked),
                null,
                Modifier.size(28.dp).graphicsLayer { pop(checked, fade = false) },
            )
        }
    }
}

private const val TOUCH_MS = 900
private const val LONG_MS = 1200

/** Le doigt : il se pose, appuie, puis s'en va. En appui long, un halo grandit. */
@Composable
private fun BoxScope.Finger(
    time: Float,
    start: Dp = 0.dp,
    long: Boolean = false,
    leaves: Int = if (long) LONG_MS else TOUCH_MS,
) {
    val colors = CabasTheme.colors
    val shown = progress(time, 300, 600) * (1 - progress(time, leaves, leaves + 300))
    if (shown == 0f) return
    val halo = if (long) progress(time, 600, LONG_MS) else 0f
    Box(
        Modifier.matchParentSize(),
        contentAlignment = if (start == 0.dp) Alignment.Center else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = start)
                .size(36.dp)
                .graphicsLayer {
                    alpha = shown * 0.4f
                    scaleX = 1f + 0.5f * halo
                    scaleY = 1f + 0.5f * halo
                }
                .background(colors.accentLine, CircleShape),
        )
        Box(
            Modifier
                .offset(x = start)
                .size(36.dp)
                .graphicsLayer {
                    alpha = shown * 0.8f
                    val scale = 1.4f - 0.55f * progress(time, 300, if (long) 600 else TOUCH_MS)
                    scaleX = scale
                    scaleY = scale
                }
                .background(colors.accent, CircleShape)
                .border(2.dp, colors.accentLine, CircleShape),
        )
    }
}

private fun progress(time: Float, from: Int, to: Int) = ((time - from) / (to - from)).coerceIn(0f, 1f)

private fun GraphicsLayerScope.pop(progress: Float, fade: Boolean = true) {
    val scale = if (progress < 0.6f) 0.6f + 0.58f * progress / 0.6f else 1.18f - 0.18f * (progress - 0.6f) / 0.4f
    scaleX = scale
    scaleY = scale
    if (fade) alpha = (progress / 0.6f).coerceAtMost(1f)
}
