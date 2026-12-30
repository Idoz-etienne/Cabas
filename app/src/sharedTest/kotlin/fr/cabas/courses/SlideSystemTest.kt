package fr.cabas.courses

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import fr.cabas.courses.data.CheckWays
import org.junit.Test

/** US-21 et US-22 */
@OptIn(ExperimentalTestApi::class)
class SlideSystemTest : SystemTest() {
    private fun list(ways: CheckWays) {
        ui.runOnUiThread { app.check.set(ways) }
        createStore("Leclerc")
        listOf("Gadget", "Bidule").forEach { add(it) }
        see("Bidule")
        reopen("Leclerc")
        waitForItems("Gadget", "Bidule")
    }

    private fun taken(name: String) = ui.waitUntilExactlyOneExists(isToggleable() and hasText(name) and isOn(), WAIT)

    private fun toBuy(name: String) {
        ui.waitForIdle()
        ui.waitUntilExactlyOneExists(isToggleable() and hasText(name) and isOff(), WAIT)
    }

    /** Glisse [name] d'une [part] de la largeur de l'écran. */
    private fun slide(name: String, part: Float) {
        val width = ui.activity.window.decorView.width
        box(name).performTouchInput {
            down(if (part > 0) Offset(width * 0.1f, centerY) else centerRight)
            repeat(20) { moveBy(Offset(width * part / 20, 0f)) }
            up()
        }
        ui.waitForIdle()
    }

    @Test
    fun us21_slidingFarEnoughChecksAndUnchecks() {
        list(CheckWays(touch = true, slide = true))
        slide("Gadget", 0.25f)
        toBuy("Gadget")
        slide("Gadget", -0.6f)
        toBuy("Gadget")
        slide("Gadget", 0.6f)
        taken("Gadget")
        waitForItems("Bidule", "Gadget")
        slide("Gadget", 0.6f)
        taken("Gadget")
        slide("Gadget", -0.6f)
        toBuy("Gadget")
        waitForItems("Gadget", "Bidule")
        // Toucher coche encore.
        box("Bidule").performClick()
        taken("Bidule")
    }

    @Test
    fun us22_byDefaultSlidingDoesNothing() {
        list(CheckWays())
        // Le doigt se lève encore sur le produit : ce n'est pas un toucher.
        for (part in listOf(0.3f, 0.6f)) {
            slide("Gadget", part)
            // Une coche arriverait après son enregistrement.
            Thread.sleep(500)
            toBuy("Gadget")
        }
        box("Gadget").performClick()
        taken("Gadget")
    }

    @Test
    fun us22_withSlidingOnlyATouchExplainsWhatToDo() {
        list(CheckWays(touch = false, slide = true))
        box("Gadget").performClick()
        see(string(R.string.slide_to_check))
        toBuy("Gadget")
        slide("Gadget", 0.6f)
        taken("Gadget")
        box("Gadget").performClick()
        see(string(R.string.slide_to_uncheck))
        taken("Gadget")
        // Le produit pris descend après 0,9 s : l'appui long attend qu'il ait fini de bouger.
        waitForItems("Bidule", "Gadget")
        ui.waitForIdle()
        openItem("Gadget")
    }

    @Test
    fun us22_withSlidingOnlyTheScreenReaderCanStillCheck() {
        list(CheckWays(touch = false, slide = true))
        val actions = box("Gadget").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        ui.runOnUiThread { actions.single { it.label == string(R.string.check) }.action() }
        ui.waitForIdle()
        taken("Gadget")
    }

    @Test
    fun us21_theHandleStillMovesProducts() {
        list(CheckWays(touch = true, slide = true))
        ui.onNodeWithTag("deplacer-Bidule").performTouchInput {
            down(center)
            advanceEventTime(300)
            repeat(12) { moveBy(Offset(0f, -height * 1.6f / 12)) }
            up()
        }
        waitForItems("Bidule", "Gadget")
    }
}
