package fr.cabas.courses

import android.app.Application
import fr.cabas.core.Clock
import fr.cabas.courses.data.BackupRepository
import fr.cabas.courses.data.CabasDatabase
import fr.cabas.courses.data.CategoryRepository
import fr.cabas.courses.data.CheckPreference
import fr.cabas.courses.data.DecorPreference
import fr.cabas.courses.data.HelpPreference
import fr.cabas.courses.data.ItemRepository
import fr.cabas.courses.data.ProductRepository
import fr.cabas.courses.data.StoreRepository
import fr.cabas.courses.data.ThemePreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class CabasApp : Application() {
    /** Vit aussi longtemps que l'app : une saisie en cours d'enregistrement n'est jamais interrompue. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val theme by lazy { ThemePreference(this) }
    val decor by lazy { DecorPreference(this) }
    val check by lazy { CheckPreference(this) }
    val help by lazy { HelpPreference(this) }
    val database by lazy { CabasDatabase.open(this) }
    val stores by lazy { StoreRepository(database) }
    val categories by lazy { CategoryRepository(database) }
    val items by lazy { ItemRepository(database, Clock.System) }
    val products by lazy { ProductRepository(database, Clock.System) }
    val backups by lazy { BackupRepository(database, theme, decor, check, contentResolver, BuildConfig.VERSION_NAME) }
}
