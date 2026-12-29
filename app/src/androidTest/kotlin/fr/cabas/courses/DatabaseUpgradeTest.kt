package fr.cabas.courses

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.cabas.courses.data.CabasDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Une base créée par la toute première version doit s'ouvrir avec la version actuelle, données comprises.
 * Ce test reste tel quel : chaque nouvelle version de la base devra le passer.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseUpgradeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @get:Rule
    val helper = MigrationTestHelper(instrumentation, CabasDatabase::class.java)

    @Test
    fun aDatabaseFromVersion1KeepsItsData() {
        helper.createDatabase(FILE, 1).use {
            it.execSQL("INSERT INTO store (id, name, position) VALUES (1, 'Leclerc', 1)")
            it.execSQL(
                "INSERT INTO item (id, storeId, productKey, name, quantity, position, checkedAt) " +
                    "VALUES (1, 1, 'tomate', 'Tomates', '1 kg', 1, NULL), (2, 1, 'riz', 'Riz', '', 2, 42)",
            )
            it.execSQL("INSERT INTO product (`key`, name, lastUsedAt) VALUES ('tomate', 'Tomates', 7)")
        }
        val db = CabasDatabase.open(instrumentation.targetContext, FILE)
        db.query("SELECT store.name, item.name, quantity, checkedAt FROM item JOIN store ON store.id = storeId ORDER BY item.id", null)
            .use {
                it.moveToFirst()
                assertEquals(listOf("Leclerc", "Tomates", "1 kg", null), (0..3).map(it::getString))
                it.moveToNext()
                assertEquals(listOf("Leclerc", "Riz", "", "42"), (0..3).map(it::getString))
            }
        db.query("SELECT name FROM product", null).use {
            it.moveToFirst()
            assertEquals("Tomates", it.getString(0))
        }
        db.close()
    }

    private companion object {
        const val FILE = "migration-test.db"
    }
}
