package fr.cabas.courses.ui.list

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.cabas.core.ListItem
import fr.cabas.courses.R
import fr.cabas.courses.data.CheckWays
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.DragHandle
import fr.cabas.courses.ui.common.isBigText
import fr.cabas.courses.ui.common.moveActions
import fr.cabas.courses.ui.theme.CabasTheme
import kotlin.math.roundToInt

/** Produit à montrer après un ajout. Une nouvelle instance relance l'animation. */
internal class Reveal(val id: Long)

@Composable
internal fun ItemRow(
    item: ListItem,
    ways: CheckWays,
    bounce: Reveal?,
    onToggle: () -> Unit,
    onTouchedForNothing: () -> Unit,
    onOpen: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    modifier: Modifier,
) {
    val colors = CabasTheme.colors
    val textColor = if (item.checked) colors.secondary else colors.text
    val decoration = if (item.checked) TextDecoration.LineThrough else null
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bounce) {
        if (bounce == null) return@LaunchedEffect
        scale.snapTo(0.94f)
        scale.animateTo(1f, keyframes {
            durationMillis = 380
            0.94f at 0
            1.03f at 266
            1f at 380
        })
    }
    val slide = rememberSlide(item.checked, onToggle)
    // En glissant seulement, la lecture d'écran garde un moyen de cocher.
    val checkLabel = stringResource(if (item.checked) R.string.uncheck else R.string.check)
    val otherWay = if (ways.touch) null else CustomAccessibilityAction(checkLabel) { onToggle(); true }
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.card)
            .then(if (ways.slide) slide.gesture else IgnoreSlides),
    ) {
        if (slide.moving) SlideBackground(slide, Modifier.matchParentSize())
        Row(
            Modifier.offset { IntOffset(slide.distance.roundToInt(), 0) }.clip(CardShape).background(colors.card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                // Toute la ligne coche, sauf la poignée. L'appui long, avec sa vibration, ouvre la page du produit.
                Modifier
                    .weight(1f)
                    .combinedClickable(
                        role = Role.Checkbox,
                        onLongClickLabel = stringResource(R.string.edit),
                        onLongClick = onOpen,
                        onClick = if (ways.touch) onToggle else onTouchedForNothing,
                    )
                    .moveActions(onUp, onDown, otherWay)
                    .semantics { toggleableState = ToggleableState(item.checked) }
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckBox(item.checked, boxed = ways.touch)
                Row(
                    Modifier
                        .weight(1f)
                        .padding(start = 2.dp, end = if (item.checked) 16.dp else 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val name = @Composable { place: Modifier ->
                        Text(item.name, place, color = textColor, fontSize = 18.sp, lineHeight = 24.sp, textDecoration = decoration)
                    }
                    val quantity = @Composable { place: Modifier, align: TextAlign ->
                        if (item.quantity.isNotEmpty()) {
                            Text(
                                item.quantity,
                                place,
                                color = colors.secondary,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                textAlign = align,
                                textDecoration = decoration,
                            )
                        }
                    }
                    // En gros texte, la quantité à côté couperait les noms en plein mot.
                    if (isBigText()) {
                        Column(Modifier.weight(1f)) {
                            name(Modifier)
                            quantity(Modifier, TextAlign.Start)
                        }
                    } else {
                        name(Modifier.weight(1f))
                        quantity(Modifier.widthIn(max = 112.dp), TextAlign.End)
                    }
                }
            }
            if (!item.checked) DragHandle(Modifier.testTag("deplacer-${item.name}"))
        }
    }
}

@Composable
private fun CheckBox(checked: Boolean, boxed: Boolean) {
    val colors = CabasTheme.colors
    val scale = remember { Animatable(1f) }
    val before = remember { booleanArrayOf(checked) }
    LaunchedEffect(checked) {
        if (checked && !before[0]) {
            scale.snapTo(0.6f)
            scale.animateTo(1f, pop)
        }
        before[0] = checked
    }
    // En glissant seulement, il n'y a rien à toucher : la case n'apparaît que cochée.
    if (!boxed && !checked) {
        Spacer(Modifier.width(16.dp))
        return
    }
    Box(
        Modifier.size(width = 52.dp, height = 56.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Image(
                painterResource(R.drawable.ic_checked),
                null,
                Modifier.size(28.dp).graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            )
        } else {
            Box(Modifier.size(28.dp).border(2.dp, colors.secondary, RoundedCornerShape(8.dp)))
        }
    }
}

/** Petit rebond quand un élément apparaît. */
internal val pop = keyframes<Float> {
    durationMillis = 350
    0.6f at 0
    1.18f at 210
    1f at 350
}
