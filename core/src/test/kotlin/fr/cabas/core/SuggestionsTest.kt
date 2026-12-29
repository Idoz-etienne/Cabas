package fr.cabas.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SuggestionsTest {
    private fun product(name: String, usedAt: Long = 0) = KnownProduct(ProductKey.of(name), name, null, usedAt)

    private val provided = Catalogue.categories.flatMap { it.products }.map { product(it) }

    private fun find(typed: String, products: List<KnownProduct> = provided) =
        Suggestions.find(typed, products).map { it.name }

    @Test
    fun `US-13 les produits deja saisis viennent en premier, les plus recents en tete`() {
        val products = listOf(product("Tomates"), product("Tomates cerises"), product("Tomates du jardin", 5), product("Tomme", 9))
        assertEquals(listOf("Tomme", "Tomates du jardin", "Tomates", "Tomates cerises"), find("tom", products))
    }

    @Test
    fun `US-13 rien avant deux lettres, quatre propositions au plus`() {
        assertEquals(emptyList<String>(), find("t"))
        assertEquals(emptyList<String>(), find("  "))
        assertEquals(4, find("to").size)
    }

    @Test
    fun `US-13 un mot commence n'est pas pris pour un pluriel`() {
        assertEquals("Cassis", find("cas").first())
        assertEquals("Tomates", find("tomates").first())
        assertEquals("Tomates cerises", find("tomates c").first())
        assertEquals("Œufs", find("oeu").first())
    }

    @Test
    fun `US-13 le milieu du nom compte aussi, apres le debut`() {
        val products = listOf(product("Côtes d’agneau"), product("Agneau"), product("Fromage de brebis"))
        assertEquals(listOf("Agneau", "Côtes d’agneau"), find("agn", products))
        assertEquals(listOf("Fromage de brebis"), find("breb", products))
    }

    @Test
    fun `US-13 pate et pates restent distincts`() {
        val products = listOf(product("Pâté"), product("Pâtes"))
        assertEquals(listOf("Pâté"), find("pâté", products))
        assertEquals(listOf("Pâtes"), find("pâtes", products))
    }
}
