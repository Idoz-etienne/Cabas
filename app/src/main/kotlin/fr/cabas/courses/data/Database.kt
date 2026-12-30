package fr.cabas.courses.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "store")
data class StoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Long,
)

/** Un produit noté dans la liste d'un magasin. */
@Entity(
    tableName = "item",
    foreignKeys = [
        ForeignKey(
            entity = StoreEntity::class,
            parentColumns = ["id"],
            childColumns = ["storeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["storeId", "productKey"], unique = true)],
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val storeId: Long,
    /** Forme de comparaison du nom. Elle relie la ligne au produit connu. */
    val productKey: String,
    val name: String,
    val quantity: String,
    val position: Long,
    /** Moment où le produit a été coché, vide s'il reste à acheter. */
    val checkedAt: Long?,
)

/** Commune à tous les magasins. Les listes suivent l'ordre de [position]. */
@Entity(tableName = "category")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val color: String,
    val position: Long,
    /** Fournie avec l'app : elle ne se supprime pas. */
    @ColumnInfo(defaultValue = "0") val provided: Boolean = false,
)

/** Produit fourni ou déjà saisi, commun à tous les magasins. Il reste quand la ligne est supprimée. */
@Entity(
    tableName = "product",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["categoryId"])],
)
data class ProductEntity(
    @PrimaryKey val key: String,
    val name: String,
    /** Zéro pour un produit fourni qui n'a jamais été saisi. */
    val lastUsedAt: Long,
    val categoryId: Long?,
    /** Oublié : il n'est plus proposé, mais reste dans les listes en cours. */
    @ColumnInfo(defaultValue = "0") val forgotten: Boolean = false,
)

data class ItemWithCategory(
    @Embedded val item: ItemEntity,
    val categoryId: Long?,
)

data class CategorySize(val id: Long, val products: Int)

data class UnclassifiedRow(val key: String, val name: String, val lastUsedAt: Long, val store: String?)

data class StoreSummary(
    val id: Long,
    val name: String,
    val total: Int,
    val toBuy: Int,
)

@Dao
interface StoreDao {
    @Query(
        """
        SELECT store.id, store.name, COUNT(item.id) AS total,
               COALESCE(SUM(item.id IS NOT NULL AND item.checkedAt IS NULL), 0) AS toBuy
        FROM store LEFT JOIN item ON item.storeId = store.id
        GROUP BY store.id ORDER BY store.position, store.id
        """,
    )
    fun summaries(): Flow<List<StoreSummary>>

    @Query("SELECT * FROM store")
    suspend fun all(): List<StoreEntity>

    @Query("SELECT COALESCE(MAX(position), 0) + 1 FROM store")
    suspend fun nextPosition(): Long

    @Insert
    suspend fun insert(store: StoreEntity): Long

    @Query("UPDATE store SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE store SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Long)

    @Query("DELETE FROM store WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ItemDao {
    @Query(WITH_CATEGORY)
    fun watch(storeId: Long): Flow<List<ItemWithCategory>>

    @Query(WITH_CATEGORY)
    suspend fun all(storeId: Long): List<ItemWithCategory>

    @Query("SELECT * FROM item WHERE id = :id")
    suspend fun get(id: Long): ItemEntity?

    @Insert
    suspend fun insert(item: ItemEntity): Long

    @Update
    suspend fun update(item: ItemEntity)

    @Query("UPDATE item SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Long)

    @Query("DELETE FROM item WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM item WHERE storeId = :storeId AND checkedAt IS NOT NULL")
    suspend fun deleteChecked(storeId: Long)

    private companion object {
        const val WITH_CATEGORY =
            "SELECT item.*, product.categoryId FROM item LEFT JOIN product ON product.`key` = item.productKey " +
                "WHERE item.storeId = :storeId"
    }
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM category ORDER BY position, id")
    fun watch(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM category ORDER BY position, id")
    suspend fun all(): List<CategoryEntity>

    @Query("SELECT categoryId AS id, COUNT(*) AS products FROM product WHERE categoryId IS NOT NULL GROUP BY categoryId")
    fun sizes(): Flow<List<CategorySize>>

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Query("UPDATE category SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE category SET icon = :icon, color = :color WHERE id = :id")
    suspend fun setLook(id: Long, icon: String, color: String)

    @Query("UPDATE category SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Long)

    @Query("DELETE FROM category WHERE id = :id AND provided = 0")
    suspend fun delete(id: Long)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM product")
    fun all(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM product WHERE `key` = :key")
    suspend fun get(key: String): ProductEntity?

    @Query("SELECT * FROM product WHERE categoryId IS NOT NULL")
    suspend fun classified(): List<ProductEntity>

    /** Ranger un produit oublié le fait de nouveau proposer. */
    @Query("UPDATE product SET categoryId = :category, forgotten = forgotten AND :category IS NULL WHERE `key` = :key")
    suspend fun setCategory(key: String, category: Long?)

    @Upsert
    suspend fun save(product: ProductEntity)

    @Query("DELETE FROM product WHERE `key` = :key")
    suspend fun delete(key: String)

    /** Une ligne par liste où il se trouve, ou une seule sans magasin. */
    @Query(
        """
        SELECT product.`key`, product.name, product.lastUsedAt, store.name AS store
        FROM product LEFT JOIN item ON item.productKey = product.`key` LEFT JOIN store ON store.id = item.storeId
        WHERE product.categoryId IS NULL AND NOT product.forgotten
        ORDER BY store.position, store.id
        """,
    )
    fun unclassified(): Flow<List<UnclassifiedRow>>

    @Query("SELECT * FROM item WHERE productKey = :key")
    suspend fun itemsOf(key: String): List<ItemEntity>

    @Update
    suspend fun updateItems(items: List<ItemEntity>)
}

/** Lecture et remplacement de toutes les données, pour l'export et l'import. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM store ORDER BY position, id")
    suspend fun stores(): List<StoreEntity>

    @Query("SELECT * FROM item ORDER BY position, id")
    suspend fun items(): List<ItemEntity>

    @Query("SELECT * FROM category ORDER BY position, id")
    suspend fun categories(): List<CategoryEntity>

    @Query("SELECT * FROM product ORDER BY `key`")
    suspend fun products(): List<ProductEntity>

    /** Les listes partent avec leurs magasins. */
    @Query("DELETE FROM store")
    suspend fun deleteStores()

    @Query("DELETE FROM product")
    suspend fun deleteProducts()

    @Query("DELETE FROM category")
    suspend fun deleteCategories()

    @Insert
    suspend fun insertStore(store: StoreEntity): Long

    @Insert
    suspend fun insertItems(items: List<ItemEntity>)

    @Insert
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert
    suspend fun insertProducts(products: List<ProductEntity>)
}

@Database(
    entities = [StoreEntity::class, ItemEntity::class, CategoryEntity::class, ProductEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class CabasDatabase : RoomDatabase() {
    abstract fun stores(): StoreDao

    abstract fun items(): ItemDao

    abstract fun categories(): CategoryDao

    abstract fun products(): ProductDao

    abstract fun backup(): BackupDao

    companion object {
        const val FILE = "cabas.db"

        /** Aucune migration destructive : une version sans migration doit échouer en test, pas effacer. */
        fun open(context: Context, name: String = FILE): CabasDatabase =
            Room.databaseBuilder(context, CabasDatabase::class.java, name)
                .addMigrations(Migration1To2, Migration2To3)
                .addCallback(FillOnCreate)
                .build()
    }
}
