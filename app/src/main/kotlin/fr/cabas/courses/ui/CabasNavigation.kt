package fr.cabas.courses.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.cabas.courses.CabasApp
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
    const val SETTINGS = "reglages"
    const val GUIDE = "mode-emploi"

    fun list(id: Long) = "liste/$id"

    fun item(store: Long, id: Long) = "liste/$store/produit/$id"

    fun store(id: Long) = "magasin/$id"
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
        ) {
            composable(Routes.HOME) { entry ->
                HomeScreen(
                    app.stores,
                    onNewStore = { nav.open(entry, Routes.NEW_STORE) },
                    onOpenStore = { nav.open(entry, Routes.list(it)) },
                    onSettings = { nav.open(entry, Routes.SETTINGS) },
                )
            }
            composable(Routes.NEW_STORE) { entry ->
                NewStoreScreen(
                    app.stores,
                    onBack = { nav.back(entry) },
                    onCreated = { id ->
                        nav.navigate(Routes.list(id)) { popUpTo(Routes.HOME) }
                    },
                )
            }
            composable(Routes.LIST, idArgument) { entry ->
                ListScreen(
                    app.stores,
                    app.items,
                    app.help,
                    entry.routeId,
                    app.scope,
                    onBack = { nav.back(entry) },
                    onEditStore = { nav.open(entry, Routes.store(entry.routeId)) },
                    onOpenItem = { nav.open(entry, Routes.item(entry.routeId, it)) },
                )
            }
            composable(
                Routes.ITEM,
                idArgument + navArgument("item") { type = NavType.LongType },
            ) { entry ->
                ItemScreen(
                    app.stores,
                    app.items,
                    entry.routeId,
                    entry.arguments!!.getLong("item"),
                    app.scope,
                    onBack = { nav.back(entry) },
                )
            }
            composable(Routes.STORE, idArgument) { entry ->
                EditStoreScreen(
                    app.stores,
                    entry.routeId,
                    app.scope,
                    onBack = { nav.back(entry) },
                    onDeleted = { nav.popBackStack(Routes.HOME, inclusive = false) },
                )
            }
            composable(Routes.SETTINGS) { entry ->
                SettingsScreen(
                    app.theme,
                    app.stores,
                    app.backups,
                    app.scope,
                    onBack = { nav.back(entry) },
                    onGuide = { nav.open(entry, Routes.GUIDE) },
                )
            }
            composable(Routes.GUIDE) { entry ->
                GuideScreen(onBack = { nav.back(entry) })
            }
        }
    }
}

/** Un double appui pendant le fondu n'ouvre pas deux fois la page et ne vide pas la pile. */
private fun NavHostController.open(from: NavBackStackEntry, route: String) {
    if (from.lifecycle.currentState == Lifecycle.State.RESUMED) navigate(route)
}

private fun NavHostController.back(from: NavBackStackEntry) {
    if (currentBackStackEntry?.id == from.id) popBackStack()
}
