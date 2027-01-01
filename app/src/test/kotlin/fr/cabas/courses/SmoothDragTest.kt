package fr.cabas.courses

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * US-18, US-19 et US-23 : regarde un déplacement image par image. Rien ne doit sauter, ni sous le doigt ni autour.
 * 450 dpi : la densité du Galaxy A35, où un dp ne tombe pas sur un nombre entier de pixels.
 */
@Config(qualifiers = "w384dp-h832dp-450dpi")
class SmoothDragTest : SystemTest() {
    private val density get() = app.resources.displayMetrics.density
    private lateinit var tags: List<String>
    private var finger = 0f

    private fun tops(): Map<String, Float> = tags.associateWith { tag -> ui.onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y }

    private fun middle(tag: String) = ui.onNodeWithTag(tag).fetchSemanticsNode().let { it.positionInRoot.y + it.size.height / 2f }

    private fun openStores(count: Int = 14) {
        runBlocking { (1..count).forEach { app.stores.create("Magasin $it") } }
        see("Magasin $count")
        tags = runBlocking { app.stores.stores.first().map { "poignee-${it.id}" } }
        ui.waitForIdle()
    }

    private fun openCategories() {
        createStoreThenHome("Leclerc")
        tap(string(R.string.categories))
        see("Surgelés")
        tags = runBlocking { app.categories.categories.first().map { "poignee-${it.id}" } }
        ui.waitForIdle()
    }

    private fun grab(tag: String) {
        ui.mainClock.autoAdvance = false
        finger = middle(tag)
        ui.onRoot().performTouchInput { down(Offset(width - 45 * density, finger)) }
        ui.mainClock.advanceTimeBy(260)
    }

    private fun move(dy: Float) {
        finger += dy
        ui.onRoot().performTouchInput { moveTo(Offset(width - 45 * density, finger), delayMillis = 0) }
        ui.mainClock.advanceTimeByFrame()
    }

    private fun release() = ui.onRoot().performTouchInput { up() }

    /** Avance d'une image et rend le plus grand mouvement d'une ligne. */
    private fun largestMove(before: Map<String, Float>, after: Map<String, Float>, except: String? = null) =
        after.filterKeys { it != except }.maxOf { (tag, top) -> abs(top - before.getValue(tag)) }

    /** Des gestes au hasard, lents et vifs, jusque sur les bords. */
    private fun followsAnyGesture(seed: Int) {
        val random = Random(seed)
        val height = ui.onRoot().fetchSemanticsNode().size.height
        repeat(4) { turn ->
            val tag = tags.filter { middle(it) in 0.25f * height..0.7f * height }.random(random)
            grab(tag)
            val gap = middle(tag) - finger
            var before = tops()
            var scrolled = 0f
            repeat(12) {
                val goal = random.nextInt((0.1f * height).toInt(), (0.88f * height).toInt())
                val steps = random.nextInt(3, 25)
                val dy = (goal - finger) / steps
                repeat(steps) {
                    move(dy)
                    val now = tops()
                    val where = "graine $seed, geste $turn, doigt $finger"
                    assertEquals("la ligne quitte le doigt : $where", gap, middle(tag) - finger, 1.5f)
                    val moves = now.filterKeys { it != tag }.map { (key, top) -> top - before.getValue(key) }
                    assertTrue("les autres bougent entre elles : $where $moves", moves.max() - moves.min() <= 1.5f)
                    assertTrue("le défilement s'emballe : $where ${moves.first()} après $scrolled", abs(moves.first() - scrolled) <= 6 * density)
                    scrolled = moves.first()
                    before = now
                }
            }
            release()
            settles(before, "graine $seed, geste $turn, pose")
        }
    }

    /** Après la pose, chaque ligne rejoint sa place sans à-coup, et sans jamais repartir en arrière. */
    private fun settles(start: Map<String, Float>, where: String) {
        val frames = mutableListOf(start)
        repeat(60) {
            ui.mainClock.advanceTimeByFrame()
            frames += tops()
            Thread.sleep(2)
        }
        tags.forEach { tag ->
            val path = frames.map { it.getValue(tag) }
            val distance = abs(path.last() - path.first())
            val step = path.zipWithNext { a, b -> abs(b - a) }.max()
            assertTrue("$where : $tag saute de $step sur $distance : $path", step <= distance * 0.25f + 2)
        }
    }

    @Test
    fun us18_storesFollowTheFinger() {
        openStores()
        (1..4).forEach(::followsAnyGesture)
    }

    @Test
    fun us23_categoriesFollowTheFinger() {
        openCategories()
        (1..4).forEach(::followsAnyGesture)
    }

    @Test
    fun us18_nothingScrollsUntilTheFingerGoesTowardsTheEdge() {
        openStores()
        val page = ui.onNodeWithTag("defiler")
        val tag = tags[9]
        // La poignée, à 20 dp du bas de la zone qui défile.
        val away = middle(tag) - page.fetchSemanticsNode().boundsInRoot.bottom + 20 * density
        page.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, away) }
        ui.waitForIdle()
        val before = tops()
        grab(tag)
        repeat(20) { move(0f) }
        assertEquals(before, tops())
        repeat(12) { move(-5f) }
        assertEquals(0f, largestMove(before, tops(), except = tag), 0f)
        release()
    }

    /** Un produit suit le doigt, puis rejoint sa place : la copie soulevée laisse la sienne au même endroit. */
    @Test
    fun us19_productsFollowTheFinger() {
        openProducts()
        (1..6).forEach { seed ->
            val random = Random(seed)
            val height = ui.onRoot().fetchSemanticsNode().size.height
            val tag = visible().filterValues { it in 0.3f * height..0.6f * height }.keys.random(random)
            grab(tag)
            val gap = middle(LIFTED) - finger
            var before = visible() - tag
            var scrolled = 0f
            repeat(8) {
                val goal = random.nextInt((0.12f * height).toInt(), (0.88f * height).toInt())
                val steps = random.nextInt(3, 25)
                val dy = (goal - finger) / steps
                repeat(steps) {
                    move(dy)
                    val where = "graine $seed, doigt $finger"
                    assertEquals("le produit quitte le doigt : $where", gap, middle(LIFTED) - finger, 1.5f)
                    val now = visible() - tag
                    val moves = now.filterKeys { it in before }.map { (key, top) -> top - before.getValue(key) }
                    assertTrue("les autres bougent entre eux : $where $moves", moves.max() - moves.min() <= 1.5f)
                    assertTrue("le défilement s'emballe : $where ${moves.first()} après $scrolled", abs(moves.first() - scrolled) <= 6 * density)
                    scrolled = moves.first()
                    before = now
                }
            }
            release()
            val paths = mutableMapOf<String, MutableList<Float>>()
            repeat(90) {
                ui.mainClock.advanceTimeByFrame()
                Thread.sleep(3)
                visible().forEach { (key, top) -> paths.getOrPut(key) { mutableListOf() } += top }
                ui.onAllNodesWithTag(LIFTED).fetchSemanticsNodes().firstOrNull()?.let { paths.getOrPut(LIFTED) { mutableListOf() } += it.positionInRoot.y }
            }
            // La copie a la hauteur de la ligne, la poignée est au milieu.
            val arrived = paths.getValue(LIFTED).last()
            // Posé juste au-dessus de la première ligne visible, le produit est caché : rien à comparer.
            visible()[tag]?.let { assertEquals("graine $seed : la copie s'arrête ailleurs", it, arrived, 2f) }
            (paths - tag).forEach { (key, path) ->
                val distance = abs(path.last() - path.first())
                val step = path.zipWithNext { a, b -> abs(b - a) }.maxOrNull() ?: 0f
                assertTrue("graine $seed : $key saute de $step sur $distance : $path", step <= distance * 0.25f + 2)
            }
        }
    }

    @Test
    fun us19_theListDoesNotScrollWhenAProductNearTheEdgeIsTaken() {
        openProducts()
        val bottom = ui.onNodeWithTag(PRODUCTS).fetchSemanticsNode().boundsInRoot.bottom
        val away = middle("deplacer-Truc 9") - bottom + 20 * density
        ui.onNodeWithTag(PRODUCTS).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, away) }
        ui.waitForIdle()
        val before = visible()
        grab("deplacer-Truc 9")
        repeat(20) { move(0f) }
        repeat(12) { move(-5f) }
        assertEquals(before - "deplacer-Truc 9", visible() - "deplacer-Truc 9")
        release()
    }

    private fun openProducts() {
        val store = runBlocking { app.stores.create("Leclerc").first!! }
        runBlocking { (1..24).forEach { app.items.add(store, "Truc $it", "") } }
        tap("Leclerc")
        box("Truc 1")
        ui.waitForIdle()
    }

    /** Une ligne sortie de l'écran reste un moment dans l'arbre, figée à son ancienne place : elle ne compte pas. */
    private fun visible(): Map<String, Float> = ui.onAllNodes(SemanticsMatcher("poignée") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("deplacer-") == true
    }).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.associate { it.config[SemanticsProperties.TestTag] to it.positionInRoot.y }

    private companion object {
        const val LIFTED = "souleve"
        const val PRODUCTS = "produits"
    }

    @Test
    fun us18_aStoreStillSettlingCanBeTakenAgain() {
        openStores(5)
        val tag = tags[0]
        grab(tag)
        repeat(20) { move(20f) }
        release()
        repeat(4) { ui.mainClock.advanceTimeByFrame() }
        grab(tag)
        val gap = middle(tag) - finger
        repeat(20) {
            move(6f)
            assertEquals(gap, middle(tag) - finger, 1.5f)
        }
        release()
        settles(tops(), "reprise")
    }
}
