package mx.ipn.escom.agendaia.core.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import mx.ipn.escom.agendaia.R
import mx.ipn.escom.agendaia.agent.ChatScreen
import mx.ipn.escom.agendaia.calendar.CalendarScreen
import mx.ipn.escom.agendaia.history.HistoryScreen
import mx.ipn.escom.agendaia.home.HomeScreen
import mx.ipn.escom.agendaia.notes.NotesScreen
import mx.ipn.escom.agendaia.settings.AppSettings
import mx.ipn.escom.agendaia.settings.SettingsScreen

/** Rutas de la app. La barra inferior replica la de las capturas del PDF (diapositiva 10). */
enum class Route(val path: String, @StringRes val label: Int, val icon: ImageVector) {
    HOME("inicio", R.string.nav_inicio, Icons.Default.Home),
    CALENDAR("calendario", R.string.nav_calendario, Icons.Default.CalendarMonth),
    AGENT("agente", R.string.nav_agente, Icons.Default.AutoAwesome),
    NOTES("notas", R.string.nav_notas, Icons.Default.StickyNote2),
    SETTINGS("ajustes", R.string.nav_ajustes, Icons.Default.Settings),
    HISTORY("historial", R.string.nav_historial, Icons.Default.AutoAwesome),
}

private val bottomRoutes = listOf(Route.HOME, Route.CALENDAR, Route.AGENT, Route.NOTES, Route.SETTINGS)

@Composable
fun AppNavigation(settings: AppSettings, nav: NavHostController = rememberNavController()) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomRoutes.forEach { r ->
                    val selected = current == r.path
                    NavigationBarItem(
                        selected = selected,
                        onClick = { nav.goTo(r) },
                        icon = {
                            if (r == Route.AGENT) {
                                // Botón central destacado del agente.
                                FloatingActionButton(
                                    onClick = { nav.goTo(r) },
                                    shape = CircleShape,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp),
                                ) { Icon(r.icon, contentDescription = stringResource(r.label)) }
                            } else {
                                Icon(r.icon, contentDescription = null)
                            }
                        },
                        label = if (r == Route.AGENT) null else ({ Text(stringResource(r.label)) }),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            NavHost(nav, startDestination = Route.HOME.path) {
                composable(Route.HOME.path) {
                    HomeScreen(
                        userName = settings.userName,
                        onOpenAgent = { nav.goTo(Route.AGENT) },
                        onOpenHistory = { nav.navigate(Route.HISTORY.path) },
                    )
                }
                composable(Route.CALENDAR.path) { CalendarScreen() }
                composable(Route.AGENT.path) { ChatScreen(onOpenHistory = { nav.navigate(Route.HISTORY.path) }) }
                composable(Route.NOTES.path) { NotesScreen() }
                composable(Route.SETTINGS.path) { SettingsScreen(onOpenHistory = { nav.navigate(Route.HISTORY.path) }) }
                composable(Route.HISTORY.path) { HistoryScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }
}

private fun NavHostController.goTo(route: Route) {
    navigate(route.path) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
