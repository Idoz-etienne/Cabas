package fr.cabas.courses.ui.common

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import fr.cabas.core.NameCheck
import fr.cabas.courses.R
import fr.cabas.courses.ui.theme.CabasTheme
import kotlinx.coroutines.delay

class Message(@param:StringRes val text: Int, val args: List<Any>, val undo: (() -> Unit)?)

/** Barre de message commune à toute l'app : elle reste visible quand on change d'écran. */
class Messenger {
    var current by mutableStateOf<Message?>(null)
        private set

    fun show(@StringRes text: Int, vararg args: Any, undo: (() -> Unit)? = null) {
        current = Message(text, args.toList(), undo)
    }

    fun dismiss(message: Message) {
        if (current === message) current = null
    }

    companion object {
        const val DURATION_MS = 5_000L
    }
}

/** Dit pourquoi un nom est refusé. */
fun Messenger.explain(check: NameCheck, @StringRes empty: Int) = when (check) {
    NameCheck.Empty -> show(empty)
    is NameCheck.Taken -> show(R.string.name_taken, check.existing)
    is NameCheck.Valid -> Unit
}

val LocalMessenger = staticCompositionLocalOf<Messenger> { error("Messenger absent") }

@Composable
fun MessageBar(modifier: Modifier = Modifier) {
    val messenger = LocalMessenger.current
    val current = messenger.current
    // Garde le dernier texte pendant le fondu de sortie.
    val last = remember { arrayOfNulls<Message>(1) }
    if (current != null) last[0] = current
    LaunchedEffect(current) {
        if (current != null) {
            delay(Messenger.DURATION_MS)
            messenger.dismiss(current)
        }
    }
    AnimatedVisibility(
        visible = current != null,
        modifier = modifier,
        enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 3 },
        exit = fadeOut(tween(300)),
    ) {
        val message = last[0] ?: return@AnimatedVisibility
        val colors = CabasTheme.colors
        val shape = RoundedCornerShape(14.dp)
        Row(
            Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth()
                .shadow(6.dp, shape)
                .background(colors.button, shape)
                .heightIn(min = 56.dp)
                .padding(start = 18.dp, end = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(message.text, *message.args.toTypedArray()),
                Modifier.weight(1f).padding(vertical = 10.dp),
                color = colors.onButton,
            )
            if (message.undo != null) {
                TextLink(
                    stringResource(R.string.undo),
                    onClick = {
                        messenger.dismiss(message)
                        message.undo.invoke()
                    },
                    color = colors.onButton,
                    weight = FontWeight.Bold,
                    decoration = TextDecoration.Underline,
                )
            }
        }
    }
}
