package fr.cabas.core

/** US-09 : trouve la catégorie d'un produit d'après les noms déjà classés. */
object Classifier {
    /**
     * [known] : catégorie de chaque produit classé, par forme de comparaison.
     * À défaut du nom exact, le nom connu le plus long contenu dans [key] l'emporte :
     * « tomates bien mûres » suit « Tomates ». À longueur égale, le premier dans la phrase.
     */
    fun <C : Any> categoryOf(key: String, known: Map<String, C>): C? {
        known[key]?.let { return it }
        val phrase = words(key)
        return known.entries
            .mapNotNull { (name, category) ->
                val inside = words(name)
                val at = phrase.indexOf(inside)
                if (inside.isBlank() || at < 0) null else Match(category, inside.length, at)
            }
            .minWithOrNull(compareBy({ -it.length }, { it.at }))
            ?.category
    }

    /** Entouré d'espaces, pour ne reconnaître que des mots entiers : « ail » n'est pas dans « paille ». */
    private fun words(key: String) = " ${key.replace('\'', ' ').trim()} "

    private class Match<C>(val category: C, val length: Int, val at: Int)
}
