package fr.cabas.courses.data

import androidx.room.withTransaction
import fr.cabas.core.NameCheck
import fr.cabas.core.Reorder
import fr.cabas.core.UniqueNames
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class StoreRepository(private val db: CabasDatabase) {
    private val dao = db.stores()

    val stores: Flow<List<StoreSummary>> = dao.summaries().distinctUntilChanged()

    fun store(id: Long): Flow<StoreSummary?> =
        stores.map { list -> list.firstOrNull { it.id == id } }.distinctUntilChanged()

    /** Rend l'identifiant du magasin créé, ou la raison du refus. */
    suspend fun create(rawName: String): Pair<Long?, NameCheck> = db.withTransaction {
        val check = UniqueNames.check(rawName, dao.all().map { it.name })
        val id = (check as? NameCheck.Valid)?.let {
            dao.insert(StoreEntity(name = it.name, position = dao.nextPosition()))
        }
        id to check
    }

    suspend fun rename(id: Long, rawName: String): NameCheck = db.withTransaction {
        val check = UniqueNames.check(rawName, dao.all().filter { it.id != id }.map { it.name })
        if (check is NameCheck.Valid) dao.rename(id, check.name)
        check
    }

    /** US-18. Un magasin absent de [order] reste à la fin. */
    suspend fun setOrder(order: List<Long>) = db.withTransaction {
        val all = dao.all().sortedWith(compareBy({ it.position }, { it.id })).map { it.id }
        Reorder.show(all, order).forEachIndexed { index, id -> dao.setPosition(id, index + 1L) }
    }

    suspend fun delete(id: Long) = dao.delete(id)
}
