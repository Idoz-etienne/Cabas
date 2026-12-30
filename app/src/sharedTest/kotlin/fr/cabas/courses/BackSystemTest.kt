package fr.cabas.courses

import androidx.activity.BackEventCompat
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertArrayEquals
import org.junit.Test

/** D'un écran à l'autre sans transition, y compris avec le geste de retour d'Android. */
class BackSystemTest : SystemTest() {
    private val back get() = ui.activity.onBackPressedDispatcher

    private fun pixels() = ui.onRoot().captureToImage().toPixelMap().buffer.copyOf()

    private fun gesture() {
        ui.runOnUiThread { back.dispatchOnBackStarted(BackEventCompat(0f, 400f, 0f, BackEventCompat.EDGE_LEFT)) }
        listOf(0.25f, 0.5f, 0.9f).forEach { step ->
            ui.runOnUiThread { back.dispatchOnBackProgressed(BackEventCompat(0f, 400f, step, BackEventCompat.EDGE_LEFT)) }
            ui.waitForIdle()
        }
    }

    private fun openGuide() {
        tap(string(R.string.settings))
        tap(string(R.string.guide))
        see(string(R.string.guide_group_home))
        gone(string(R.string.theme))
        ui.waitForIdle()
    }

    @Test
    fun thePageStaysStillDuringTheGestureAndAfterACancel() {
        openGuide()
        val before = pixels()
        gesture()
        assertArrayEquals(before, pixels())
        ui.runOnUiThread { back.dispatchOnBackCancelled() }
        ui.waitForIdle()
        assertArrayEquals(before, pixels())
        see(string(R.string.guide_group_home))
    }

    @Test
    fun thePreviousPageReplacesItAtOnce() {
        openGuide()
        gesture()
        ui.runOnUiThread { back.onBackPressed() }
        see(string(R.string.theme))
        gone(string(R.string.guide_group_home))
    }
}
