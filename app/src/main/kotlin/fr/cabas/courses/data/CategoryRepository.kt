package fr.cabas.courses.data

import androidx.room.withTransaction
import fr.cabas.core.Category
import fr.cabas.core.NameCheck
import fr.cabas.core.Reorder
import fr.cabas.core.UniqueNames
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** US-14 et US-23 : les catégories sont communes à tous les magasins. */
class CategoryRepository(private val db: CabasDatabase) {
    private val dao = db.categories()

    /** Dans l'ordre choisi. */
    val categories: Flow<List<Category>> = dao.watch()
        .map { rows -> rows.map { Category(it.id, it.name, it.icon, it.color, it.provided) } }
        .distinctUntilChanged()

    /** Nombre de produits de chaque catégorie. Celles qui sont vides n'y figurent pas. */
    val sizes: Flow<Map<Long, Int>> = dao.sizes()
        .map { rows -> rows.associate { it.id to it.products } }
        .distinctUntilChanged()

    /** Arrive à la fin. Rend son identifiant, ou la raison du refus. */
    suspend fun create(rawName: String, icon: String, color: String): Pair<Long?, NameCheck> = db.withTransaction {
        val all = dao.all()
        val check = UniqueNames.check(rawName, all.map { it.name })
        val id = (check as? NameCheck.Valid)?.let {
            val position = (all.maxOfOrNull { it.position } ?: 0L) + 1
            dao.insert(CategoryEntity(name = it.name, icon = icon, color = color, position = position))
        }
        id to check
    }

    suspend fun rename(id: Long, rawName: String): NameCheck = db.withTransaction {
        val check = UniqueNames.check(rawName, dao.all().filter { it.id != id }.map { it.name })
        if (check is NameCheck.Valid) dao.rename(id, check.name)
        check
    }

    suspend fun setLook(id: Long, icon: String, color: String) = dao.setLook(id, icon, color)

    /** Celles que [order] ne cite pas restent à la fin, dans leur ordre. */
    suspend fun setOrder(order: List<Long>) = db.withTransaction {
        val all = dao.all().map { it.id }
        Reorder.show(all, order).forEachIndexed { index, id -> dao.setPosition(id, index + 1L) }
    }

    /** Ses produits passent sans catégorie. Sans effet sur une catégorie fournie avec l'app. */
    suspend fun delete(id: Long) = dao.delete(id)
}
