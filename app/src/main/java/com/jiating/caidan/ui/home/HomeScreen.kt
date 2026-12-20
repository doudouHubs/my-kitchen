package com.jiating.caidan.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jiating.caidan.R
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.ui.TopLevelScaffold
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.navigation.LocalMealBottomBarInset
import com.jiating.caidan.ui.navigation.TopDestination
import com.jiating.caidan.ui.theme.LocalMealPalette

/**
 * Apple Store 风格首页：大标题 + 留白 + 圆角大卡片（全部使用实拍图底图）。
 *
 * 图片来源见 res/drawable-nodpi/ATTRIBUTION.txt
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
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = layout.pagePadding,
                            end = layout.pagePadding,
                            top = 12.dp,
                            bottom = 40.dp + LocalMealBottomBarInset.current,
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
                            FridgeOverviewCard(onClick = { onNavigate(TopDestination.FRIDGE.route) })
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
    PhotoCard(
        imageRes = R.drawable.home_card_today_meal,
        onClick = onClick,
        minHeight = 240.dp,
    ) {
        Text(
            stringResource(R.string.home_today_eyebrow),
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelLarge,
        )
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
}

@Composable
private fun KitchenLibraryCard(
    dishCount: Int,
    recentDishes: List<Dish>,
    onOpenLibrary: () -> Unit,
    onOpenDish: (Long) -> Unit,
    onImport: () -> Unit,
) {
    PhotoCard(
        imageRes = R.drawable.home_card_dishes,
        onClick = onOpenLibrary,
        minHeight = 220.dp,
    ) {
        Text(
            stringResource(R.string.home_library_eyebrow),
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            stringResource(R.string.home_library_title, dishCount),
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        )
        Text(
            stringResource(R.string.home_library_subtitle),
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (recentDishes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                recentDishes.take(2).forEach { dish ->
                    Text(
                        "· ${dish.name}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenDish(dish.id) }
                            .padding(vertical = 2.dp),
                    )
                }
            }
        }
        TextButton(onClick = onImport) {
            Text(stringResource(R.string.home_library_import), color = Color.White)
        }
    }
}

@Composable
private fun FridgeOverviewCard(onClick: () -> Unit) {
    // 资源：drawable-nodpi/home_card_fridge.webp（容声双开门实拍，由用户替换亦可）。
    PhotoCard(
        imageRes = R.drawable.home_card_fridge,
        onClick = onClick,
        minHeight = 210.dp,
    ) {
        FridgeCardCopy()
    }
}

@Composable
private fun FridgeCardCopy() {
    Text(
        stringResource(R.string.home_fridge_eyebrow),
        color = Color.White.copy(alpha = 0.9f),
        style = MaterialTheme.typography.labelLarge,
    )
    Text(
        stringResource(R.string.home_fridge_title),
        color = Color.White,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    )
    Text(
        stringResource(R.string.home_fridge_subtitle),
        color = Color.White.copy(alpha = 0.9f),
        style = MaterialTheme.typography.bodyMedium,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FridgeChip(stringResource(R.string.home_fridge_chip_fresh))
        FridgeChip(stringResource(R.string.home_fridge_chip_staple))
        FridgeChip(stringResource(R.string.home_fridge_chip_seasoning))
    }
}

@Composable
private fun FridgeChip(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.18f),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
        )
    }
}

@Composable
private fun FamilyPulseCard(
    memberCount: Int,
    alerts: List<FamilyAlertPreview>,
    onOpenFamily: () -> Unit,
) {
    PhotoCard(
        imageRes = R.drawable.home_card_family,
        onClick = onOpenFamily,
        minHeight = 220.dp,
    ) {
        Text(
            stringResource(R.string.home_family_eyebrow),
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            stringResource(R.string.home_family_title, memberCount),
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        )
        Text(
            text = if (alerts.isEmpty()) {
                stringResource(R.string.home_family_ok)
            } else {
                stringResource(R.string.home_family_alert_count, alerts.size)
            },
            color = Color.White.copy(alpha = 0.92f),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (alerts.isNotEmpty()) {
            alerts.take(2).forEach { alert ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoCard(
    @DrawableRes imageRes: Int,
    onClick: () -> Unit,
    minHeight: Dp,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(28.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 8.dp,
        tonalElevation = 0.dp,
        color = Color.Black,
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = minHeight)) {
            Image(
                painter = painterResource(imageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.15f),
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.78f),
                            ),
                        ),
                    ),
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(18.dp),
            )
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = { content() },
            )
        }
    }
}
