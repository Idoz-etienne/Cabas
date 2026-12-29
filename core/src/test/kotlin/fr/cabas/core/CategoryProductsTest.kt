package fr.cabas.core

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryProductsTest {
    private fun product(name: String, category: Long?) = KnownProduct(ProductKey.of(name), name, category, 0)

    private val products = listOf(
        product("Pommes de terre", 1),
        product("Épinards", 1),
        product("Compote de pommes", 1),
        product("Endives", 1),
        product("Camembert", 2),
        product("Gadget", null),
    )

    private fun find(category: Long?, typed: String) = CategoryProducts.find(products, category, typed).map { it.name }

    @Test
    fun `US-15 les produits d'une categorie sont par ordre alphabetique, sans tenir compte des accents`() {
        assertEquals(listOf("Compote de pommes", "Endives", "Épinards", "Pommes de terre"), find(1, " "))
        assertEquals(listOf("Gadget"), find(null, ""))
    }

    @Test
    fun `US-15 la recherche porte sur le debut des mots de cette categorie seulement`() {
        assertEquals(listOf("Compote de pommes", "Pommes de terre"), find(1, "pomm"))
        assertEquals(listOf("Épinards"), find(1, "epi"))
        assertEquals(emptyList<String>(), find(1, "camem"))
    }

    @Test
    fun `US-15 un produit absent s'ajoute, un produit range ailleurs se deplace`() {
        fun decide(typed: String) = CategoryProducts.decide(products, 1, typed)
        assertEquals(PlaceDecision.Nothing, decide(" k "))
        assertEquals(PlaceDecision.Nothing, decide("epinard"))
        assertEquals(PlaceDecision.Add("Kumquats"), decide(" kumquats"))
        assertEquals(PlaceDecision.Add("Gadget"), decide("gadgets"))
        assertEquals(PlaceDecision.Move(products[4], 2), decide("camembert"))
    }
}
