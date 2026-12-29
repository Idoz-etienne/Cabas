package fr.cabas.courses

import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import fr.cabas.courses.data.ThemeChoice
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** Images des vrais écrans, avec des données crédibles, dans app/build/ecrans. Aucune comparaison. */
class ScreenshotsTest : SystemTest() {
    @Test
    fun light() = capture(ThemeChoice.Light, "clair")

    @Test
    fun dark() = capture(ThemeChoice.Dark, "sombre")

    private fun capture(theme: ThemeChoice, suffix: String) {
        ui.runOnUiThread { app.theme.set(theme) }
        see(string(R.string.empty_title))
        shot("premier-lancement-$suffix")
        seed()
        see("Leclerc")
        shot("accueil-$suffix")
        tap(string(R.string.new_store_link))
        type(R.string.field_name, "Marché")
        shot("nouveau-magasin-$suffix")
        tap(string(R.string.back))
        tap(string(R.string.leave_confirm))
        tap(string(R.string.settings))
        see(string(R.string.theme))
        shot("reglages-$suffix")
    }

    private fun seed() = runBlocking {
        val stores = listOf("Leclerc", "Pharmacie", "Boucherie", "Biocoop").map { app.stores.create(it).first!! }
        val sql = app.database.openHelper.writableDatabase
        listOf("Tomates", "Riz", "Pain").forEachIndexed { i, name ->
            sql.execSQL("INSERT INTO item (storeId, productKey, name, quantity, position, checkedAt) VALUES (${stores[0]}, '$name', '$name', '', $i, NULL)")
        }
        sql.execSQL("INSERT INTO item (storeId, productKey, name, quantity, position, checkedAt) VALUES (${stores[3]}, 'farine', 'Farine', '', 1, 5)")
        app.database.invalidationTracker.refreshVersionsAsync()
    }

    private fun shot(name: String) {
        ui.waitForIdle()
        ui.onRoot().captureRoboImage("build/ecrans/$name.png")
    }
}
