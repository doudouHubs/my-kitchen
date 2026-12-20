package com.jiating.caidan.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.FridgeDishMatcher
import com.jiating.caidan.domain.FridgeItem
import com.jiating.caidan.domain.MealEntry
import com.jiating.caidan.domain.MealType
import com.jiating.caidan.domain.Member
import com.jiating.caidan.domain.MemberCanCook
import com.jiating.caidan.domain.WeekCalendar
import com.jiating.caidan.domain.conflictsFor
import com.jiating.caidan.notifications.MealReminderPicker
import com.jiating.caidan.notifications.ReminderSlot
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TodayMealPreview(
    val meal: MealType,
    val dishNames: List<String>,
    val dishIds: List<Long>,
)

data class FamilyAlertPreview(
    val memberName: String,
    val dishName: String,
    val reason: String,
)

data class HomeRecommendPreview(
    val dishId: Long,
    val dishName: String,
    val reason: String,
)

data class HomeUiState(
    val familyName: String = "",
    val todayLabel: String = "",
    val nextMeal: MealType? = null,
    val todayMeals: List<TodayMealPreview> = emptyList(),
    val pendingLines: List<String> = emptyList(),
    val expiringCount: Int = 0,
    val expiringNames: List<String> = emptyList(),
    val recommend: HomeRecommendPreview? = null,
    val fridgeEmpty: Boolean = true,
    val weekPlannedSlots: Int = 0,
    val weekSlotCapacity: Int = 21,
    val dayMealCounts: List<Int> = List(7) { 0 },
    val fridgeCount: Int = 0,
    val dishCount: Int = 0,
    val memberCount: Int = 0,
    val memberNames: List<String> = emptyList(),
    val familyAlerts: List<FamilyAlertPreview> = emptyList(),
    val ready: Boolean = false,
)

private data class HomeInputs(
    val settingsFamilyName: String,
    val dishes: List<Dish>,
    val members: List<Member>,
    val entries: List<MealEntry>,
    val fridge: List<FridgeItem>,
)

class HomeViewModel(
    repository: MealRepository,
) : ViewModel() {
    private val subscribedWeekStart = WeekCalendar.thisWeekStart()

    val ui = combine(
        combine(
            repository.observeSettings(),
            repository.observeDishes(),
            repository.observeMembers(),
            repository.observeEntries(subscribedWeekStart),
            repository.observeFridge(),
        ) { settings, dishes, members, entries, fridge ->
            HomeInputs(settings.familyName, dishes, members, entries, fridge)
        },
        repository.observeMemberCanCook(),
    ) { inputs, canCook ->
        buildState(inputs, canCook)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun buildState(
        inputs: HomeInputs,
        canCook: List<MemberCanCook>,
    ): HomeUiState {
        val today = LocalDate.now()
        val dishesById = inputs.dishes.associateBy { it.id }
        val todayEntries = inputs.entries.filter { it.dayOfWeek == today.dayOfWeek.value }
        val todayMeals = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER).map { meal ->
            val rows = todayEntries.filter { it.mealType == meal }
            TodayMealPreview(
                meal = meal,
                dishNames = rows.mapNotNull { dishesById[it.dishId]?.name },
                dishIds = rows.map { it.dishId },
            )
        }
        val todayAlerts = buildAlerts(todayEntries, dishesById, inputs.members)
        val expiring = expiringItems(inputs.fridge, today)
        val unplanned = todayMeals.filter { it.dishNames.isEmpty() }.map { it.meal.label }
        val pending = buildList {
            if (expiring.isNotEmpty()) {
                add("${expiring.size} 件临期")
                add(expiring.take(3).joinToString("、") { it.name } + "，3 天内到期。")
            }
            todayAlerts.take(2).forEach { alert ->
                add("${alert.memberName} · ${alert.dishName}（${alert.reason}）")
            }
            if (unplanned.isNotEmpty()) {
                add(unplanned.joinToString("、") + "未排。")
            }
        }
        val fridgeNames = inputs.fridge.map { it.name }.toSet()
        val todayDishIds = todayEntries.map { it.dishId }.toSet()
        val canCookIds = canCook.map { it.dishId }.toSet()
        val recommendDish = pickRecommend(
            dishes = inputs.dishes,
            fridgeNames = fridgeNames,
            todayDishIds = todayDishIds,
            canCookIds = canCookIds,
        )
        val mainMeals = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)
        val plannedSlots = inputs.entries
            .filter { it.mealType in mainMeals }
            .map { it.dayOfWeek to it.mealType }
            .toSet()
        val dayCounts = (1..7).map { day ->
            mainMeals.count { meal ->
                inputs.entries.any { it.dayOfWeek == day && it.mealType == meal }
            }
        }
        return HomeUiState(
            familyName = inputs.settingsFamilyName,
            todayLabel = "${WeekCalendar.weekdayFull(today)} · ${WeekCalendar.formatMonthDay(today)}",
            nextMeal = nextMeal(LocalTime.now()),
            todayMeals = todayMeals,
            pendingLines = pending,
            expiringCount = expiring.size,
            expiringNames = expiring.map { it.name },
            recommend = recommendDish?.let { dish ->
                val match = FridgeDishMatcher.score(dish, fridgeNames)
                val canCookLabel = if (dish.id in canCookIds) "已有家人会做" else "菜谱库里可做"
                val fridgeLabel = when {
                    inputs.fridge.isEmpty() -> "冰箱还没登记"
                    match.hasAllMain -> "冰箱主要食材齐"
                    match.missingMain.isNotEmpty() -> "还缺 ${match.missingMain.take(2).joinToString("、")}"
                    else -> "可按现有库存来做"
                }
                HomeRecommendPreview(
                    dishId = dish.id,
                    dishName = dish.name,
                    reason = "$fridgeLabel，$canCookLabel。",
                )
            },
            fridgeEmpty = inputs.fridge.isEmpty(),
            weekPlannedSlots = plannedSlots.size,
            weekSlotCapacity = 21,
            dayMealCounts = dayCounts,
            fridgeCount = inputs.fridge.size,
            dishCount = inputs.dishes.size,
            memberCount = inputs.members.size,
            memberNames = inputs.members.map { it.name },
            familyAlerts = todayAlerts,
            ready = true,
        )
    }

    private fun pickRecommend(
        dishes: List<Dish>,
        fridgeNames: Set<String>,
        todayDishIds: Set<Long>,
        canCookIds: Set<Long>,
    ): Dish? {
        if (dishes.isEmpty() || fridgeNames.isEmpty()) return null
        val pool = dishes.filter { it.id !in todayDishIds }.ifEmpty { dishes }
        return MealReminderPicker.chooseForSlot(
            libraryDishes = pool,
            fridgeNames = fridgeNames,
            yesterdayDishIds = emptySet(),
            recentDishIds = todayDishIds,
            canCookDishIds = canCookIds,
            limit = 1,
        ).firstOrNull()
    }

    private fun nextMeal(now: LocalTime): MealType? {
        val breakfast = ReminderSlot.BREAKFAST
        val lunch = ReminderSlot.LUNCH
        val dinner = ReminderSlot.DINNER
        return when {
            now.isBefore(LocalTime.of(breakfast.hour, breakfast.minute)) -> MealType.BREAKFAST
            now.isBefore(LocalTime.of(lunch.hour, lunch.minute)) -> MealType.LUNCH
            now.isBefore(LocalTime.of(dinner.hour, dinner.minute)) -> MealType.DINNER
            else -> null
        }
    }

    private fun expiringItems(fridge: List<FridgeItem>, today: LocalDate): List<FridgeItem> {
        val limit = today.toEpochDay() + 3
        return fridge
            .filter { item ->
                val day = item.expiresOnEpochDay ?: return@filter false
                day <= limit
            }
            .sortedBy { it.expiresOnEpochDay }
    }

    private fun buildAlerts(
        entries: List<MealEntry>,
        dishesById: Map<Long, Dish>,
        members: List<Member>,
    ): List<FamilyAlertPreview> {
        if (members.isEmpty()) return emptyList()
        val alerts = mutableListOf<FamilyAlertPreview>()
        entries.forEach { entry ->
            val dish = dishesById[entry.dishId] ?: return@forEach
            members.forEach { member ->
                val hit = conflictsFor(dish, listOf(member))
                if (hit.isNotEmpty()) {
                    alerts += FamilyAlertPreview(
                        memberName = member.name,
                        dishName = dish.name,
                        reason = hit.joinToString("、") { it.reason },
                    )
                }
            }
        }
        return alerts.distinctBy { "${it.memberName}-${it.dishName}-${it.reason}" }
    }
}
