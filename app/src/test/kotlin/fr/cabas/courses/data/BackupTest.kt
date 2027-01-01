package fr.cabas.courses.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = CabasDatabase.open(context, "backup.db")
    private val theme = ThemePreference(context)
    private val decor = DecorPreference(context)
    private val check = CheckPreference(context)
    private val backups = BackupRepository(db, theme, decor, check, context.contentResolver, "1.2.3")
    private val stores = StoreRepository(db)
    private val items = ItemRepository(db) { 50 }
    private val categories = CategoryRepository(db)

    /** Fichier exporté par la 0.5.0. Ne jamais le modifier : il doit rester lisible par toutes les versions suivantes. */
    private val format1 = """
        {"app":"cabas","format":1,"version":"0.5.0","reglages":{"theme":"sombre"},
        "categories":[{"id":7,"nom":"Jardin","icone":"plante","couleur":"vert"},{"id":2,"nom":"Épicerie","icone":"bocal","couleur":"peche"}],
        "produits":[{"nom":"Terreau","categorie":7,"saisi":12},{"nom":"Riz","categorie":2,"saisi":0},{"nom":"Gadget","saisi":3}],
        "magasins":[{"nom":"Leclerc","liste":[{"nom":"Terreau","quantite":"2 sacs"},{"nom":"Riz","quantite":"","coche":99}]},
        {"nom":"Marché","liste":[]}]}
    """.trimIndent()

    /** Fichier exporté par la 0.9.0. Ne jamais le modifier non plus. */
    private val format2 = """
        {"app":"cabas","format":2,"version":"0.9.0","reglages":{"theme":"clair"},
        "categories":[{"id":7,"nom":"Jardin","icone":"plante","couleur":"vert","origine":false},{"id":2,"nom":"Manger","icone":"bocal","couleur":"peche","origine":true}],
        "produits":[{"nom":"Terreau","categorie":7,"saisi":12},{"nom":"Riz","categorie":2,"saisi":0},{"nom":"Gadget","saisi":3,"oublie":true}],
        "magasins":[{"nom":"Marché","liste":[]},{"nom":"Leclerc","liste":[{"nom":"Riz","quantite":"1 kg"},{"nom":"Terreau","quantite":""}]}]}
    """.trimIndent()

    /** Fichier exporté par la 1.0.0. Ne jamais le modifier non plus. */
    private val format3 = """
        {"app":"cabas","format":3,"version":"1.0.0","reglages":{"theme":"sombre","toucher":false,"glisser":true},
        "categories":[{"id":2,"nom":"Épicerie","icone":"bocal","couleur":"peche","origine":true}],
        "produits":[{"nom":"Riz","categorie":2,"saisi":4}],
        "magasins":[{"nom":"Leclerc","liste":[{"nom":"Riz","quantite":"1 kg","coche":99}]}]}
    """.trimIndent()

    @After
    fun close() = db.close()

    private fun valid(text: String) = (BackupFile.read(text) as BackupReading.Valid).backup

    private fun file(name: String, content: ByteArray) =
        Uri.fromFile(File(context.cacheDir, name).apply { writeBytes(content) })

    @Test
    fun `US-17 un export au format 1 reste lisible`() = runBlocking<Unit> {
        assertTrue(backups.restore(valid(format1)))
        assertEquals(listOf("Leclerc" to 1, "Marché" to 0), stores.stores.first().map { it.name to it.toBuy })
        assertEquals(listOf("Jardin", "Épicerie"), categories.categories.first().map { it.name })
        assertEquals(listOf(false, true), categories.categories.first().map { it.provided })
        val list = items.items(stores.stores.first().first().id).first().sortedBy { it.position }
        assertEquals(listOf("Terreau" to "2 sacs", "Riz" to ""), list.map { it.name to it.quantity })
        assertEquals(listOf(null, 99L), list.map { it.checkedAt })
        assertEquals(listOf(7L, 2L), list.map { it.categoryId })
        assertEquals(ThemeChoice.Dark, theme.choice.value)
        assertEquals(listOf("Terreau", "Gadget"), items.known.first().filter { it.used }.map { it.name }.sortedDescending())
    }

    @Test
    fun `US-17 un export au format 2 reste lisible et ne change pas les facons de cocher`() = runBlocking<Unit> {
        check.set(CheckWays(touch = true, slide = true))
        assertTrue(backups.restore(valid(format2)))
        assertEquals(CheckWays(touch = true, slide = true), check.ways.value)
        assertEquals(listOf("Marché", "Leclerc"), stores.stores.first().map { it.name })
        assertEquals(listOf("Jardin" to false, "Manger" to true), categories.categories.first().map { it.name to it.provided })
        val leclerc = stores.stores.first().last().id
        assertEquals(listOf("Riz" to "1 kg", "Terreau" to ""), items.items(leclerc).first().map { it.name to it.quantity })
        assertEquals(ThemeChoice.Light, theme.choice.value)
        assertEquals(listOf("Riz", "Terreau"), items.known.first().map { it.name }.sorted())
    }

    @Test
    fun `US-17 un export au format 3 reste lisible et ne change pas les ecrans colores`() = runBlocking<Unit> {
        for (decorated in listOf(false, true)) {
            decor.set(decorated)
            assertTrue(backups.restore(valid(format3)))
            assertEquals(decorated, decor.on.value)
        }
        assertEquals(CheckWays(touch = false, slide = true), check.ways.value)
        assertEquals(ThemeChoice.Dark, theme.choice.value)
        val list = items.items(stores.stores.first().single().id).first()
        assertEquals(listOf(Triple("Riz", "1 kg", 99L)), list.map { Triple(it.name, it.quantity, it.checkedAt) })
    }

    @Test
    fun `US-25 le choix des ecrans colores suit l'export et reste apres fermeture`() = runBlocking<Unit> {
        decor.set(false)
        val text = BackupFile.write(backups.current(), "1.1.0")
        decor.set(true)
        assertTrue(backups.restore(valid(text)))
        assertFalse(decor.on.value)
        assertFalse(DecorPreference(context).on.value)
    }

    @Test
    fun `US-22 les facons de cocher suivent l'export`() = runBlocking<Unit> {
        check.set(CheckWays(touch = false, slide = true))
        val text = BackupFile.write(backups.current(), "0.10.0")
        check.set(CheckWays())
        assertTrue(backups.restore(valid(text)))
        assertEquals(CheckWays(touch = false, slide = true), check.ways.value)
        assertFalse(check.set(CheckWays(touch = false, slide = false)))
        assertEquals(CheckWays(touch = false, slide = true), CheckPreference(context).ways.value)
        // Un fichier retouché à la main ne peut pas empêcher de cocher.
        assertEquals(null, valid(text.replace("\"glisser\": true", "\"glisser\": false")).ways)
    }

    @Test
    fun `US-16 exporter, tout changer puis importer rend les memes donnees`() = runBlocking<Unit> {
        val leclerc = stores.create("Leclerc").first!!
        val eggs = items.add(leclerc, "Œufs « bio » \\ \"plein air\"", "2 × 6").second!!
        items.add(leclerc, "Gadget", "")
        items.setChecked(eggs, true)
        items.setCategory(items.items(leclerc).first().single { it.name == "Gadget" }.id, 3)
        val market = stores.create("Marché").first!!
        stores.setOrder(listOf(market, leclerc))
        val garden = categories.create("Jardin", "plante", "vert").first!!
        categories.rename(1, "Boire")
        categories.setOrder(listOf(garden))
        db.openHelper.writableDatabase.execSQL("UPDATE product SET forgotten = 1 WHERE name = 'Gadget'")
        val before = backups.current()
        val target = file("sauvegarde.json", ByteArray(5_000_000) { 'x'.code.toByte() })
        assertTrue(backups.export(target))

        stores.delete(leclerc)
        categories.delete(garden)
        items.add(stores.create("Biocoop").first!!, "Lait", "")
        assertTrue(backups.restore((backups.read(target) as BackupReading.Valid).backup))
        assertEquals(before, backups.current())
        assertEquals(listOf("Marché", "Leclerc"), stores.stores.first().map { it.name })
        assertEquals(listOf("Jardin" to false, "Boire" to true), categories.categories.first().take(2).map { it.name to it.provided })
        assertEquals("sauvegarde.json", backups.fileName(target))
    }

    @Test
    fun `US-17 un fichier illisible est refuse`() = runBlocking<Unit> {
        val bad = listOf(
            "", "bonjour", "[]", "{}", "{\"app\":\"autre\",\"format\":1}", format1.dropLast(40),
            format1.replace("\"nom\":\"Riz\"", "\"nom\":\" \""), format1.replace("\"quantite\":\"2 sacs\"", "\"x\":1"),
        )
        bad.forEach { assertEquals(it, BackupReading.Unreadable, BackupFile.read(it)) }
        assertEquals(BackupReading.TooRecent, BackupFile.read(format1.replace("\"format\":1", "\"format\":99")))
        assertEquals(BackupReading.Unreadable, backups.read(file("photo.jpg", ByteArray(2_000) { it.toByte() })))
        assertEquals(BackupReading.Unreadable, backups.read(file("video.mp4", ByteArray(11 * 1024 * 1024))))
        assertEquals(BackupReading.Unreadable, backups.read(Uri.fromFile(File(context.cacheDir, "absent.json"))))
        assertTrue(BackupFile.read("\uFEFF$format1") is BackupReading.Valid)
    }

    @Test
    fun `US-17 un contenu incoherent ne modifie rien`() = runBlocking<Unit> {
        theme.set(ThemeChoice.Light)
        items.add(stores.create("Leclerc").first!!, "Tomates", "1 kg")
        val before = backups.current()
        val unknownCategory = format1.replace("\"categorie\":2", "\"categorie\":55")
        val twiceTheSame = format1.replace("{\"nom\":\"Riz\",\"quantite\"", "{\"nom\":\"terreau\",\"quantite\"")
        listOf(unknownCategory, twiceTheSame).forEach { assertFalse(backups.restore(valid(it))) }
        assertEquals(before, backups.current())
    }

    @Test
    fun `US-16 un emplacement refuse est signale`() = runBlocking {
        assertFalse(backups.export(Uri.fromFile(File(context.cacheDir, "absent/sauvegarde.json"))))
    }
}
