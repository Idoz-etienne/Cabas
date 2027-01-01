package fr.cabas.courses.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import fr.cabas.courses.R
import fr.cabas.courses.data.ThemeChoice

/** Toutes les couleurs de l'app. */
@Immutable
data class CabasColors(
    val background: Color,
    val card: Color,
    val chip: Color,
    val line: Color,
    val text: Color,
    val secondary: Color,
    val button: Color,
    val onButton: Color,
    val danger: Color,
    val onDanger: Color,
    val dark: Boolean,
    /** Vide quand les écrans colorés sont désactivés dans les Réglages. */
    val decor: Decor?,
) {
    /** Pastel dominant, identique dans les deux modes, et le texte qui va dessus. */
    val accent = Color(0xFFA6E3DD)
    val onAccent = Color(0xFF2F3A4F)

    /** Bord du pastel, assombri de 20 %. */
    val accentLine = Color(0xFF85B6B1)

    /** Réservé à « fait ». */
    val done = Color(0xFF6CC48A)
}

/** US-25 : bandeau d'en-tête et comptoir en bas de l'écran, en aqua. */
@Immutable
data class Decor(val band: Color, val counterEdge: Color, val counter: Color)

/** Couleurs au choix des catégories, identiques dans les deux modes. Les noms sont enregistrés en base. */
private val pastels = mapOf(
    "bleu" to Color(0xFFAFCBFF),
    "lavande" to Color(0xFFC9B8F0),
    "peche" to Color(0xFFFFC9A8),
    "jaune" to Color(0xFFFFE59A),
    "rose" to Color(0xFFF7B8D0),
    "aqua" to Color(0xFFA6E3DD),
    "sable" to Color(0xFFE5D3B3),
    "mauve" to Color(0xFFD7A9CF),
    "vert" to Color(0xFFC3E3A1),
)

val PastelNames: List<String> = pastels.keys.toList()

fun pastel(name: String): Color = pastels[name] ?: pastels.getValue("lavande")

/** Bord d'une gommette : la même couleur, assombrie de 20 %. */
fun Color.edge() = Color(red * 0.8f, green * 0.8f, blue * 0.8f)

private val Light = CabasColors(
    background = Color(0xFFFAFAF7),
    card = Color(0xFFFFFFFF),
    chip = Color(0xFFF0F0EA),
    line = Color(0xFFC9CDD6),
    text = Color(0xFF2F3A4F),
    secondary = Color(0xFF5B6273),
    button = Color(0xFF2F3A4F),
    onButton = Color(0xFFFFFFFF),
    danger = Color(0xFFB3261E),
    onDanger = Color(0xFFFFFFFF),
    dark = false,
    decor = null,
)

private val Dark = CabasColors(
    background = Color(0xFF171B24),
    card = Color(0xFF232835),
    chip = Color(0xFF2E3442),
    line = Color(0xFF465065),
    text = Color(0xFFECEEF3),
    secondary = Color(0xFFA3AABA),
    button = Color(0xFFC9CDD8),
    onButton = Color(0xFF171B24),
    danger = Color(0xFFF2B8B5),
    onDanger = Color(0xFF171B24),
    dark = true,
    decor = null,
)

private val DecoratedLight = Light.copy(
    background = Color(0xFFFCF8EF),
    decor = Decor(band = Color(0xFFC9F0E7), counterEdge = Color(0xFFD0F1E8), counter = Color(0xFFB6EDE4)),
)

/** Comptoir assez sombre pour que le texte secondaire reste lisible par-dessus. */
private val DecoratedDark = Dark.copy(
    background = Color(0xFF1E1B21),
    decor = Decor(band = Color(0xFF37484B), counterEdge = Color(0xFF2A3136), counter = Color(0xFF324043)),
)

private val LocalColors = staticCompositionLocalOf { Light }

/** Police réservée au nom « Cabas ». Le reste suit la police du téléphone. */
@OptIn(ExperimentalTextApi::class)
val BrandFont = FontFamily(
    Font(
        R.font.fredoka,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
)

object CabasTheme {
    val colors: CabasColors
        @Composable get() = LocalColors.current
}

@Composable
fun ThemeChoice.isDark(): Boolean = when (this) {
    ThemeChoice.Phone -> isSystemInDarkTheme()
    ThemeChoice.Light -> false
    ThemeChoice.Dark -> true
}

@Composable
fun CabasTheme(dark: Boolean, decorated: Boolean, content: @Composable () -> Unit) {
    val c = if (decorated) (if (dark) DecoratedDark else DecoratedLight) else if (dark) Dark else Light
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = c.button,
        onPrimary = c.onButton,
        background = c.background,
        onBackground = c.text,
        surface = c.card,
        onSurface = c.text,
        onSurfaceVariant = c.secondary,
        outline = c.line,
        error = c.danger,
        onError = c.onDanger,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalColors provides c,
            LocalTextStyle provides TextStyle(color = c.text, fontSize = 16.sp, lineHeight = 22.sp),
            LocalTextSelectionColors provides TextSelectionColors(c.text, c.accent.copy(alpha = 0.5f)),
            content = content,
        )
    }
}
