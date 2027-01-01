package fr.cabas.courses.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** US-25 : écrans colorés (bandeau, fond crème, comptoir) ou sobres. */
class DecorPreference(context: Context) {
    private val prefs = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(prefs.getBoolean(KEY, true))

    val on: StateFlow<Boolean> = state.asStateFlow()

    fun set(on: Boolean) {
        prefs.edit { putBoolean(KEY, on) }
        state.value = on
    }

    private companion object {
        const val KEY = "decor"
    }
}
