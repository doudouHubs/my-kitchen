package com.jiating.caidan.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jiating.caidan.R
import com.jiating.caidan.ui.common.GlassBackdrop
import com.jiating.caidan.ui.theme.LocalMealPalette

enum class TopDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
) {
    WEEK("week", R.string.nav_week, Icons.Filled.Restaurant),
    DISHES("dishes", R.string.nav_dishes, Icons.Filled.MenuBook),
    FRIDGE("fridge", R.string.nav_fridge, Icons.Filled.Kitchen),
    FAMILY("family", R.string.nav_family, Icons.Filled.Groups),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings),
}

object Routes {
    const val WEEK_PLAN = "week/plan"
    const val DISH_EDITOR = "dish/{dishId}"
    const val MEMBER_EDITOR = "member/{memberId}"
    const val FRIDGE_SCAN = "fridge/scan"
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
    GlassBackdrop {
        Scaffold(
            topBar = topBar,
            bottomBar = {
                if (showNavigation) {
                    MealBottomBar(currentRoute = currentRoute, onNavigate = onNavigate)
                }
            },
            floatingActionButton = floatingActionButton,
            snackbarHost = { if (snackbarHostState != null) SnackbarHost(snackbarHostState) },
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            content = content,
        )
    }
}

@Composable
private fun MealBottomBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    val palette = LocalMealPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.glassFill,
        border = BorderStroke(1.dp, palette.glassStroke),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        NavigationBar(containerColor = androidx.compose.ui.graphics.Color.Transparent) {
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
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}
