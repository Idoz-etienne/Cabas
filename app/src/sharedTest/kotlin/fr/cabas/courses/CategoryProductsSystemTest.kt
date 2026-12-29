package fr.cabas.courses

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import org.junit.Test

class CategoryProductsSystemTest : SystemTest() {
    private fun openCategory(name: String) {
        tap(string(R.string.categories))
        see(string(R.string.new_category_link))
        see(name)
        ui.onNode(hasText(name) and hasClickAction()).performScrollTo().performClick()
        field(R.string.field_name)
    }

    private fun openNoCategory() {
        tap(string(R.string.categories))
        see(string(R.string.no_category_products))
        ui.onNode(hasText(string(R.string.no_category_products)) and hasClickAction()).performScrollTo().performClick()
    }

    private fun search(text: String) {
        ui.onNode(hasScrollToKeyAction()).performScrollToKey("recherche")
        type(R.string.products_search_or_add, text)
    }

    private fun tapLabel(label: String) {
        ui.waitUntil(WAIT) { ui.onAllNodes(hasContentDescription(label)).fetchSemanticsNodes().size == 1 }
        ui.onNode(hasContentDescription(label)).performClick()
    }

    private fun pick(category: String) =
        ui.onNode(isSelectable() and hasText(category)).performScrollTo().performClick()

    @Test
    fun us15_searchingThenRemovingAProductKeepsItInTheLists() {
        createStore("Leclerc")
        add("Tomates")
        waitForItems("Tomates")
        home()
        openCategory("Fruits et légumes")
        search("tomates")
        tapLabel(string(R.string.product_remove_label, "Tomates"))
        see(string(R.string.product_forgotten, "Tomates"))
        see(string(R.string.product_add, "Tomates"))
        tap(string(R.string.undo))
        gone(string(R.string.product_add, "Tomates"))
        tapLabel(string(R.string.product_remove_label, "Tomates"))
        see(string(R.string.product_add, "Tomates"))
        tap(string(R.string.back))
        home()
        tap("Leclerc")
        waitForItems("Tomates")
        gone("Fruits et légumes")
    }

    @Test
    fun us15_anUnknownProductIsAddedAndOneFromElsewhereIsMovedAfterConfirmation() {
        createStoreThenHome("Leclerc")
        openCategory("Fruits et légumes")
        search("Kumquats")
        see(string(R.string.products_none_found))
        tap(string(R.string.product_add, "Kumquats"))
        see(string(R.string.product_added, "Kumquats", "Fruits et légumes"))
        search("camembert")
        tap(string(R.string.product_move, "Camembert"))
        see(string(R.string.product_move_title, "Camembert"))
        tap(string(R.string.product_move_cancel))
        gone(string(R.string.product_move_title, "Camembert"))
        tap(string(R.string.product_move, "Camembert"))
        tap(string(R.string.product_move_confirm))
        see(string(R.string.product_added, "Camembert", "Fruits et légumes"))
        tap(string(R.string.back))
        home()
        tap("Leclerc")
        add("Kumquats")
        add("Camembert")
        waitForItems("Kumquats", "Camembert")
        see("Fruits et légumes")
        gone("Fromage")
    }

    @Test
    fun us15_aLongCategoryStartsFoldedAndAProductIsRenamedEverywhere() {
        createStore("Leclerc")
        add("Abricots")
        waitForItems("Abricots")
        home()
        openCategory("Fruits et légumes")
        ui.onNode(hasScrollToKeyAction()).performScrollToKey("suite")
        val more = hasText("Afficher les", substring = true)
        ui.onNode(more).performClick()
        ui.waitUntil(WAIT) { ui.onAllNodes(more).fetchSemanticsNodes().isEmpty() }
        search("abricots")
        ui.waitUntil(WAIT) { ui.onAllNodes(hasText("Abricots") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNode(hasText("Abricots") and hasClickAction() and !hasContentDescription(string(R.string.products_search_or_add))).performClick()
        see(string(R.string.category_everywhere))
        type(R.string.field_name, "Abricots du verger")
        tap(string(R.string.back))
        see(string(R.string.name_changed))
        tap(string(R.string.back))
        home()
        tap("Leclerc")
        waitForItems("Abricots du verger")
        see("Fruits et légumes")
    }

    @Test
    fun us24_aProductWithoutCategoryIsPlacedOrForgotten() {
        createStore("Leclerc")
        add("Gadget")
        add("Bidule")
        waitForItems("Gadget", "Bidule")
        home()
        openNoCategory()
        see(string(R.string.no_category_help))
        ui.waitUntil(WAIT) { ui.onAllNodes(hasText(string(R.string.in_the_list, "Leclerc"))).fetchSemanticsNodes().size == 2 }
        ui.onNode(hasText("Gadget") and hasClickAction()).performClick()
        see(string(R.string.category_everywhere))
        pick("Surgelés")
        see(string(R.string.product_placed, "Gadget", "Surgelés"))
        see(string(R.string.no_category_help))
        gone("Gadget")
        tapLabel(string(R.string.product_forget_label, "Bidule"))
        see(string(R.string.product_forgotten, "Bidule"))
        see(string(R.string.no_category_empty))
        tap(string(R.string.back))
        see(string(R.string.no_category_count_none))
        ui.onNode(hasText(string(R.string.no_category_products)) and hasClickAction()).performScrollTo().performClick()
        see(string(R.string.no_category_empty))
        home()
        tap("Leclerc")
        waitForItems("Bidule", "Gadget")
        see("Surgelés")
    }

    @Test
    fun us24_correctingTheNameWhilePlacingKeepsBoth() {
        createStore("Leclerc")
        add("Tomattes")
        waitForItems("Tomattes")
        home()
        openNoCategory()
        see(string(R.string.no_category_help))
        ui.onNode(hasText("Tomattes") and hasClickAction()).performClick()
        see(string(R.string.category_everywhere))
        type(R.string.field_name, "Tomates du jardin")
        pick("Fruits et légumes")
        see(string(R.string.product_placed, "Tomates du jardin", "Fruits et légumes"))
        tap(string(R.string.back))
        home()
        tap("Leclerc")
        waitForItems("Tomates du jardin")
        see("Fruits et légumes")
    }
}
