package fr.cabas.core

/** Un produit connu de l'app : fourni avec elle, ou déjà saisi ([lastUsedAt] supérieur à zéro). */
data class KnownProduct(
    val key: String,
    val name: String,
    val categoryId: Long?,
    val lastUsedAt: Long,
) {
    val used: Boolean get() = lastUsedAt > 0
}

/** US-13 */
object Suggestions {
    const val LIMIT = 4
    private const val MIN_LETTERS = 2

    /** Les produits déjà saisis d'abord, les plus récents en tête, puis les produits fournis, les plus courts en tête. */
    fun find(typed: String, products: Collection<KnownProduct>, limit: Int = LIMIT): List<KnownProduct> {
        if (typed.trim().length < MIN_LETTERS) return emptyList()
        val search = Search(typed)
        return products
            .mapNotNull { product -> search.rank(product.key)?.let { product to it } }
            .sortedWith(
                compareByDescending<Pair<KnownProduct, Int>> { it.first.used }
                    .thenBy { it.second }
                    .thenByDescending { it.first.lastUsedAt }
                    .thenBy { it.first.name.length }
                    .thenBy { it.first.name },
            )
            .take(limit)
            .map { it.first }
    }

    private class Search(typed: String) {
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
}
