package com.jiating.caidan.ui.dish

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jiating.caidan.R
import com.jiating.caidan.domain.DietaryCatalog
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.DishTaxonomy
import com.jiating.caidan.domain.Member
import com.jiating.caidan.domain.conflictsFor
import com.jiating.caidan.domain.filterDishes
import com.jiating.caidan.ui.TopLevelScaffold
import com.jiating.caidan.ui.common.EmptyState
import com.jiating.caidan.ui.common.MemberAvatar
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.common.SectionTitle
import com.jiating.caidan.ui.common.Stepper
import com.jiating.caidan.ui.common.WarmCard
import com.jiating.caidan.ui.common.text
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.navigation.LocalMealBottomBarInset
import com.jiating.caidan.ui.navigation.TopDestination
import com.jiating.caidan.ui.theme.LocalMealPalette
import com.jiating.caidan.ui.theme.categoryColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishListScreen(
    onNavigate: (String) -> Unit,
    onOpenDish: (Long) -> Unit,
    initialSelectedId: Long? = null,
) {
    val viewModel = mealViewModel { DishListViewModel(it.repository) }
    val dishes by viewModel.dishes.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val canCookByDish by viewModel.canCookByDish.collectAsStateWithLifecycle()
    val layout = rememberMenuLayout()
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var selectedId by remember { mutableStateOf(initialSelectedId) }
    var editMode by remember { mutableStateOf(false) }
    TopLevelScaffold(
        currentRoute = TopDestination.DISHES.route,
        onNavigate = onNavigate,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.nav_dishes), modifier = Modifier.semantics { heading() })
                },
                actions = {
                    TextButton(onClick = { editMode = !editMode }) {
                        Text(stringResource(if (editMode) R.string.dish_done_edit else R.string.dish_edit_mode))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
            )
        },
        floatingActionButton = {
            if (editMode && !layout.twoPane) {
                ExtendedFloatingActionButton(
                    onClick = { onOpenDish(0) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.dish_add)) },
                )
            }
        },
    ) { padding ->
        PageFrame(Modifier.padding(padding), fillWidth = layout.twoPane) {
            val list = dishes
            if (list == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val filtered = filterDishes(list, query, category)
                val shownId = when {
                    !layout.twoPane -> null
                    selectedId == 0L -> 0L
                    selectedId != null && list.any { it.id == selectedId } -> selectedId
                    else -> filtered.firstOrNull()?.id
                }
                if (layout.twoPane) {
                    Row(Modifier.fillMaxSize()) {
                        DishListColumn(
                            modifier = Modifier.weight(0.4f),
                            list = list,
                            filtered = filtered,
                            members = members,
                            canCookByDish = canCookByDish,
                            query = query,
                            onQuery = { query = it },
                            category = category,
                            onCategory = { category = it },
                            selectedId = shownId,
                            pagePadding = layout.pagePadding,
                            onOpenDish = { id -> selectedId = id },
                            onCreate = { selectedId = 0L },
                            onToggleMemberCanCook = viewModel::toggleMemberCanCook,
                        )
                        androidx.compose.material3.VerticalDivider()
                        Box(Modifier.weight(0.6f).fillMaxHeight()) {
                            if (shownId == null) {
                                Text(
                                    stringResource(R.string.dish_empty_body),
                                    modifier = Modifier.padding(24.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                DishEditorScreen(
                                    dishId = shownId,
                                    onBack = { selectedId = null },
                                    embedded = true,
                                    startInEditMode = editMode || shownId == 0L,
                                )
                            }
                        }
                    }
                    return@PageFrame
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = layout.pagePadding,
                        end = layout.pagePadding,
                        bottom = 96.dp + LocalMealBottomBarInset.current,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            stringResource(R.string.dish_count, list.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search)) },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                    }
                                }
                            },
                            placeholder = { Text(stringResource(R.string.dish_search)) },
                        )
                        FlowChips {
                            FilterChip(
                                selected = category == null,
                                onClick = { category = null },
                                label = { Text(stringResource(R.string.dish_all)) },
                            )
                            DishTaxonomy.categories.forEach { item ->
                                FilterChip(
                                    selected = category == item,
                                    onClick = { category = if (category == item) null else item },
                                    label = { Text(item) },
                                )
                            }
                        }
                    }
                    if (list.isEmpty()) {
                        item {
                            EmptyState(
                                icon = Icons.Filled.MenuBook,
                                title = stringResource(R.string.dish_empty_title),
                                body = stringResource(R.string.dish_empty_body),
                                actionLabel = stringResource(R.string.dish_add),
                                onAction = { onOpenDish(0) },
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.dish_search_empty, query),
                                modifier = Modifier.padding(vertical = 24.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { dish ->
                            DishCard(
                                dish = dish,
                                members = members,
                                canCookMemberIds = canCookByDish[dish.id].orEmpty(),
                                onClick = { onOpenDish(dish.id) },
                                onToggleMemberCanCook = { memberId ->
                                    viewModel.toggleMemberCanCook(memberId, dish.id)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DishListColumn(
    modifier: Modifier,
    list: List<Dish>,
    filtered: List<Dish>,
    members: List<com.jiating.caidan.domain.Member>,
    canCookByDish: Map<Long, Set<Long>>,
    query: String,
    onQuery: (String) -> Unit,
    category: String?,
    onCategory: (String?) -> Unit,
    selectedId: Long?,
    pagePadding: Dp,
    onOpenDish: (Long) -> Unit,
    onCreate: () -> Unit,
    onToggleMemberCanCook: (Long, Long) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = pagePadding,
            end = 12.dp,
            bottom = 96.dp + LocalMealBottomBarInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.dish_count, list.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(top = 8.dp),
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search)) },
                placeholder = { Text(stringResource(R.string.dish_search)) },
            )
            FlowChips {
                FilterChip(
                    selected = category == null,
                    onClick = { onCategory(null) },
                    label = { Text(stringResource(R.string.dish_all)) },
                )
                DishTaxonomy.categories.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { onCategory(if (category == item) null else item) },
                        label = { Text(item) },
                    )
                }
            }
        }
        items(filtered, key = { it.id }) { dish ->
            DishCard(
                dish = dish,
                members = members,
                canCookMemberIds = canCookByDish[dish.id].orEmpty(),
                selected = dish.id == selectedId,
                onClick = { onOpenDish(dish.id) },
                onToggleMemberCanCook = { memberId -> onToggleMemberCanCook(memberId, dish.id) },
            )
        }
    }
}

@Composable
private fun DishCard(
    dish: Dish,
    members: List<com.jiating.caidan.domain.Member>,
    canCookMemberIds: Set<Long>,
    selected: Boolean = false,
    onClick: () -> Unit,
    onToggleMemberCanCook: (Long) -> Unit,
) {
    val conflicts = conflictsFor(dish, members)
    WarmCard(
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        dense = true,
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
                    .height(160.dp),
            ) {
                com.jiating.caidan.ui.common.RecipeHeroImage(
                    dishName = dish.name,
                    category = dish.category,
                    modifier = Modifier.fillMaxSize(),
                )
                Text(
                    dish.name,
                    color = androidx.compose.ui.graphics.Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                )
            }
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(dish.category, color = categoryColor(dish.category), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text(
                        stringResource(R.string.dish_minutes_value, dish.timeMinutes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CanCookStatusBubbles(
                    members = members,
                    canCookMemberIds = canCookMemberIds,
                    onToggle = onToggleMemberCanCook,
                )
                if (dish.ingredients.isNotEmpty()) {
                    Text(
                        dish.ingredients.take(4).joinToString("、") { it.name },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (dish.tags.isNotEmpty()) {
                    Text(
                        dish.tags.joinToString("  "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                if (conflicts.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = stringResource(R.string.cd_conflict), tint = LocalMealPalette.current.warning)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.dish_library_conflict, conflicts.map { it.memberName }.distinct().joinToString("、")),
                            color = LocalMealPalette.current.warning,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CanCookStatusBubbles(
    members: List<Member>,
    canCookMemberIds: Set<Long>,
    onToggle: (Long) -> Unit,
) {
    val layout = rememberMenuLayout()
    if (members.isEmpty()) {
        Text(
            stringResource(R.string.dish_can_cook_empty_members),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(if (layout.isPad) 12.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (layout.isPad) 12.dp else 8.dp),
    ) {
        members.forEachIndexed { index, member ->
            val selected = member.id in canCookMemberIds
            MemberAvatar(
                name = member.name,
                index = index,
                sizeDp = layout.canCookBubbleDp,
                avatarKey = member.avatarKey,
                selected = selected,
                onClick = { onToggle(member.id) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishEditorScreen(
    dishId: Long,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    embedded: Boolean = false,
    startInEditMode: Boolean = false,
) {
    val layout = rememberMenuLayout()
    if (!embedded && layout.twoPane) {
        DishListScreen(
            onNavigate = onNavigate,
            onOpenDish = {},
            initialSelectedId = dishId,
        )
        return
    }
    val viewModel = mealViewModel(key = "dish-$dishId") { DishEditorViewModel(it.repository, dishId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var editing by remember(dishId, startInEditMode) { mutableStateOf(startInEditMode || dishId == 0L) }
    val editor = state
    BackHandler(enabled = !embedded && editor.dirty) { confirmDiscard = true }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                EditorEvent.Saved -> {
                    editing = false
                    if (!embedded) onBack()
                }
                EditorEvent.Deleted -> onBack()
                EditorEvent.Failed -> snackbar.showSnackbar(com.jiating.caidan.ui.common.UserMessage.SaveFailed.text(context))
            }
        }
    }
    val title = when {
        dishId == 0L -> stringResource(R.string.dish_new_title)
        editing -> stringResource(R.string.dish_edit_title)
        else -> stringResource(R.string.dish_view_title)
    }
    val editorBody: @Composable (PaddingValues) -> Unit = { padding ->
        PageFrame(Modifier.padding(padding), fillWidth = embedded) {
            if (!editor.ready) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (editor.missing) {
                Text(stringResource(R.string.dish_missing), modifier = Modifier.padding(24.dp))
            } else if (editing) {
                DishForm(editor, viewModel, onDelete = { confirmDelete = true })
            } else {
                DishReadonlyView(editor, viewModel)
            }
        }
    }
    if (embedded) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    modifier = Modifier.weight(1f).padding(start = 12.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                if (editor.ready && !editor.missing) {
                    if (editing) {
                        TextButton(onClick = viewModel::save) { Text(stringResource(R.string.action_save)) }
                    } else {
                        TextButton(onClick = { editing = true }) { Text(stringResource(R.string.dish_edit_mode)) }
                    }
                }
            }
            Box(Modifier.weight(1f)) { editorBody(PaddingValues(0.dp)) }
            SnackbarHost(snackbar)
        }
    } else {
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(title, modifier = Modifier.semantics { heading() })
                },
                navigationIcon = {
                    if (!embedded) {
                        IconButton(onClick = {
                            if (editing && editor.dirty) confirmDiscard = true else onBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                    }
                },
                actions = {
                    if (editor.ready && !editor.missing) {
                        if (editing) {
                            TextButton(onClick = viewModel::save) { Text(stringResource(R.string.action_save)) }
                        } else {
                            TextButton(onClick = { editing = true }) { Text(stringResource(R.string.dish_edit_mode)) }
                        }
                    }
                },
            )
        },
    ) { padding -> editorBody(padding) }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.dish_delete_title)) },
            text = { Text(stringResource(R.string.dish_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete()
                }) { Text(stringResource(R.string.dish_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.dish_discard_title)) },
            text = { Text(stringResource(R.string.dish_discard_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    onBack()
                }) { Text(stringResource(R.string.dish_discard_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun DishReadonlyView(state: DishEditorState, viewModel: DishEditorViewModel) {
    val members by viewModel.members.collectAsStateWithLifecycle()
    val canCook by viewModel.canCookMemberIds.collectAsStateWithLifecycle()
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = LocalMealBottomBarInset.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(MaterialTheme.shapes.large),
        ) {
            com.jiating.caidan.ui.common.RecipeHeroImage(
                dishName = state.name,
                category = state.category,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Text(stringResource(R.string.dish_readonly_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(state.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text("${state.category} · ${stringResource(R.string.dish_minutes_value, state.minutes)} · ${stringResource(R.string.dish_servings_value, state.servings)}")
        SectionTitle(stringResource(R.string.dish_status))
        CanCookStatusBubbles(
            members = members,
            canCookMemberIds = canCook,
            onToggle = viewModel::toggleMemberCanCook,
        )
        if (state.tags.isNotEmpty()) {
            Text(state.tags.joinToString("  "), color = MaterialTheme.colorScheme.secondary)
        }
        if (state.note.isNotBlank()) {
            Text(state.note, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionTitle(stringResource(R.string.dish_ingredients))
        state.ingredients.forEach { row ->
            Text(
                buildString {
                    append(row.name)
                    if (row.unit == "适量" || row.amount.isBlank()) {
                        append(" · 适量")
                    } else {
                        append(" · ")
                        append(row.amount)
                        append(row.unit)
                    }
                },
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (state.steps.isNotBlank()) {
            SectionTitle(stringResource(R.string.dish_steps))
            Text(state.steps, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.padding(bottom = 12.dp))
    }
}

@Composable
private fun DishForm(state: DishEditorState, viewModel: DishEditorViewModel, onDelete: () -> Unit) {
    val suggestions = DietaryCatalog.suggestions(state.ingredients.map { it.name }, state.tags.toSet())
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = LocalMealBottomBarInset.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = state.name,
            onValueChange = viewModel::updateName,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.dish_name)) },
            isError = state.nameError,
            supportingText = if (state.nameError) {
                { Text(stringResource(R.string.dish_name_error)) }
            } else {
                null
            },
        )
        SectionTitle(stringResource(R.string.dish_status))
        Text(
            stringResource(R.string.dish_status_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val formMembers by viewModel.members.collectAsStateWithLifecycle()
        val formCanCook by viewModel.canCookMemberIds.collectAsStateWithLifecycle()
        CanCookStatusBubbles(
            members = formMembers,
            canCookMemberIds = formCanCook,
            onToggle = viewModel::toggleMemberCanCook,
        )
        SectionTitle(stringResource(R.string.dish_category))
        FlowChips {
            DishTaxonomy.categories.forEach { category ->
                FilterChip(
                    selected = state.category == category,
                    onClick = { viewModel.updateCategory(category) },
                    label = { Text(category) },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.dish_minutes), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Stepper(
                value = stringResource(R.string.dish_minutes_value, state.minutes),
                onDecrease = { viewModel.changeMinutes(-5) },
                onIncrease = { viewModel.changeMinutes(5) },
                decreaseDescription = stringResource(R.string.cd_decrease_minutes),
                increaseDescription = stringResource(R.string.cd_increase_minutes),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.dish_servings),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Stepper(
                value = stringResource(R.string.dish_servings_value, state.servings),
                onDecrease = { viewModel.changeServings(-1) },
                onIncrease = { viewModel.changeServings(1) },
                decreaseDescription = stringResource(R.string.cd_decrease_servings),
                increaseDescription = stringResource(R.string.cd_increase_servings),
            )
        }
        Text(
            stringResource(R.string.dish_servings_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SectionTitle(stringResource(R.string.dish_tags))
        Text(
            stringResource(R.string.dish_tags_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowChips {
            DietaryCatalog.dishTags().forEach { tag ->
                FilterChip(
                    selected = tag in state.tags,
                    onClick = { viewModel.toggleTag(tag) },
                    label = { Text(tag) },
                )
            }
        }
        if (suggestions.isNotEmpty()) {
            Text(stringResource(R.string.dish_suggest), style = MaterialTheme.typography.labelLarge)
            FlowChips {
                suggestions.forEach { tag ->
                    SuggestionChip(onClick = { viewModel.toggleTag(tag) }, label = { Text(tag) })
                }
            }
        }
        OutlinedTextField(
            value = state.note,
            onValueChange = viewModel::updateNote,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.dish_note)) },
        )
        OutlinedTextField(
            value = state.steps,
            onValueChange = viewModel::updateSteps,
            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
            label = { Text(stringResource(R.string.dish_steps)) },
            placeholder = { Text(stringResource(R.string.dish_steps_hint)) },
            minLines = 4,
        )
        SectionTitle(stringResource(R.string.dish_ingredients))
        state.ingredients.forEach { row ->
            IngredientEditor(row, viewModel)
        }
        TextButton(onClick = viewModel::addIngredient) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.dish_add_ingredient))
        }
        if (state.id != 0L) {
            TextButton(onClick = onDelete) { Text(stringResource(R.string.dish_delete)) }
        }
        Spacer(Modifier.padding(bottom = 12.dp))
    }
}

@Composable
private fun IngredientEditor(row: IngredientForm, viewModel: DishEditorViewModel) {
    var unitsOpen by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = row.name,
                onValueChange = { value -> viewModel.updateIngredient(row.key) { it.copy(name = value.take(20)) } },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text(stringResource(R.string.dish_ingredient_name)) },
            )
            IconButton(onClick = { viewModel.removeIngredient(row.key) }) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_delete))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = if (row.unit == "适量") "" else row.amount,
                onValueChange = { value ->
                    viewModel.updateIngredient(row.key) { it.copy(amount = value.take(8), amountError = false) }
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                enabled = row.unit != "适量",
                isError = row.amountError,
                label = { Text(stringResource(R.string.dish_amount)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = if (row.amountError) {
                    { Text(stringResource(R.string.dish_amount_error)) }
                } else {
                    null
                },
            )
            Box {
                OutlinedButton(onClick = { unitsOpen = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(row.unit)
                }
                DropdownMenu(expanded = unitsOpen, onDismissRequest = { unitsOpen = false }) {
                    DishTaxonomy.units.forEach { unit ->
                        DropdownMenuItem(
                            text = { Text(unit) },
                            onClick = {
                                viewModel.updateIngredient(row.key) { current ->
                                    current.copy(unit = unit, amountError = false, amount = if (unit == "适量") "" else current.amount)
                                }
                                unitsOpen = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowChips(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}
