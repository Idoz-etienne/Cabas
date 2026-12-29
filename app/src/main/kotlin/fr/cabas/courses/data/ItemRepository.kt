package fr.cabas.courses.data

import androidx.room.withTransaction
import fr.cabas.core.AddDecision
import fr.cabas.core.Clock
import fr.cabas.core.ListItem
import fr.cabas.core.NameCheck
import fr.cabas.core.ProductKey
import fr.cabas.core.ShoppingList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ItemRepository(private val db: CabasDatabase, private val clock: Clock) {
    private val dao = db.items()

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
                remember(decision.key, decision.name)
                dao.insert(
                    ItemEntity(
                        storeId = storeId,
                        productKey = decision.key,
                        name = decision.name,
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
            remember(key, check.name)
        }
        check
    }

    suspend fun setQuantity(id: Long, quantity: String) = db.withTransaction {
        dao.get(id)?.let { dao.update(it.copy(quantity = quantity.trim())) }
    }

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun deleteChecked(storeId: Long) = dao.deleteChecked(storeId)

    private suspend fun current(storeId: Long) = dao.all(storeId).map { it.toItem() }

    private suspend fun remember(key: String, name: String) = dao.remember(ProductEntity(key, name, clock.now()))
}

private fun ItemEntity.toItem() = ListItem(id, productKey, name, quantity, position, checkedAt)
