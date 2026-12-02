package com.jiating.caidan.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jiating.caidan.R
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.ui.TopLevelScaffold
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.navigation.TopDestination
import com.jiating.caidan.ui.theme.LocalMealPalette

/**
 * Apple Store 风格首页：大标题 + 留白 + 圆角大卡片。
 * 推荐方案：今日菜单（主视觉）→ 会做的菜 → 冰箱概览 → 家人忌口。
 */
@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    onOpenWeekPlan: () -> Unit,
    onOpenDish: (Long) -> Unit,
) {
    val viewModel = mealViewModel { HomeViewModel(it.repository) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val layout = rememberMenuLayout()
    var showFridgeHint by remember { mutableStateOf(false) }

    TopLevelScaffold(
        currentRoute = TopDestination.WEEK.route,
        onNavigate = onNavigate,
    ) { padding ->
        PageFrame(Modifier.padding(padding), fillWidth = layout.twoPane) {
            if (!ui.ready) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + slideInVertically { it / 12 },
                    exit = fadeOut(),
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = layout.pagePadding,
                            end = layout.pagePadding,
                            top = 12.dp,
                            bottom = 40.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        item {
                            HomeHeader(
                                familyName = ui.familyName,
                                todayLabel = ui.todayLabel,
                            )
                        }
                        item {
                            TodayHeroCard(
                                meals = ui.todayMeals,
                                weekEntryCount = ui.weekEntryCount,
                                onClick = onOpenWeekPlan,
                            )
                        }
                        item {
                            KitchenLibraryCard(
                                dishCount = ui.dishCount,
                                recentDishes = ui.recentDishes,
                                onOpenLibrary = { onNavigate(TopDestination.DISHES.route) },
                                onOpenDish = onOpenDish,
                                onImport = { onNavigate(TopDestination.DISHES.route) },
                            )
                        }
                        item {
                            FridgeOverviewCard(onClick = { showFridgeHint = true })
                        }
                        item {
                            FamilyPulseCard(
                                memberCount = ui.memberCount,
                                alerts = ui.familyAlerts,
                                onOpenFamily = { onNavigate(TopDestination.FAMILY.route) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFridgeHint) {
        AlertDialog(
            onDismissRequest = { showFridgeHint = false },
            title = { Text(stringResource(R.string.home_fridge_dialog_title)) },
            text = { Text(stringResource(R.string.home_fridge_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { showFridgeHint = false }) {
                    Text(stringResource(R.string.home_fridge_dialog_ok))
                }
            },
        )
    }
}

@Composable
private fun HomeHeader(familyName: String, todayLabel: String) {
    Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Text(
            text = stringResource(R.string.home_eyebrow),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.home_title, familyName.ifBlank { stringResource(R.string.app_name) }),
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = todayLabel,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TodayHeroCard(
    meals: List<TodayMealPreview>,
    weekEntryCount: Int,
    onClick: () -> Unit,
) {
    val palette = LocalMealPalette.current
    StoreCard(
        onClick = onClick,
        minHeight = 220.dp,
        containerColor = Color.Transparent,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                            palette.warning.copy(alpha = 0.9f),
                        ),
                    ),
                )
                .padding(24.dp),
        ) {
            Column(
                Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.92f),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        stringResource(R.string.home_today_eyebrow),
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Text(
                    text = if (meals.isEmpty()) {
                        stringResource(R.string.home_today_empty_title)
                    } else {
                        stringResource(R.string.home_today_title)
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (meals.isEmpty()) {
                        stringResource(R.string.home_today_empty_body)
                    } else {
                        meals.joinToString("  ·  ") { preview ->
                            "${preview.meal.label} ${preview.dishNames.joinToString("、")}"
                        }
                    },
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.home_today_week_count, weekEntryCount),
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

@Composable
private fun KitchenLibraryCard(
    dishCount: Int,
    recentDishes: List<Dish>,
    onOpenLibrary: () -> Unit,
    onOpenDish: (Long) -> Unit,
    onImport: () -> Unit,
) {
    StoreCard(onClick = onOpenLibrary) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CardChrome(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                eyebrow = stringResource(R.string.home_library_eyebrow),
                title = stringResource(R.string.home_library_title, dishCount),
                subtitle = stringResource(R.string.home_library_subtitle),
            )
            if (recentDishes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentDishes.forEach { dish ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenDish(dish.id) }
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(dish.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    dish.category,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            TextButton(
                onClick = onImport,
                modifier = Modifier.align(Alignment.Start),
            ) {
                Text(stringResource(R.string.home_library_import))
            }
        }
    }
}

@Composable
private fun FridgeOverviewCard(onClick: () -> Unit) {
    StoreCard(onClick = onClick) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardChrome(
                icon = Icons.Filled.Kitchen,
                eyebrow = stringResource(R.string.home_fridge_eyebrow),
                title = stringResource(R.string.home_fridge_title),
                subtitle = stringResource(R.string.home_fridge_subtitle),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FridgeChip(stringResource(R.string.home_fridge_chip_fresh))
                FridgeChip(stringResource(R.string.home_fridge_chip_staple))
                FridgeChip(stringResource(R.string.home_fridge_chip_seasoning))
            }
        }
    }
}

@Composable
private fun FridgeChip(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun FamilyPulseCard(
    memberCount: Int,
    alerts: List<FamilyAlertPreview>,
    onOpenFamily: () -> Unit,
) {
    StoreCard(onClick = onOpenFamily) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardChrome(
                icon = Icons.Filled.Groups,
                eyebrow = stringResource(R.string.home_family_eyebrow),
                title = stringResource(R.string.home_family_title, memberCount),
                subtitle = if (alerts.isEmpty()) {
                    stringResource(R.string.home_family_ok)
                } else {
                    stringResource(R.string.home_family_alert_count, alerts.size)
                },
            )
            if (alerts.isNotEmpty()) {
                alerts.forEach { alert ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(LocalMealPalette.current.warning.copy(alpha = 0.14f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = LocalMealPalette.current.warning,
                        )
                        Text(
                            stringResource(
                                R.string.home_family_alert_line,
                                alert.memberName,
                                alert.dishName,
                                alert.reason,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardChrome(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    subtitle: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(eyebrow, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StoreCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: androidx.compose.ui.unit.Dp = 0.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier)
            .clip(RoundedCornerShape(28.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        shadowElevation = 6.dp,
        tonalElevation = 0.dp,
    ) {
        content()
    }
}
