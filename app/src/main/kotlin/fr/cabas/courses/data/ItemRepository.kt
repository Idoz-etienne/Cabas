package fr.cabas.courses.data

import androidx.room.withTransaction
import fr.cabas.core.AddDecision
import fr.cabas.core.Classifier
import fr.cabas.core.Clock
import fr.cabas.core.KnownProduct
import fr.cabas.core.ListItem
import fr.cabas.core.NameCheck
import fr.cabas.core.Names
import fr.cabas.core.ProductKey
import fr.cabas.core.ShoppingList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ItemRepository(private val db: CabasDatabase, private val clock: Clock) {
    private val dao = db.items()
    private val products = db.products()

    /** US-13 : tous les produits que l'app peut suggérer, sans ceux que l'on a oubliés. */
    val known: Flow<List<KnownProduct>> = products.all()
        .map { rows -> rows.filterNot { it.forgotten }.map { KnownProduct(it.key, it.name, it.categoryId, it.lastUsedAt) } }
        .distinctUntilChanged()

    fun items(storeId: Long): Flow<List<ListItem>> =
        dao.watch(storeId).map { rows -> rows.map { it.toItem() } }.distinctUntilChanged()

    /** Rend la décision prise et l'identifiant du produit concerné. */
    suspend fun add(storeId: Long, name: String, quantity: String): Pair<AddDecision, Long?> = db.withTransaction {
        val items = current(storeId)
        val decision = ShoppingList.decideAdd(items, name, quantity)
        val id = when (decision) {
            AddDecision.Blank -> null
            is AddDecision.AlreadyToBuy -> decision.item.id
            is AddDecision.BackToBuy -> {
                dao.get(decision.item.id)?.let { dao.update(it.copy(checkedAt = null, quantity = decision.quantity)) }
                remember(decision.item.key, decision.item.name)
                decision.item.id
            }
            is AddDecision.New -> {
                // « cafe » s'écrit « Café », comme le produit connu. Un pluriel tapé reste un pluriel.
                val name = products.get(decision.key)?.name
                    ?.takeIf { Names.fold(it) == Names.fold(decision.name) }
                    ?: decision.name
                remember(decision.key, name)
                dao.insert(
                    ItemEntity(
                        storeId = storeId,
                        productKey = decision.key,
                        name = name,
                        quantity = decision.quantity,
                        position = ShoppingList.nextPosition(items),
                        checkedAt = null,
                    ),
                )
            }
        }
        decision to id
    }

    suspend fun setChecked(id: Long, checked: Boolean) = db.withTransaction {
        val item = dao.get(id) ?: return@withTransaction
        if ((item.checkedAt != null) == checked) return@withTransaction
        dao.update(item.copy(checkedAt = if (checked) ShoppingList.nextCheckedAt(current(item.storeId), clock) else null))
    }

    /** Ne change que cette liste : les autres magasins gardent leur produit. */
    suspend fun rename(id: Long, name: String): NameCheck = db.withTransaction {
        val item = dao.get(id) ?: return@withTransaction NameCheck.Empty
        val check = ShoppingList.checkRename(current(item.storeId), id, name)
        if (check is NameCheck.Valid) {
            val key = ProductKey.of(check.name)
            dao.update(item.copy(name = check.name, productKey = key))
            remember(key, check.name, fallback = products.get(item.productKey)?.categoryId)
        }
        check
    }

    suspend fun setQuantity(id: Long, quantity: String) = db.withTransaction {
        dao.get(id)?.let { dao.update(it.copy(quantity = quantity.trim())) }
    }

    /** US-11 : la catégorie est celle du produit, dans tous les magasins. Vide : aucune. */
    suspend fun setCategory(id: Long, category: Long?) = db.withTransaction {
        dao.get(id)?.let { products.setCategory(it.productKey, category) }
    }

    /** US-19 et US-20 : pose le produit après [after], ou en tête de [category], qui devient la sienne partout. */
    suspend fun move(id: Long, category: Long?, after: Long?) = db.withTransaction {
        val item = dao.get(id) ?: return@withTransaction
        val before = current(item.storeId)
        if (before.single { it.id == id }.categoryId != category) products.setCategory(item.productKey, category)
        ShoppingList.move(before, id, category, after).forEachIndexed { index, other -> dao.setPosition(other, index + 1L) }
    }

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun deleteChecked(storeId: Long) = dao.deleteChecked(storeId)

    private suspend fun current(storeId: Long) = dao.all(storeId).map { it.toItem() }

    /**
     * US-09 : un produit déjà connu garde sa catégorie, un nouveau est classé d'après les noms connus.
     * [fallback] : à défaut, la catégorie du nom que l'on vient de corriger.
     */
    private suspend fun remember(key: String, name: String, fallback: Long? = null) {
        val known = products.get(key)
        val category = if (known != null) {
            known.categoryId
        } else {
            Classifier.categoryOf(key, products.classified().associate { it.key to it.categoryId!! }) ?: fallback
        }
        products.save(ProductEntity(key, name, clock.now(), category))
    }
}

private fun ItemWithCategory.toItem() =
    ListItem(item.id, item.productKey, item.name, item.quantity, item.position, item.checkedAt, categoryId)
