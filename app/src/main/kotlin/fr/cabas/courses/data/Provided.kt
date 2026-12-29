package fr.cabas.courses.data

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import fr.cabas.core.Catalogue
import fr.cabas.core.Classifier
import fr.cabas.core.ProductKey

/**
 * Copie les catégories et les produits fournis dans une base qui n'en a pas.
 * À cette étape, la base peut encore être en version 2 : pas de colonne plus récente ici.
 * Une seule fois : les mises à jour de l'app ne touchent plus à ces choix ensuite.
 */
internal fun fillWithProvided(db: SupportSQLiteDatabase) {
    val known = mutableMapOf<String, Long>()
    Catalogue.categories.forEachIndexed { index, category ->
        val id = index + 1L
        db.execSQL(
            "INSERT INTO category (id, name, icon, color, position) VALUES (?, ?, ?, ?, ?)",
            arrayOf<Any>(id, category.name, category.icon, category.color, id),
        )
        category.products.forEach { name ->
            val key = ProductKey.of(name)
            known[key] = id
            // Un produit déjà saisi garde le nom choisi par la personne.
            db.execSQL(
                "INSERT OR IGNORE INTO product (`key`, name, lastUsedAt, categoryId) VALUES (?, ?, 0, ?)",
                arrayOf<Any>(key, name, id),
            )
        }
    }
    val unclassified = db.query("SELECT `key` FROM product WHERE categoryId IS NULL").use { rows ->
        buildList { while (rows.moveToNext()) add(rows.getString(0)) }
    }
    unclassified.forEach { key ->
        Classifier.categoryOf(key, known)?.let {
            db.execSQL("UPDATE product SET categoryId = ? WHERE `key` = ?", arrayOf<Any>(it, key))
        }
    }
}

/** Remet la base dans l'état du premier lancement. */
fun CabasDatabase.resetToFirstLaunch() {
    clearAllTables()
    runInTransaction { FillOnCreate.onCreate(openHelper.writableDatabase) }
}

internal object FillOnCreate : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        fillWithProvided(db)
        markAsProvided(db)
    }
}

private fun markAsProvided(db: SupportSQLiteDatabase) = db.execSQL("UPDATE category SET provided = 1")

/** 0.3.0 : les catégories. Les produits déjà saisis sont classés, les listes ne changent pas. */
internal object Migration1To2 : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `category` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `icon` TEXT NOT NULL, `color` TEXT NOT NULL, `position` INTEGER NOT NULL)",
        )
        db.execSQL(
            "ALTER TABLE `product` ADD COLUMN `categoryId` INTEGER " +
                "REFERENCES `category`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_product_categoryId` ON `product` (`categoryId`)")
        fillWithProvided(db)
    }
}

/** 0.6.0 : jusqu'ici, on ne pouvait pas créer de catégorie. Toutes viennent donc de l'app. */
internal object Migration2To3 : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `category` ADD COLUMN `provided` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `product` ADD COLUMN `forgotten` INTEGER NOT NULL DEFAULT 0")
        markAsProvided(db)
    }
}
