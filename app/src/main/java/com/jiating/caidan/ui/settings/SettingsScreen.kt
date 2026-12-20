package com.jiating.caidan.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jiating.caidan.BuildConfig
import com.jiating.caidan.R
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.data.vision.FridgeVisionConfig
import com.jiating.caidan.domain.AppSettings
import com.jiating.caidan.domain.ThemeMode
import com.jiating.caidan.notifications.MealReminderScheduler
import com.jiating.caidan.notifications.RememberNotificationPermissionRequest
import com.jiating.caidan.ui.TopLevelScaffold
import com.jiating.caidan.ui.common.PageFrame
import com.jiating.caidan.ui.layout.rememberMenuLayout
import com.jiating.caidan.ui.common.SectionTitle
import com.jiating.caidan.ui.common.Stepper
import com.jiating.caidan.ui.common.WarmCard
import com.jiating.caidan.ui.mealViewModel
import com.jiating.caidan.ui.navigation.LocalMealBottomBarInset
import com.jiating.caidan.ui.navigation.TopDestination
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: MealRepository) : ViewModel() {
    val settings = repository.observeSettings().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppSettings.Default,
    )

    fun setFamilyName(name: String) {
        viewModelScope.launch { repository.setFamilyName(name) }
    }

    fun setServings(servings: Int) {
        viewModelScope.launch { repository.setDefaultServings(servings) }
    }

    fun setTheme(theme: ThemeMode) {
        viewModelScope.launch { repository.setTheme(theme) }
    }

    fun setMealRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setMealRemindersEnabled(enabled) }
    }

    fun setBreakfastReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setBreakfastReminderEnabled(enabled) }
    }

    fun setLunchReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setLunchReminderEnabled(enabled) }
    }

    fun setDinnerReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setDinnerReminderEnabled(enabled) }
    }

    fun setLiquidGlassDynamics(enabled: Boolean) {
        viewModelScope.launch { repository.setLiquidGlassDynamics(enabled) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onNavigate: (String) -> Unit) {
    val viewModel = mealViewModel { SettingsViewModel(it.repository) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var name by remember { mutableStateOf<String?>(null) }
    var askPermission by remember { mutableStateOf(false) }
    val shownName = name ?: settings.familyName
    LaunchedEffect(shownName) {
        if (name != null && shownName.isNotBlank()) {
            kotlinx.coroutines.delay(400)
            viewModel.setFamilyName(shownName)
        }
    }
    LaunchedEffect(settings) {
        MealReminderScheduler.syncAll(context, settings)
    }
    RememberNotificationPermissionRequest(
        enabled = askPermission || settings.mealRemindersEnabled,
        onResult = { granted ->
            askPermission = false
            if (!granted && settings.mealRemindersEnabled) {
                viewModel.setMealRemindersEnabled(false)
            }
        },
    )
    TopLevelScaffold(
        currentRoute = TopDestination.SETTINGS.route,
        onNavigate = onNavigate,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.settings_title), modifier = Modifier.semantics { heading() })
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
            )
        },
    ) { padding ->
        val layout = rememberMenuLayout()
        PageFrame(Modifier.padding(padding), fillWidth = layout.twoPane) {
            if (layout.twoPane) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(bottom = LocalMealBottomBarInset.current)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = layout.pagePadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        FamilySettingsCard(shownName, { name = it }, settings, viewModel)
                        NotificationSettingsCard(settings, viewModel) { askPermission = true }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        ThemeSettingsCard(settings, viewModel)
                        LiquidGlassSettingsCard(settings, viewModel)
                        VisionSettingsCard()
                        AboutCard()
                    }
                }
            } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = LocalMealBottomBarInset.current)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = layout.pagePadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FamilySettingsCard(shownName, { name = it }, settings, viewModel)
                NotificationSettingsCard(settings, viewModel) { askPermission = true }
                ThemeSettingsCard(settings, viewModel)
                LiquidGlassSettingsCard(settings, viewModel)
                VisionSettingsCard()
                AboutCard()
            }
            }
        }
    }
}

@Composable
private fun FamilySettingsCard(
    shownName: String,
    onName: (String) -> Unit,
    settings: com.jiating.caidan.domain.AppSettings,
    viewModel: SettingsViewModel,
) {
    WarmCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.settings_family))
            OutlinedTextField(
                value = shownName,
                onValueChange = { onName(it.take(20)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.settings_family_name)) },
                supportingText = { Text(stringResource(R.string.settings_family_help)) },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.settings_servings),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Stepper(
                    value = stringResource(R.string.dish_servings_value, settings.defaultServings),
                    onDecrease = { viewModel.setServings(settings.defaultServings - 1) },
                    onIncrease = { viewModel.setServings(settings.defaultServings + 1) },
                    decreaseDescription = stringResource(R.string.cd_decrease_servings),
                    increaseDescription = stringResource(R.string.cd_increase_servings),
                )
            }
            Text(
                stringResource(R.string.settings_servings_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NotificationSettingsCard(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    onNeedPermission: () -> Unit,
) {
    WarmCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(stringResource(R.string.settings_notifications))
            Text(
                stringResource(R.string.settings_notifications_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ReminderSwitchRow(
                label = stringResource(R.string.settings_notifications_master),
                checked = settings.mealRemindersEnabled,
                onChecked = { enabled ->
                    if (enabled) onNeedPermission()
                    viewModel.setMealRemindersEnabled(enabled)
                },
            )
            ReminderSwitchRow(
                label = stringResource(R.string.settings_notifications_breakfast),
                checked = settings.breakfastReminderEnabled,
                enabled = settings.mealRemindersEnabled,
                onChecked = viewModel::setBreakfastReminderEnabled,
            )
            ReminderSwitchRow(
                label = stringResource(R.string.settings_notifications_lunch),
                checked = settings.lunchReminderEnabled,
                enabled = settings.mealRemindersEnabled,
                onChecked = viewModel::setLunchReminderEnabled,
            )
            ReminderSwitchRow(
                label = stringResource(R.string.settings_notifications_dinner),
                checked = settings.dinnerReminderEnabled,
                enabled = settings.mealRemindersEnabled,
                onChecked = viewModel::setDinnerReminderEnabled,
            )
        }
    }
}

@Composable
private fun ReminderSwitchRow(
    label: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Switch(
            checked = checked && enabled,
            onCheckedChange = onChecked,
            enabled = enabled,
        )
    }
}

@Composable
private fun LiquidGlassSettingsCard(settings: AppSettings, viewModel: SettingsViewModel) {
    WarmCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(stringResource(R.string.settings_liquid_glass))
            Text(
                stringResource(R.string.settings_liquid_glass_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ReminderSwitchRow(
                label = stringResource(R.string.settings_liquid_glass),
                checked = settings.liquidGlassDynamics,
                onChecked = viewModel::setLiquidGlassDynamics,
            )
        }
    }
}

@Composable
private fun ThemeSettingsCard(settings: com.jiating.caidan.domain.AppSettings, viewModel: SettingsViewModel) {
    WarmCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(stringResource(R.string.settings_theme))
            val options = listOf(
                ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, (mode, label) ->
                    SegmentedButton(
                        selected = settings.theme == mode,
                        onClick = { viewModel.setTheme(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    ) { Text(label) }
                }
            }
        }
    }
}

@Composable
private fun VisionSettingsCard() {
    WarmCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.settings_vision))
            Text(
                if (FridgeVisionConfig.isConfigured) {
                    stringResource(R.string.settings_vision_configured, FridgeVisionConfig.model)
                } else {
                    stringResource(R.string.settings_vision_missing)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (FridgeVisionConfig.isConfigured) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
            Text(
                stringResource(R.string.settings_vision_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AboutCard() {
    WarmCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.settings_about))
            Text(stringResource(R.string.settings_about_body), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.settings_seed_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
