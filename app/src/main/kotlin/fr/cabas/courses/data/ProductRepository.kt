package fr.cabas.courses.data

import androidx.room.withTransaction
import fr.cabas.core.Clock
import fr.cabas.core.KnownProduct
import fr.cabas.core.NameCheck
import fr.cabas.core.Names
import fr.cabas.core.ProductKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Remet les choses comme avant le changement. */
typealias Undo = suspend () -> Unit

/** [stores] : les magasins dont la liste contient ce produit. */
data class UnclassifiedProduct(val product: KnownProduct, val stores: List<String>)

/** US-15 et US-24 : les produits eux-mêmes, communs à toutes les listes. */
class ProductRepository(private val db: CabasDatabase, private val clock: Clock) {
    private val dao = db.products()

    val unclassified: Flow<List<UnclassifiedProduct>> = dao.unclassified()
        .map { rows ->
            rows.groupBy { it.key }.values.map { same ->
                val first = same.first()
                UnclassifiedProduct(KnownProduct(first.key, first.name, null, first.lastUsedAt), same.mapNotNull { it.store })
            }
        }
        .distinctUntilChanged()

    /** Range [name] dans la catégorie, qu'il soit connu ou non. Un produit ajouté ici est suggéré comme un produit saisi. */
    suspend fun place(name: String, category: Long): Undo = db.withTransaction {
        val key = ProductKey.of(name)
        val before = dao.get(key)
        dao.save(
            before?.copy(categoryId = category, forgotten = false)
                ?: ProductEntity(key, Names.clean(name), clock.now(), category),
        )
        undo(key, before)
    }

    suspend fun setCategory(key: String, category: Long?): Undo = db.withTransaction {
        val before = dao.get(key)
        dao.setCategory(key, category)
        undo(key, before)
    }

    /** Il n'est plus proposé ni rangé, mais reste dans les listes en cours. */
    suspend fun forget(key: String): Undo = db.withTransaction {
        val before = dao.get(key)
        before?.let { dao.save(it.copy(categoryId = null, forgotten = true)) }
        undo(key, before)
    }

    /** Vaut pour toutes les listes. Refusé si un autre produit porte déjà ce nom. */
    suspend fun rename(key: String, rawName: String): Pair<NameCheck, Undo?> = db.withTransaction {
        val name = Names.clean(rawName)
        val newKey = ProductKey.of(name)
        val before = dao.get(key)
        if (name.isEmpty() || newKey.isEmpty() || before == null) return@withTransaction NameCheck.Empty to null
        val other = if (newKey == key) null else dao.get(newKey)
        val items = dao.itemsOf(key)
        val stores = items.map { it.storeId }
        // Un produit oublié laisse son nom, sauf s'il est encore dans l'une des mêmes listes.
        if (other != null && (!other.forgotten || dao.itemsOf(newKey).any { it.storeId in stores })) {
            return@withTransaction NameCheck.Taken(other.name) to null
        }
        if (newKey != key) dao.delete(key)
        dao.save(before.copy(key = newKey, name = name))
        dao.updateItems(items.map { it.copy(name = name, productKey = newKey) })
        val undo: Undo = {
            db.withTransaction {
                restore(newKey, other)
                dao.save(before)
                // Seul le nom revient : une coche ou une quantité changée entre-temps reste.
                val names = items.associate { it.id to it.name }
                dao.updateItems(dao.itemsOf(newKey).mapNotNull { now -> names[now.id]?.let { now.copy(name = it, productKey = key) } })
            }
        }
        NameCheck.Valid(name) to undo
    }

    private fun undo(key: String, before: ProductEntity?): Undo = { restore(key, before) }

    private suspend fun restore(key: String, before: ProductEntity?) = if (before == null) dao.delete(key) else dao.save(before)
}
