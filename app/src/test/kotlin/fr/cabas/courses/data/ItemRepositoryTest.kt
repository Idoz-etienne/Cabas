package fr.cabas.courses.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.cabas.core.Catalogue
import fr.cabas.core.NameCheck
import fr.cabas.core.ShoppingList
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ItemRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var time = 100L
    private var db = CabasDatabase.open(context, "test.db")
    private val stores get() = StoreRepository(db)
    private val items get() = ItemRepository(db) { time }

    @After
    fun close() = db.close()

    private suspend fun names(store: Long) = ShoppingList.order(items.items(store).first()).map { it.name }

    @Test
    fun `la liste, les coches et l'ordre restent apres fermeture`() = runBlocking<Unit> {
        val store = stores.create("Leclerc").first!!
        val ids = listOf("Tomates", "Riz", "Pain").map { items.add(store, it, "1").second!! }
        items.setChecked(ids[0], true)
        db.close()
        db = CabasDatabase.open(context, "test.db")
        assertEquals(listOf("Riz", "Pain", "Tomates"), names(store))
        assertEquals(100L, items.items(store).first().single { it.id == ids[0] }.checkedAt)
        items.setChecked(ids[0], false)
        assertEquals(listOf("Tomates", "Riz", "Pain"), names(store))
    }

    @Test
    fun `US-19 l'ordre choisi reste apres fermeture et ne change que cette liste`() = runBlocking<Unit> {
        val store = stores.create("Leclerc").first!!
        val other = stores.create("Biocoop").first!!
        val ids = listOf("Gadget", "Bidule", "Machin").map { items.add(store, it, "").second!! }
        listOf("Gadget", "Machin").forEach { items.add(other, it, "") }
        items.move(ids[2], null, null)
        db.close()
        db = CabasDatabase.open(context, "test.db")
        assertEquals(listOf("Machin", "Gadget", "Bidule"), names(store))
        assertEquals(listOf("Gadget", "Machin"), names(other))
        items.add(store, "Truc", "")
        assertEquals(listOf("Machin", "Gadget", "Bidule", "Truc"), names(store))
    }

    @Test
    fun `US-20 la categorie change dans tous les magasins`() = runBlocking<Unit> {
        val store = stores.create("Leclerc").first!!
        val other = stores.create("Biocoop").first!!
        items.add(store, "Gadget", "")
        val tomatoes = items.add(store, "Tomates", "").second!!
        val id = items.add(store, "Bidule", "").second!!
        items.add(other, "Bidule", "")
        val category = items.items(store).first().single { it.id == tomatoes }.categoryId
        items.move(id, category, null)
        assertEquals(listOf("Gadget", "Bidule", "Tomates"), names(store))
        assertEquals(category, items.items(other).first().single().categoryId)
        items.move(id, null, null)
        assertEquals(null, items.items(other).first().single().categoryId)
    }

    @Test
    fun `US-07 supprimer les coches garde le nom en memoire`() = runBlocking<Unit> {
        val store = stores.create("Leclerc").first!!
        val id = items.add(store, "Tomates", "").second!!
        items.setChecked(id, true)
        items.deleteChecked(store)
        assertEquals(emptyList<String>(), names(store))
        val known = db.openHelper.readableDatabase.query("SELECT name FROM product WHERE lastUsedAt > 0").use {
            it.moveToFirst()
            it.getString(0)
        }
        assertEquals("Tomates", known)
    }

    @Test
    fun `US-06 renommer evite les doublons et suit les ajouts suivants`() = runBlocking<Unit> {
        val store = stores.create("Leclerc").first!!
        items.add(store, "Riz", "")
        val id = items.add(store, "Tomates", "").second!!
        assertEquals(NameCheck.Taken("Riz"), items.rename(id, "riz"))
        assertEquals(NameCheck.Valid("Courgettes"), items.rename(id, "courgettes"))
        assertEquals(id, items.add(store, "courgette", "").second)
        assertEquals(listOf("Riz", "Courgettes"), names(store))
    }

    private suspend fun category(store: Long, name: String): String? {
        val id = items.items(store).first().single { it.name == name }.categoryId
        return CategoryRepository(db).categories.first().firstOrNull { it.id == id }?.name
    }

    @Test
    fun `US-09 un produit prend sa categorie et son nom connus`() = runBlocking<Unit> {
        val store = stores.create("Leclerc").first!!
        listOf("tomates", "Citrons", "creme fraiche", "Tomates bien mûres", "Gadget").forEach { items.add(store, it, "") }
        assertEquals(listOf("Tomates", "Citrons", "Crème fraîche", "Tomates bien mûres", "Gadget"), names(store))
        assertEquals("Fruits et légumes", category(store, "Tomates"))
        assertEquals("Crèmerie", category(store, "Crème fraîche"))
        assertEquals("Fruits et légumes", category(store, "Tomates bien mûres"))
        assertEquals(null, category(store, "Gadget"))
    }

    @Test
    fun `US-09 un nom corrige est classe de nouveau, sinon il garde sa categorie`() = runBlocking<Unit> {
        val store = stores.create("Leclerc").first!!
        val id = items.add(store, "Tommattes", "").second!!
        assertEquals(null, category(store, "Tommattes"))
        items.rename(id, "Tomates")
        assertEquals("Fruits et légumes", category(store, "Tomates"))
        items.rename(id, "Cœurs de pigeon du voisin")
        assertEquals("Boucherie", category(store, "Cœurs de pigeon du voisin"))
        items.rename(id, "Truc du voisin")
        assertEquals("Boucherie", category(store, "Truc du voisin"))
    }

    @Test
    fun `US-10 les categories fournies sont la des la premiere ouverture`() = runBlocking<Unit> {
        assertEquals(Catalogue.categories.map { it.name }, CategoryRepository(db).categories.first().map { it.name })
    }
}
