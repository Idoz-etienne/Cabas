package fr.cabas.courses

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTouchInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class StoresSystemTest : SystemTest() {
    @Test
    fun us01_firstLaunchInvitesToCreateAStore() {
        see(string(R.string.empty_title))
        createStore("leclerc")
        see(string(R.string.list_empty))
        home()
        see("Leclerc")
        see(string(R.string.list_empty_short))
        gone(string(R.string.empty_title))
    }

    @Test
    fun us01_emptyOrTakenNameIsRefusedAndExplained() {
        createStoreThenHome("Marché")
        tap(string(R.string.new_store_link))
        tap(string(R.string.save))
        see(string(R.string.store_name_empty))
        type(R.string.field_name, "MARCHE")
        tap(string(R.string.save))
        see(string(R.string.name_taken, "Marché"))
        see(string(R.string.new_store))
    }

    @Test
    fun us01_leavingAStartedEntryAsksFirst() {
        tap(string(R.string.empty_action))
        type(R.string.field_name, "Biocoop")
        tap(string(R.string.back))
        see(string(R.string.leave_title))
        tap(string(R.string.leave_cancel))
        gone(string(R.string.leave_title))
        tap(string(R.string.back))
        tap(string(R.string.leave_confirm))
        see(string(R.string.empty_title))
    }

    @Test
    fun us03_renameIsSavedAloneAndCanBeUndone() {
        createStoreThenHome("Leclerc")
        openStorePage("Leclerc")
        type(R.string.field_name, "Super U")
        field(R.string.field_name).performImeAction()
        see(string(R.string.name_changed))
        tap(string(R.string.undo))
        gone(string(R.string.name_changed))
        see("Leclerc")
        type(R.string.field_name, "Carrefour")
        tap(string(R.string.back))
        gone(string(R.string.delete_store))
        home()
        see("Carrefour")
        gone("Leclerc")
    }

    @Test
    fun us03_renameToATakenNameKeepsTheOldName() {
        createStoreThenHome("Leclerc")
        createStoreThenHome("Biocoop")
        openStorePage("Biocoop")
        type(R.string.field_name, "leclerc")
        field(R.string.field_name).performImeAction()
        see(string(R.string.name_taken, "Leclerc"))
        tap(string(R.string.back))
        gone(string(R.string.delete_store))
        home()
        see("Biocoop")
    }

    @Test
    fun us03_deleteAsksFirst() {
        createStoreThenHome("Leclerc")
        openStorePage("Leclerc")
        tap(string(R.string.delete_store))
        see(string(R.string.delete_store_empty))
        tap(string(R.string.keep))
        gone(string(R.string.delete_store_empty))
        tap(string(R.string.delete_store))
        tap(string(R.string.delete))
        see(string(R.string.empty_title))
    }

    @Test
    fun us03_deletingAStoreTellsHowManyProductsAreLost() {
        createStore("Leclerc")
        add("Tomates")
        add("Riz")
        box("Riz").performClick()
        tap(string(R.string.edit))
        tap(string(R.string.delete_store))
        see(app.resources.getQuantityString(R.plurals.delete_store_body, 2, 2, 1))
        tap(string(R.string.delete))
        see(string(R.string.empty_title))
    }

    @Test
    fun storesSurviveRecreation() {
        createStoreThenHome("Leclerc")
        ui.activityRule.scenario.recreate()
        see("Leclerc")
    }

    private val card = hasText(string(R.string.list_empty_short)) and hasClickAction()

    private fun shownStores(): List<String> = ui.onAllNodes(card).fetchSemanticsNodes()
        .sortedBy { it.positionInRoot.y }
        .map { it.config[SemanticsProperties.Text].first().text }

    private fun waitForStores(vararg names: String) {
        runCatching { ui.waitUntil(WAIT) { shownStores() == names.toList() } }
        assertEquals(names.toList(), shownStores())
    }

    private fun handle(name: String): SemanticsNodeInteraction {
        val id = runBlocking { app.stores.stores.first().single { it.name == name }.id }
        return ui.onNodeWithTag("poignee-$id")
    }

    /** Déplace un magasin de [rows] places. [hold] : temps d'appui avant de bouger. */
    private fun drag(name: String, rows: Float, hold: Long = 300) {
        val height = ui.onAllNodes(card).fetchSemanticsNodes().map { it.positionInRoot.y }.sorted().let { it[1] - it[0] }
        handle(name).performTouchInput {
            down(center)
            advanceEventTime(hold)
            repeat(12) { moveBy(Offset(0f, height * rows / 12)) }
            up()
        }
    }

    @Test
    fun us18_draggingAHandleChangesTheOrderForGood() {
        listOf("Leclerc", "Biocoop", "Pharmacie").forEach { createStoreThenHome(it) }
        waitForStores("Leclerc", "Biocoop", "Pharmacie")
        drag("Leclerc", 1.2f)
        waitForStores("Biocoop", "Leclerc", "Pharmacie")
        drag("Pharmacie", -2.4f)
        waitForStores("Pharmacie", "Biocoop", "Leclerc")
        ui.activityRule.scenario.recreate()
        see(string(R.string.new_store_link))
        waitForStores("Pharmacie", "Biocoop", "Leclerc")
        createStoreThenHome("Marché")
        waitForStores("Pharmacie", "Biocoop", "Leclerc", "Marché")
    }

    @Test
    fun us18_aQuickMovementOrATouchOnTheHandleMovesNothing() {
        listOf("Leclerc", "Biocoop").forEach { createStoreThenHome(it) }
        drag("Leclerc", 1.2f, hold = 0)
        ui.waitForIdle()
        waitForStores("Leclerc", "Biocoop")
        gone(string(R.string.drag_hint))
        handle("Leclerc").performTouchInput { click() }
        see(string(R.string.drag_hint))
        waitForStores("Leclerc", "Biocoop")
    }

    @Test
    fun us18_theOrderAlsoChangesWithoutDragging() {
        listOf("Leclerc", "Biocoop").forEach { createStoreThenHome(it) }
        move("Biocoop", R.string.move_up)
        waitForStores("Biocoop", "Leclerc")
        move("Biocoop", R.string.move_down)
        waitForStores("Leclerc", "Biocoop")
    }

    private fun move(name: String, label: Int) {
        val actions = ui.onNode(card and hasText(name)).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        ui.runOnUiThread { actions.single { it.label == string(label) }.action() }
    }

    private fun openStorePage(name: String) {
        tap(name)
        tap(string(R.string.edit))
        see(string(R.string.delete_store))
    }
}
