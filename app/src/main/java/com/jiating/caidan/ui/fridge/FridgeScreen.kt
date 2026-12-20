package com.jiating.caidan.ui.fridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jiating.caidan.R
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.domain.FridgeItem
import com.jiating.caidan.domain.Quantities
import com.jiating.caidan.domain.SaveFridgeResult
import com.jiating.caidan.ui.TopLevelScaffold
import com.jiating.caidan.ui.common.EmptyState
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.common.WarmCard
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.navigation.LocalMealBottomBarInset
import com.jiating.caidan.ui.navigation.TopDestination
import kotlin.math.round
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FridgeViewModel(private val repository: MealRepository) : ViewModel() {
    val items = repository.observeFridge()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(item: FridgeItem, onResult: (SaveFridgeResult) -> Unit) {
        viewModelScope.launch {
            onResult(repository.saveFridgeItem(item))
        }
    }

    suspend fun saveNow(item: FridgeItem): SaveFridgeResult = repository.saveFridgeItem(item)

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteFridgeItem(id) }
    }

    fun updateAmount(item: FridgeItem, amount: Double?) {
        viewModelScope.launch {
            // 只改数量，名称不变，不应触发重名
            repository.saveFridgeItem(item.copy(amount = amount))
        }
    }
}

private data class FridgeAmountAxis(
    val max: Float,
    val step: Float,
) {
    fun snap(raw: Float): Float {
        if (step <= 0f) return raw.coerceIn(0f, max)
        val steps = round(raw / step)
        return (steps * step).coerceIn(0f, max)
    }
}

private fun fridgeAmountAxis(name: String, unit: String): FridgeAmountAxis {
    val countLike = unit in Quantities.countUnits || unit in setOf("包", "支")
    return when {
        unit == "适量" -> FridgeAmountAxis(max = 1f, step = 1f)
        unit == "克" || unit == "毫升" -> when {
            name.contains("米") || name.contains("面") -> FridgeAmountAxis(5000f, 50f)
            name.contains("肉") || name.contains("排骨") || name.contains("牛") || name.contains("鸡") ->
                FridgeAmountAxis(2000f, 50f)
            else -> FridgeAmountAxis(1000f, 10f)
        }
        countLike -> when {
            name.contains("蛋") -> FridgeAmountAxis(30f, 1f)
            name.contains("蒜") -> FridgeAmountAxis(30f, 1f)
            else -> FridgeAmountAxis(20f, 1f)
        }
        else -> FridgeAmountAxis(20f, 0.5f)
    }
}

@Composable
fun FridgeScreen(
    onNavigate: (String) -> Unit,
    onOpenScan: () -> Unit = {},
) {
    val viewModel = mealViewModel { FridgeViewModel(it.repository) }
    val items by viewModel.items.collectAsStateWithLifecycle()
    val layout = rememberMenuLayout()
    var editing by remember { mutableStateOf<FridgeItem?>(null) }
    var creating by remember { mutableStateOf(false) }

    TopLevelScaffold(
        currentRoute = TopDestination.FRIDGE.route,
        onNavigate = onNavigate,
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                FloatingActionButton(
                    onClick = onOpenScan,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Icon(
                        Icons.Filled.PhotoCamera,
                        contentDescription = stringResource(R.string.fridge_scan),
                    )
                }
                Spacer(Modifier.height(12.dp))
                ExtendedFloatingActionButton(
                    onClick = { creating = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.fridge_add)) },
                )
            }
        },
    ) { padding ->
        PageFrame(Modifier.padding(padding), fillWidth = layout.twoPane) {
            when {
                items == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.fridge_loading))
                }
                items!!.isEmpty() -> EmptyState(
                    icon = Icons.Filled.Kitchen,
                    title = stringResource(R.string.fridge_empty_title),
                    body = stringResource(R.string.fridge_empty_body),
                    actionLabel = stringResource(R.string.fridge_add),
                    onAction = { creating = true },
                    modifier = Modifier.padding(layout.pagePadding),
                )
                else -> {
                    val list = items!!
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = layout.pagePadding,
                            end = layout.pagePadding,
                            top = 12.dp,
                            bottom = 96.dp + LocalMealBottomBarInset.current,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Text(
                                stringResource(R.string.fridge_title),
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                stringResource(R.string.fridge_count, list.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(list, key = { it.id }) { item ->
                            FridgeRow(
                                item = item,
                                onEdit = { editing = item },
                                onDelete = { viewModel.delete(item.id) },
                                onAmountChange = { amount -> viewModel.updateAmount(item, amount) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        FridgeEditorDialog(
            initial = FridgeItem(name = "", amount = 1.0, unit = "个"),
            title = stringResource(R.string.fridge_add_title),
            onDismiss = { creating = false },
            onSave = { item, report ->
                viewModel.save(item.copy(id = 0)) { result ->
                    when (result) {
                        is SaveFridgeResult.Saved -> creating = false
                        SaveFridgeResult.DuplicateName -> report(true)
                        SaveFridgeResult.BlankName -> report(false)
                    }
                }
            },
        )
    }
    val current = editing
    if (current != null) {
        FridgeEditorDialog(
            initial = current,
            title = stringResource(R.string.fridge_edit_title),
            onDismiss = { editing = null },
            onSave = { item, report ->
                viewModel.save(item) { result ->
                    when (result) {
                        is SaveFridgeResult.Saved -> editing = null
                        SaveFridgeResult.DuplicateName -> report(true)
                        SaveFridgeResult.BlankName -> report(false)
                    }
                }
            },
        )
    }
}

@Composable
private fun FridgeRow(
    item: FridgeItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAmountChange: (Double?) -> Unit,
) {
    val axis = remember(item.name, item.unit) { fridgeAmountAxis(item.name, item.unit) }
    var slider by remember(item.id, item.amount, item.unit) {
        mutableFloatStateOf((item.amount ?: 0.0).toFloat().coerceIn(0f, axis.max))
    }
    WarmCard(dense = true) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    Quantities.format(if (item.unit == "适量") null else slider.toDouble(), item.unit),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onEdit) { Text(stringResource(R.string.fridge_edit)) }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.fridge_delete))
            }
        }
        if (item.unit != "适量") {
            Slider(
                value = slider,
                onValueChange = { slider = axis.snap(it) },
                onValueChangeFinished = {
                    onAmountChange(slider.toDouble())
                },
                valueRange = 0f..axis.max,
                steps = if (axis.step <= 0f) 0 else ((axis.max / axis.step).toInt() - 1).coerceAtLeast(0),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun FridgeEditorDialog(
    initial: FridgeItem,
    title: String,
    onDismiss: () -> Unit,
    /** report(true)=重名，report(false)=空名 */
    onSave: (FridgeItem, report: (duplicate: Boolean) -> Unit) -> Unit,
) {
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var unit by remember(initial.id) { mutableStateOf(initial.unit.ifBlank { "个" }) }
    var nameError by remember { mutableStateOf(false) }
    var nameDuplicate by remember { mutableStateOf(false) }
    val axis = remember(name, unit) { fridgeAmountAxis(name.ifBlank { "食材" }, unit) }
    var amount by remember(initial.id, unit) {
        mutableFloatStateOf((initial.amount ?: if (unit == "适量") 0.0 else 1.0).toFloat().coerceIn(0f, axis.max))
    }
    val units = remember { listOf("个", "根", "克", "毫升", "块", "颗", "瓣", "包", "适量") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                        nameDuplicate = false
                    },
                    label = { Text(stringResource(R.string.fridge_name)) },
                    isError = nameError || nameDuplicate,
                    supportingText = when {
                        nameDuplicate -> {
                            { Text(stringResource(R.string.fridge_name_duplicate)) }
                        }
                        nameError -> {
                            { Text(stringResource(R.string.fridge_name_error)) }
                        }
                        else -> null
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.fridge_unit), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    units.take(5).forEach { option ->
                        FilterChip(
                            selected = unit == option,
                            onClick = {
                                unit = option
                                amount = amount.coerceIn(0f, fridgeAmountAxis(name.ifBlank { "食材" }, option).max)
                            },
                            label = { Text(option) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    units.drop(5).forEach { option ->
                        FilterChip(
                            selected = unit == option,
                            onClick = {
                                unit = option
                                amount = amount.coerceIn(0f, fridgeAmountAxis(name.ifBlank { "食材" }, option).max)
                            },
                            label = { Text(option) },
                        )
                    }
                }
                if (unit != "适量") {
                    Text(
                        stringResource(
                            R.string.fridge_amount_label,
                            Quantities.format(amount.toDouble(), unit),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                        value = amount,
                        onValueChange = { amount = axis.snap(it) },
                        valueRange = 0f..axis.max,
                        steps = if (axis.step <= 0f) 0 else ((axis.max / axis.step).toInt() - 1).coerceAtLeast(0),
                    )
                } else {
                    Text(
                        stringResource(R.string.fridge_amount_to_taste),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        nameError = true
                        nameDuplicate = false
                        return@TextButton
                    }
                    onSave(
                        initial.copy(
                            name = trimmed,
                            amount = if (unit == "适量") null else amount.toDouble(),
                            unit = unit,
                        ),
                    ) { duplicate ->
                        if (duplicate) {
                            nameDuplicate = true
                            nameError = false
                        } else {
                            nameError = true
                            nameDuplicate = false
                        }
                    }
                },
            ) { Text(stringResource(R.string.fridge_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
