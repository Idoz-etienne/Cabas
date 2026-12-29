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
class CategoryRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = CabasDatabase.open(context, "categories.db")
    private val categories = CategoryRepository(db)
    private val stores = StoreRepository(db)
    private val items = ItemRepository(db) { 50 }

    @After
    fun close() = db.close()

    private suspend fun all() = categories.categories.first()

    private suspend fun create(name: String) = categories.create(name, "plante", "vert").first!!

    @Test
    fun `US-14 une categorie creee arrive a la fin et n'est pas une categorie d'origine`() = runBlocking<Unit> {
        assertEquals(List(13) { true }, all().map { it.provided })
        create("  jardin ")
        val last = all().last()
        assertEquals(listOf("Jardin", "plante", "vert", false), listOf(last.name, last.icon, last.color, last.provided))
        assertEquals(14, all().size)
    }

    @Test
    fun `US-14 un nom vide ou deja pris est refuse`() = runBlocking<Unit> {
        assertEquals(null to NameCheck.Empty, categories.create("  ", "plante", "vert"))
        assertEquals(null to NameCheck.Taken("Crèmerie"), categories.create("cremerie", "plante", "vert"))
        val id = create("Jardin")
        assertEquals(NameCheck.Taken("Boissons"), categories.rename(id, "boissons"))
        assertEquals(NameCheck.Valid("JARDIN"), categories.rename(id, "JARDIN"))
        assertEquals("JARDIN", all().last().name)
    }

    @Test
    fun `US-14 une categorie d'origine se modifie mais ne se supprime pas`() = runBlocking<Unit> {
        val first = all().first()
        categories.rename(first.id, "Boire")
        categories.setLook(first.id, "plante", "vert")
        categories.delete(first.id)
        assertEquals(first.copy(name = "Boire", icon = "plante", color = "vert"), all().first())
    }

    @Test
    fun `US-14 supprimer une categorie laisse ses produits dans les listes, sans categorie`() = runBlocking<Unit> {
        val id = create("Jardin")
        val store = stores.create("Leclerc").first!!
        val item = items.add(store, "Terreau", "2 sacs").second!!
        items.setCategory(item, id)
        assertEquals(1, categories.sizes.first()[id])
        categories.delete(id)
        assertEquals(13, all().size)
        val kept = items.items(store).first().single()
        assertEquals(listOf("Terreau", "2 sacs", null), listOf(kept.name, kept.quantity, kept.categoryId))
    }

    @Test
    fun `US-23 l'ordre choisi reste, celles qu'il ne cite pas passent apres`() = runBlocking<Unit> {
        val before = all().map { it.id }
        val moved = listOf(before[12], before[3])
        categories.setOrder(listOf(before[12], 999, before[3]))
        assertEquals(moved + (before - moved.toSet()), all().map { it.id })
        assertEquals(create("Jardin"), all().last().id)
    }
}
