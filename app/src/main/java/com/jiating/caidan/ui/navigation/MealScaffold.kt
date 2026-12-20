package com.jiating.caidan.ui.navigation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jiating.caidan.R
import com.jiating.caidan.ui.common.GlassBackdrop
import com.jiating.caidan.ui.liquid.LiquidBarHeight
import com.jiating.caidan.ui.liquid.LiquidBottomTab
import com.jiating.caidan.ui.liquid.LiquidBottomTabs
import com.jiating.caidan.ui.liquid.LocalLiquidIndicatorValue
import com.jiating.caidan.ui.theme.LocalMealPalette
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.shapes.Capsule
import kotlin.math.abs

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

val LocalMealBottomBarInset = staticCompositionLocalOf { 0.dp }

internal val MealFloatingBarHeight = LiquidBarHeight
internal val MealFloatingBarOuterPadding = 14.dp
internal val MealFloatingBarContentInset = 128.dp
internal val MealFloatingTabWidth = 92.dp
internal val MealFloatingBarInnerPad = 12.dp
internal val MealTabIconSize = 26.dp

internal fun mealFloatingBarWidth(tabCount: Int): Dp =
    MealFloatingTabWidth * tabCount + MealFloatingBarInnerPad

@Composable
fun MealScaffold(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    showNavigation: Boolean,
    snackbarHostState: SnackbarHostState? = null,
    topBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val barInset = if (showNavigation) MealFloatingBarContentInset else 0.dp
    CompositionLocalProvider(LocalMealBottomBarInset provides barInset) {
        Box(Modifier.fillMaxSize()) {
            GlassBackdrop {
                Scaffold(
                    topBar = topBar,
                    floatingActionButton = {
                        Box(Modifier.padding(bottom = barInset)) {
                            floatingActionButton()
                        }
                    },
                    snackbarHost = {
                        if (snackbarHostState != null) {
                            SnackbarHost(
                                snackbarHostState,
                                modifier = Modifier.padding(bottom = barInset),
                            )
                        }
                    },
                    containerColor = Color.Transparent,
                    content = content,
                )
            }
        }
    }
}

@Composable
internal fun MealBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    backdrop: com.kyant.backdrop.Backdrop,
    liquidGlass: Boolean,
    frostedGlass: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val destinations = TopDestination.entries
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val isLight = MaterialTheme.colorScheme.background.luminance() >= 0.5f
    val highlight = MaterialTheme.colorScheme.primary
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val barWidth = mealFloatingBarWidth(destinations.size).coerceAtMost(maxWidth)
        if (liquidGlass) {
            LiquidBottomTabs(
                selectedTabIndex = { selectedIndex },
                onTabSelected = { index ->
                    destinations.getOrNull(index)?.let { onNavigate(it.route) }
                },
                backdrop = backdrop,
                tabsCount = destinations.size,
                modifier = Modifier.width(barWidth),
                accentColor = highlight,
                containerColor = if (isLight) {
                    Color(0xFFFAFAFA).copy(0.4f)
                } else {
                    Color(0xFF121212).copy(0.4f)
                },
                isLightTheme = isLight,
            ) {
                destinations.forEachIndexed { index, destination ->
                    val selected = index == selectedIndex
                    val label = stringResource(destination.labelRes)
                    LiquidBottomTab(onClick = { onNavigate(destination.route) }) {
                        MealTabContent(
                            icon = destination.icon,
                            label = label,
                            selected = selected,
                            tabIndex = index,
                            isLight = isLight,
                        )
                    }
                }
            }
        } else if (frostedGlass) {
            FrostedGlassBottomBar(
                destinations = destinations,
                selectedIndex = selectedIndex,
                onNavigate = onNavigate,
                backdrop = backdrop,
                isLight = isLight,
                modifier = Modifier.width(barWidth),
            )
        } else {
            FallbackGlassBottomBar(
                destinations = destinations,
                selectedIndex = selectedIndex,
                onNavigate = onNavigate,
                isLight = isLight,
                modifier = Modifier.width(barWidth),
            )
        }
    }
}

@Composable
private fun MealTabContent(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tabIndex: Int,
    isLight: Boolean,
    indicatorValue: Float = LocalLiquidIndicatorValue.current,
    selectedColor: Color = MaterialTheme.colorScheme.primary,
) {
    val unselected = if (isLight) {
        Color(0xFF1C1C1E).copy(alpha = 0.40f)
    } else {
        Color.White.copy(alpha = 0.46f)
    }
    val emphasis = if (indicatorValue.isNaN()) {
        if (selected) 1f else 0f
    } else {
        (1f - abs(indicatorValue - tabIndex)).coerceIn(0f, 1f)
    }
    val tint = if (emphasis >= 0.92f) selectedColor else lerp(unselected, selectedColor, emphasis)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.semantics { this.selected = selected },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(MealTabIconSize),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = MaterialTheme.typography.labelLarge.fontSize,
                fontWeight = if (emphasis > 0.5f) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = tint,
        )
    }
}

@Composable
private fun FrostedGlassBottomBar(
    destinations: List<TopDestination>,
    selectedIndex: Int,
    onNavigate: (String) -> Unit,
    backdrop: com.kyant.backdrop.Backdrop,
    isLight: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isLight) {
        Color.White.copy(alpha = 0.5f)
    } else {
        Color(0xFF121212).copy(alpha = 0.5f)
    }
    Box(
        modifier = modifier
            .height(MealFloatingBarHeight)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = { blur(4f.dp.toPx()) },
                highlight = { null },
                shadow = { null },
                onDrawSurface = { drawRect(containerColor) },
            ),
    ) {
        FallbackGlassBottomBar(
            destinations = destinations,
            selectedIndex = selectedIndex,
            onNavigate = onNavigate,
            isLight = isLight,
            translucent = true,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun FallbackGlassBottomBar(
    destinations: List<TopDestination>,
    selectedIndex: Int,
    onNavigate: (String) -> Unit,
    isLight: Boolean,
    modifier: Modifier = Modifier,
    translucent: Boolean = false,
) {
    val palette = LocalMealPalette.current
    Surface(
        modifier = modifier.height(MealFloatingBarHeight),
        shape = Capsule(),
        color = if (translucent) {
            Color.Transparent
        } else if (isLight) {
            Color.White.copy(alpha = 0.72f)
        } else {
            Color(0xCC1C1C1E)
        },
        border = if (translucent) null else BorderStroke(1.dp, palette.glassStroke),
        shadowElevation = if (translucent) 0.dp else 10.dp,
        tonalElevation = 0.dp,
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(6.dp),
        ) {
            val tabWidth = maxWidth / destinations.size
            val indicatorX by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 280f),
                label = "fallbackTabIndicator",
            )
            val indicatorValue = if (tabWidth.value == 0f) {
                selectedIndex.toFloat()
            } else {
                indicatorX / tabWidth
            }
            val staticSelected = if (isLight) Color(0xFF003E99) else Color(0xFF9BE4FF)
            Box(
                Modifier
                    .offset(x = indicatorX)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                if (isLight) Color(0xFF0A84FF).copy(alpha = 0.42f) else Color(0xFF7AD7FF).copy(alpha = 0.48f),
                                if (isLight) Color(0xFF0057D9).copy(alpha = 0.34f) else Color(0xFF64D2FF).copy(alpha = 0.36f),
                            ),
                        ),
                    ),
            )
            Row(Modifier.fillMaxSize()) {
                destinations.forEachIndexed { index, destination ->
                    val selected = index == selectedIndex
                    val label = stringResource(destination.labelRes)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(role = Role.Tab) { onNavigate(destination.route) }
                            .semantics { this.selected = selected },
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MealTabContent(
                            icon = destination.icon,
                            label = label,
                            selected = selected,
                            tabIndex = index,
                            isLight = isLight,
                            indicatorValue = indicatorValue,
                            selectedColor = staticSelected,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun mealListBottomPadding(base: Dp = 24.dp): Dp = base + LocalMealBottomBarInset.current
