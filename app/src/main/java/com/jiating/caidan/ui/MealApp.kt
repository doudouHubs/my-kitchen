package com.jiating.caidan.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jiating.caidan.ui.dish.DishEditorScreen
import com.jiating.caidan.ui.dish.DishListScreen
import com.jiating.caidan.ui.family.FamilyListScreen
import com.jiating.caidan.ui.family.MemberEditorScreen
import com.jiating.caidan.ui.fridge.FridgeScanScreen
import com.jiating.caidan.ui.fridge.FridgeScreen
import com.jiating.caidan.ui.home.HomeScreen
import com.jiating.caidan.ui.navigation.MealScaffold
import com.jiating.caidan.ui.navigation.Routes
import com.jiating.caidan.ui.navigation.TopDestination
import com.jiating.caidan.ui.settings.SettingsScreen
import com.jiating.caidan.ui.week.WeekScreen

@Composable
fun MealApp() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = TopDestination.WEEK.route,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable(TopDestination.WEEK.route) {
            HomeScreen(
                onNavigate = { navController.switchTab(it) },
                onOpenWeekPlan = { navController.navigate(Routes.WEEK_PLAN) },
                onOpenDish = { navController.navigate(Routes.dish(it)) },
            )
        }
        composable(Routes.WEEK_PLAN) {
            WeekScreen(
                currentRoute = TopDestination.WEEK.route,
                onNavigate = { navController.switchTab(it) },
                onOpenDish = { navController.navigate(Routes.dish(it)) },
            )
        }
        composable(TopDestination.DISHES.route) {
            DishListScreen(
                onNavigate = { navController.switchTab(it) },
                onOpenDish = { navController.navigate(Routes.dish(it)) },
            )
        }
        composable(TopDestination.FRIDGE.route) {
            FridgeScreen(
                onNavigate = { navController.switchTab(it) },
                onOpenScan = { navController.navigate(Routes.FRIDGE_SCAN) },
            )
        }
        composable(Routes.FRIDGE_SCAN) {
            FridgeScanScreen(onBack = { navController.popBackStack() })
        }
        composable(TopDestination.FAMILY.route) {
            FamilyListScreen(
                onNavigate = { navController.switchTab(it) },
                onOpenMember = { navController.navigate(Routes.member(it)) },
            )
        }
        composable(TopDestination.SETTINGS.route) {
            SettingsScreen(onNavigate = { navController.switchTab(it) })
        }
        composable(Routes.DISH_EDITOR) { entry ->
            val id = entry.arguments?.getString("dishId")?.toLongOrNull() ?: 0L
            DishEditorScreen(
                dishId = id,
                onBack = { navController.popBackStack() },
                onNavigate = { navController.switchTab(it) },
            )
        }
        composable(Routes.MEMBER_EDITOR) { entry ->
            val id = entry.arguments?.getString("memberId")?.toLongOrNull() ?: 0L
            MemberEditorScreen(memberId = id, onBack = { navController.popBackStack() })
        }
    }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
internal fun TopLevelScaffold(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    snackbarHostState: androidx.compose.material3.SnackbarHostState? = null,
    floatingActionButton: @Composable () -> Unit = {},
    topBar: @Composable () -> Unit = {},
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    MealScaffold(
        currentRoute = currentRoute,
        onNavigate = onNavigate,
        showNavigation = true,
        snackbarHostState = snackbarHostState,
        topBar = topBar,
        floatingActionButton = floatingActionButton,
        content = content,
    )
}
