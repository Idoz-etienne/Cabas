package fr.cabas.courses.data

import android.content.ContentResolver
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import fr.cabas.core.ProductKey
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** US-16 et US-17 */
class BackupRepository(
    private val db: CabasDatabase,
    private val theme: ThemePreference,
    private val decor: DecorPreference,
    private val check: CheckPreference,
    private val resolver: ContentResolver,
    private val appVersion: String,
) {
    private val dao = db.backup()

    /** Rend faux si le fichier n'a pas pu être écrit en entier. */
    suspend fun export(target: Uri): Boolean = withContext(Dispatchers.IO) {
        val text = BackupFile.write(current(), appVersion)
        attempt {
            // « wt » : en remplaçant un fichier plus long, il n'en reste rien.
            resolver.openOutputStream(target, "wt")?.use { it.write(text.toByteArray()) } != null
        } ?: false
    }

    suspend fun read(source: Uri): BackupReading = withContext(Dispatchers.IO) {
        attempt { resolver.openInputStream(source)?.use { it.readAtMost(MAX_BYTES) } }
            ?.let { BackupFile.read(String(it, Charsets.UTF_8)) }
            ?: BackupReading.Unreadable
    }

    suspend fun current(): Backup = db.withTransaction {
        val items = dao.items().groupBy { it.storeId }
        Backup(
            theme = theme.choice.value.stored,
            decor = decor.on.value,
            ways = check.ways.value,
            categories = dao.categories().map { BackupCategory(it.id, it.name, it.icon, it.color, it.provided) },
            products = dao.products().map { BackupProduct(it.name, it.categoryId, it.lastUsedAt, it.forgotten) },
            stores = dao.stores().map { store ->
                BackupStore(store.name, items[store.id].orEmpty().map { BackupItem(it.name, it.quantity, it.checkedAt) })
            },
        )
    }

    /** Remplace tout, ou ne change rien et rend faux si le contenu est incohérent. */
    suspend fun restore(backup: Backup): Boolean {
        try {
            db.withTransaction { replace(backup) }
        } catch (_: SQLiteException) {
            return false
        }
        ThemeChoice.entries.firstOrNull { it.stored == backup.theme }?.let(theme::set)
        backup.decor?.let(decor::set)
        backup.ways?.let(check::set)
        return true
    }

    private suspend fun replace(backup: Backup) {
        dao.deleteStores()
        dao.deleteProducts()
        dao.deleteCategories()
        dao.insertCategories(
            backup.categories.mapIndexed { index, it ->
                CategoryEntity(it.id, it.name, it.icon, it.color, index + 1L, it.provided)
            },
        )
        // Les formes de comparaison sont recalculées : elles ne dépendent pas de la version qui a exporté.
        val products = backup.products.associateTo(mutableMapOf()) {
            val key = ProductKey.of(it.name)
            key to ProductEntity(key, it.name, it.lastUsedAt, it.category, it.forgotten)
        }
        val items = backup.stores.flatMapIndexed { index, store ->
            val id = dao.insertStore(StoreEntity(name = store.name, position = index + 1L))
            store.items.mapIndexed { place, it ->
                val key = ProductKey.of(it.name)
                products.getOrPut(key) { ProductEntity(key, it.name, lastUsedAt = 1, categoryId = null) }
                ItemEntity(
                    storeId = id,
                    productKey = key,
                    name = it.name,
                    quantity = it.quantity,
                    position = place + 1L,
                    checkedAt = it.checkedAt,
                )
            }
        }
        dao.insertProducts(products.values.toList())
        dao.insertItems(items)
    }

    fun fileName(source: Uri): String =
        attempt {
            resolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } ?: source.lastPathSegment.orEmpty()

    /** Le fichier appartient à une autre app (Drive, téléphone…), qui peut refuser de bien des façons. */
    private inline fun <T> attempt(action: () -> T): T? = try {
        action()
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null
    }

    /** Vide au-delà de [max] : une vidéo choisie par erreur ne doit pas remplir la mémoire. */
    private fun InputStream.readAtMost(max: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = read(buffer)
            if (count < 0) return out.toByteArray()
            if (out.size() + count > max) return null
            out.write(buffer, 0, count)
        }
    }

    private companion object {
        const val MAX_BYTES = 10 * 1024 * 1024
    }
}
