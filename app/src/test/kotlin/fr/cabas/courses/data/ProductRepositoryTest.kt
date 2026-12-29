package fr.cabas.courses.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.cabas.core.NameCheck
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = CabasDatabase.open(context, "products.db")
    private val products = ProductRepository(db) { 50 }
    private val items = ItemRepository(db) { 50 }
    private val stores = StoreRepository(db)

    @After
    fun close() = db.close()

    private suspend fun store(name: String, vararg names: String): Long {
        val id = stores.create(name).first!!
        names.forEach { items.add(id, it, "1") }
        return id
    }

    private suspend fun known(name: String) = items.known.first().singleOrNull { it.name == name }

    private suspend fun list(store: Long) = items.items(store).first().sortedBy { it.position }

    private suspend fun unclassified() = products.unclassified.first().associate { it.product.name to it.stores }

    @Test
    fun `US-15 un produit retire n'est plus propose mais reste dans les listes`() = runBlocking<Unit> {
        val leclerc = store("Leclerc", "Tomates")
        val undo = products.forget("tomate")
        assertEquals(null, known("Tomates"))
        assertEquals(listOf("Tomates" to null), list(leclerc).map { it.name to it.categoryId })
        assertEquals(emptyMap<String, List<String>>(), unclassified())
        undo()
        assertEquals(5L, known("Tomates")?.categoryId)
    }

    @Test
    fun `US-24 un produit oublie revient s'il est ecrit ou range de nouveau`() = runBlocking<Unit> {
        val leclerc = store("Leclerc", "Gadget", "Truc")
        products.forget("gadget")
        products.forget("truc")
        list(leclerc).forEach { items.delete(it.id) }
        items.add(leclerc, "Gadget", "")
        products.setCategory("truc", 3)
        assertEquals(mapOf("Gadget" to listOf("Leclerc")), unclassified())
        assertEquals(3L, known("Truc")?.categoryId)
    }

    @Test
    fun `US-24 les produits sans categorie disent dans quelles listes ils sont`() = runBlocking<Unit> {
        val leclerc = store("Leclerc", "Gadget", "Truc", "Tomates")
        store("Biocoop", "Gadget")
        items.delete(list(leclerc).single { it.name == "Truc" }.id)
        assertEquals(mapOf("Gadget" to listOf("Leclerc", "Biocoop"), "Truc" to emptyList()), unclassified())
    }

    @Test
    fun `US-15 ranger un produit nouveau ou deja connu, puis annuler`() = runBlocking<Unit> {
        val undoNew = products.place("kumquats", 5)
        assertEquals(5L, known("Kumquats")?.categoryId)
        undoNew()
        assertEquals(null, known("Kumquats"))
        val before = known("Camembert")!!
        val undoMove = products.place("Camembert", 5)
        assertEquals(5L, known("Camembert")?.categoryId)
        undoMove()
        assertEquals(before, known("Camembert"))
    }

    @Test
    fun `US-15 corriger un nom vaut pour toutes les listes et s'annule`() = runBlocking<Unit> {
        val leclerc = store("Leclerc", "Tomattes", "Riz")
        val biocoop = store("Biocoop", "Tomattes")
        val (check, undo) = products.rename("tomatte", "tomates du jardin")
        assertEquals(NameCheck.Valid("Tomates du jardin"), check)
        assertEquals(listOf("Tomates du jardin", "Riz"), list(leclerc).map { it.name })
        assertEquals(null, known("Tomattes"))
        items.setChecked(list(biocoop).single().id, true)
        undo!!()
        assertEquals(listOf("Tomattes" to true), list(biocoop).map { it.name to it.checked })
        assertEquals(listOf("Tomattes", "Riz"), list(leclerc).map { it.name })
        assertEquals(null, known("Tomates du jardin"))
    }

    @Test
    fun `US-15 un nom vide ou deja pris est refuse, sauf celui d'un produit oublie`() = runBlocking<Unit> {
        val leclerc = store("Leclerc", "Gadget", "Truc")
        assertEquals(NameCheck.Empty, products.rename("gadget", " ").first)
        assertEquals(NameCheck.Taken("Riz"), products.rename("gadget", "riz").first)
        products.forget("truc")
        assertEquals(NameCheck.Taken("Truc"), products.rename("gadget", "truc").first)
        items.delete(list(leclerc).single { it.name == "Truc" }.id)
        assertEquals(NameCheck.Valid("Truc"), products.rename("gadget", "truc").first)
        assertEquals(listOf("Truc"), list(leclerc).map { it.name })
    }
}
