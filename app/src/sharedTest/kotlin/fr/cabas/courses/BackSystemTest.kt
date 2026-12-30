package fr.cabas.courses

import androidx.activity.BackEventCompat
import androidx.compose.ui.test.hasText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quitter une page par le geste de retour d'Android : elle suit le doigt, puis sort de l'écran. */
class BackSystemTest : SystemTest() {
    private val width get() = ui.activity.window.decorView.width.toFloat()

    /** Position du bouton « Modifier » de la liste, par rapport à sa place normale. */
    private fun left() = ui.onNode(hasText(string(R.string.edit))).fetchSemanticsNode().positionInWindow.x

    private fun event(progress: Float, edge: Int) = BackEventCompat(progress * width, 400f, progress, edge)

    private fun gesture(edge: Int, vararg steps: Float) {
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.dispatchOnBackStarted(event(0f, edge)) }
        steps.forEach { step ->
            ui.runOnUiThread { ui.activity.onBackPressedDispatcher.dispatchOnBackProgressed(event(step, edge)) }
            ui.waitForIdle()
        }
    }

    @Test
    fun thePageFollowsTheFingerAndComesBackWhenTheGestureIsCancelled() {
        createStore("Leclerc")
        see(string(R.string.edit))
        val start = left()
        gesture(BackEventCompat.EDGE_LEFT, 0.25f, 0.5f)
        assertEquals(start + width / 2, left(), 2f)
        // La page d'accueil est déjà visible dessous.
        see(string(R.string.new_store_link))
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.dispatchOnBackCancelled() }
        gone(string(R.string.new_store_link))
        assertEquals(start, left(), 2f)
    }

    @Test
    fun fromTheRightEdgeThePageLeavesToTheLeft() {
        createStore("Leclerc")
        see(string(R.string.edit))
        val start = left()
        gesture(BackEventCompat.EDGE_RIGHT, 0.25f, 0.5f)
        assertTrue(left() < start - width / 4)
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        gone(string(R.string.edit))
        see(string(R.string.new_store_link))
    }
}
