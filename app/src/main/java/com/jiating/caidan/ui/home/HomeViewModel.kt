package com.jiating.caidan.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.MealEntry
import com.jiating.caidan.domain.MealType
import com.jiating.caidan.domain.Member
import com.jiating.caidan.domain.WeekCalendar
import com.jiating.caidan.domain.conflictsFor
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TodayMealPreview(
    val meal: MealType,
    val dishNames: List<String>,
)

data class FamilyAlertPreview(
    val memberName: String,
    val dishName: String,
    val reason: String,
)

data class HomeUiState(
    val familyName: String = "",
    val todayLabel: String = "",
    val todayMeals: List<TodayMealPreview> = emptyList(),
    val weekEntryCount: Int = 0,
    val dishCount: Int = 0,
    val recentDishes: List<Dish> = emptyList(),
    val memberCount: Int = 0,
    val familyAlerts: List<FamilyAlertPreview> = emptyList(),
    val ready: Boolean = false,
)

class HomeViewModel(
    repository: MealRepository,
) : ViewModel() {
    private val today = LocalDate.now()
    private val weekStart = WeekCalendar.thisWeekStart(today)

    val ui = combine(
        repository.observeSettings(),
        repository.observeDishes(),
        repository.observeMembers(),
        repository.observeEntries(weekStart),
    ) { settings, dishes, members, entries ->
        val dishesById = dishes.associateBy { it.id }
        val todayEntries = entries.filter { it.dayOfWeek == today.dayOfWeek.value }
        val todayMeals = MealType.entries.mapNotNull { meal ->
            val names = todayEntries
                .filter { it.mealType == meal }
                .mapNotNull { dishesById[it.dishId]?.name }
            if (names.isEmpty()) null else TodayMealPreview(meal, names)
        }
        val alerts = buildAlerts(todayEntries, dishesById, members)
        HomeUiState(
            familyName = settings.familyName,
            todayLabel = "${WeekCalendar.weekdayFull(today)} · ${WeekCalendar.formatMonthDay(today)}",
            todayMeals = todayMeals,
            weekEntryCount = entries.size,
            dishCount = dishes.size,
            recentDishes = dishes.sortedByDescending { it.id }.take(3),
            memberCount = members.size,
            familyAlerts = alerts,
            ready = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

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
        return alerts.distinctBy { "${it.memberName}-${it.dishName}-${it.reason}" }.take(3)
    }
}
