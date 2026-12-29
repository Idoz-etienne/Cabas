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
import fr.cabas.courses.ui.settings.SettingsScreen
import fr.cabas.courses.ui.store.EditStoreScreen
import fr.cabas.courses.ui.store.NewStoreScreen

private object Routes {
    const val HOME = "accueil"
    const val NEW_STORE = "nouveau-magasin"
    const val STORE = "magasin/{id}"
    const val SETTINGS = "reglages"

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
                    onOpenStore = { nav.open(entry, Routes.store(it)) },
                    onSettings = { nav.open(entry, Routes.SETTINGS) },
                )
            }
            composable(Routes.NEW_STORE) { entry ->
                NewStoreScreen(
                    app.stores,
                    onBack = { nav.back(entry) },
                    onCreated = { nav.back(entry) },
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
                SettingsScreen(app.theme, onBack = { nav.back(entry) })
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
