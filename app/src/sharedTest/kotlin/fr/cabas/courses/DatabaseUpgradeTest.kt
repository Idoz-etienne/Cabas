package fr.cabas.courses

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.cabas.courses.data.CabasDatabase
import fr.cabas.courses.data.StoreRepository
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Une base créée par la toute première version doit s'ouvrir avec la version actuelle, données comprises.
 * Ce test reste tel quel : chaque nouvelle version de la base devra le passer.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseUpgradeTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun aDatabaseFromVersion1KeepsItsData() {
        createFromSchema(version = 1).use {
            it.execSQL("INSERT INTO store (id, name, position) VALUES (1, 'Leclerc', 1)")
            it.execSQL(
                "INSERT INTO item (id, storeId, productKey, name, quantity, position, checkedAt) " +
                    "VALUES (1, 1, 'tomate', 'Tomates', '1 kg', 1, NULL), (2, 1, 'riz', 'Riz', '', 2, 42)",
            )
            it.execSQL("INSERT INTO product (`key`, name, lastUsedAt) VALUES ('tomate', 'Tomates', 7)")
        }

        val db = CabasDatabase.open(context, FILE)
        val current = db.openHelper.writableDatabase
        val items = "SELECT store.name, item.name, quantity, checkedAt FROM item JOIN store ON store.id = storeId ORDER BY item.id"
        current.query(items).use {
            it.moveToFirst()
            assertEquals(listOf("Leclerc", "Tomates", "1 kg", null), (0..3).map(it::getString))
            it.moveToNext()
            assertEquals(listOf("Leclerc", "Riz", "", "42"), (0..3).map(it::getString))
        }
        current.query("SELECT name FROM product WHERE lastUsedAt > 0").use {
            it.moveToFirst()
            assertEquals("Tomates", it.getString(0))
        }
        db.close()
    }

    @Test
    fun version2ClassifiesTheProductsAlreadyTyped() {
        createFromSchema(version = 1).use {
            it.execSQL("INSERT INTO store (id, name, position) VALUES (1, 'Leclerc', 1)")
            listOf("tomate" to "Tomate", "tomate bien mure" to "Tomates bien mûres", "gadget" to "Gadget")
                .forEachIndexed { index, (key, name) ->
                    it.execSQL("INSERT INTO product (`key`, name, lastUsedAt) VALUES ('$key', '$name', 7)")
                    it.execSQL(
                        "INSERT INTO item (storeId, productKey, name, quantity, position, checkedAt) " +
                            "VALUES (1, '$key', '$name', '', $index, NULL)",
                    )
                }
        }

        val db = CabasDatabase.open(context, FILE)
        val current = db.openHelper.writableDatabase
        val query = "SELECT item.name, product.name, category.name FROM item " +
            "JOIN product ON product.`key` = item.productKey LEFT JOIN category ON category.id = categoryId ORDER BY item.position"
        current.query(query).use {
            val rows = buildList { while (it.moveToNext()) add((0..2).map(it::getString)) }
            assertEquals(
                listOf(
                    // Le nom écrit par la personne reste le sien, même si l'app fournit « Tomates ».
                    listOf("Tomate", "Tomate", "Fruits et légumes"),
                    listOf("Tomates bien mûres", "Tomates bien mûres", "Fruits et légumes"),
                    listOf("Gadget", "Gadget", null),
                ),
                rows,
            )
        }
        current.query("SELECT COUNT(*) FROM category").use {
            it.moveToFirst()
            assertEquals(13, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun version3KnowsWhichCategoriesComeWithTheApp() {
        createFromSchema(version = 2).use {
            it.execSQL("INSERT INTO category (id, name, icon, color, position) VALUES (4, 'Épicerie', 'bocal', 'peche', 1)")
            it.execSQL("INSERT INTO product (`key`, name, lastUsedAt, categoryId) VALUES ('riz', 'Riz', 7, 4)")
        }

        val db = CabasDatabase.open(context, FILE)
        val query = "SELECT category.name, provided, product.name, lastUsedAt, forgotten FROM product " +
            "JOIN category ON category.id = categoryId"
        db.openHelper.writableDatabase.query(query).use {
            it.moveToFirst()
            assertEquals(listOf("Épicerie", "1", "Riz", "7", "0"), (0..4).map(it::getString))
        }
        db.close()
    }

    /** La 0.7.0 est installée chez les premiers utilisateurs, avec leurs vraies listes. */
    @Test
    fun aDatabaseFromThe070KeepsItsDataAndItsOrder() {
        createFromSchema(version = 3).use {
            it.execSQL("INSERT INTO store (id, name, position) VALUES (1, 'Leclerc', 1), (2, 'Biocoop', 2), (3, 'Marché', 3)")
            it.execSQL("INSERT INTO category (id, name, icon, color, position, provided) VALUES (1, 'Jardin', 'plante', 'vert', 1, 0)")
            it.execSQL(
                "INSERT INTO product (`key`, name, lastUsedAt, categoryId, forgotten) " +
                    "VALUES ('terreau', 'Terreau', 7, 1, 0), ('gadget', 'Gadget', 8, NULL, 1)",
            )
            it.execSQL(
                "INSERT INTO item (id, storeId, productKey, name, quantity, position, checkedAt) " +
                    "VALUES (1, 2, 'terreau', 'Terreau', '2 sacs', 1, NULL), (2, 2, 'gadget', 'Gadget', '', 2, 42)",
            )
        }

        val db = CabasDatabase.open(context, FILE)
        runBlocking {
            val stores = StoreRepository(db)
            assertEquals(listOf("Leclerc" to 0, "Biocoop" to 2, "Marché" to 0), stores.stores.first().map { it.name to it.total })
            stores.setOrder(listOf(3, 1, 2))
            assertEquals(listOf("Marché" to 0, "Leclerc" to 0, "Biocoop" to 1), stores.stores.first().map { it.name to it.toBuy })
        }
        val query = "SELECT item.name, quantity, checkedAt, category.name, forgotten FROM item " +
            "JOIN product ON product.`key` = productKey LEFT JOIN category ON category.id = categoryId ORDER BY item.position"
        db.openHelper.writableDatabase.query(query).use {
            val rows = buildList { while (it.moveToNext()) add((0..4).map(it::getString)) }
            assertEquals(listOf(listOf("Terreau", "2 sacs", null, "Jardin", "0"), listOf("Gadget", "", "42", null, "1")), rows)
        }
        db.close()
    }

    /** Recrée la base telle que Room la créait dans cette version, d'après app/schemas. */
    private fun createFromSchema(version: Int): SQLiteDatabase {
        val schema = JSONObject(readSchema(version)).getJSONObject("database")
        context.deleteDatabase(FILE)
        val db = context.openOrCreateDatabase(FILE, Context.MODE_PRIVATE, null)
        schema.getJSONArray("entities").objects().forEach { entity ->
            val table = entity.getString("tableName")
            db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            entity.optJSONArray("indices")?.objects()?.forEach {
                db.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", table))
            }
        }
        val setup = schema.getJSONArray("setupQueries")
        (0 until setup.length()).forEach { db.execSQL(setup.getString(it)) }
        db.version = version
        return db
    }

    /** Dans les ressources de l'APK de test sur émulateur, dans le dossier du projet sur la JVM. */
    private fun readSchema(version: Int): String {
        val path = "${CabasDatabase::class.java.name}/$version.json"
        return try {
            InstrumentationRegistry.getInstrumentation().context.assets.open(path).reader().use { it.readText() }
        } catch (_: FileNotFoundException) {
            File("schemas/$path").readText()
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)

    private companion object {
        const val FILE = "migration-test.db"
    }
}
