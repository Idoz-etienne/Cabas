package fr.cabas.courses.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StoreRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var db = CabasDatabase.open(context, "test.db")
    private val repository get() = StoreRepository(db)

    @After
    fun close() = db.close()

    @Test
    fun `US-02 le compteur ne compte que les produits non coches`() = runBlocking<Unit> {
        val leclerc = repository.create("Leclerc").first!!
        repository.create("Biocoop")
        item(leclerc, "tomate", null)
        item(leclerc, "riz", null)
        item(leclerc, "pain", 5)
        assertEquals(listOf(3 to 2, 0 to 0), repository.stores.first().map { it.total to it.toBuy })
    }

    @Test
    fun `US-03 supprimer un magasin supprime sa liste seulement`() = runBlocking<Unit> {
        val leclerc = repository.create("Leclerc").first!!
        val biocoop = repository.create("Biocoop").first!!
        item(leclerc, "riz", null)
        item(biocoop, "riz", null)
        repository.delete(leclerc)
        assertEquals(listOf("Biocoop" to 1), repository.stores.first().map { it.name to it.total })
        val left = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM item").use {
            it.moveToFirst()
            it.getInt(0)
        }
        assertEquals(1, left)
    }

    @Test
    fun `les magasins restent apres fermeture, dans l'ordre de creation`() = runBlocking<Unit> {
        listOf("Leclerc", "Biocoop", "Pharmacie").forEach { repository.create(it) }
        db.close()
        db = CabasDatabase.open(context, "test.db")
        assertEquals(listOf("Leclerc", "Biocoop", "Pharmacie"), repository.stores.first().map { it.name })
    }

    @Test
    fun `US-18 l'ordre choisi est conserve, un nouveau magasin va a la fin`() = runBlocking<Unit> {
        val (leclerc, biocoop, marche) = listOf("Leclerc", "Biocoop", "Marché").map { repository.create(it).first!! }
        repository.setOrder(listOf(marche, leclerc, biocoop))
        db.close()
        db = CabasDatabase.open(context, "test.db")
        assertEquals(listOf("Marché", "Leclerc", "Biocoop"), repository.stores.first().map { it.name })
        repository.create("Pharmacie")
        assertEquals(listOf("Marché", "Leclerc", "Biocoop", "Pharmacie"), repository.stores.first().map { it.name })
    }

    @Test
    fun `US-18 un magasin supprime est ignore, un magasin oublie reste a la fin`() = runBlocking<Unit> {
        val (leclerc, biocoop, marche) = listOf("Leclerc", "Biocoop", "Marché").map { repository.create(it).first!! }
        repository.delete(leclerc)
        repository.setOrder(listOf(marche, leclerc))
        assertEquals(listOf(marche, biocoop), repository.stores.first().map { it.id })
    }

    private fun item(store: Long, key: String, checkedAt: Long?) {
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO item (storeId, productKey, name, quantity, position, checkedAt) VALUES (?, ?, ?, '', 1, ?)",
            arrayOf<Any?>(store, key, key, checkedAt),
        )
    }
}
