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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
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
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.common.Stepper
import com.jiating.caidan.ui.common.WarmCard
import com.jiating.caidan.ui.common.text
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.theme.LocalMealPalette
import com.jiating.caidan.ui.theme.categoryColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekScreen(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onOpenDish: (Long) -> Unit,
    onOpenShopping: () -> Unit,
) {
    val viewModel = mealViewModel { WeekViewModel(it.repository, it.weekSelection) }
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val generating by viewModel.generating.collectAsStateWithLifecycle()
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
                WeekEvent.OpenShopping -> onOpenShopping()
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
                CircularProgressIndicator(Modifier.semantics { contentDescription = "" })
            }
        } else {
            PageFrame(Modifier.padding(padding)) {
                WeekBody(
                    state = state,
                    generating = generating,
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
                    onServings = viewModel::setServings,
                    onGenerate = viewModel::generateShopping,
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
private fun WeekBody(
    state: WeekUi,
    generating: Boolean,
    onShift: (Long) -> Unit,
    onSelect: (java.time.LocalDate) -> Unit,
    onToday: () -> Unit,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    onAdd: (MealType) -> Unit,
    onOpenDish: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onServings: (Long, Int) -> Unit,
    onGenerate: () -> Unit,
) {
    val layout = rememberMenuLayout()
    val dishesById = state.dishes.associateBy { it.id }
    val dayEntries = state.entries.filter { it.dayOfWeek == state.selectedDate.dayOfWeek.value }
    val minutes = dayEntries.sumOf { dishesById[it.dishId]?.timeMinutes ?: 0 }
    if (layout.twoPane) {
        WeekSplit(
            state = state,
            dishesById = dishesById,
            dayEntries = dayEntries,
            minutes = minutes,
            generating = generating,
            onShift = onShift,
            onSelect = onSelect,
            onToday = onToday,
            onCopy = onCopy,
            onClear = onClear,
            onAdd = onAdd,
            onOpenDish = onOpenDish,
            onRemove = onRemove,
            onServings = onServings,
            onGenerate = onGenerate,
        )
        return
    }
    val pad = layout.pagePadding
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = pad, vertical = 12.dp)) {
            Text(
                text = state.familyName,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = WeekCalendar.formatRange(state.weekStart),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.week_arranged, state.entries.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onShift(-1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.cd_prev_week))
                }
                IconButton(onClick = { onShift(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.cd_next_week))
                }
                TextButton(onClick = onCopy) { Text(stringResource(R.string.week_copy)) }
                TextButton(onClick = onClear) { Text(stringResource(R.string.week_clear)) }
                if (state.selectedDate != state.today || WeekCalendar.mondayOf(state.today) != state.weekStart) {
                    TextButton(onClick = onToday) { Text(stringResource(R.string.week_back_today)) }
                }
            }
        }
        DayStrip(
            weekStart = state.weekStart,
            selected = state.selectedDate,
            today = state.today,
            planned = state.entries.map { it.dayOfWeek }.toSet(),
            conflictDays = state.conflicts.map { it.dayOfWeek }.toSet(),
            onSelect = onSelect,
            spread = layout.spreadDays,
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = pad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { ConflictBanner(state) }
            item {
                val title = buildString {
                    append(WeekCalendar.weekdayFull(state.selectedDate))
                    append(" · ")
                    append(WeekCalendar.formatMonthDay(state.selectedDate))
                    if (state.selectedDate == state.today) {
                        append(" · ")
                        append("今天")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() }.weight(1f))
                    if (minutes > 0) {
                        Text(
                            stringResource(R.string.week_minutes, minutes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (dayEntries.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.week_empty_day),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val mainMeals = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)
            for (meal in mainMeals) {
                item(key = meal.name) {
                    MealSection(
                        meal = meal,
                        entries = dayEntries.filter { it.mealType == meal },
                        dishesById = dishesById,
                        members = state.members,
                        onAdd = { onAdd(meal) },
                        onOpenDish = onOpenDish,
                        onRemove = onRemove,
                        onServings = onServings,
                    )
                }
            }
            item {
                val snacks = dayEntries.filter { it.mealType == MealType.SNACK }
                if (snacks.isEmpty()) {
                    TextButton(onClick = { onAdd(MealType.SNACK) }) {
                        Text(stringResource(R.string.week_add_snack))
                    }
                } else {
                    MealSection(
                        meal = MealType.SNACK,
                        entries = snacks,
                        dishesById = dishesById,
                        members = state.members,
                        onAdd = { onAdd(MealType.SNACK) },
                        onOpenDish = onOpenDish,
                        onRemove = onRemove,
                        onServings = onServings,
                    )
                }
            }
        }
        Button(
            onClick = onGenerate,
            enabled = !generating,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = pad, vertical = 12.dp),
        ) {
            if (generating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(stringResource(R.string.week_generate))
        }
    }
}

@Composable
private fun WeekSplit(
    state: WeekUi,
    dishesById: Map<Long, com.jiating.caidan.domain.Dish>,
    dayEntries: List<com.jiating.caidan.domain.MealEntry>,
    minutes: Int,
    generating: Boolean,
    onShift: (Long) -> Unit,
    onSelect: (java.time.LocalDate) -> Unit,
    onToday: () -> Unit,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    onAdd: (MealType) -> Unit,
    onOpenDish: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onServings: (Long, Int) -> Unit,
    onGenerate: () -> Unit,
) {
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(0.36f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = state.familyName,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = WeekCalendar.formatRange(state.weekStart),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.week_arranged, state.entries.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onShift(-1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.cd_prev_week))
                }
                IconButton(onClick = { onShift(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.cd_next_week))
                }
                TextButton(onClick = onCopy) { Text(stringResource(R.string.week_copy)) }
                TextButton(onClick = onClear) { Text(stringResource(R.string.week_clear)) }
            }
            if (state.selectedDate != state.today || WeekCalendar.mondayOf(state.today) != state.weekStart) {
                TextButton(onClick = onToday) { Text(stringResource(R.string.week_back_today)) }
            }
            WeekCalendar.daysOf(state.weekStart).forEach { date ->
                val planned = state.entries.any { it.dayOfWeek == date.dayOfWeek.value }
                val conflict = state.conflicts.any { it.dayOfWeek == date.dayOfWeek.value }
                val isSelected = date == state.selectedDate
                val label = buildString {
                    append(WeekCalendar.weekdayFull(date))
                    append(" ")
                    append(WeekCalendar.formatMonthDay(date))
                    if (date == state.today) append(" · 今天")
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                        )
                        .clickable(role = Role.Button) { onSelect(date) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    if (conflict) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = stringResource(R.string.cd_conflict),
                            tint = LocalMealPalette.current.warning,
                            modifier = Modifier.size(18.dp),
                        )
                    } else if (planned) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
        androidx.compose.material3.VerticalDivider()
        Column(Modifier.weight(0.64f).fillMaxHeight()) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item { ConflictBanner(state) }
                item {
                    val title = buildString {
                        append(WeekCalendar.weekdayFull(state.selectedDate))
                        append(" · ")
                        append(WeekCalendar.formatMonthDay(state.selectedDate))
                        if (state.selectedDate == state.today) append(" · 今天")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).semantics { heading() })
                        if (minutes > 0) {
                            Text(
                                stringResource(R.string.week_minutes, minutes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (dayEntries.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.week_empty_day),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val mainMeals = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)
                for (meal in mainMeals) {
                    item(key = meal.name) {
                        MealSection(
                            meal = meal,
                            entries = dayEntries.filter { it.mealType == meal },
                            dishesById = dishesById,
                            members = state.members,
                            onAdd = { onAdd(meal) },
                            onOpenDish = onOpenDish,
                            onRemove = onRemove,
                            onServings = onServings,
                        )
                    }
                }
                item {
                    val snacks = dayEntries.filter { it.mealType == MealType.SNACK }
                    if (snacks.isEmpty()) {
                        TextButton(onClick = { onAdd(MealType.SNACK) }) { Text(stringResource(R.string.week_add_snack)) }
                    } else {
                        MealSection(
                            meal = MealType.SNACK,
                            entries = snacks,
                            dishesById = dishesById,
                            members = state.members,
                            onAdd = { onAdd(MealType.SNACK) },
                            onOpenDish = onOpenDish,
                            onRemove = onRemove,
                            onServings = onServings,
                        )
                    }
                }
            }
            Button(
                onClick = onGenerate,
                enabled = !generating,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                if (generating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.week_generate))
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
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (spread) Modifier else Modifier.horizontalScroll(rememberScrollState()))
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        WeekCalendar.daysOf(weekStart).forEach { date ->
            val isSelected = date == selected
            val isToday = date == today
            val hasPlan = date.dayOfWeek.value in planned
            val hasConflict = date.dayOfWeek.value in conflictDays
            val description = buildString {
                append(
                    if (isToday) {
                        stringResource(R.string.cd_day_today, WeekCalendar.weekdayFull(date), WeekCalendar.formatMonthDay(date))
                    } else {
                        stringResource(R.string.cd_day, WeekCalendar.weekdayFull(date), WeekCalendar.formatMonthDay(date))
                    },
                )
                if (isSelected) append(stringResource(R.string.cd_day_selected))
                if (hasConflict) append(stringResource(R.string.cd_day_conflict))
            }
            val background = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isToday -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            val content = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            Column(
                modifier = Modifier
                    .then(if (spread) Modifier.weight(1f) else Modifier)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(background)
                    .clickable(role = Role.Button) { onSelect(date) }
                    .semantics {
                        contentDescription = description
                        this.selected = isSelected
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    WeekCalendar.weekdayShort(date),
                    color = content,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                Text(
                    date.dayOfMonth.toString(),
                    color = content,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.clearAndSetSemantics {},
                )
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
                                else -> background
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun ConflictBanner(state: WeekUi) {
    val palette = LocalMealPalette.current
    if (state.conflicts.isEmpty()) {
        WarmCard {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = palette.snack)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.week_no_conflict), style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }
    var expanded by remember { mutableStateOf(false) }
    val count = state.conflicts.sumOf { it.details.size }
    val visible = if (expanded) state.conflicts else state.conflicts.take(3)
    WarmCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = stringResource(R.string.cd_conflict),
                    tint = palette.warning,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.week_conflict_count, count),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.warning,
                )
            }
            visible.forEach { conflict ->
                val day = WeekCalendar.weekdayFull(state.weekStart.plusDays((conflict.dayOfWeek - 1).toLong()))
                Text(
                    "$day${conflict.meal.label} · ${conflict.dishName} · ${summarizeConflicts(conflict.details)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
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
private fun MealSection(
    meal: MealType,
    entries: List<MealEntry>,
    dishesById: Map<Long, Dish>,
    members: List<com.jiating.caidan.domain.Member>,
    onAdd: () -> Unit,
    onOpenDish: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onServings: (Long, Int) -> Unit,
) {
    val accent = mealAccent(meal)
    val dishes = entries.mapNotNull { entry ->
        dishesById[entry.dishId]?.let { entry to it }
    }
    WarmCard {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(accent.copy(alpha = 0.16f))
                    .heightIn(min = 72.dp)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(mealIcon(meal), contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        meal.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = accent,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        if (dishes.isEmpty()) {
                            stringResource(R.string.week_empty_meal)
                        } else {
                            stringResource(R.string.week_meal_count, dishes.size)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onAdd,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.week_add)) }
            }
            if (dishes.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(stringResource(R.string.week_empty_card), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.week_empty_meal_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                dishes.forEachIndexed { index, (entry, dish) ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                    MealDishBlock(
                        meal = meal,
                        entry = entry,
                        dish = dish,
                        members = members,
                        onOpen = { onOpenDish(dish.id) },
                        onRemove = { onRemove(entry.id) },
                        onServings = { onServings(entry.id, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MealDishBlock(
    meal: MealType,
    entry: MealEntry,
    dish: Dish,
    members: List<com.jiating.caidan.domain.Member>,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onServings: (Int) -> Unit,
) {
    val conflicts = conflictsFor(dish, members)
    val palette = LocalMealPalette.current
    val wideType = rememberMenuLayout().widthClass != WindowWidthSizeClass.Compact
    Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                dish.name,
                style = if (wideType) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.headlineSmall
                },
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_remove_from_meal, meal.label, dish.name),
                )
            }
        }
        Text(
            "${dish.category} · ${stringResource(R.string.dish_minutes_value, dish.timeMinutes)}",
            style = MaterialTheme.typography.bodyLarge,
            color = categoryColor(dish.category),
        )
        if (conflicts.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                shape = RoundedCornerShape(16.dp),
                color = palette.warningContainer,
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = stringResource(R.string.cd_conflict),
                        tint = palette.warning,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        summarizeConflicts(conflicts),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.warning,
                    )
                }
            }
        }
        if (dish.ingredients.isNotEmpty()) {
            Text(
                stringResource(R.string.week_ingredients, dish.ingredients.take(4).joinToString("、") { it.name }),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        Row(
            Modifier.padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Stepper(
                value = stringResource(R.string.week_servings, entry.servings),
                onDecrease = { onServings(entry.servings - 1) },
                onIncrease = { onServings(entry.servings + 1) },
                decreaseDescription = stringResource(R.string.cd_decrease_servings),
                increaseDescription = stringResource(R.string.cd_increase_servings),
            )
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = onOpen,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.week_open_recipe)) }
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
    val addedIds = already.map { it.dishId }.toSet()
    val height = LocalConfiguration.current.screenHeightDp.dp * 0.82f
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().height(height).padding(horizontal = 20.dp)) {
            Text(
                stringResource(R.string.picker_title, meal.label),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search)) },
                placeholder = { Text(stringResource(R.string.picker_search)) },
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = category == null,
                    onClick = { category = null },
                    label = { Text(stringResource(R.string.picker_all)) },
                )
                DishTaxonomy.categories.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = if (category == item) null else item },
                        label = { Text(item) },
                    )
                }
            }
            if (filtered.isEmpty()) {
                Text(
                    stringResource(R.string.picker_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
                    items(filtered, key = { it.id }) { dish ->
                        val added = dish.id in addedIds
                        val conflicts = conflictsFor(dish, members)
                        WarmCard(
                            modifier = Modifier.clickable(role = Role.Button) { onToggle(dish) },
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(dish.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    if (added) {
                                        Text(
                                            stringResource(R.string.picker_added),
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    } else {
                                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add), tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Text(
                                    dish.category,
                                    color = categoryColor(dish.category),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (conflicts.isNotEmpty()) {
                                    Text(
                                        summarizeConflicts(conflicts),
                                        color = LocalMealPalette.current.warning,
                                        style = MaterialTheme.typography.bodySmall,
                                        textDecoration = if (added) TextDecoration.None else TextDecoration.None,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
