package fr.cabas.courses

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.cabas.courses.data.CabasDatabase
import java.io.File
import java.io.FileNotFoundException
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
        current.query("SELECT name FROM product").use {
            it.moveToFirst()
            assertEquals("Tomates", it.getString(0))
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
