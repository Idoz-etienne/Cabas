package fr.cabas.courses

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.cabas.courses.data.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSystemTest : SystemTest() {
    @Test
    fun us08_themeStartsLikeThePhoneThenKeepsTheChoice() {
        tap(string(R.string.settings))
        see(string(R.string.theme))
        ui.onNodeWithText(string(R.string.theme_phone)).assertIsSelected()
        tap(string(R.string.theme_dark))
        waitForBackground(0xFF1E1B21)
        ui.activityRule.scenario.recreate()
        see(string(R.string.theme))
        ui.onNodeWithText(string(R.string.theme_dark)).assertIsSelected()
        waitForBackground(0xFF1E1B21)
        tap(string(R.string.theme_light))
        waitForBackground(0xFFFCF8EF)
    }

    @Test
    fun us25_colouredScreensCanBeTurnedOff() {
        ui.runOnUiThread { app.theme.set(ThemeChoice.Light) }
        tap(string(R.string.settings))
        see(string(R.string.decor))
        fun row() = ui.onNode(isToggleable() and hasText(string(R.string.decor))).performScrollTo()
        row().assertIsOn()
        waitForBackground(0xFFFCF8EF)
        row().performClick().assertIsOff()
        waitForBackground(0xFFFAFAF7)
        ui.activityRule.scenario.recreate()
        see(string(R.string.decor))
        row().assertIsOff()
        ui.runOnUiThread { app.theme.set(ThemeChoice.Dark) }
        waitForBackground(0xFF171B24)
        row().performClick().assertIsOn()
        waitForBackground(0xFF1E1B21)
    }

    @Test
    fun us22_atLeastOneWayToCheckStays() {
        tap(string(R.string.settings))
        fun way(text: Int) = ui.onNode(isToggleable() and hasText(string(text)))
        see(string(R.string.check_touch))
        way(R.string.check_touch).performScrollTo().assertIsOn()
        way(R.string.check_slide).performScrollTo().assertIsOff()
        way(R.string.check_touch).performScrollTo().performClick()
        see(string(R.string.check_ways_last))
        way(R.string.check_touch).assertIsOn()
        way(R.string.check_slide).performScrollTo().performClick().assertIsOn()
        way(R.string.check_touch).performScrollTo().performClick().assertIsOff()
        way(R.string.check_slide).performScrollTo().performClick().assertIsOn()
        // Le mode d'emploi ne montre que la façon choisie.
        ui.onNodeWithText(string(R.string.guide)).performScrollTo()
        tap(string(R.string.guide))
        see(string(R.string.guide_slide))
        gone(string(R.string.guide_check))
        tap(string(R.string.back))
        ui.activityRule.scenario.recreate()
        see(string(R.string.check_touch))
        way(R.string.check_touch).assertIsOff()
        way(R.string.check_slide).assertIsOn()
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
