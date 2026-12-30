package fr.cabas.courses

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.room.withTransaction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class ListSystemTest : SystemTest() {
    @Before
    fun openAStore() = createStore("Leclerc")

    @Test
    fun us02_theCountFollowsTheBoxes() {
        add("Tomates")
        add("Carottes")
        add("Poireaux")
        box("Carottes").performClick()
        home()
        see(app.resources.getQuantityString(R.plurals.to_buy, 2, 2))
        tap("Leclerc")
        box("Tomates").performClick()
        box("Poireaux").performClick()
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
        type(R.string.add_product, "carottes")
        field(R.string.add_product).performImeAction()
        waitForItems("Tomates", "Carottes")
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
        add("Carottes")
        box("Tomates").performClick()
        waitForItems("Carottes", "Tomates")
        add("TOMATE")
        see(string(R.string.back_to_buy, "Tomates"))
        waitForItems("Tomates", "Carottes")
        box("Tomates").assertIsOff()
        gone("1 kg")
    }

    @Test
    fun us05_takenProductsGoDownThenComeBack() {
        listOf("Tomates", "Carottes", "Poireaux", "Citrons").forEach { add(it) }
        reopen("Leclerc")
        box("Carottes").performClick()
        box("Tomates").performClick()
        waitForItems("Poireaux", "Citrons", "Carottes", "Tomates")
        box("Carottes").assertIsOn()
        box("Carottes").performClick()
        waitForItems("Carottes", "Poireaux", "Citrons", "Tomates")
    }

    @Test
    fun us05_touchingTheNameOrTheQuantityChecks() {
        add("Tomates", "1 kg")
        add("Carottes")
        ui.onNodeWithText("Tomates", useUnmergedTree = true).performClick()
        waitForItems("Carottes", "Tomates")
        box("Tomates").assertIsOn()
        ui.onNodeWithText("1 kg", useUnmergedTree = true).performClick()
        waitForItems("Tomates", "Carottes")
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
        add("Carottes")
        openItem("Carottes")
        type(R.string.field_name, "tomate")
        field(R.string.field_name).performImeAction()
        see(string(R.string.already_in_list, "Tomates"))
        field(R.string.field_name).assertTextEquals("Carottes")
    }

    @Test
    fun us06_deletingAProductAsksFirst() {
        add("Tomates", "1 kg")
        add("Carottes")
        openItem("Tomates")
        tap(string(R.string.delete_item))
        see(string(R.string.delete_item_body_quantity, "Leclerc", "1 kg"))
        tap(string(R.string.delete))
        waitForItems("Carottes")
    }

    @Test
    fun us07_takenProductsAreClearedInThisStoreOnly() {
        listOf("Tomates", "Carottes", "Poireaux").forEach { add(it) }
        tap(string(R.string.clear_none))
        see(string(R.string.clear_none_why))
        box("Tomates").performClick()
        box("Carottes").performClick()
        waitForItems("Poireaux", "Tomates", "Carottes")
        home()
        createStore("Biocoop")
        add("Citrons")
        add("Bananes")
        box("Citrons").performClick()
        waitForItems("Bananes", "Citrons")
        home()
        tap("Leclerc")
        tap(app.resources.getQuantityString(R.plurals.clear_checked, 2, 2))
        see(app.resources.getQuantityString(R.plurals.clear_title, 2, 2))
        tap(string(R.string.delete))
        waitForItems("Poireaux")
        home()
        tap("Biocoop")
        waitForItems("Bananes", "Citrons")
    }

    /** La base est occupée : la coche attend encore son tour quand l'écran disparaît. */
    @Test
    fun aCheckIsKeptWhenTheScreenLeavesAtOnce() {
        add("Tomates")
        add("Carottes")
        waitForItems("Tomates", "Carottes")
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
        waitForItems("Carottes", "Tomates")
    }

    @Test
    fun theListSurvivesRecreation() {
        add("Tomates", "1 kg")
        add("Carottes")
        box("Tomates").performClick()
        ui.activityRule.scenario.recreate()
        waitForItems("Carottes", "Tomates")
        box("Tomates").assertIsOn()
        see("1 kg")
    }

    @Test
    fun us09_us10_productsAreSortedByCategory() {
        listOf("Comté", "tomates bien mûres", "Piles du salon", "Gadget").forEach { add(it) }
        reopen("Leclerc")
        waitForItems("Gadget", "Piles du salon", "Tomates bien mûres", "Comté")
        assertEquals(listOf("Hygiène et entretien", "Fruits et légumes", "Fromage"), shownCategories())
        openItem("Comté")
        tap(string(R.string.delete_item))
        tap(string(R.string.delete))
        gone("Fromage")
    }

    @Test
    fun us11_theCategoryChangesInEveryStoreAndCanBeUndone() {
        add("Gadget")
        home()
        createStore("Biocoop")
        add("Gadget")
        add("Riz")
        openItem("Gadget")
        chooseCategory(string(R.string.category_none), "Surgelés")
        see(string(R.string.category_changed))
        tap(string(R.string.back))
        waitForItems("Riz", "Gadget")
        assertEquals(listOf("Épicerie", "Surgelés"), shownCategories())
        home()
        tap("Leclerc")
        see("Surgelés")
        // Sans cela, « Annuler » pourrait être celui du premier changement.
        gone(string(R.string.category_changed))
        openItem("Gadget")
        chooseCategory("Surgelés", string(R.string.category_none))
        tap(string(R.string.undo))
        see("Surgelés")
        chooseCategory("Surgelés", string(R.string.category_none))
        tap(string(R.string.back))
        gone(string(R.string.delete_item))
        waitForItems("Gadget")
        assertEquals(emptyList<String>(), shownCategories())
    }

    private fun chooseCategory(from: String, to: String) {
        tap(from)
        ui.waitUntilExactlyOneExists(isSelectable() and hasText(to), WAIT)
        ui.onNode(isSelectable() and hasText(to)).performScrollTo().performClick()
    }

    @Test
    fun us13_aSuggestionFillsTheNameWithoutAdding() {
        type(R.string.add_product, "tomates ceri")
        tap("Tomates cerises")
        see(string(R.string.list_empty))
        field(R.string.quantity).assertIsFocused()
        // Le choix fait, les autres suggestions ne reviennent pas.
        gone("Fruits et légumes")
        type(R.string.quantity, "2 barquettes")
        field(R.string.quantity).performImeAction()
        waitForItems("Tomates cerises")
        see("2 barquettes")
        see("Fruits et légumes")
    }

    @Test
    fun us13_productsAlreadyTypedComeFirstAndSayWhereTheyAre() {
        add("Tomme de ma cousine")
        type(R.string.add_product, "tom")
        see(string(R.string.suggestion_in_list))
        see("Tomates")
        val rows = listOf("Tomme de ma cousine", "Tomates").map { name ->
            ui.onAllNodes(hasText(name)).fetchSemanticsNodes().maxOf { it.positionInRoot.y }
        }
        assertTrue(rows[0] < rows[1])
        type(R.string.add_product, "t")
        gone("Tomates")
    }

    @Test
    fun us12_aFinishedCategoryFoldsGoesDownAndComesBack() {
        listOf("Eau", "Sirop", "Riz").forEach { add(it) }
        reopen("Leclerc")
        box("Eau").performClick()
        waitForItems("Sirop", "Eau", "Riz")
        gone(string(R.string.category_done))
        box("Sirop").performClick()
        see(string(R.string.category_done))
        waitForItems("Riz")
        assertEquals(listOf("Épicerie", "Boissons"), shownCategories())
        tap("Boissons")
        waitForItems("Riz", "Eau", "Sirop")
        tap("Boissons")
        waitForItems("Riz")
        tap("Boissons")
        box("Eau").performClick()
        waitForItems("Eau", "Sirop", "Riz")
        gone(string(R.string.category_done))
        // Terminée une seconde fois, elle se replie de nouveau.
        box("Eau").performClick()
        waitForItems("Riz")
    }

    @Test
    fun us12_addingToAFinishedCategoryOpensIt() {
        listOf("Eau", "Riz").forEach { add(it) }
        box("Eau").performClick()
        waitForItems("Riz")
        add("eau")
        waitForItems("Eau", "Riz")
        box("Eau").assertIsOff()
    }
}
