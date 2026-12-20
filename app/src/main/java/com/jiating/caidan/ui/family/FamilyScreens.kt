package com.jiating.caidan.ui.family

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jiating.caidan.R
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.domain.DietaryCatalog
import com.jiating.caidan.domain.Member
import com.jiating.caidan.domain.MemberAvatarCatalog
import com.jiating.caidan.domain.MemberAvatarOption
import com.jiating.caidan.ui.TopLevelScaffold
import com.jiating.caidan.ui.common.EmptyState
import com.jiating.caidan.ui.common.MemberAvatar
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.common.SectionTitle
import com.jiating.caidan.ui.common.WarmCard
import com.jiating.caidan.ui.common.text
import com.jiating.caidan.ui.dish.EditorEvent
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.navigation.LocalMealBottomBarInset
import com.jiating.caidan.ui.navigation.TopDestination
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FamilyListViewModel(repository: MealRepository) : ViewModel() {
    val members = repository.observeMembers().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

data class MemberForm(
    val ready: Boolean = false,
    val missing: Boolean = false,
    val id: Long = 0,
    val name: String = "",
    val nameError: Boolean = false,
    val tastes: String = "",
    val restrictions: List<String> = emptyList(),
    val note: String = "",
    val avatarKey: String = MemberAvatarCatalog.DEFAULT_KEY,
    val baseline: String = "",
) {
    val dirty: Boolean get() = ready && !missing && snapshot() != baseline

    fun snapshot(): String = listOf(
        name.trim(),
        tastes.trim(),
        restrictions.joinToString(","),
        note.trim(),
        MemberAvatarCatalog.normalize(avatarKey),
    ).joinToString("#")
}

class MemberEditorViewModel(
    private val repository: MealRepository,
    private val memberId: Long,
) : ViewModel() {
    private val _state = MutableStateFlow(MemberForm())
    val state = _state
    private val _events = MutableSharedFlow<EditorEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            if (memberId == 0L) {
                val fresh = MemberForm(ready = true)
                _state.value = fresh.copy(baseline = fresh.snapshot())
            } else {
                val member = repository.getMember(memberId)
                _state.value = if (member == null) {
                    MemberForm(ready = true, missing = true)
                } else {
                    member.toForm().let { it.copy(baseline = it.snapshot()) }
                }
            }
        }
    }

    fun updateName(value: String) = _state.update { it.copy(name = value.take(20), nameError = false) }
    fun updateTastes(value: String) = _state.update { it.copy(tastes = value.take(80)) }
    fun updateNote(value: String) = _state.update { it.copy(note = value.take(200)) }
    fun updateAvatarKey(value: String) = _state.update {
        it.copy(avatarKey = MemberAvatarCatalog.normalize(value))
    }

    fun toggleRestriction(flag: String) = _state.update { state ->
        val next = if (flag in state.restrictions) state.restrictions - flag else state.restrictions + flag
        state.copy(restrictions = next)
    }

    fun save() {
        val current = _state.value
        val name = current.name.trim()
        if (name.isEmpty()) {
            _state.update { it.copy(nameError = true) }
            return
        }
        viewModelScope.launch {
            val member = Member(
                id = current.id,
                name = name,
                tastes = current.tastes.trim(),
                restrictions = current.restrictions,
                note = current.note.trim(),
                avatarKey = MemberAvatarCatalog.normalize(current.avatarKey),
            )
            val saved = runCatching { repository.saveMember(member) }.isSuccess
            _events.emit(if (saved) EditorEvent.Saved else EditorEvent.Failed)
        }
    }

    fun delete() {
        if (memberId == 0L) return
        viewModelScope.launch {
            val saved = runCatching { repository.deleteMember(memberId) }.isSuccess
            _events.emit(if (saved) EditorEvent.Deleted else EditorEvent.Failed)
        }
    }

    private fun Member.toForm() = MemberForm(
        ready = true,
        id = id,
        name = name,
        tastes = tastes,
        restrictions = restrictions,
        note = note,
        avatarKey = MemberAvatarCatalog.normalize(avatarKey),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyListScreen(onNavigate: (String) -> Unit, onOpenMember: (Long) -> Unit) {
    val viewModel = mealViewModel { FamilyListViewModel(it.repository) }
    val members by viewModel.members.collectAsStateWithLifecycle()
    TopLevelScaffold(
        currentRoute = TopDestination.FAMILY.route,
        onNavigate = onNavigate,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.family_title), modifier = Modifier.semantics { heading() })
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onOpenMember(0) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.family_add)) },
            )
        },
    ) { padding ->
        val layout = rememberMenuLayout()
        PageFrame(Modifier.padding(padding), fillWidth = layout.familyColumns > 1) {
            val list = members
            if (list == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (list.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Groups,
                    title = stringResource(R.string.family_empty_title),
                    body = stringResource(R.string.family_empty_body),
                    actionLabel = stringResource(R.string.family_add),
                    onAction = { onOpenMember(0) },
                )
            } else {
                LazyVerticalGrid(
                    modifier = Modifier.fillMaxSize(),
                    columns = GridCells.Fixed(layout.familyColumns),
                    contentPadding = PaddingValues(
                        start = layout.pagePadding,
                        end = layout.pagePadding,
                        top = 12.dp,
                        bottom = 96.dp + LocalMealBottomBarInset.current,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(list, key = { _, member -> member.id }) { index, member ->
                        WarmCard(
                            modifier = Modifier.clickable(role = Role.Button) { onOpenMember(member.id) },
                            dense = true,
                        ) {
                            Row(
                                Modifier.padding(if (layout.isPad) 18.dp else 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MemberAvatar(
                                    name = member.name,
                                    index = index,
                                    sizeDp = layout.memberListAvatarDp,
                                    avatarKey = member.avatarKey,
                                )
                                Spacer(Modifier.padding(6.dp))
                                Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(member.name, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        member.tastes.ifBlank { stringResource(R.string.family_taste_empty) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        if (member.restrictions.isEmpty()) {
                                            stringResource(R.string.family_no_restriction)
                                        } else {
                                            member.restrictions.joinToString("、")
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (member.restrictions.isEmpty()) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                    )
                                    if (member.note.isNotBlank()) {
                                        Text(member.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberEditorScreen(memberId: Long, onBack: () -> Unit) {
    val viewModel = mealViewModel(key = "member-$memberId") { MemberEditorViewModel(it.repository, memberId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val layout = rememberMenuLayout()
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val form = state
    BackHandler(enabled = form.dirty) { confirmDiscard = true }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                EditorEvent.Saved, EditorEvent.Deleted -> onBack()
                EditorEvent.Failed -> snackbar.showSnackbar(com.jiating.caidan.ui.common.UserMessage.SaveFailed.text(context))
            }
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(if (memberId == 0L) R.string.family_new_title else R.string.family_edit_title),
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (form.dirty) confirmDiscard = true else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    if (form.ready && !form.missing) {
                        TextButton(onClick = viewModel::save) { Text(stringResource(R.string.action_save)) }
                    }
                },
            )
        },
    ) { padding ->
        // 平板优先铺满宽度；手机仍限制最大内容宽。
        PageFrame(Modifier.padding(padding), fillWidth = layout.isPad) {
            if (!form.ready) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (form.missing) {
                Text(stringResource(R.string.family_missing), Modifier.padding(24.dp))
            } else if (layout.editorSplit) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .imePadding()
                        .padding(horizontal = layout.pagePadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    Column(
                        Modifier
                            .weight(1.15f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        MemberAvatarPickerHeader(form = form, layout = layout)
                        MemberAvatarRoleGroups(
                            selectedKey = form.avatarKey,
                            layout = layout,
                            onSelect = viewModel::updateAvatarKey,
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MemberProfileFields(
                            form = form,
                            viewModel = viewModel,
                            onConfirmDelete = { confirmDelete = true },
                        )
                    }
                }
            } else {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(horizontal = layout.pagePadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MemberAvatarPickerHeader(form = form, layout = layout)
                    MemberAvatarRoleGroups(
                        selectedKey = form.avatarKey,
                        layout = layout,
                        onSelect = viewModel::updateAvatarKey,
                    )
                    MemberProfileFields(
                        form = form,
                        viewModel = viewModel,
                        onConfirmDelete = { confirmDelete = true },
                    )
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.family_delete_title)) },
            text = { Text(stringResource(R.string.family_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete()
                }) { Text(stringResource(R.string.family_delete)) }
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
private fun MemberAvatarPickerHeader(
    form: MemberForm,
    layout: com.jiating.caidan.ui.layout.MenuLayout,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        MemberAvatar(
            name = form.name.ifBlank { stringResource(R.string.family_avatar_selected) },
            index = 0,
            sizeDp = layout.avatarPreviewDp,
            avatarKey = form.avatarKey,
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.family_avatar),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.family_avatar_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MemberAvatarRoleGroups(
    selectedKey: String,
    layout: com.jiating.caidan.ui.layout.MenuLayout,
    onSelect: (String) -> Unit,
) {
    val selected = MemberAvatarCatalog.normalize(selectedKey)
    val choiceGap = if (layout.isPad) 14.dp else 10.dp
    MemberAvatarCatalog.grouped.forEach { (role, options) ->
        SectionTitle(role.label)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(choiceGap),
            verticalArrangement = Arrangement.spacedBy(choiceGap),
        ) {
            options.forEach { option ->
                AvatarChoice(
                    option = option,
                    selected = selected == option.key,
                    sizeDp = layout.avatarChoiceDp,
                    onClick = { onSelect(option.key) },
                )
            }
        }
    }
}

@Composable
private fun MemberProfileFields(
    form: MemberForm,
    viewModel: MemberEditorViewModel,
    onConfirmDelete: () -> Unit,
) {
    OutlinedTextField(
        value = form.name,
        onValueChange = viewModel::updateName,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(stringResource(R.string.family_name)) },
        isError = form.nameError,
        supportingText = if (form.nameError) {
            { Text(stringResource(R.string.family_name_error)) }
        } else {
            null
        },
    )
    OutlinedTextField(
        value = form.tastes,
        onValueChange = viewModel::updateTastes,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.family_tastes)) },
        placeholder = { Text(stringResource(R.string.family_tastes_hint)) },
    )
    SectionTitle(stringResource(R.string.family_restrictions))
    Text(
        stringResource(R.string.family_restrictions_help),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DietaryCatalog.restrictionOptions().forEach { flag ->
            FilterChip(
                selected = flag in form.restrictions,
                onClick = { viewModel.toggleRestriction(flag) },
                label = { Text(flag) },
            )
        }
    }
    OutlinedTextField(
        value = form.note,
        onValueChange = viewModel::updateNote,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.family_note)) },
        placeholder = { Text(stringResource(R.string.family_note_hint)) },
        minLines = 2,
    )
    if (form.id != 0L) {
        TextButton(onClick = onConfirmDelete) { Text(stringResource(R.string.family_delete)) }
    }
}

@Composable
private fun AvatarChoice(
    option: MemberAvatarOption,
    selected: Boolean,
    sizeDp: Int,
    onClick: () -> Unit,
) {
    val description = stringResource(
        R.string.cd_select_avatar,
        option.role.label,
        option.styleLabel,
    )
    val inner = (sizeDp - 8).coerceAtLeast(40)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .semantics { contentDescription = description }
            .then(
                if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                } else {
                    Modifier
                },
            )
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MemberAvatar(
            name = option.styleLabel,
            index = 0,
            sizeDp = inner,
            avatarKey = option.key,
            selected = selected,
        )
    }
}
