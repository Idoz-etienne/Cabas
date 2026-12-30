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

    @Test
    fun guideOpensFromTheSettingsAndReplaysAGesture() {
        tap(string(R.string.settings))
        tap(string(R.string.guide))
        listOf(
            R.string.guide_group_home,
            R.string.guide_stores,
            R.string.guide_group_list,
            R.string.guide_add,
            R.string.guide_check,
            R.string.guide_edit,
            R.string.guide_move,
            R.string.guide_clear,
            R.string.guide_group_categories,
            R.string.guide_categories,
        ).forEach { see(string(it)) }
        tap(string(R.string.guide_check))
        see(string(R.string.guide_check_body))
        tap(string(R.string.back))
        see(string(R.string.theme))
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
