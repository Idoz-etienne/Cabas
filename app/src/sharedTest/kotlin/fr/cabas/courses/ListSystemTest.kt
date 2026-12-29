package fr.cabas.courses

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.room.withTransaction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test

class ListSystemTest : SystemTest() {
    @Before
    fun openAStore() = createStore("Leclerc")

    @Test
    fun us02_theCountFollowsTheBoxes() {
        add("Tomates")
        add("Riz")
        add("Pain")
        box("Riz").performClick()
        home()
        see(app.resources.getQuantityString(R.plurals.to_buy, 2, 2))
        tap("Leclerc")
        box("Tomates").performClick()
        box("Pain").performClick()
        see(string(R.string.back_home))
        home()
        see(string(R.string.all_taken))
    }

    @Test
    fun us04_productsAreAddedInARow() {
        type(R.string.add_product, "tomates")
        type(R.string.quantity, "1 kg")
        field(R.string.quantity).performImeAction()
        see("Tomates")
        see("1 kg")
        field(R.string.add_product).assertIsFocused()
        type(R.string.add_product, "riz")
        field(R.string.add_product).performImeAction()
        waitForItems("Tomates", "Riz")
    }

    @Test
    fun us04_aProductToBuyIsSignalledNotDoubled() {
        add("Tomates", "1 kg")
        add("tomate", "3")
        see(string(R.string.already_in_list, "Tomates"))
        waitForItems("Tomates")
        see("1 kg")
    }

    @Test
    fun us04_aTakenProductComesBackWithTheNewQuantity() {
        add("Tomates", "1 kg")
        add("Riz")
        box("Tomates").performClick()
        waitForItems("Riz", "Tomates")
        add("TOMATE")
        see(string(R.string.back_to_buy, "Tomates"))
        waitForItems("Tomates", "Riz")
        box("Tomates").assertIsOff()
        gone("1 kg")
    }

    @Test
    fun us05_takenProductsGoDownThenComeBack() {
        listOf("Tomates", "Riz", "Pain", "Lait").forEach { add(it) }
        box("Riz").performClick()
        box("Tomates").performClick()
        waitForItems("Pain", "Lait", "Riz", "Tomates")
        box("Riz").assertIsOn()
        box("Riz").performClick()
        waitForItems("Riz", "Pain", "Lait", "Tomates")
    }

    @Test
    fun us05_touchingTheNameOrTheQuantityChecks() {
        add("Tomates", "1 kg")
        add("Riz")
        ui.onNodeWithText("Tomates", useUnmergedTree = true).performClick()
        waitForItems("Riz", "Tomates")
        box("Tomates").assertIsOn()
        ui.onNodeWithText("1 kg", useUnmergedTree = true).performClick()
        waitForItems("Tomates", "Riz")
        box("Tomates").assertIsOff()
    }

    @Test
    fun us06_aLongPressOpensTheProductWithoutChecking() {
        add("Tomates")
        openItem("Tomates")
        tap(string(R.string.back))
        gone(string(R.string.delete_item))
        box("Tomates").assertIsOff()
    }

    @Test
    fun us06_theHintStaysUntilTheFirstLongPress() {
        home()
        app.help.longPressKnown = false
        createStore("Marché")
        gone(string(R.string.long_press_hint))
        add("Tomates")
        see(string(R.string.long_press_hint))
        box("Tomates").performClick()
        see(string(R.string.long_press_hint))
        openItem("Tomates")
        tap(string(R.string.back))
        gone(string(R.string.long_press_hint))
        home()
        createStore("Pharmacie")
        add("Pansements")
        waitForItems("Pansements")
        gone(string(R.string.long_press_hint))
    }

    @Test
    fun us06_changesAreSavedAloneAndCanBeUndone() {
        add("Tomates", "1 kg")
        openItem("Tomates")
        type(R.string.quantity_optional, "2 kg")
        field(R.string.quantity_optional).performImeAction()
        see(string(R.string.quantity_changed))
        tap(string(R.string.undo))
        ui.waitUntil(WAIT) { ui.onAllNodes(hasSetTextAction() and hasText("1 kg")).fetchSemanticsNodes().isNotEmpty() }
        type(R.string.field_name, "Tomates cerises")
        type(R.string.quantity_optional, "2 barquettes")
        tap(string(R.string.back))
        waitForItems("Tomates cerises")
        see("2 barquettes")
    }

    @Test
    fun us06_renamingChangesThisListOnly() {
        add("Tomates")
        home()
        createStore("Biocoop")
        add("Tomates")
        openItem("Tomates")
        type(R.string.field_name, "Tomates cerises")
        tap(string(R.string.back))
        waitForItems("Tomates cerises")
        home()
        tap("Leclerc")
        waitForItems("Tomates")
    }

    @Test
    fun us06_aNameAlreadyInTheListIsRefused() {
        add("Tomates")
        add("Riz")
        openItem("Riz")
        type(R.string.field_name, "tomate")
        field(R.string.field_name).performImeAction()
        see(string(R.string.already_in_list, "Tomates"))
        field(R.string.field_name).assertTextEquals("Riz")
    }

    @Test
    fun us06_deletingAProductAsksFirst() {
        add("Tomates", "1 kg")
        add("Riz")
        openItem("Tomates")
        tap(string(R.string.delete_item))
        see(string(R.string.delete_item_body_quantity, "Leclerc", "1 kg"))
        tap(string(R.string.delete))
        waitForItems("Riz")
    }

    @Test
    fun us07_takenProductsAreClearedInThisStoreOnly() {
        listOf("Tomates", "Riz", "Pain").forEach { add(it) }
        tap(string(R.string.clear_none))
        see(string(R.string.clear_none_why))
        box("Tomates").performClick()
        box("Riz").performClick()
        waitForItems("Pain", "Tomates", "Riz")
        home()
        createStore("Biocoop")
        add("Lait")
        add("Farine")
        box("Lait").performClick()
        waitForItems("Farine", "Lait")
        home()
        tap("Leclerc")
        tap(app.resources.getQuantityString(R.plurals.clear_checked, 2, 2))
        see(app.resources.getQuantityString(R.plurals.clear_title, 2, 2))
        tap(string(R.string.delete))
        waitForItems("Pain")
        home()
        tap("Biocoop")
        waitForItems("Farine", "Lait")
    }

    /** La base est occupée : la coche attend encore son tour quand l'écran disparaît. */
    @Test
    fun aCheckIsKeptWhenTheScreenLeavesAtOnce() {
        add("Tomates")
        add("Riz")
        waitForItems("Tomates", "Riz")
        val busy = CompletableDeferred<Unit>()
        CoroutineScope(Dispatchers.IO).launch {
            app.database.withTransaction {
                busy.complete(Unit)
                delay(1500)
            }
        }
        runBlocking { busy.await() }
        box("Tomates").performClick()
        ui.activityRule.scenario.recreate()
        waitForItems("Riz", "Tomates")
    }

    @Test
    fun theListSurvivesRecreation() {
        add("Tomates", "1 kg")
        add("Riz")
        box("Tomates").performClick()
        ui.activityRule.scenario.recreate()
        waitForItems("Riz", "Tomates")
        box("Tomates").assertIsOn()
        see("1 kg")
    }
}
