package fr.cabas.courses.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.cabas.courses.R
import fr.cabas.courses.data.StoreRepository
import fr.cabas.courses.data.StoreSummary
import fr.cabas.courses.ui.common.BigButton
import fr.cabas.courses.ui.common.CardShape
import fr.cabas.courses.ui.common.DragHandle
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.ReorderColumn
import fr.cabas.courses.ui.common.Screen
import fr.cabas.courses.ui.common.ScreenMargin
import fr.cabas.courses.ui.common.TextLink
import fr.cabas.courses.ui.common.band
import fr.cabas.courses.ui.common.card
import fr.cabas.courses.ui.common.isBigText
import fr.cabas.courses.ui.common.moveActions
import fr.cabas.courses.ui.common.rememberChosenOrder
import fr.cabas.courses.ui.theme.BrandFont
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    repository: StoreRepository,
    appScope: CoroutineScope,
    onNewStore: () -> Unit,
    onOpenStore: (Long) -> Unit,
    onCategories: () -> Unit,
    onSettings: () -> Unit,
) {
    val stores by repository.stores.collectAsStateWithLifecycle(initialValue = null)
    val colors = CabasTheme.colors
    Screen(
        footer = {
            if (colors.decor == null) HorizontalDivider(color = colors.line)
            val categories = @Composable { modifier: Modifier ->
                FooterButton(R.string.categories, R.drawable.ic_categories, onCategories, modifier)
            }
            val settings = @Composable { modifier: Modifier ->
                FooterButton(R.string.settings, R.drawable.ic_settings, onSettings, modifier)
            }
            val place = Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp)
            // En gros texte, les deux ne tiennent plus côte à côte.
            if (isBigText()) {
                Column(place, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories(Modifier)
                    settings(Modifier)
                }
            } else {
                Row(place, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    categories(Modifier.weight(1f))
                    settings(Modifier.weight(1f))
                }
            }
        },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .band()
                .padding(horizontal = ScreenMargin)
                .padding(top = 20.dp, bottom = if (colors.decor == null) 12.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Logo()
            Text(
                stringResource(R.string.brand),
                Modifier.semantics { heading() },
                fontFamily = BrandFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 34.sp,
                lineHeight = 40.sp,
            )
        }
        // Rien tant que la base n'a pas répondu : l'invitation du premier lancement ne doit pas clignoter.
        val list = stores ?: return@Screen
        if (list.isEmpty()) {
            Welcome(onNewStore)
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = ScreenMargin),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    pluralStringResource(R.plurals.store_count, list.size, list.size),
                    Modifier.weight(1f),
                    fontSize = 15.sp,
                    color = colors.secondary,
                )
                TextLink(stringResource(R.string.new_store_link), onNewStore, inset = 0)
            }
            Stores(list, onOpenStore, Modifier.weight(1f)) { appScope.launch { repository.setOrder(it) } }
        }
    }
}

/** US-18 */
@Composable
private fun Stores(list: List<StoreSummary>, onOpen: (Long) -> Unit, modifier: Modifier, onOrder: (List<Long>) -> Unit) {
    val messenger = LocalMessenger.current
    val scroll = rememberScrollState()
    val order = rememberChosenOrder(list.map { it.id }, onOrder)
    val byId = list.associateBy { it.id }

    // La marge du haut laisse voir le trait d'arrivée au-dessus du premier magasin.
    Column(modifier.testTag("defiler").verticalScroll(scroll).padding(start = ScreenMargin, end = ScreenMargin, top = 10.dp, bottom = 20.dp)) {
        ReorderColumn(
            order.ids,
            scroll,
            order.change,
            spacing = 12.dp,
            shape = CardShape,
            onTap = { messenger.show(R.string.drag_hint) },
        ) { id, handle ->
            StoreCard(
                byId.getValue(id),
                onOpen = { onOpen(id) },
                onUp = order.up(id),
                onDown = order.down(id),
            ) {
                DragHandle(handle.testTag("poignee-$id"))
            }
        }
    }
}

/** Avec les écrans colorés, le logo devient une gommette posée sur le bandeau : liseré blanc, un peu penchée. */
@Composable
private fun Logo() {
    val colors = CabasTheme.colors
    val rim = RoundedCornerShape(19.dp)
    val sticker = Modifier.graphicsLayer { rotationZ = -10f }.shadow(3.dp, rim).background(Color.White, rim).padding(3.dp)
    Image(
        painterResource(if (colors.dark) R.drawable.logo_dark else R.drawable.logo_light),
        null,
        (if (colors.decor == null) Modifier else sticker).size(48.dp),
    )
}

@Composable
private fun FooterButton(@StringRes text: Int, @DrawableRes icon: Int, onClick: () -> Unit, modifier: Modifier) {
    val colors = CabasTheme.colors
    BigButton(
        stringResource(text),
        onClick,
        modifier,
        background = if (colors.decor == null) colors.chip else colors.card,
        color = colors.text,
        icon = { Icon(painterResource(icon), null, tint = colors.text) },
    )
}

@Composable
private fun Welcome(onNewStore: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenMargin)
            .padding(top = 104.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            stringResource(R.string.empty_title),
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.empty_body),
            Modifier.widthIn(max = 280.dp),
            color = CabasTheme.colors.secondary,
            textAlign = TextAlign.Center,
        )
        BigButton(stringResource(R.string.empty_action), onNewStore, Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun StoreCard(
    store: StoreSummary,
    onOpen: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    handle: @Composable () -> Unit,
) {
    val colors = CabasTheme.colors
    Row(Modifier.fillMaxWidth().card(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .clip(CardShape)
                .clickable(role = Role.Button, onClick = onOpen)
                .moveActions(onUp, onDown)
                .heightIn(min = 76.dp)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    store.name,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        store.toBuy > 0 -> pluralStringResource(R.plurals.to_buy, store.toBuy, store.toBuy)
                        store.total > 0 -> stringResource(R.string.all_taken)
                        else -> stringResource(R.string.list_empty_short)
                    },
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    color = colors.secondary,
                )
            }
            if (store.toBuy > 0) {
                // Le nombre est déjà dit par le texte.
                Box(
                    Modifier
                        .clearAndSetSemantics {}
                        .border(1.5.dp, colors.secondary, CircleShape)
                        .heightIn(min = 32.dp)
                        .widthIn(min = 36.dp)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${store.toBuy}", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            } else if (store.total > 0) {
                Image(painterResource(R.drawable.ic_done), null, Modifier.size(28.dp))
            }
        }
        handle()
    }
}
