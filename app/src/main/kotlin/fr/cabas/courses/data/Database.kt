package fr.cabas.courses.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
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

/**
 * Produit déjà saisi, commun à tous les magasins. Il reste quand la ligne est supprimée.
 * La catégorie s'ajoutera ici, dans une colonne facultative.
 */
@Entity(tableName = "product")
data class ProductEntity(
    @PrimaryKey val key: String,
    val name: String,
    val lastUsedAt: Long,
)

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

    @Query("DELETE FROM store WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ItemDao {
    @Query("SELECT * FROM item WHERE storeId = :storeId")
    fun watch(storeId: Long): Flow<List<ItemEntity>>

    @Query("SELECT * FROM item WHERE storeId = :storeId")
    suspend fun all(storeId: Long): List<ItemEntity>

    @Query("SELECT * FROM item WHERE id = :id")
    suspend fun get(id: Long): ItemEntity?

    @Insert
    suspend fun insert(item: ItemEntity): Long

    @Update
    suspend fun update(item: ItemEntity)

    @Query("DELETE FROM item WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM item WHERE storeId = :storeId AND checkedAt IS NOT NULL")
    suspend fun deleteChecked(storeId: Long)

    @Upsert
    suspend fun remember(product: ProductEntity)
}

@Database(
    entities = [StoreEntity::class, ItemEntity::class, ProductEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class CabasDatabase : RoomDatabase() {
    abstract fun stores(): StoreDao

    abstract fun items(): ItemDao

    companion object {
        const val FILE = "cabas.db"

        /** Aucune migration destructive : une version sans migration doit échouer en test, pas effacer. */
        fun open(context: Context, name: String = FILE): CabasDatabase =
            Room.databaseBuilder(context, CabasDatabase::class.java, name).build()
    }
}
