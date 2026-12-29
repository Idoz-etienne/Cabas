package fr.cabas.courses.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Champ enregistré sans bouton : en quittant le champ, en validant au clavier, en revenant en arrière
 * ou quand l'app passe à l'arrière-plan.
 */
@Stable
class AutoSaveState(
    initial: String,
    private val scope: CoroutineScope,
    private val textState: androidx.compose.runtime.MutableState<String>,
) {
    var text by textState
    private var sent = initial
    private var saving: Job? = null
    internal var commit: suspend (String) -> String = { it }

    /** Enregistre si besoin. [commit] rend la valeur réellement gardée, l'ancienne en cas de refus. */
    fun flush() {
        val value = text
        if (value == sent) return
        sent = value
        saving = scope.launch {
            val kept = commit(value)
            if (text == value) {
                text = kept
                sent = kept
            }
        }
    }

    /** Attend que tout soit enregistré. */
    suspend fun settle() {
        flush()
        saving?.join()
    }

    internal fun follow(saved: String) {
        if (saved == sent) return
        text = saved
        sent = saved
    }
}

/** [scope] doit survivre à l'écran, sinon un retour rapide perdrait la saisie. */
@Composable
fun rememberAutoSave(saved: String, scope: CoroutineScope, commit: suspend (String) -> String): AutoSaveState {
    val text = rememberSaveable { mutableStateOf(saved) }
    val state = remember { AutoSaveState(saved, scope, text) }
    val latest by rememberUpdatedState(commit)
    state.commit = { latest(it) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(saved) {
        // Au premier affichage, une saisie restaurée par Android ne doit pas être écrasée.
        if (first[0]) first[0] = false else state.follow(saved)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { state.flush() }
    return state
}

fun Modifier.saveOnBlur(state: AutoSaveState): Modifier {
    var hadFocus = false
    return onFocusChanged {
        if (hadFocus && !it.isFocused) state.flush()
        hadFocus = it.isFocused
    }
}
