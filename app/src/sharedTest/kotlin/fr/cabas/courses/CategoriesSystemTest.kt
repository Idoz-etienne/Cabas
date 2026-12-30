package fr.cabas.courses

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import fr.cabas.core.Catalogue
import org.junit.Assert.assertEquals
import kotlinx.coroutines.flow.first
import org.junit.Test

class CategoriesSystemTest : SystemTest() {
    private val provided = Catalogue.categories.map { it.name }
    private val row = SemanticsMatcher("ligne d'une catégorie") {
        it.config.getOrNull(SemanticsActions.CustomActions) != null && it.config.getOrNull(SemanticsProperties.Text) != null
    }

    private fun openCategories() {
        tap(string(R.string.categories))
        see(string(R.string.new_category_link))
        waitForRows(provided)
    }

    private fun shownRows() = ui.onAllNodes(row).fetchSemanticsNodes()
        .sortedBy { it.positionInRoot.y }
        .map { it.config[SemanticsProperties.Text].first().text }

    private fun waitForRows(expected: List<String>) {
        runCatching { ui.waitUntil(WAIT) { shownRows() == expected } }
        assertEquals(onScreen(), expected, shownRows())
    }

    private fun openCategory(name: String) {
        ui.onNode(row and hasText(name)).performScrollTo().performClick()
        see(string(R.string.products_search_or_add))
    }

    /** La page d'une catégorie ne construit que ce qui est à l'écran. */
    private fun tapDelete() {
        ui.onNode(hasScrollToKeyAction()).performScrollToKey("supprimer")
        tap(string(R.string.delete_category))
    }

    private fun scrollAndTap(text: Int) {
        ui.onNode(hasText(string(text))).performScrollTo().performClick()
    }

    private fun create(name: String) {
        tap(string(R.string.new_category_link))
        type(R.string.field_name, name)
        scrollAndTap(R.string.save)
        // PROVISOIRE
        val end = System.currentTimeMillis() + 4000
        while (shownRows().isEmpty() && System.currentTimeMillis() < end) { ui.waitForIdle(); Thread.sleep(50) }
        if (shownRows().isEmpty()) {
            fun state() = "base=" + kotlinx.coroutines.runBlocking { app.categories.categories.first().any { it.name == name } } +
                " bouton=" + ui.onAllNodes(hasText(string(R.string.save))).fetchSemanticsNodes().map { it.boundsInRoot } +
                " cycle=" + ui.activity.lifecycle.currentState + " focus=" + ui.activity.hasWindowFocus() + " " + onScreen()
            val before = state()
            scrollAndTap(R.string.save)
            Thread.sleep(1500)
            ui.waitForIdle()
            org.junit.Assert.fail("DIAG avant: $before || après un second toucher: ${state()}")
        }
        waitForRows(provided + name)
    }

    private fun color(label: Int) = ui.onNode(isSelectable() and hasContentDescription(string(label)))

    private fun waitForColor(label: Int) =
        ui.waitUntil(WAIT) { color(label).fetchSemanticsNode().config[SemanticsProperties.Selected] }

    private fun move(name: String, label: Int) {
        val actions = ui.onNode(row and hasText(name)).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        ui.runOnUiThread { actions.single { it.label == string(label) }.action() }
    }

    @Test
    fun us14_aNewCategoryServesInTheLists() {
        createStoreThenHome("Leclerc")
        openCategories()
        create("Jardin")
        home()
        tap("Leclerc")
        add("Terreau")
        openItem("Terreau")
        tap(string(R.string.category_none))
        ui.onNode(isSelectable() and hasText("Jardin")).performScrollTo().performClick()
        tap(string(R.string.back))
        gone(string(R.string.delete_item))
        see("Jardin")
        waitForItems("Terreau")
    }

    @Test
    fun us14_aNameAlreadyTakenIsRefusedAndLeavingAsksFirst() {
        openCategories()
        tap(string(R.string.new_category_link))
        type(R.string.field_name, "boissons")
        scrollAndTap(R.string.save)
        see(string(R.string.name_taken, "Boissons"))
        tap(string(R.string.back))
        tap(string(R.string.leave_confirm))
        waitForRows(provided)
    }

    @Test
    fun us14_nameAndLookAreSavedAndCanBeUndone() {
        openCategories()
        openCategory("Boissons")
        ui.onNode(hasContentDescription(string(R.string.look)) and hasClickAction()).performClick()
        waitForColor(R.string.color_aqua)
        color(R.string.color_rose).performScrollTo().performClick()
        waitForColor(R.string.color_rose)
        tap(string(R.string.undo))
        waitForColor(R.string.color_aqua)
        type(R.string.field_name, "À boire")
        tap(string(R.string.back))
        waitForRows(listOf("À boire") + provided.drop(1))
        see(string(R.string.name_changed))
        tap(string(R.string.undo))
        waitForRows(provided)
    }

    @Test
    fun us14_aProvidedCategoryExplainsWhyItStays() {
        openCategories()
        openCategory("Traiteur")
        tapDelete()
        see(string(R.string.delete_category_locked))
        gone(string(R.string.delete))
        tap(string(R.string.back))
        waitForRows(provided)
    }

    @Test
    fun us14_aCreatedCategoryIsDeletedAfterConfirmation() {
        openCategories()
        create("Jardin")
        openCategory("Jardin")
        tapDelete()
        see(string(R.string.delete_title, "Jardin"))
        tap(string(R.string.delete))
        waitForRows(provided)
    }

    @Test
    fun us23_draggingAHandleChangesTheOrderEverywhere() {
        createStore("Leclerc")
        add("Eau")
        add("Riz")
        waitForItems("Eau", "Riz")
        home()
        openCategories()
        val height = ui.onAllNodes(row).fetchSemanticsNodes().let { it[1].positionInRoot.y - it[0].positionInRoot.y }
        ui.onNodeWithTag("poignee-1").performTouchInput {
            down(center)
            repeat(12) { moveBy(Offset(0f, height * 2.2f / 12)) }
            up()
        }
        val expected = listOf(provided[1], provided[2], provided[0]) + provided.drop(3)
        waitForRows(expected)
        ui.activityRule.scenario.recreate()
        see(string(R.string.new_category_link))
        waitForRows(expected)
        home()
        tap("Leclerc")
        waitForItems("Riz", "Eau")
    }

    @Test
    fun us23_theOrderAlsoChangesWithoutDragging() {
        openCategories()
        move(provided[1], R.string.move_up)
        waitForRows(listOf(provided[1], provided[0]) + provided.drop(2))
        move(provided[1], R.string.move_down)
        waitForRows(provided)
    }
}
