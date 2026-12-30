package fr.cabas.courses.ui

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigationevent.NavigationEvent
import fr.cabas.courses.CabasApp
import fr.cabas.courses.ui.category.CategoriesScreen
import fr.cabas.courses.ui.category.EditCategoryScreen
import fr.cabas.courses.ui.category.NewCategoryScreen
import fr.cabas.courses.ui.category.NoCategoryScreen
import fr.cabas.courses.ui.category.ProductScreen
import fr.cabas.courses.ui.common.LocalMessenger
import fr.cabas.courses.ui.common.Messenger
import fr.cabas.courses.ui.home.HomeScreen
import fr.cabas.courses.ui.list.ItemScreen
import fr.cabas.courses.ui.list.ListScreen
import fr.cabas.courses.ui.settings.GuideScreen
import fr.cabas.courses.ui.settings.SettingsScreen
import fr.cabas.courses.ui.store.EditStoreScreen
import fr.cabas.courses.ui.store.NewStoreScreen

private object Routes {
    const val HOME = "accueil"
    const val NEW_STORE = "nouveau-magasin"
    const val LIST = "liste/{id}"
    const val ITEM = "liste/{id}/produit/{item}"
    const val STORE = "magasin/{id}"
    const val CATEGORIES = "categories"
    const val NEW_CATEGORY = "nouvelle-categorie"
    const val CATEGORY = "categorie/{id}"
    const val NO_CATEGORY = "sans-categorie"
    const val PRODUCT = "produit/{key}?ranger={placing}"
    const val SETTINGS = "reglages"
    const val GUIDE = "mode-emploi"

    fun list(id: Long) = "liste/$id"

    fun item(store: Long, id: Long) = "liste/$store/produit/$id"

    fun store(id: Long) = "magasin/$id"

    fun category(id: Long) = "categorie/$id"

    fun product(key: String, placing: Boolean) = "produit/${Uri.encode(key)}?ranger=$placing"
}

private val idArgument = listOf(navArgument("id") { type = NavType.LongType })
private val NavBackStackEntry.routeId: Long get() = arguments!!.getLong("id")

@Composable
fun CabasNavigation(app: CabasApp) {
    val nav = rememberNavController()
    CompositionLocalProvider(LocalMessenger provides remember { Messenger() }) {
        NavHost(
            nav,
            startDestination = Routes.HOME,
            enterTransition = { fadeIn(tween(300)) },
            exitTransition = { fadeOut(tween(300)) },
            popEnterTransition = { uncovered(1) },
            popExitTransition = { leaving(1) },
            predictivePopEnterTransition = { edge -> uncovered(direction(edge)) },
            predictivePopExitTransition = { edge -> leaving(direction(edge)) },
        ) {
            page(Routes.HOME) { entry ->
                HomeScreen(
                    app.stores,
                    app.scope,
                    onNewStore = { nav.open(entry, Routes.NEW_STORE) },
                    onOpenStore = { nav.open(entry, Routes.list(it)) },
                    onCategories = { nav.open(entry, Routes.CATEGORIES) },
                    onSettings = { nav.open(entry, Routes.SETTINGS) },
                )
            }
            page(Routes.NEW_STORE) { entry ->
                NewStoreScreen(
                    app.stores,
                    onBack = { nav.back(entry) },
                    onCreated = { id ->
                        nav.navigate(Routes.list(id)) { popUpTo(Routes.HOME) }
                    },
                )
            }
            page(Routes.LIST, idArgument) { entry ->
                ListScreen(
                    app.stores,
                    app.items,
                    app.categories,
                    app.help,
                    entry.routeId,
                    app.scope,
                    onBack = { nav.back(entry) },
                    onEditStore = { nav.open(entry, Routes.store(entry.routeId)) },
                    onOpenItem = { nav.open(entry, Routes.item(entry.routeId, it)) },
                )
            }
            page(
                Routes.ITEM,
                idArgument + navArgument("item") { type = NavType.LongType },
            ) { entry ->
                ItemScreen(
                    app.stores,
                    app.items,
                    app.categories,
                    entry.routeId,
                    entry.arguments!!.getLong("item"),
                    app.scope,
                    onBack = { nav.back(entry) },
                )
            }
            page(Routes.STORE, idArgument) { entry ->
                EditStoreScreen(
                    app.stores,
                    entry.routeId,
                    app.scope,
                    onBack = { nav.back(entry) },
                    onDeleted = { nav.popBackStack(Routes.HOME, inclusive = false) },
                )
            }
            page(Routes.CATEGORIES) { entry ->
                CategoriesScreen(
                    app.categories,
                    app.products,
                    app.scope,
                    onBack = { nav.back(entry) },
                    onNew = { nav.open(entry, Routes.NEW_CATEGORY) },
                    onOpen = { nav.open(entry, Routes.category(it)) },
                    onNoCategory = { nav.open(entry, Routes.NO_CATEGORY) },
                )
            }
            page(Routes.NEW_CATEGORY) { entry ->
                NewCategoryScreen(app.categories, onBack = { nav.back(entry) })
            }
            page(Routes.CATEGORY, idArgument) { entry ->
                EditCategoryScreen(
                    app.categories,
                    app.items,
                    app.products,
                    entry.routeId,
                    app.scope,
                    onBack = { nav.back(entry) },
                    onOpenProduct = { nav.open(entry, Routes.product(it, placing = false)) },
                )
            }
            page(Routes.NO_CATEGORY) { entry ->
                NoCategoryScreen(
                    app.products,
                    app.scope,
                    onBack = { nav.back(entry) },
                    onOpenProduct = { nav.open(entry, Routes.product(it, placing = true)) },
                )
            }
            page(
                Routes.PRODUCT,
                listOf(
                    navArgument("key") { type = NavType.StringType },
                    navArgument("placing") { type = NavType.BoolType },
                ),
            ) { entry ->
                ProductScreen(
                    app.products,
                    app.items,
                    app.categories,
                    entry.arguments!!.getString("key")!!,
                    entry.arguments!!.getBoolean("placing"),
                    app.scope,
                    onBack = { nav.back(entry) },
                )
            }
            page(Routes.SETTINGS) { entry ->
                SettingsScreen(
                    app.theme,
                    app.stores,
                    app.backups,
                    app.scope,
                    onBack = { nav.back(entry) },
                    onGuide = { nav.open(entry, Routes.GUIDE) },
                )
            }
            page(Routes.GUIDE) { entry ->
                GuideScreen(onBack = { nav.back(entry) })
            }
        }
    }
}

/** Une page porte une ombre, visible sur son bord quand elle glisse au-dessus de la précédente. */
private fun NavGraphBuilder.page(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit,
) = composable(route, arguments) { entry ->
    Box(Modifier.shadow(12.dp, clip = false)) { content(entry) }
}

/** Le retour depuis le bord droit de l'écran pousse la page vers la gauche. */
private fun direction(edge: Int) = if (edge == NavigationEvent.EDGE_RIGHT) -1 else 1

// Vitesse constante : pendant le geste de retour, la page avance comme le doigt.
private val slide = tween<IntOffset>(300, easing = LinearEasing)

/** La page quittée sort de l'écran. */
private fun leaving(direction: Int) = slideOutHorizontally(slide) { it * direction }

/** La page précédente, dessous, arrive d'un peu moins loin. */
private fun uncovered(direction: Int) = slideInHorizontally(slide) { -it * 18 / 100 * direction }

/** Un double appui pendant le fondu n'ouvre pas deux fois la page et ne vide pas la pile. */
private fun NavHostController.open(from: NavBackStackEntry, route: String) {
    if (from.lifecycle.currentState == Lifecycle.State.RESUMED) navigate(route)
}

private fun NavHostController.back(from: NavBackStackEntry) {
    if (currentBackStackEntry?.id == from.id) popBackStack()
}
