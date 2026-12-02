package com.jiating.caidan.ui.week

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.FreeBreakfast
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jiating.caidan.R
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.DishTaxonomy
import com.jiating.caidan.domain.MealEntry
import com.jiating.caidan.domain.MealType
import com.jiating.caidan.domain.WeekCalendar
import com.jiating.caidan.domain.conflictsFor
import com.jiating.caidan.domain.display
import com.jiating.caidan.domain.filterDishes
import com.jiating.caidan.domain.summarizeConflicts
import com.jiating.caidan.ui.TopLevelScaffold
import com.jiating.caidan.ui.common.GlassCard
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.common.RecipeHeroImage
import com.jiating.caidan.ui.common.text
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.theme.LocalMealPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekScreen(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onOpenDish: (Long) -> Unit,
) {
    val viewModel = mealViewModel { WeekViewModel(it.repository, it.weekSelection) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var picker by remember { mutableStateOf<MealType?>(null) }
    var confirmCopy by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<PendingAdd?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is WeekEvent.Message -> snackbar.showSnackbar(event.message.text(context))
                WeekEvent.OpenShopping -> Unit
            }
        }
    }

    TopLevelScaffold(
        currentRoute = currentRoute,
        onNavigate = onNavigate,
        snackbarHostState = snackbar,
    ) { padding ->
        val state = ui
        if (state == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            PageFrame(
                Modifier.padding(padding),
                fillWidth = rememberMenuLayout().mealCardColumns > 1,
            ) {
                HomeBody(
                    state = state,
                    onShift = viewModel::shiftWeek,
                    onSelect = viewModel::selectDate,
                    onToday = viewModel::backToToday,
                    onCopy = {
                        if (state.entries.isEmpty()) viewModel.copyLastWeek() else confirmCopy = true
                    },
                    onClear = {
                        if (state.entries.isEmpty()) viewModel.clearWeek() else confirmClear = true
                    },
                    onAdd = { picker = it },
                    onOpenDish = onOpenDish,
                    onRemove = viewModel::removeEntry,
                )
            }
        }
    }

    val state = ui
    if (picker != null && state != null) {
        DishPickerSheet(
            meal = picker!!,
            dishes = state.dishes,
            members = state.members,
            already = state.entries.filter {
                it.dayOfWeek == state.selectedDate.dayOfWeek.value && it.mealType == picker
            },
            onDismiss = { picker = null },
            onToggle = { dish ->
                val existing = state.entries.find {
                    it.dayOfWeek == state.selectedDate.dayOfWeek.value &&
                        it.mealType == picker &&
                        it.dishId == dish.id
                }
                if (existing != null) {
                    viewModel.removeEntry(existing.id)
                } else {
                    val conflicts = conflictsFor(dish, state.members)
                    if (conflicts.isEmpty()) {
                        viewModel.addDish(state.selectedDate, picker!!, dish.id)
                    } else {
                        pending = PendingAdd(state.selectedDate, picker!!, dish, summarizeConflicts(conflicts))
                    }
                }
            },
        )
    }
    pending?.let { request ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.add_conflict_title)) },
            text = { Text(request.summary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addDish(request.date, request.meal, request.dish.id)
                    pending = null
                }) { Text(stringResource(R.string.add_conflict_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(R.string.add_conflict_dismiss)) }
            },
        )
    }
    if (confirmCopy) {
        AlertDialog(
            onDismissRequest = { confirmCopy = false },
            title = { Text(stringResource(R.string.copy_title)) },
            text = { Text(stringResource(R.string.copy_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmCopy = false
                    viewModel.copyLastWeek()
                }) { Text(stringResource(R.string.copy_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCopy = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_title)) },
            text = { Text(stringResource(R.string.clear_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearWeek()
                }) { Text(stringResource(R.string.clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

private data class PendingAdd(
    val date: java.time.LocalDate,
    val meal: MealType,
    val dish: Dish,
    val summary: String,
)

@Composable
private fun HomeBody(
    state: WeekUi,
    onShift: (Long) -> Unit,
    onSelect: (java.time.LocalDate) -> Unit,
    onToday: () -> Unit,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    onAdd: (MealType) -> Unit,
    onOpenDish: (Long) -> Unit,
    onRemove: (Long) -> Unit,
) {
    val layout = rememberMenuLayout()
    val dishesById = state.dishes.associateBy { it.id }
    val dayEntries = state.entries.filter { it.dayOfWeek == state.selectedDate.dayOfWeek.value }
    val pad = layout.pagePadding
    val columns = layout.mealCardColumns
    val meals = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER, MealType.SNACK)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = pad, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GlassCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        state.familyName,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        WeekCalendar.formatRange(state.weekStart),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.week_arranged, state.entries.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onShift(-1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.cd_prev_week))
                        }
                        IconButton(onClick = { onShift(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.cd_next_week))
                        }
                        TextButton(onClick = onCopy) { Text(stringResource(R.string.week_copy)) }
                        TextButton(onClick = onClear) { Text(stringResource(R.string.week_clear)) }
                        if (state.selectedDate != state.today || WeekCalendar.mondayOf(state.today) != state.weekStart) {
                            TextButton(onClick = onToday) { Text(stringResource(R.string.week_back_today)) }
                        }
                    }
                }
            }
        }
        item {
            DayStrip(
                weekStart = state.weekStart,
                selected = state.selectedDate,
                today = state.today,
                planned = state.entries.map { it.dayOfWeek }.toSet(),
                conflictDays = state.conflicts.map { it.dayOfWeek }.toSet(),
                onSelect = onSelect,
                spread = layout.spreadDays,
            )
        }
        item { ConflictBanner(state) }
        item {
            Text(
                buildString {
                    append(WeekCalendar.weekdayFull(state.selectedDate))
                    append(" · ")
                    append(WeekCalendar.formatMonthDay(state.selectedDate))
                    if (state.selectedDate == state.today) append(" · 今天")
                },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (columns == 1) {
            meals.forEach { meal ->
                item(key = meal.name) {
                    MealHeroCards(
                        meal = meal,
                        entries = dayEntries.filter { it.mealType == meal },
                        dishesById = dishesById,
                        onAdd = { onAdd(meal) },
                        onOpenDish = onOpenDish,
                        onRemove = onRemove,
                    )
                }
            }
        } else {
            meals.chunked(columns).forEachIndexed { index, row ->
                item(key = "row-$index") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { meal ->
                            Box(Modifier.weight(1f)) {
                                MealHeroCards(
                                    meal = meal,
                                    entries = dayEntries.filter { it.mealType == meal },
                                    dishesById = dishesById,
                                    onAdd = { onAdd(meal) },
                                    onOpenDish = onOpenDish,
                                    onRemove = onRemove,
                                )
                            }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MealHeroCards(
    meal: MealType,
    entries: List<MealEntry>,
    dishesById: Map<Long, Dish>,
    onAdd: () -> Unit,
    onOpenDish: (Long) -> Unit,
    onRemove: (Long) -> Unit,
) {
    val dishes = entries.mapNotNull { entry -> dishesById[entry.dishId]?.let { entry to it } }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(mealIcon(meal), null, tint = mealAccent(meal), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(meal.label, style = MaterialTheme.typography.titleMedium, color = mealAccent(meal))
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onAdd) { Text(stringResource(R.string.week_add)) }
        }
        if (dishes.isEmpty()) {
            GlassCard {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.week_empty_card), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.week_empty_meal_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            dishes.forEach { (entry, dish) ->
                GlassCard {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(MaterialTheme.shapes.large)
                            .clickable(role = Role.Button) { onOpenDish(dish.id) },
                    ) {
                        RecipeHeroImage(
                            dishName = dish.name,
                            category = dish.category,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Column(
                            Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Text(
                                dish.category,
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                dish.name,
                                color = Color.White,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                stringResource(R.string.dish_minutes_value, dish.timeMinutes),
                                color = Color.White.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        IconButton(
                            onClick = { onRemove(entry.id) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(Color.Black.copy(alpha = 0.28f), CircleShape),
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_remove_from_meal, meal.label, dish.name),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayStrip(
    weekStart: java.time.LocalDate,
    selected: java.time.LocalDate,
    today: java.time.LocalDate,
    planned: Set<Int>,
    conflictDays: Set<Int>,
    onSelect: (java.time.LocalDate) -> Unit,
    spread: Boolean,
) {
    GlassCard {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (spread) Modifier else Modifier.horizontalScroll(rememberScrollState()))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WeekCalendar.daysOf(weekStart).forEach { date ->
                val isSelected = date == selected
                val isToday = date == today
                val hasPlan = date.dayOfWeek.value in planned
                val hasConflict = date.dayOfWeek.value in conflictDays
                val background = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primaryContainer
                    else -> Color.Transparent
                }
                val content = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                Column(
                    modifier = Modifier
                        .then(if (spread) Modifier.weight(1f) else Modifier)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(background)
                        .clickable(role = Role.Button) { onSelect(date) }
                        .semantics {
                            this.selected = isSelected
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(WeekCalendar.weekdayShort(date), color = content, style = MaterialTheme.typography.labelMedium)
                    Text(date.dayOfMonth.toString(), color = content, style = MaterialTheme.typography.titleMedium)
                    Box(
                        Modifier
                            .padding(top = 4.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    hasConflict && !isSelected -> LocalMealPalette.current.warning
                                    hasPlan && !isSelected -> MaterialTheme.colorScheme.primary
                                    hasPlan && isSelected -> MaterialTheme.colorScheme.onPrimary
                                    else -> Color.Transparent
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConflictBanner(state: WeekUi) {
    val palette = LocalMealPalette.current
    if (state.conflicts.isEmpty()) {
        GlassCard {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, null, tint = palette.snack)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.week_no_conflict), style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }
    var expanded by remember { mutableStateOf(false) }
    val count = state.conflicts.sumOf { it.details.size }
    val visible = if (expanded) state.conflicts else state.conflicts.take(3)
    GlassCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, stringResource(R.string.cd_conflict), tint = palette.warning)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.week_conflict_count, count), style = MaterialTheme.typography.titleSmall)
            }
            visible.forEach { conflict ->
                Text(
                    "${WeekCalendar.weekdayShort(state.weekStart.plusDays((conflict.dayOfWeek - 1).toLong()))} · ${conflict.meal.label} · ${conflict.dishName}：${summarizeConflicts(conflict.details)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.conflicts.size > 3) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(stringResource(if (expanded) R.string.week_collapse else R.string.week_expand))
                }
            }
        }
    }
}

@Composable
private fun mealAccent(meal: MealType) = when (meal) {
    MealType.BREAKFAST -> LocalMealPalette.current.breakfast
    MealType.LUNCH -> LocalMealPalette.current.lunch
    MealType.DINNER -> LocalMealPalette.current.dinner
    MealType.SNACK -> LocalMealPalette.current.snack
}

private fun mealIcon(meal: MealType): ImageVector = when (meal) {
    MealType.BREAKFAST -> Icons.Filled.FreeBreakfast
    MealType.LUNCH -> Icons.Filled.WbSunny
    MealType.DINNER -> Icons.Filled.Nightlight
    MealType.SNACK -> Icons.Filled.Cookie
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DishPickerSheet(
    meal: MealType,
    dishes: List<Dish>,
    members: List<com.jiating.caidan.domain.Member>,
    already: List<MealEntry>,
    onDismiss: () -> Unit,
    onToggle: (Dish) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    val filtered = filterDishes(dishes, query, category)
    val selectedIds = already.map { it.dishId }.toSet()
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.picker_title, meal.label), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, stringResource(R.string.cd_search)) },
                placeholder = { Text(stringResource(R.string.picker_search)) },
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = category == null, onClick = { category = null }, label = { Text(stringResource(R.string.picker_all)) })
                DishTaxonomy.categories.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = if (category == item) null else item },
                        label = { Text(item) },
                    )
                }
            }
            filtered.take(40).forEach { dish ->
                val selected = dish.id in selectedIds
                val conflict = conflictsFor(dish, members)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(dish) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(dish.name, style = MaterialTheme.typography.titleMedium)
                            if (conflict.isNotEmpty()) {
                                Text(summarizeConflicts(conflict), color = LocalMealPalette.current.warning, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (selected) Text(stringResource(R.string.picker_added), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (filtered.isEmpty()) {
                Text(stringResource(R.string.picker_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
