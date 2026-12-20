package com.jiating.caidan.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jiating.caidan.ui.dish.DishEditorScreen
import com.jiating.caidan.ui.dish.DishListScreen
import com.jiating.caidan.ui.family.FamilyListScreen
import com.jiating.caidan.ui.family.MemberEditorScreen
import com.jiating.caidan.ui.fridge.FridgeScanScreen
import com.jiating.caidan.ui.fridge.FridgeScreen
import com.jiating.caidan.ui.home.HomeScreen
import com.jiating.caidan.ui.navigation.MealBottomBar
import com.jiating.caidan.ui.navigation.MealFloatingBarOuterPadding
import com.jiating.caidan.ui.navigation.MealScaffold
import com.jiating.caidan.ui.navigation.Routes
import com.jiating.caidan.ui.navigation.TopDestination
import com.jiating.caidan.ui.settings.SettingsScreen
import com.jiating.caidan.ui.week.WeekScreen
import com.jiating.caidan.ui.common.LocalMealGlassEnabled
import com.jiating.caidan.ui.common.LocalMealGlassLens
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.isRuntimeShaderSupported

@Composable
fun MealApp(liquidGlassDynamics: Boolean = true) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showNavigation = route.isTopLevelChrome()
    val selectedRoute = if (route == Routes.WEEK_PLAN) TopDestination.WEEK.route else route

    Box(Modifier.fillMaxSize()) {
        val canBlur = showNavigation &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            isRenderEffectSupported()
        val canLens = canBlur &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            isRuntimeShaderSupported()
        val sampleBackdrop = canBlur
        val useLiquidGlass = liquidGlassDynamics && canLens
        val pageGlassEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isRenderEffectSupported()
        val pageGlassLens = pageGlassEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            isRuntimeShaderSupported()
        val backdropColor = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
            Color(0xFF0B1220)
        } else {
            Color(0xFFE8EEF6)
        }
        val backdrop = rememberLayerBackdrop {
            drawRect(backdropColor)
            drawContent()
        }
        CompositionLocalProvider(
            LocalMealGlassEnabled provides pageGlassEnabled,
            LocalMealGlassLens provides pageGlassLens,
        ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(backdropColor)
                .then(if (sampleBackdrop) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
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
        if (showNavigation) {
            MealBottomBar(
                currentRoute = selectedRoute,
                onNavigate = { navController.switchTab(it) },
                backdrop = backdrop,
                liquidGlass = useLiquidGlass,
                frostedGlass = sampleBackdrop && !useLiquidGlass,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        horizontal = 18.dp,
                        vertical = MealFloatingBarOuterPadding,
                    ),
            )
        }
        }
    }
}

private fun String?.isTopLevelChrome(): Boolean {
    return this == TopDestination.WEEK.route ||
        this == TopDestination.DISHES.route ||
        this == TopDestination.FRIDGE.route ||
        this == TopDestination.FAMILY.route ||
        this == TopDestination.SETTINGS.route ||
        this == Routes.WEEK_PLAN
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
