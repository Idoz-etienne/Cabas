package fr.cabas.core

import java.text.Normalizer
import java.util.Locale

/** Règles communes aux noms saisis : magasins et produits. */
object Names {
    private val spaces = Regex("[\\s\\u00A0\\u202F]+")
    private val marks = Regex("\\p{Mn}+")

    /** Espaces en trop retirés, première lettre en majuscule. */
    fun clean(raw: String): String =
        raw.trim().replace(spaces, " ").trim().replaceFirstChar { it.titlecase(Locale.FRENCH) }

    /** Forme de comparaison : sans majuscules ni accents. */
    fun fold(raw: String): String =
        Normalizer.normalize(raw.lowercase(Locale.FRENCH), Normalizer.Form.NFD)
            .replace(marks, "")
            .replace("œ", "oe")
            .replace("æ", "ae")
            .replace('’', '\'')
            .replace(spaces, " ")
            .trim()
}
