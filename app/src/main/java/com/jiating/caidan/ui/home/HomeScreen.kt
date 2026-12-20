package com.jiating.caidan.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jiating.caidan.R
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.navigation.TopDestination

private val TileGap = 8.dp
private val TileShape = RoundedCornerShape(18.dp)
private val StatsBlue = Color(0xFF1B4F8A)
private val PendingAmber = Color(0xFFD8891C)
private val RecommendBeige = Color(0xFFD9CBB4)

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    onOpenWeekPlan: () -> Unit,
    onOpenDish: (Long) -> Unit,
) {
    val viewModel = mealViewModel { HomeViewModel(it.repository) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (!ui.ready) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
        } else {
            BoxWithConstraints(Modifier.fillMaxSize().padding(TileGap)) {
                val landscapeTiles = maxWidth > maxHeight && maxWidth >= 840.dp
                if (landscapeTiles) {
                    LandscapeHomeTiles(
                        ui = ui,
                        onOpenWeekPlan = onOpenWeekPlan,
                        onOpenDish = onOpenDish,
                        onNavigate = onNavigate,
                    )
                } else {
                    StackedHomeTiles(
                        ui = ui,
                        onOpenWeekPlan = onOpenWeekPlan,
                        onOpenDish = onOpenDish,
                        onNavigate = onNavigate,
                    )
                }
            }
        }
    }
}

@Composable
private fun LandscapeHomeTiles(
    ui: HomeUiState,
    onOpenWeekPlan: () -> Unit,
    onOpenDish: (Long) -> Unit,
    onNavigate: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        TodayTile(
            ui = ui,
            onClick = onOpenWeekPlan,
            onOpenDish = onOpenDish,
            modifier = Modifier.weight(1.15f).fillMaxHeight(),
        )
        Column(
            Modifier.weight(1.7f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(TileGap),
        ) {
            Row(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TileGap),
            ) {
                PendingTile(
                    ui = ui,
                    onClick = {
                        if (ui.expiringCount > 0) onNavigate(TopDestination.FRIDGE.route) else onOpenWeekPlan()
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                RecommendTile(
                    ui = ui,
                    onOpenLibrary = { onNavigate(TopDestination.DISHES.route) },
                    onOpenFridge = { onNavigate(TopDestination.FRIDGE.route) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            Row(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TileGap),
            ) {
                FridgeTile(
                    ui = ui,
                    onClick = { onNavigate(TopDestination.FRIDGE.route) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                FamilyTile(
                    ui = ui,
                    onClick = { onNavigate(TopDestination.FAMILY.route) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
        StatsTile(
            ui = ui,
            onClick = onOpenWeekPlan,
            modifier = Modifier.weight(0.9f).fillMaxHeight(),
        )
    }
}

@Composable
private fun StackedHomeTiles(
    ui: HomeUiState,
    onOpenWeekPlan: () -> Unit,
    onOpenDish: (Long) -> Unit,
    onNavigate: (String) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        TodayTile(ui, onOpenWeekPlan, onOpenDish, Modifier.fillMaxWidth().height(280.dp))
        PendingTile(
            ui = ui,
            onClick = {
                if (ui.expiringCount > 0) onNavigate(TopDestination.FRIDGE.route) else onOpenWeekPlan()
            },
            modifier = Modifier.fillMaxWidth().height(200.dp),
        )
        RecommendTile(
            ui = ui,
            onOpenLibrary = { onNavigate(TopDestination.DISHES.route) },
            onOpenFridge = { onNavigate(TopDestination.FRIDGE.route) },
            modifier = Modifier.fillMaxWidth().height(220.dp),
        )
        StatsTile(ui, onOpenWeekPlan, Modifier.fillMaxWidth().height(320.dp))
        FridgeTile(
            ui = ui,
            onClick = { onNavigate(TopDestination.FRIDGE.route) },
            modifier = Modifier.fillMaxWidth().height(200.dp),
        )
        FamilyTile(
            ui = ui,
            onClick = { onNavigate(TopDestination.FAMILY.route) },
            modifier = Modifier.fillMaxWidth().height(200.dp),
        )
    }
}

@Composable
private fun TodayTile(
    ui: HomeUiState,
    onClick: () -> Unit,
    onOpenDish: (Long) -> Unit,
    modifier: Modifier,
) {
    PhotoTile(
        imageRes = R.drawable.home_card_today_meal,
        onClick = onClick,
        modifier = modifier,
        overlay = Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.78f)),
        ),
    ) {
        Text(
            stringResource(R.string.home_tile_today),
            color = Color.White.copy(alpha = 0.92f),
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = ui.nextMeal?.let { stringResource(R.string.home_tile_next_meal, it.label) }
                ?: stringResource(R.string.home_tile_next_done),
            color = Color(0xFFD6F5A3),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(12.dp))
        ui.todayMeals.forEach { meal ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("· ${meal.meal.label}", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                if (meal.dishNames.isEmpty()) {
                    Text(
                        stringResource(R.string.home_tile_meal_empty),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                } else {
                    meal.dishNames.forEachIndexed { index, name ->
                        Text(
                            name,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.clickable {
                                meal.dishIds.getOrNull(index)?.let(onOpenDish)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingTile(ui: HomeUiState, onClick: () -> Unit, modifier: Modifier) {
    PhotoTile(
        imageRes = R.drawable.home_tile_pending,
        onClick = onClick,
        modifier = modifier,
        headerColor = PendingAmber,
        header = stringResource(R.string.home_tile_pending),
        overlay = Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
        ),
    ) {
        Spacer(Modifier.weight(1f))
        if (ui.pendingLines.isEmpty()) {
            Text(
                stringResource(R.string.home_tile_pending_none),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
        } else {
            if (ui.expiringCount > 0) {
                Text(
                    stringResource(R.string.home_tile_expiring_count, ui.expiringCount),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
            ui.pendingLines.drop(if (ui.expiringCount > 0) 1 else 0).take(3).forEach { line ->
                Text(line, color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun RecommendTile(
    ui: HomeUiState,
    onOpenLibrary: () -> Unit,
    onOpenFridge: () -> Unit,
    modifier: Modifier,
) {
    val recommend = ui.recommend
    PhotoTile(
        imageRes = R.drawable.home_tile_ingredients,
        onClick = {
            if (ui.fridgeEmpty && recommend == null) onOpenFridge() else onOpenLibrary()
        },
        modifier = modifier,
        headerColor = RecommendBeige,
        header = stringResource(R.string.home_tile_recommend),
        headerContentColor = Color(0xFF3B2F22),
        overlay = Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)),
        ),
    ) {
        Spacer(Modifier.weight(1f))
        Text(
            text = recommend?.dishName ?: stringResource(R.string.home_tile_recommend),
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = when {
                recommend != null -> recommend.reason
                ui.fridgeEmpty -> stringResource(R.string.home_tile_recommend_no_fridge)
                else -> stringResource(R.string.home_tile_recommend_empty)
            },
            color = Color.White.copy(alpha = 0.92f),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun FridgeTile(ui: HomeUiState, onClick: () -> Unit, modifier: Modifier) {
    PhotoTile(
        imageRes = R.drawable.home_tile_fridge,
        onClick = onClick,
        modifier = modifier,
        overlay = Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.75f)),
        ),
    ) {
        Text(
            stringResource(R.string.home_fridge_eyebrow),
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(R.string.home_tile_fridge_count, ui.fridgeCount),
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = if (ui.expiringCount > 0) {
                stringResource(R.string.home_tile_expiring_count, ui.expiringCount) + "。" +
                    stringResource(R.string.home_tile_fridge_hint)
            } else {
                stringResource(R.string.home_tile_fridge_hint)
            },
            color = Color.White.copy(alpha = 0.92f),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun FamilyTile(ui: HomeUiState, onClick: () -> Unit, modifier: Modifier) {
    PhotoTile(
        imageRes = R.drawable.home_card_family,
        onClick = onClick,
        modifier = modifier,
        overlay = Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.75f)),
        ),
    ) {
        Text(
            stringResource(R.string.home_family_eyebrow),
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = if (ui.memberCount == 0) {
                stringResource(R.string.home_tile_family_empty)
            } else {
                stringResource(R.string.home_family_title, ui.memberCount)
            },
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = ui.memberNames.joinToString("、").ifBlank {
                stringResource(R.string.home_tile_family_hint)
            },
            color = Color.White.copy(alpha = 0.92f),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = if (ui.familyAlerts.isEmpty()) {
                stringResource(R.string.home_family_ok)
            } else {
                stringResource(R.string.home_family_alert_count, ui.familyAlerts.size)
            },
            color = Color.White.copy(alpha = 0.88f),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun StatsTile(ui: HomeUiState, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .clip(TileShape)
            .background(StatsBlue)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.home_tile_stats),
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.height(8.dp))
        StatBlock(
            label = stringResource(R.string.home_tile_week_slots),
            value = stringResource(R.string.home_tile_week_slots_value, ui.weekPlannedSlots, ui.weekSlotCapacity),
        )
        LinearProgressIndicator(
            progress = {
                if (ui.weekSlotCapacity == 0) 0f
                else ui.weekPlannedSlots.toFloat() / ui.weekSlotCapacity.toFloat()
            },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
            color = Color(0xFF9AD0FF),
            trackColor = Color.White.copy(alpha = 0.2f),
        )
        StatBlock(
            label = stringResource(R.string.home_tile_fridge_kinds),
            value = ui.fridgeCount.toString(),
        )
        StatBlock(
            label = stringResource(R.string.home_tile_expiring_kinds),
            value = ui.expiringCount.toString(),
        )
        LinearProgressIndicator(
            progress = {
                if (ui.fridgeCount == 0) 0f
                else (ui.expiringCount.toFloat() / ui.fridgeCount.toFloat()).coerceIn(0f, 1f)
            },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
            color = Color(0xFFFFC46B),
            trackColor = Color.White.copy(alpha = 0.2f),
        )
        StatBlock(
            label = stringResource(R.string.home_tile_dish_total),
            value = ui.dishCount.toString(),
        )
        Spacer(Modifier.weight(1f))
        WeekBarChart(ui.dayMealCounts)
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Text(label, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Text(
            value,
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun WeekBarChart(counts: List<Int>) {
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    val max = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().height(88.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        counts.forEachIndexed { index, count ->
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        Modifier
                            .width(14.dp)
                            .fillMaxHeight(fraction = (count.toFloat() / max.toFloat()).coerceIn(0.08f, 1f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(Color(0xFF9AD0FF)),
                    )
                }
                Text(labels[index], color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun PhotoTile(
    @DrawableRes imageRes: Int,
    onClick: () -> Unit,
    modifier: Modifier,
    overlay: Brush,
    header: String? = null,
    headerColor: Color = Color.Transparent,
    headerContentColor: Color = Color.White,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(TileShape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        if (header != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(header, color = headerContentColor, style = MaterialTheme.typography.titleSmall)
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Image(
                painter = painterResource(imageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(overlay))
            Column(
                Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}
