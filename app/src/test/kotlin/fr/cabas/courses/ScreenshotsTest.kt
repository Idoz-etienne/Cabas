package fr.cabas.courses

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import com.github.takahirom.roborazzi.captureRoboImage
import fr.cabas.courses.data.CheckWays
import fr.cabas.courses.data.ThemeChoice
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.robolectric.annotation.Config

/** Images des vrais écrans, avec des données crédibles, dans app/build/ecrans. Aucune comparaison. */
class ScreenshotsTest : SystemTest() {
    @Test
    fun light() = capture(ThemeChoice.Light, "clair")

    @Test
    fun dark() = capture(ThemeChoice.Dark, "sombre")

    /** US-25 : écrans colorés désactivés. */
    @Test
    fun plain() {
        ui.runOnUiThread { app.decor.set(false) }
        capture(ThemeChoice.Light, "sobre")
    }

    /** Petit téléphone et très gros texte : rien ne doit être coupé. */
    @Test
    @Config(qualifiers = "fr-w360dp-h740dp-xxhdpi", fontScale = 1.5f)
    fun bigText() = capture(ThemeChoice.Light, "gros-texte")

    /** L'icône telle que le téléphone la reçoit, avant sa découpe. */
    @Test
    fun icon() {
        for ((night, suffix) in listOf(false to "clair", true to "sombre")) {
            File("build/ecrans").mkdirs()
            File("build/ecrans/icone-$suffix.png").outputStream().use {
                app.launcherIcon(night).compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }

    private fun capture(theme: ThemeChoice, suffix: String) {
        ui.runOnUiThread { app.theme.set(theme) }
        app.help.longPressKnown = false
        see(string(R.string.empty_title))
        shot("premier-lancement-$suffix")
        seed()
        see("Leclerc")
        shot("accueil-$suffix")
        val last = runBlocking { app.stores.stores.first().last().id }
        ui.onNodeWithTag("poignee-$last").performTouchInput {
            down(center)
            advanceEventTime(300)
            repeat(10) { moveBy(Offset(0f, -30.dp.toPx())) }
        }
        shot("accueil-deplacement-$suffix")
        ui.onNodeWithTag("poignee-$last").performTouchInput { cancel() }
        tap("Leclerc")
        see("Tomates")
        shot("liste-$suffix")
        val tomatoes = ui.onNodeWithTag("deplacer-Tomates")
        val grip = tomatoes.fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput {
            down(grip)
            advanceEventTime(300)
            moveBy(Offset(0f, 20.dp.toPx()))
        }
        shot("liste-sortir-$suffix")
        ui.onRoot().performTouchInput { repeat(10) { moveBy(Offset(0f, (40.dp.toPx() - currentPosition()!!.y) / 3)) } }
        shot("liste-sortir-dessus-$suffix")
        ui.onRoot().performTouchInput { cancel() }
        ui.waitForIdle()
        tomatoes.performTouchInput {
            down(center)
            advanceEventTime(300)
            repeat(10) { moveBy(Offset(0f, 7.dp.toPx())) }
        }
        shot("liste-deplacement-$suffix")
        if (suffix == "gros-texte") {
            // La liste a défilé, la ligne d'origine n'est plus à l'écran.
            ui.onRoot().performTouchInput { cancel() }
            ui.onNode(hasScrollToKeyAction()).performScrollToIndex(0)
        } else {
            tomatoes.performTouchInput { repeat(10) { moveBy(Offset(0f, -18.dp.toPx())) } }
            shot("liste-autre-categorie-$suffix")
            tomatoes.performTouchInput {
                repeat(10) { moveBy(Offset(0f, -12.dp.toPx())) }
                up()
            }
            see(string(R.string.move_cancel))
            ui.waitForIdle()
            ui.onNode(isDialog()).captureRoboImage("build/ecrans/liste-ranger-$suffix.png")
            tap(string(R.string.move_cancel))
            gone(string(R.string.move_cancel))
        }
        box("Citrons").performClick()
        ui.waitUntil(WAIT) { shownItems().indexOf("Citrons") > shownItems().indexOf("Bananes") }
        shot("liste-coches-$suffix")
        ui.onNode(hasScrollToKeyAction()).performScrollToKey("supprimer")
        see(string(R.string.category_done))
        shot("liste-bas-$suffix")
        tap("Boulangerie")
        see("Pain de campagne")
        shot("liste-depliee-$suffix")
        ui.onNode(hasScrollToKeyAction()).performScrollToIndex(0)
        type(R.string.add_product, "tom")
        see(string(R.string.suggestion_in_list))
        shot("suggestions-$suffix")
        type(R.string.add_product, "")
        gone(string(R.string.suggestion_in_list))
        openItem("Tomates")
        shot("produit-$suffix")
        tap("Fruits et légumes")
        see("Traiteur")
        shot("produit-categorie-$suffix")
        ui.onNode(isSelectable() and hasText("Fruits et légumes")).performClick()
        tap(string(R.string.delete_item))
        see(string(R.string.delete))
        ui.waitForIdle()
        ui.onNode(isDialog()).captureRoboImage("build/ecrans/confirmation-$suffix.png")
        tap(string(R.string.keep))
        tap(string(R.string.back))
        gone(string(R.string.delete_item))
        tap(string(R.string.edit))
        see(string(R.string.delete_store))
        shot("magasin-$suffix")
        tap(string(R.string.back))
        gone(string(R.string.delete_store))
        home()
        tap("Biocoop")
        see(string(R.string.back_home))
        shot("tout-est-pris-$suffix")
        home()
        tap(string(R.string.new_store_link))
        type(R.string.field_name, "Marché")
        shot("nouveau-magasin-$suffix")
        tap(string(R.string.back))
        tap(string(R.string.leave_confirm))
        categories(suffix)
        tap(string(R.string.settings))
        see(string(R.string.theme))
        shot("reglages-$suffix")
        ui.runOnUiThread { app.check.set(CheckWays(touch = false, slide = true)) }
        ui.onNode(hasText(string(R.string.check_slide))).performScrollTo()
        shot("reglages-glisser-$suffix")
        tap(string(R.string.guide))
        see(string(R.string.guide_edit))
        shot("mode-emploi-$suffix")
        ui.onNode(hasText(string(R.string.guide_categories))).performScrollTo()
        shot("mode-emploi-bas-$suffix")
        tap(string(R.string.back))
        see(string(R.string.theme))
        home()
        slides(suffix)
        tap(string(R.string.settings))
        see(string(R.string.theme))
        val file = File(app.cacheDir, "cabas-2026-12-29.json")
        runBlocking { app.backups.export(Uri.fromFile(file)) }
        Intents.init()
        Intents.intending(hasAction(Intent.ACTION_OPEN_DOCUMENT))
            .respondWith(ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(file))))
        ui.onNode(hasText(string(R.string.import_file))).performScrollTo().performClick()
        see(string(R.string.import_confirm))
        ui.waitForIdle()
        ui.onNode(isDialog()).captureRoboImage("build/ecrans/import-$suffix.png")
        Intents.release()
    }

    /** En glissant seulement : pas de case sur un produit à acheter. */
    private fun slides(suffix: String) {
        tap("Leclerc")
        see("Tomates")
        shot("glisser-$suffix")
        listOf(60 to "un-peu", 220 to "assez").forEach { (distance, name) ->
            box("Cadeau pour Paul").performTouchInput {
                down(center)
                repeat(10) { moveBy(Offset(distance.dp.toPx() / 10, 0f)) }
            }
            shot("glisser-$name-$suffix")
            box("Cadeau pour Paul").performTouchInput { cancel() }
        }
        home()
    }

    private fun categories(suffix: String) {
        tap(string(R.string.categories))
        see("Traiteur")
        shot("categories-$suffix")
        val handle = ui.onNodeWithTag("poignee-1")
        handle.performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, 16.dp.toPx())) }
        }
        shot("categories-deplacement-$suffix")
        handle.performTouchInput { cancel() }
        tap("Épicerie")
        see(string(R.string.products_search_or_add))
        ui.onNode(hasContentDescription(string(R.string.look)) and hasClickAction()).performClick()
        shot("categorie-$suffix")
        val list = ui.onNode(hasScrollToKeyAction())
        list.performScrollToKey("supprimer")
        tap(string(R.string.delete_category))
        see(string(R.string.delete_category_locked))
        shot("categorie-bas-$suffix")
        list.performScrollToKey("recherche")
        type(R.string.products_search_or_add, "riz")
        see(string(R.string.product_remove))
        shot("categorie-recherche-$suffix")
        type(R.string.products_search_or_add, "camembert")
        see(string(R.string.product_move, "Camembert"))
        shot("categorie-deplacer-$suffix")
        tap(string(R.string.back))
        see(string(R.string.no_category_products))
        ui.onNode(hasText(string(R.string.no_category_products)) and hasClickAction()).performScrollTo()
        shot("categories-bas-$suffix")
        tap(string(R.string.no_category_products))
        see(string(R.string.no_category_help))
        shot("sans-categorie-$suffix")
        tap("Cadeau pour Paul")
        see(string(R.string.category_everywhere))
        shot("ranger-$suffix")
        tap(string(R.string.back))
        see(string(R.string.no_category_help))
        tap(string(R.string.back))
        tap(string(R.string.new_category_link))
        type(R.string.field_name, "Jardin")
        shot("nouvelle-categorie-$suffix")
        tap(string(R.string.back))
        tap(string(R.string.leave_confirm))
        see(string(R.string.new_category_link))
        home()
    }

    private fun seed() = runBlocking {
        suspend fun store(name: String, vararg items: Pair<String, String>): List<Long> {
            val id = app.stores.create(name).first!!
            return items.map { app.items.add(id, it.first, it.second).second!! }
        }
        val leclerc = store(
            "Leclerc",
            "Tomates" to "1 kg",
            "Citrons" to "4",
            "Bananes" to "",
            "Beurre demi-sel" to "250 g",
            "Lait demi-écrémé" to "6 briques",
            "Pain de campagne" to "",
            "Comté" to "300 g",
            "Café moulu" to "2 paquets",
            "Cadeau pour Paul" to "",
            "Pein de mie" to "",
        )
        listOf(2, 5).forEach { app.items.setChecked(leclerc[it], true) }
        store("Pharmacie", "Pansements" to "", "Paracétamol" to "2 boîtes", "Dentifrice" to "")
        store("Boucherie", "Poulet fermier" to "1", "Steaks hachés" to "4")
        store("Biocoop", "Lentilles vertes" to "500 g", "Farine" to "1 kg").forEach { app.items.setChecked(it, true) }
    }

    private fun shot(name: String) {
        ui.waitForIdle()
        ui.onRoot().captureRoboImage("build/ecrans/$name.png")
    }
}
