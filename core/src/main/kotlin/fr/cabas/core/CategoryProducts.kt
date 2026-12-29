package fr.cabas.core

/** Ce que la saisie propose sur la page d'une catégorie. */
sealed interface PlaceDecision {
    /** Rien à proposer : saisie trop courte, ou produit déjà dans la catégorie. */
    data object Nothing : PlaceDecision

    data class Add(val name: String) : PlaceDecision

    /** Le produit est dans une autre catégorie : le déplacer demande confirmation. */
    data class Move(val product: KnownProduct, val from: Long) : PlaceDecision
}

/** US-15 et US-24 : les produits d'une catégorie, ou ceux qui n'en ont pas. */
object CategoryProducts {
    private const val MIN_LETTERS = 2

    /** Par ordre alphabétique, sans tenir compte des accents. [typed] vide : tous. */
    fun find(products: Collection<KnownProduct>, category: Long?, typed: String): List<KnownProduct> {
        val search = if (typed.isBlank()) null else ProductSearch(typed)
        return products
            .filter { it.categoryId == category && (search == null || search.rank(it.key) != null) }
            .sortedBy { Names.fold(it.name) }
    }

    fun decide(products: Collection<KnownProduct>, category: Long, typed: String): PlaceDecision {
        val key = ProductKey.of(typed)
        if (key.length < MIN_LETTERS) return PlaceDecision.Nothing
        val known = products.firstOrNull { it.key == key }
        val from = known?.categoryId
        return when {
            from == category -> PlaceDecision.Nothing
            from != null -> PlaceDecision.Move(known, from)
            else -> PlaceDecision.Add(known?.name ?: Names.clean(typed))
        }
    }
}
