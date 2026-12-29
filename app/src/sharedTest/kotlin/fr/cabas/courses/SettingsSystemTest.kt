package fr.cabas.courses

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSystemTest : SystemTest() {
    @Test
    fun us08_themeStartsLikeThePhoneThenKeepsTheChoice() {
        tap(string(R.string.settings))
        see(string(R.string.theme))
        ui.onNodeWithText(string(R.string.theme_phone)).assertIsSelected()
        tap(string(R.string.theme_dark))
        waitForBackground(0xFF171B24)
        ui.activityRule.scenario.recreate()
        see(string(R.string.theme))
        ui.onNodeWithText(string(R.string.theme_dark)).assertIsSelected()
        waitForBackground(0xFF171B24)
        tap(string(R.string.theme_light))
        waitForBackground(0xFFFAFAF7)
    }

    private fun waitForBackground(argb: Long) {
        var seen = 0
        runCatching {
            ui.waitUntil(WAIT) {
                val pixels = ui.onRoot().captureToImage().toPixelMap()
                seen = pixels[4, pixels.height / 2].toArgb()
                seen == argb.toInt()
            }
        }
        assertEquals(Integer.toHexString(argb.toInt()), Integer.toHexString(seen))
    }
}
