package uz.patrol.soundai.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import uz.patrol.soundai.ui.about.AboutScreen
import uz.patrol.soundai.ui.components.ScreenBackground
import uz.patrol.soundai.ui.dashboard.DashboardRoute
import uz.patrol.soundai.ui.history.HistoryRoute
import uz.patrol.soundai.ui.settings.SettingsRoute
import uz.patrol.soundai.ui.statistics.StatisticsRoute
import uz.patrol.soundai.ui.theme.LocalPatrolPalette
import uz.patrol.soundai.ui.theme.PatrolColors

object Routes {
    const val LIVE = "live"
    const val HISTORY = "history"
    const val STATISTICS = "statistics"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

private val navItems = listOf(
    NavItem(Routes.LIVE, "LIVE", Icons.Rounded.GraphicEq),
    NavItem(Routes.HISTORY, "TARIX", Icons.Rounded.History),
    NavItem(Routes.STATISTICS, "STATISTIKA", Icons.Rounded.Insights),
    NavItem(Routes.SETTINGS, "SOZLAMALAR", Icons.Rounded.Tune),
)

@Composable
fun PatrolAppRoot() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    ScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (route != Routes.ABOUT) {
                    PatrolBottomBar(route) { target ->
                        nav.navigate(target) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = nav,
                startDestination = Routes.LIVE,
                modifier = Modifier.fillMaxSize().padding(padding),
                enterTransition = { fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.97f) },
                exitTransition = { fadeOut(tween(200)) },
                popEnterTransition = { fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.97f) },
                popExitTransition = { fadeOut(tween(200)) },
            ) {
                composable(Routes.LIVE) { DashboardRoute() }
                composable(Routes.HISTORY) { HistoryRoute() }
                composable(Routes.STATISTICS) { StatisticsRoute() }
                composable(Routes.SETTINGS) { SettingsRoute(onOpenAbout = { nav.navigate(Routes.ABOUT) }) }
                composable(Routes.ABOUT) { AboutScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }
}

@Composable
private fun PatrolBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    val palette = LocalPatrolPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(palette.backgroundAlt.copy(alpha = 0.97f))
            .drawBehind {
                drawLine(PatrolColors.Cyan.copy(alpha = 0.18f), Offset(0f, 0f), Offset(size.width, 0f), 1.5f)
            }
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        navItems.forEach { item ->
            val selected = currentRoute == item.route
            val bg by animateColorAsState(if (selected) PatrolColors.Cyan.copy(alpha = 0.14f) else Color.Transparent, tween(300), label = "navBg")
            val tint by animateColorAsState(if (selected) PatrolColors.Cyan else PatrolColors.TextSecondary, tween(300), label = "navTint")
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .clickable(role = Role.Tab) { onSelect(item.route) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(item.icon, contentDescription = item.label, tint = tint)
                Spacer(Modifier.height(3.dp))
                Text(item.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
            }
        }
    }
}

