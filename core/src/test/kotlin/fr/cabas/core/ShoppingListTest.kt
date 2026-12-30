package fr.cabas.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ShoppingListTest {
    private fun item(id: Long, name: String, checkedAt: Long? = null, quantity: String = "") =
        ListItem(id, ProductKey.of(name), name, quantity, id, checkedAt)

    @Test
    fun `US-04 majuscules, accents et pluriel simple ne comptent pas`() {
        val same = listOf(
            "tomate" to "Tomates",
            "TOMATES  CERISES" to "tomate cerise",
            "poireau" to "Poireaux",
            "oeufs" to "Œuf",
            "creme fraiche" to "Crème fraîche",
            "Beurre demi sel" to "beurre demi-sel",
            "huile d'olive" to "Huile d’olive",
        )
        same.forEach { (a, b) -> assertEquals("$a / $b", ProductKey.of(a), ProductKey.of(b)) }
    }

    @Test
    fun `US-04 des produits differents restent differents`() {
        val different = listOf("Pâté" to "Pâtes", "Pâtés" to "Pâte", "Riz" to "Rie", "Lait" to "Lait entier")
        different.forEach { (a, b) -> assertNotEquals("$a / $b", ProductKey.of(a), ProductKey.of(b)) }
        assertEquals(ProductKey.of("pates"), ProductKey.of("Pâtes"))
    }

    @Test
    fun `US-04 un nouveau produit garde sa quantite`() {
        assertEquals(
            AddDecision.New("tomate", "Tomates", "1 kg"),
            ShoppingList.decideAdd(emptyList(), " tomates ", " 1 kg "),
        )
        assertEquals(AddDecision.Blank, ShoppingList.decideAdd(emptyList(), "  ", "3"))
    }

    @Test
    fun `US-04 un produit deja a acheter est signale sans doublon`() {
        val tomatoes = item(1, "Tomates")
        assertEquals(AddDecision.AlreadyToBuy(tomatoes), ShoppingList.decideAdd(listOf(tomatoes), "tomate", "2"))
    }

    @Test
    fun `US-04 un produit coche redevient a acheter et sa quantite est remplacee, meme vide`() {
        val rice = item(1, "Riz", checkedAt = 5, quantity = "1 kg")
        assertEquals(AddDecision.BackToBuy(rice, ""), ShoppingList.decideAdd(listOf(rice), "riz", ""))
        assertEquals(AddDecision.BackToBuy(rice, "2 kg"), ShoppingList.decideAdd(listOf(rice), "riz", "2 kg"))
    }

    @Test
    fun `US-05 les coches descendent, le dernier coche en dernier`() {
        val items = listOf(item(1, "a", 20), item(2, "b"), item(3, "c", 10), item(4, "d"))
        assertEquals(listOf(2L, 4L, 3L, 1L), ShoppingList.order(items).map { it.id })
    }

    @Test
    fun `US-05 decoche, un produit retrouve sa place`() {
        val items = listOf(item(1, "a"), item(2, "b", 10), item(3, "c"))
        assertEquals(listOf(1L, 3L, 2L), ShoppingList.order(items).map { it.id })
        val back = items.map { it.copy(checkedAt = null) }
        assertEquals(listOf(1L, 2L, 3L), ShoppingList.order(back).map { it.id })
    }

    @Test
    fun `US-05 un produit tout juste coche ne bouge pas encore`() {
        val items = listOf(item(1, "a", 20), item(2, "b"), item(3, "c", 10))
        assertEquals(listOf(1L, 2L, 3L), ShoppingList.order(items, settling = setOf(1)).map { it.id })
    }

    @Test
    fun `US-05 l'ordre des coches tient meme si l'heure recule`() {
        val items = listOf(item(1, "a", 1_000), item(2, "b"))
        assertEquals(1_001, ShoppingList.nextCheckedAt(items) { 500 })
        assertEquals(2_000, ShoppingList.nextCheckedAt(items) { 2_000 })
    }

    @Test
    fun `US-06 renommer refuse un nom vide ou deja dans la liste`() {
        val items = listOf(item(1, "Tomates"), item(2, "Riz"))
        assertEquals(NameCheck.Empty, ShoppingList.checkRename(items, 2, " "))
        assertEquals(NameCheck.Taken("Tomates"), ShoppingList.checkRename(items, 2, "tomate"))
        assertEquals(NameCheck.Valid("Tomate"), ShoppingList.checkRename(items, 1, "tomate"))
    }

    private val categories = listOf("Boissons", "Épicerie", "Fromage").mapIndexed { i, name ->
        Category(i + 1L, name, "", "")
    }

    private fun sorted(items: List<ListItem>, settling: Set<Long> = emptySet()) =
        ShoppingList.group(items, categories, settling).map { g -> Triple(g.category?.name, g.items.map { it.id }, g.done) }

    @Test
    fun `US-10 les produits non classes en haut, puis les categories dans leur ordre`() {
        val items = listOf(
            item(1, "comte").copy(categoryId = 3),
            item(2, "piles"),
            item(3, "eau").copy(categoryId = 1),
            item(4, "cidre", checkedAt = 9).copy(categoryId = 1),
            item(5, "sirop").copy(categoryId = 1),
        )
        assertEquals(
            listOf(
                Triple(null, listOf(2L), false),
                Triple("Boissons", listOf(3L, 5L, 4L), false),
                Triple("Fromage", listOf(1L), false),
            ),
            sorted(items),
        )
        assertEquals(emptyList<Any>(), sorted(emptyList()))
    }

    @Test
    fun `US-12 une categorie dont tout est pris passe a la fin, une fois les appuis termines`() {
        val items = listOf(
            item(1, "eau", checkedAt = 9).copy(categoryId = 1),
            item(2, "riz").copy(categoryId = 2),
            item(3, "piles", checkedAt = 4),
        )
        assertEquals(
            listOf(Triple(null, listOf(3L), false), Triple("Boissons", listOf(1L), false), Triple("Épicerie", listOf(2L), false)),
            sorted(items, settling = setOf(1)),
        )
        assertEquals(
            listOf(Triple(null, listOf(3L), false), Triple("Épicerie", listOf(2L), false), Triple("Boissons", listOf(1L), true)),
            sorted(items),
        )
    }

    @Test
    fun `US-19 deplacer dans sa categorie, meme quand les categories sont melangees`() {
        val items = listOf(
            item(1, "eau").copy(categoryId = 1),
            item(2, "comte").copy(categoryId = 3),
            item(3, "jus").copy(categoryId = 1),
            item(4, "cidre").copy(categoryId = 1),
        )
        assertEquals(listOf(4L, 1L, 2L, 3L), ShoppingList.move(items, 4, category = 1, after = null))
        assertEquals(listOf(2L, 3L, 1L, 4L), ShoppingList.move(items, 1, category = 1, after = 3))
        assertEquals(listOf(1L, 2L, 3L, 4L), ShoppingList.move(items, 9, category = 1, after = 3))
        assertEquals(listOf(1L, 3L, 2L, 4L), ShoppingList.move(items, 3, category = 1, after = 1))
    }

    @Test
    fun `US-19 un produit coche garde sa place parmi les autres`() {
        val items = listOf(item(1, "eau"), item(2, "jus", checkedAt = 9), item(3, "cidre"))
        assertEquals(listOf(3L, 1L, 2L), ShoppingList.move(items, 3, category = null, after = null))
        assertEquals(listOf(2L, 3L, 1L), ShoppingList.move(items, 1, category = null, after = 3))
    }

    @Test
    fun `US-20 poser en tete d'une autre categorie, ou dans une categorie vide`() {
        val items = listOf(item(1, "eau").copy(categoryId = 1), item(2, "comte").copy(categoryId = 3), item(3, "brie").copy(categoryId = 3))
        assertEquals(listOf(2L, 1L, 3L), ShoppingList.move(items, 2, category = 1, after = null).let { listOf(it[0], it[1], it[2]) })
        assertEquals(listOf(1L, 2L, 3L), ShoppingList.move(items, 2, category = 7, after = null))
    }

    @Test
    fun `US-10 un produit dont la categorie n'existe plus est non classe`() =
        assertEquals(listOf(Triple(null, listOf(1L), false)), sorted(listOf(item(1, "eau").copy(categoryId = 99))))
}
