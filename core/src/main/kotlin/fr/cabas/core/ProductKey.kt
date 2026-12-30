package fr.cabas.core

import java.text.Normalizer
import java.util.Locale

/**
 * Forme sous laquelle deux saisies désignent le même produit : sans majuscules, accents ni pluriel simple.
 * « tomate » retrouve « Tomates ». Cette forme est enregistrée : la changer demande une migration.
 */
object ProductKey {
    private val pate = Regex("p[âa]tés?")

    fun of(name: String): String {
        val key = Normalizer.normalize(name.lowercase(Locale.FRENCH), Normalizer.Form.NFC)
            .replace('-', ' ')
            .split(' ', '\u00A0', '\u202F')
            .filter { it.isNotBlank() }
            .joinToString(" ", transform = ::word)
        return key.ifEmpty { Names.fold(name) }
    }

    private fun word(word: String): String {
        // Sans accents ni pluriel, « pâté » et « pâtes » se confondraient.
        if (pate.matches(word)) return "pate(charcuterie)"
        val folded = Names.fold(word)
        return if (folded.length > 2 && folded.last() in "sx") folded.dropLast(1) else folded
    }
}
