package fr.cabas.courses.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import fr.cabas.core.NameCheck
import fr.cabas.core.Names
import fr.cabas.courses.R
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
    textState: MutableState<String>,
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

/** Pour un nom que [rename] peut refuser : l'app dit pourquoi, ou propose d'annuler. [empty] : le message d'un nom vide. */
@Composable
fun rememberNameAutoSave(
    saved: String,
    scope: CoroutineScope,
    @StringRes empty: Int,
    rename: suspend (String) -> NameCheck,
): AutoSaveState {
    val messenger = LocalMessenger.current
    return rememberAutoSave(saved, scope) { raw ->
        if (Names.clean(raw) == saved) return@rememberAutoSave saved
        val check = rename(raw)
        if (check is NameCheck.Valid) {
            messenger.show(R.string.name_changed) { scope.launch { rename(saved) } }
            check.name
        } else {
            messenger.explain(check, empty)
            saved
        }
    }
}

/** Champ d'un formulaire relié à [state]. */
@Composable
fun AutoSaveField(label: String, state: AutoSaveState, placeholder: String = "") {
    val focus = LocalFocusManager.current
    LabeledField(
        label,
        state.text,
        { state.text = it },
        Modifier.saveOnBlur(state),
        placeholder,
        onDone = {
            state.flush()
            focus.clearFocus()
        },
    )
}

private fun Modifier.saveOnBlur(state: AutoSaveState): Modifier {
    var hadFocus = false
    return onFocusChanged {
        if (hadFocus && !it.isFocused) state.flush()
        hadFocus = it.isFocused
    }
}
