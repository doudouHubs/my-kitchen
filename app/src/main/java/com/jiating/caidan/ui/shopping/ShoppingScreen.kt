package com.jiating.caidan.ui.shopping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jiating.caidan.R
import com.jiating.caidan.data.GenerateResult
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.domain.DishTaxonomy
import com.jiating.caidan.domain.IngredientCategories
import com.jiating.caidan.domain.Quantities
import com.jiating.caidan.domain.ShoppingItem
import com.jiating.caidan.domain.WeekCalendar
import com.jiating.caidan.domain.WeekSelection
import com.jiating.caidan.ui.TopLevelScaffold
import com.jiating.caidan.ui.common.EmptyState
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.common.UserMessage
import com.jiating.caidan.ui.common.text
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.navigation.TopDestination
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShoppingViewModel(
    private val repository: MealRepository,
    private val weekSelection: WeekSelection,
) : ViewModel() {
    private val _messages = MutableSharedFlow<UserMessage>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()
    private val _generating = MutableStateFlow(false)
    val generating = _generating

    val weekStart = weekSelection.weekStart
    val items = weekSelection.weekStart.flatMapLatest { repository.observeShopping(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun shiftWeek(delta: Long) {
        weekSelection.select(weekSelection.current().plusWeeks(delta))
    }

    fun generate() {
        if (_generating.value) return
        viewModelScope.launch {
            _generating.value = true
            try {
                when (val result = repository.generateShopping(weekSelection.current())) {
                    GenerateResult.EmptyWeek -> _messages.emit(UserMessage.WeekHasNoMeals)
                    is GenerateResult.Done -> _messages.emit(UserMessage.ShoppingReady(result.count))
                }
            } finally {
                _generating.value = false
            }
        }
    }

    fun toggle(item: ShoppingItem) {
        viewModelScope.launch { repository.setChecked(item.id, !item.checked) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteShoppingItem(id) }
    }

    fun clearChecked() {
        viewModelScope.launch {
            repository.clearChecked(weekSelection.current())
            _messages.emit(UserMessage.CheckedCleared)
        }
    }

    fun addManual(name: String, amountText: String, unit: String): Boolean {
        if (!Quantities.isValidAmount(amountText, unit)) return false
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        val amount = if (unit == "适量" || amountText.isBlank()) null else Quantities.parse(amountText)
        viewModelScope.launch {
            repository.addManualItem(weekSelection.current(), trimmed, amount, unit)
            _messages.emit(UserMessage.ManualAdded)
        }
        return true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(onNavigate: (String) -> Unit) {
    val viewModel = mealViewModel { ShoppingViewModel(it.repository, it.weekSelection) }
    val items by viewModel.items.collectAsStateWithLifecycle()
    val week by viewModel.weekStart.collectAsStateWithLifecycle()
    val generating by viewModel.generating.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var confirmRegen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(it.text(context)) }
    }
    TopLevelScaffold(
        currentRoute = TopDestination.SHOPPING.route,
        onNavigate = onNavigate,
        snackbarHostState = snackbar,
        topBar = {
            TopAppBar(title = {
                Text(stringResource(R.string.shopping_title), modifier = Modifier.semantics { heading() })
            })
        },
    ) { padding ->
        val layout = rememberMenuLayout()
        PageFrame(Modifier.padding(padding), fillWidth = layout.twoPane) {
            val list = items
            Column(Modifier.fillMaxSize()) {
                WeekSwitcher(week, viewModel::shiftWeek)
                if (list == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else if (list.isEmpty()) {
                    EmptyState(
                        icon = Icons.Filled.ShoppingCart,
                        title = stringResource(R.string.shopping_empty_title),
                        body = stringResource(R.string.shopping_empty_body),
                        actionLabel = stringResource(R.string.shopping_generate),
                        onAction = viewModel::generate,
                    )
                    TextButton(
                        onClick = { showAdd = true },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) { Text(stringResource(R.string.shopping_add)) }
                } else {
                    val checked = list.count { it.checked }
                    Column(Modifier.padding(horizontal = layout.pagePadding)) {
                        Text(
                            stringResource(R.string.shopping_progress, checked, list.size),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        LinearProgressIndicator(
                            progress = { if (list.isEmpty()) 0f else checked.toFloat() / list.size },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        )
                        if (checked == list.size) {
                            Text(stringResource(R.string.shopping_done), color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            stringResource(R.string.shopping_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row {
                            TextButton(onClick = {
                                if (list.any { !it.manual }) confirmRegen = true else viewModel.generate()
                            }) { Text(stringResource(R.string.shopping_regenerate)) }
                            if (checked > 0) {
                                TextButton(onClick = { confirmClear = true }) {
                                    Text(stringResource(R.string.shopping_clear_checked))
                                }
                            }
                            TextButton(onClick = { showAdd = true }) { Text(stringResource(R.string.shopping_add)) }
                        }
                    }
                        val grouped = IngredientCategories.order.mapNotNull { category ->
                            val rows = list.filter { it.category == category }
                            if (rows.isEmpty()) null else category to rows.sortedWith(compareBy({ it.checked }, { it.name }))
                        }
                        if (layout.shoppingColumns == 1) {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = layout.pagePadding, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for ((category, rows) in grouped) {
                                    item(key = "head-$category") {
                                        Text(
                                            category,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                                        )
                                    }
                                    items(rows, key = { it.id }) { item ->
                                        ShoppingRow(
                                            item = item,
                                            onToggle = { viewModel.toggle(item) },
                                            onDelete = { viewModel.delete(item.id) },
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(layout.shoppingColumns),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = layout.pagePadding, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for ((category, rows) in grouped) {
                                    item(
                                        key = "head-$category",
                                        span = { GridItemSpan(layout.shoppingColumns) },
                                    ) {
                                        Text(
                                            category,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                                        )
                                    }
                                    items(rows, key = { it.id }) { item ->
                                        ShoppingRow(
                                            item = item,
                                            onToggle = { viewModel.toggle(item) },
                                            onDelete = { viewModel.delete(item.id) },
                                        )
                                    }
                                }
                            }
                        }
                    if (generating) {
                        CircularProgressIndicator(Modifier.padding(16.dp).align(Alignment.CenterHorizontally).size(28.dp))
                    }
                }
            }
        }
    }
    if (confirmRegen) {
        AlertDialog(
            onDismissRequest = { confirmRegen = false },
            title = { Text(stringResource(R.string.shopping_regen_title)) },
            text = { Text(stringResource(R.string.shopping_regen_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRegen = false
                    viewModel.generate()
                }) { Text(stringResource(R.string.shopping_regen_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRegen = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.shopping_clear_title)) },
            text = { Text(stringResource(R.string.shopping_clear_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearChecked()
                }) { Text(stringResource(R.string.shopping_clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    if (showAdd) {
        ManualAddDialog(
            onDismiss = { showAdd = false },
            onAdd = { name, amount, unit ->
                val ok = viewModel.addManual(name, amount, unit)
                if (ok) showAdd = false
                ok
            },
        )
    }
}

@Composable
private fun WeekSwitcher(week: LocalDate, onShift: (Long) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onShift(-1) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.cd_prev_week))
        }
        Text(
            WeekCalendar.formatRange(week),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onShift(1) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.cd_next_week))
        }
    }
}

@Composable
private fun quantityLabel(item: ShoppingItem): String {
    val base = Quantities.format(item.amount, item.unit)
    return if (item.alsoToTaste && base != "适量") {
        stringResource(R.string.shopping_also_to_taste, base)
    } else {
        base
    }
}

@Composable
private fun ShoppingRow(item: ShoppingItem, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = item.checked, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                item.name,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            val quantity = quantityLabel(item)
            Text(
                text = if (item.manual) {
                    quantity + " · " + stringResource(R.string.shopping_manual)
                } else if (item.sourceDishes.isEmpty()) {
                    quantity
                } else if (item.sourceDishes.size <= 3) {
                    quantity + " · " + stringResource(
                        R.string.shopping_from,
                        item.sourceDishes.joinToString("、"),
                    )
                } else {
                    quantity + " · " + stringResource(
                        R.string.shopping_from_more,
                        item.sourceDishes.take(2).joinToString("、"),
                        item.sourceDishes.size,
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cd_delete))
        }
    }
}

@Composable
private fun ManualAddDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Boolean,
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("个") }
    var unitsOpen by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shopping_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(20); nameError = false },
                    label = { Text(stringResource(R.string.shopping_name)) },
                    singleLine = true,
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text(stringResource(R.string.shopping_name_error)) }
                    } else {
                        null
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = if (unit == "适量") "" else amount,
                        onValueChange = { amount = it.take(8); amountError = false },
                        enabled = unit != "适量",
                        label = { Text(stringResource(R.string.dish_amount)) },
                        singleLine = true,
                        isError = amountError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        OutlinedButton(onClick = { unitsOpen = true }) { Text(unit) }
                        DropdownMenu(expanded = unitsOpen, onDismissRequest = { unitsOpen = false }) {
                            DishTaxonomy.units.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        unit = option
                                        unitsOpen = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                nameError = name.isBlank()
                amountError = !Quantities.isValidAmount(amount, unit)
                if (!nameError && !amountError) onAdd(name, amount, unit)
            }) { Text(stringResource(R.string.shopping_confirm_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
