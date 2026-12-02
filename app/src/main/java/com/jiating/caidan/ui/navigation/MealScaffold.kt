package com.jiating.caidan.ui.navigation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.jiating.caidan.R
import com.jiating.caidan.ui.layout.rememberMenuLayout

enum class TopDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
) {
    WEEK("week", R.string.nav_week, Icons.Filled.Restaurant),
    DISHES("dishes", R.string.nav_dishes, Icons.Filled.MenuBook),
    SHOPPING("shopping", R.string.nav_shopping, Icons.Filled.ShoppingCart),
    FAMILY("family", R.string.nav_family, Icons.Filled.Groups),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings),
}

object Routes {
    const val WEEK_PLAN = "week/plan"
    const val DISH_EDITOR = "dish/{dishId}"
    const val MEMBER_EDITOR = "member/{memberId}"
    fun dish(id: Long) = "dish/$id"
    fun member(id: Long) = "member/$id"
}

@Composable
fun MealScaffold(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    showNavigation: Boolean,
    snackbarHostState: SnackbarHostState? = null,
    topBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    val useRail = rememberMenuLayout().useRail && showNavigation
    if (useRail) {
        Row(Modifier.fillMaxSize()) {
            MealRail(
                currentRoute = currentRoute,
                onNavigate = onNavigate,
                modifier = Modifier.statusBarsPadding().navigationBarsPadding(),
            )
            Scaffold(
                topBar = topBar,
                floatingActionButton = floatingActionButton,
                snackbarHost = { if (snackbarHostState != null) SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                content = content,
            )
        }
    } else {
        Scaffold(
            topBar = topBar,
            bottomBar = {
                if (showNavigation) {
                    MealBottomBar(currentRoute = currentRoute, onNavigate = onNavigate)
                }
            },
            floatingActionButton = floatingActionButton,
            snackbarHost = { if (snackbarHostState != null) SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            content = content,
        )
    }
}

@Composable
private fun MealBottomBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        TopDestination.entries.forEach { destination ->
            val label = stringResource(destination.labelRes)
            NavigationBarItem(
                selected = currentRoute == destination.route,
                onClick = { onNavigate(destination.route) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

@Composable
private fun MealRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        TopDestination.entries.forEach { destination ->
            val label = stringResource(destination.labelRes)
            NavigationRailItem(
                selected = currentRoute == destination.route,
                onClick = { onNavigate(destination.route) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(label) },
                alwaysShowLabel = true,
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}
