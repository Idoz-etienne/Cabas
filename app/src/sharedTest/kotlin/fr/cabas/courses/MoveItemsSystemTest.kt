package fr.cabas.courses

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.waitUntilExactlyOneExists
import org.junit.Assert.assertEquals
import org.junit.Test

/** US-19 et US-20 */
class MoveItemsSystemTest : SystemTest() {
    private fun handle(name: String): SemanticsNodeInteraction = ui.onNodeWithTag("deplacer-$name")

    private fun middle(node: SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot.center.y

    /** Tire [name] jusqu'à [distance] pixels de sa place. */
    private fun drag(name: String, distance: Float, hold: Long = 300) {
        ui.waitForIdle()
        handle(name).performTouchInput {
            down(center)
            advanceEventTime(hold)
            repeat(12) { moveBy(Offset(0f, distance / 12)) }
            up()
        }
        ui.waitForIdle()
    }

    /** Pose [name] juste sous le milieu de [target]. */
    private fun dragUnder(name: String, target: SemanticsNodeInteraction) =
        drag(name, middle(target) - middle(handle(name)) + 8 * app.resources.displayMetrics.density)

    private fun title(name: String) = ui.onNode(isHeading() and hasText(name))

    private fun list(vararg names: String) {
        createStore("Leclerc")
        names.forEach { add(it) }
        see(names.last())
        reopen("Leclerc")
        // La barre d'ajout s'affiche avant les produits.
        box(names.first())
    }

    @Test
    fun us19_draggingChangesTheOrderForGood() {
        list("Gadget", "Bidule", "Machin")
        waitForItems("Gadget", "Bidule", "Machin")
        dragUnder("Gadget", box("Bidule"))
        waitForItems("Bidule", "Gadget", "Machin")
        val height = middle(box("Gadget")) - middle(box("Bidule"))
        drag("Machin", -2.8f * height)
        waitForItems("Machin", "Bidule", "Gadget")
        reopen("Leclerc")
        waitForItems("Machin", "Bidule", "Gadget")
    }

    @Test
    fun us19_aTakenProductDoesNotMoveAndFindsItsPlaceBack() {
        list("Gadget", "Bidule", "Machin")
        box("Bidule").performClick()
        waitForItems("Gadget", "Machin", "Bidule")
        handle("Bidule").assertDoesNotExist()
        dragUnder("Gadget", box("Machin"))
        waitForItems("Machin", "Gadget", "Bidule")
        box("Bidule").performClick()
        waitForItems("Bidule", "Machin", "Gadget")
    }

    @Test
    fun us19_aQuickMovementOrATouchOnTheHandleMovesNothing() {
        list("Gadget", "Bidule", "Machin")
        drag("Gadget", 200f, hold = 0)
        waitForItems("Gadget", "Bidule", "Machin")
        gone(string(R.string.drag_hint))
        handle("Gadget").performTouchInput { click() }
        see(string(R.string.drag_hint))
        waitForItems("Gadget", "Bidule", "Machin")
    }

    @Test
    fun us19_theOrderAlsoChangesWithoutDragging() {
        list("Gadget", "Bidule")
        val actions = box("Bidule").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf(string(R.string.move_up)), actions.map { it.label })
        ui.runOnUiThread { actions.single().action() }
        waitForItems("Bidule", "Gadget")
    }

    @Test
    fun us20_anotherCategoryAsksFirstThenIsRememberedEverywhere() {
        createStore("Biocoop")
        add("Gadget")
        see("Gadget")
        home()
        list("Gadget", "Tomates", "Riz")
        waitForItems("Gadget", "Riz", "Tomates")
        val question = string(R.string.move_title, "Gadget", "Fruits et légumes")
        dragUnder("Gadget", title("Fruits et légumes"))
        see(question)
        tap(string(R.string.move_cancel))
        gone(question)
        waitForItems("Gadget", "Riz", "Tomates")
        dragUnder("Gadget", box("Tomates"))
        see(question)
        tap(string(R.string.move_confirm, "Fruits et légumes"))
        waitForItems("Riz", "Tomates", "Gadget")
        home()
        tap("Biocoop")
        see("Fruits et légumes")
        waitForItems("Gadget")
    }

    @Test
    fun us20_aProductCanLeaveItsCategory() {
        list("Gadget", "Tomates")
        waitForItems("Gadget", "Tomates")
        dragUnder("Tomates", box("Gadget"))
        see(string(R.string.move_out_title, "Tomates"))
        tap(string(R.string.move_out_confirm))
        waitForItems("Gadget", "Tomates")
        gone("Fruits et légumes")
    }

    @Test
    fun us20_aProductLeavesItsCategoryEvenWhenEveryProductHasOne() {
        list("Tomates", "Riz")
        waitForItems("Riz", "Tomates")
        ui.onNodeWithTag("sortir").assertDoesNotExist()
        val question = string(R.string.move_out_title, "Tomates")
        val header = middle(title("Leclerc"))
        repeat(2) { turn ->
            val start = middle(handle("Tomates"))
            handle("Tomates").performTouchInput {
                down(center)
                advanceEventTime(300)
            }
            ui.waitUntilExactlyOneExists(hasTestTag("sortir"), WAIT)
            handle("Tomates").performTouchInput {
                repeat(12) { moveBy(Offset(0f, (header - start) / 12)) }
                up()
            }
            see(question)
            ui.onNodeWithTag("sortir").assertDoesNotExist()
            tap(string(if (turn == 0) R.string.move_cancel else R.string.move_out_confirm))
            gone(question)
            if (turn == 0) waitForItems("Riz", "Tomates") else waitForItems("Tomates", "Riz")
        }
        gone("Fruits et légumes")
        // Sans catégorie, il n'y a plus rien à quitter.
        handle("Tomates").performTouchInput {
            down(center)
            advanceEventTime(300)
            moveBy(Offset(0f, 5f))
        }
        ui.waitForIdle()
        ui.onNodeWithTag("sortir").assertDoesNotExist()
        ui.onRoot().performTouchInput { up() }
    }

    @Test
    fun us20_anInterruptedMoveChangesNothing() {
        list("Tomates", "Riz")
        val header = middle(title("Leclerc")) - middle(handle("Tomates"))
        handle("Tomates").performTouchInput {
            down(center)
            advanceEventTime(300)
            repeat(12) { moveBy(Offset(0f, header / 12)) }
            cancel()
        }
        ui.waitUntil(WAIT) { ui.onAllNodesWithTag("souleve").fetchSemanticsNodes().isEmpty() }
        ui.onNodeWithText(string(R.string.move_cancel)).assertDoesNotExist()
        waitForItems("Riz", "Tomates")
    }

    @Test
    fun us19_theListScrollsNearTheEdges() {
        val names = (1..14).map { "Truc $it" }
        list(*names.toTypedArray())
        ui.waitForIdle()
        val bottom = ui.onNodeWithTag("deplacer-Truc 1").let { ui.activity.window.decorView.height - middle(it) }
        handle("Truc 1").performTouchInput {
            down(center)
            advanceEventTime(300)
            repeat(12) { moveBy(Offset(0f, (bottom - 110 * density) / 12)) }
        }
        // Le doigt ne bouge plus : la liste défile seule jusqu'au bout.
        ui.waitUntil(WAIT) { "Truc 14" in shownItems() }
        ui.waitForIdle()
        ui.onRoot().performTouchInput { up() }
        ui.waitUntil(WAIT) { shownItems().last() == "Truc 1" || shownItems().indexOf("Truc 1") > shownItems().indexOf("Truc 10") }
    }
}
