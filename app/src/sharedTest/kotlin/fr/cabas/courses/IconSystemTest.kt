package fr.cabas.courses

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Le fond et le dessin de l'icône, sans la découpe du téléphone. */
fun Context.launcherIcon(night: Boolean): Bitmap {
    val icon = themedIcon(night)
    return Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888).also { bitmap ->
        val canvas = Canvas(bitmap)
        listOf(icon.background, icon.foreground).forEach {
            it.setBounds(0, 0, ICON_SIZE, ICON_SIZE)
            it.draw(canvas)
        }
    }
}

private fun Context.themedIcon(night: Boolean): AdaptiveIconDrawable {
    val config = Configuration(resources.configuration)
    val mode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
    config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
    return createConfigurationContext(config).getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable
}

private const val ICON_SIZE = 432

class IconSystemTest : SystemTest() {
    @Test
    fun theIconFollowsTheThemeOfThePhone() {
        // En haut au milieu de la partie visible, puis au centre du cabas.
        assertColors(app.launcherIcon(night = false), background = 0xFFB9EAE5, bag = 0xFFF5FAFA)
        assertColors(app.launcherIcon(night = true), background = 0xFF1E4849, bag = 0xFFA6E1DB)
        // En clair, le cabas garde son contour foncé.
        assertClose(0xFF2F3A4F.toInt(), app.launcherIcon(night = false).getPixel(216, 303))
        assertNotNull(app.themedIcon(night = false).monochrome)
    }

    private fun assertColors(icon: Bitmap, background: Long, bag: Long) {
        assertClose(background.toInt(), icon.getPixel(216, 92))
        assertClose(bag.toInt(), icon.getPixel(216, 240))
    }

    private fun assertClose(expected: Int, actual: Int) {
        for (channel in listOf<(Int) -> Int>(Color::red, Color::green, Color::blue)) {
            assertEquals("Couleur ${Integer.toHexString(actual)}", channel(expected).toFloat(), channel(actual).toFloat(), 6f)
        }
    }
}
