package fr.cabas.courses.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** US-22 : façons de cocher et de décocher un produit. */
data class CheckWays(val touch: Boolean = true, val slide: Boolean = false) {
    /** Sans aucune des deux, on ne pourrait plus rien cocher. */
    val usable: Boolean get() = touch || slide
}

class CheckPreference(context: Context) {
    private val prefs = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        CheckWays(prefs.getBoolean(TOUCH, true), prefs.getBoolean(SLIDE, false)).takeIf { it.usable } ?: CheckWays(),
    )

    val ways: StateFlow<CheckWays> = state.asStateFlow()

    /** Rend faux, sans rien changer, si plus aucune façon ne resterait. */
    fun set(ways: CheckWays): Boolean {
        if (!ways.usable) return false
        prefs.edit {
            putBoolean(TOUCH, ways.touch)
            putBoolean(SLIDE, ways.slide)
        }
        state.value = ways
        return true
    }

    private companion object {
        const val TOUCH = "cocher-toucher"
        const val SLIDE = "cocher-glisser"
    }
}
