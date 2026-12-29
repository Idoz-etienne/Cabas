package fr.cabas.core

/** Cherche un produit d'après le début de l'un de ses mots. */
class ProductSearch(typed: String) {
    /** Le dernier mot est peut-être un pluriel fini (« tomates ») : il compte alors comme un mot entier. */
    private val whole = ProductKey.of(typed)

    /** Ou un mot commencé (« cas » pour « cassis ») : son « s » ne doit pas être retiré. */
    private val started: String? = run {
        val last = Names.fold(typed).replace('-', ' ').trim().substringAfterLast(' ')
        val before = whole.substringBeforeLast(' ', "")
        when {
            whole.endsWith(")") -> null
            before.isEmpty() -> last
            else -> "$before $last"
        }
    }

    /** 0 : le nom commence ainsi. 1 : un autre de ses mots commence ainsi. */
    fun rank(key: String): Int? {
        if (matches(key)) return 0
        val inside = key.indices.any { (key[it] == ' ' || key[it] == '\'') && matches(key.substring(it + 1)) }
        return if (inside) 1 else null
    }

    private fun matches(text: String): Boolean =
        (started != null && text.startsWith(started)) || text == whole || text.startsWith("$whole ")
}
