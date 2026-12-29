package fr.cabas.courses.data

import android.content.Context
import androidx.core.content.edit

/** US-06. L'aide sur l'appui long reste dans les listes jusqu'au premier appui long, puis ne revient plus. */
class HelpPreference(context: Context) {
    private val prefs = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)

    var longPressKnown: Boolean
        get() = prefs.getBoolean(KEY, false)
        set(value) = prefs.edit { putBoolean(KEY, value) }

    private companion object {
        const val KEY = "appui-long-connu"
    }
}
