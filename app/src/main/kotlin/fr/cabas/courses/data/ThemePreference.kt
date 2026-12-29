package fr.cabas.courses.data

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeChoice(val stored: String) {
    Phone("telephone"),
    Light("clair"),
    Dark("sombre"),
}

/** US-08. Lu au lancement sans attente, pour ne jamais montrer le mauvais thème. */
class ThemePreference(private val context: Context) {
    private val prefs = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())

    val choice: StateFlow<ThemeChoice> = state.asStateFlow()

    fun set(choice: ThemeChoice) {
        prefs.edit { putString(KEY, choice.stored) }
        state.value = choice
        tellSystem(choice)
    }

    private fun read(): ThemeChoice {
        val stored = prefs.getString(KEY, null)
        return ThemeChoice.entries.firstOrNull { it.stored == stored } ?: ThemeChoice.Phone
    }

    /** L'écran de démarrage d'Android suit aussi le choix (Android 12 et plus). */
    private fun tellSystem(choice: ThemeChoice) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        context.getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
            when (choice) {
                ThemeChoice.Phone -> UiModeManager.MODE_NIGHT_AUTO
                ThemeChoice.Light -> UiModeManager.MODE_NIGHT_NO
                ThemeChoice.Dark -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }

    private companion object {
        const val KEY = "theme"
    }
}
