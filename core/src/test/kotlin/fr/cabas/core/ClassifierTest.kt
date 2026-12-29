package fr.cabas.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClassifierTest {
    private val known = Catalogue.categories.flatMap { c -> c.products.map { ProductKey.of(it) to c.name } }.toMap()

    private fun check(vararg expected: Pair<String, String?>) =
        assertEquals(
            expected.toList(),
            expected.map { (name, _) -> name to Classifier.categoryOf(ProductKey.of(name), known) },
        )

    @Test
    fun `US-10 les categories fournies suivent l'ordre de depart`() = assertEquals(
        listOf(
            "Boissons", "Épicerie", "Hygiène et entretien", "Pharmacie", "Fruits et légumes", "Boulangerie", "Boucherie",
            "Charcuterie", "Traiteur", "Poissonnerie", "Fromage", "Crèmerie", "Surgelés",
        ),
        Catalogue.categories.map { it.name },
    )

    @Test
    fun `US-09 chaque produit fourni n'a qu'une categorie`() {
        val twice = Catalogue.categories
            .flatMap { c -> c.products.map { Triple(ProductKey.of(it), it, c.name) } }
            .groupBy { it.first }
            .values
            .filter { it.size > 1 }
        assertEquals(emptyList<Any>(), twice)
        assertEquals(1342, known.size)
    }

    @Test
    fun `US-09 les cas tranches par l'utilisateur sont respectes`() = check(
        "chipolatas" to "Charcuterie",
        "merguez" to "Charcuterie",
        "thon" to "Poissonnerie",
        "thon en boîte" to "Épicerie",
        "sardines à l'huile" to "Épicerie",
        "petits pois" to "Fruits et légumes",
        "petits pois surgelés" to "Surgelés",
        "pâte brisée" to "Épicerie",
        "quiche" to "Traiteur",
        "pain de mie" to "Boulangerie",
        "œufs" to "Crèmerie",
        "pâté" to "Charcuterie",
        "pâtes" to "Épicerie",
        "pate" to "Épicerie",
    )

    @Test
    fun `US-09 avec des mots en plus, le premier nom connu l'emporte`() = check(
        "tomates bien mûres" to "Fruits et légumes",
        "2 tomates" to "Fruits et légumes",
        "Pommes de terre nouvelles" to "Fruits et légumes",
        "pâté de canard" to "Charcuterie",
        "gigot d'agneau de lait" to "Boucherie",
        "tranches d'ananas" to "Fruits et légumes",
        "yaourts aux framboises" to "Crèmerie",
        "soupe de tomates" to "Épicerie",
        "pizza au saumon" to "Surgelés",
        "glace à la framboise" to "Surgelés",
    )

    @Test
    fun `US-09 un produit inconnu reste sans categorie`() = check(
        "Cadeau pour Paul" to null,
        // « ail », « thé » et « sel » ne sont que des morceaux de mots.
        "Paillettes" to null,
        "Théâtre" to null,
        "Selle" to null,
    )

    @Test
    fun `US-09 au meme endroit, le nom le plus long l'emporte`() {
        val some = mapOf("abc" to 1, "abc de" to 2, "wxyz" to 3)
        assertEquals(2, Classifier.categoryOf("abc de wxyz", some))
        assertEquals(1, Classifier.categoryOf("abc wxyz", some))
        assertEquals(3, Classifier.categoryOf("wxyz abc", some))
        assertNull(Classifier.categoryOf("abcwxyz", some))
    }
}
