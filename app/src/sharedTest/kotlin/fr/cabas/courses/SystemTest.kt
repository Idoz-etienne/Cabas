package fr.cabas.courses

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.cabas.core.Catalogue
import fr.cabas.core.Names
import fr.cabas.courses.data.CheckWays
import fr.cabas.courses.data.ThemeChoice
import fr.cabas.courses.data.resetToFirstLaunch
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Lance la vraie app, vide, et la pilote comme une personne : même code sur la JVM et sur émulateur. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
abstract class SystemTest {
    protected val app: CabasApp
        get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as CabasApp

    protected val ui = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(
        object : ExternalResource() {
            override fun before() {
                thread { app.database.resetToFirstLaunch() }.join()
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    app.theme.set(ThemeChoice.Phone)
                    app.decor.set(true)
                    app.check.set(CheckWays())
                }
                // La ligne d'aide a son propre test. Ailleurs, elle pousserait des produits sous le clavier.
                app.help.longPressKnown = true
            }
        },
    ).around(ui)

    protected fun string(@StringRes id: Int, vararg args: Any): String = app.getString(id, *args)

    protected fun see(text: String) = ui.waitUntilAtLeastOneExists(hasText(text), WAIT)

    protected fun gone(text: String) = ui.waitUntilDoesNotExist(hasText(text), WAIT)

    protected fun tap(text: String) {
        ui.waitUntilExactlyOneExists(hasText(text), WAIT)
        ui.onNodeWithText(text).performClick()
    }

    protected fun field(@StringRes label: Int): SemanticsNodeInteraction {
        val matcher = hasSetTextAction() and hasContentDescription(string(label))
        ui.waitUntilExactlyOneExists(matcher, WAIT)
        return ui.onNode(matcher)
    }

    protected fun type(@StringRes label: Int, text: String) = field(label).performTextReplacement(text)

    protected fun createStore(name: String) {
        ui.waitUntil(WAIT) { ui.onAllNodes(hasText(string(R.string.empty_action)) or hasText(string(R.string.new_store_link))).fetchSemanticsNodes().size == 1 }
        ui.onNode(hasText(string(R.string.empty_action)) or hasText(string(R.string.new_store_link))).performClick()
        type(R.string.field_name, name)
        tap(string(R.string.save))
        field(R.string.add_product)
        see(Names.clean(name))
    }

    /** Crée un magasin puis revient à l'accueil. */
    protected fun createStoreThenHome(name: String) {
        createStore(name)
        home()
    }

    protected fun home() {
        tap(string(R.string.back))
        see(string(R.string.new_store_link))
        gone(string(R.string.back))
    }

    /** Ferme le clavier, qui cache le bas de la liste sur un vrai écran. */
    protected fun reopen(store: String) {
        home()
        tap(store)
        field(R.string.add_product)
    }

    protected fun add(name: String, quantity: String = "") {
        type(R.string.add_product, name)
        type(R.string.quantity, quantity)
        ui.onNodeWithContentDescription(string(R.string.add)).performClick()
    }

    protected fun box(name: String): SemanticsNodeInteraction {
        val matcher = isToggleable() and hasText(name)
        ui.waitUntilExactlyOneExists(matcher, WAIT)
        return ui.onNode(matcher)
    }

    /** Appui long sur un produit : ouvre sa page. */
    protected fun openItem(name: String) {
        box(name).performTouchInput { longClick() }
        see(string(R.string.delete_item))
    }

    /** Noms des produits, de haut en bas de l'écran. */
    protected fun shownItems(): List<String> = ui.onAllNodes(isToggleable()).fetchSemanticsNodes()
        .sortedBy { it.positionInRoot.y }
        .map { it.config[SemanticsProperties.Text].first().text }

    /** Titres des catégories, de haut en bas de l'écran. */
    protected fun shownCategories(): List<String> {
        val names = Catalogue.categories.map { it.name }
        return ui.onAllNodes(isHeading()).fetchSemanticsNodes()
            .sortedBy { it.positionInRoot.y }
            .mapNotNull { node -> node.config[SemanticsProperties.Text].first().text.takeIf { it in names } }
    }

    /** Ce que l'écran montre, pour comprendre un échec sur émulateur. */
    protected fun onScreen(): String = ui.onAllNodes(SemanticsMatcher("tout") { true }).fetchSemanticsNodes()
        .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }
        .joinToString(" | ", prefix = "À l'écran : ")

    protected fun waitForItems(vararg names: String) {
        runCatching { ui.waitUntil(WAIT) { shownItems() == names.toList() } }
        assertEquals(onScreen(), names.toList(), shownItems())
    }

    protected companion object {
        const val WAIT = 10_000L
    }
}
