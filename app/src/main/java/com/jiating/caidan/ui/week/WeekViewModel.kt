package com.jiating.caidan.ui.week

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jiating.caidan.data.CopyWeekResult
import com.jiating.caidan.data.GenerateResult
import com.jiating.caidan.data.MealRepository
import com.jiating.caidan.domain.Dish
import com.jiating.caidan.domain.MealEntry
import com.jiating.caidan.domain.MealType
import com.jiating.caidan.domain.Member
import com.jiating.caidan.domain.PlanConflict
import com.jiating.caidan.domain.WeekCalendar
import com.jiating.caidan.domain.WeekSelection
import com.jiating.caidan.domain.collectPlanConflicts
import com.jiating.caidan.ui.common.UserMessage
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeekUi(
    val familyName: String,
    val weekStart: LocalDate,
    val today: LocalDate,
    val selectedDate: LocalDate,
    val members: List<Member>,
    val dishes: List<Dish>,
    val entries: List<MealEntry>,
    val conflicts: List<PlanConflict>,
    val defaultServings: Int,
)

sealed interface WeekEvent {
    data class Message(val message: UserMessage) : WeekEvent
    data object OpenShopping : WeekEvent
}

class WeekViewModel(
    private val repository: MealRepository,
    private val weekSelection: WeekSelection,
) : ViewModel() {
    private val pickedDay = MutableStateFlow<Long?>(null)
    private val _events = MutableSharedFlow<WeekEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()
    private val _generating = MutableStateFlow(false)
    val generating = _generating

    val ui = weekSelection.weekStart.flatMapLatest { start ->
        combine(
            repository.observeSettings(),
            repository.observeMembers(),
            repository.observeDishes(),
            repository.observeEntries(start),
            pickedDay,
        ) { settings, members, dishes, entries, picked ->
            val today = LocalDate.now()
            val selected = resolveSelected(today, start, entries, picked)
            val dishesById = dishes.associateBy { it.id }
            WeekUi(
                familyName = settings.familyName,
                weekStart = start,
                today = today,
                selectedDate = selected,
                members = members,
                dishes = dishes,
                entries = entries,
                conflicts = collectPlanConflicts(entries, dishesById, members),
                defaultServings = settings.defaultServings,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectDate(date: LocalDate) {
        pickedDay.value = date.toEpochDay()
    }

    fun shiftWeek(deltaWeeks: Long) {
        weekSelection.select(weekSelection.current().plusWeeks(deltaWeeks))
    }

    fun backToToday() {
        val today = LocalDate.now()
        weekSelection.select(today)
        pickedDay.value = today.toEpochDay()
    }

    fun addDish(date: LocalDate, meal: MealType, dishId: Long) {
        viewModelScope.launch {
            val servings = ui.value?.defaultServings ?: 3
            repository.addMeal(date, meal, dishId, servings)
        }
    }

    fun removeEntry(id: Long) {
        viewModelScope.launch { repository.removeEntry(id) }
    }

    fun setServings(id: Long, servings: Int) {
        viewModelScope.launch { repository.setServings(id, servings) }
    }

    fun copyLastWeek() {
        viewModelScope.launch {
            val start = weekSelection.current()
            when (val result = repository.copyWeek(start.minusWeeks(1), start)) {
                CopyWeekResult.SourceEmpty -> _events.emit(WeekEvent.Message(UserMessage.LastWeekEmpty))
                is CopyWeekResult.Copied -> _events.emit(WeekEvent.Message(UserMessage.Copied(result.count)))
            }
        }
    }

    fun clearWeek() {
        viewModelScope.launch {
            val removed = repository.clearWeek(weekSelection.current())
            val message = if (removed == 0) UserMessage.WeekAlreadyEmpty else UserMessage.WeekCleared
            _events.emit(WeekEvent.Message(message))
        }
    }

    fun generateShopping() {
        if (_generating.value) return
        viewModelScope.launch {
            _generating.value = true
            try {
                when (repository.generateShopping(weekSelection.current())) {
                    GenerateResult.EmptyWeek -> _events.emit(WeekEvent.Message(UserMessage.WeekHasNoMeals))
                    is GenerateResult.Done -> _events.emit(WeekEvent.OpenShopping)
                }
            } finally {
                _generating.value = false
            }
        }
    }

    private fun resolveSelected(
        today: LocalDate,
        weekStart: LocalDate,
        entries: List<MealEntry>,
        picked: Long?,
    ): LocalDate {
        if (picked != null) {
            val date = LocalDate.ofEpochDay(picked)
            val end = weekStart.plusDays(6)
            if (!date.isBefore(weekStart) && !date.isAfter(end)) return date
        }
        return WeekCalendar.defaultSelectedDate(
            today = today,
            weekStart = weekStart,
            plannedDays = entries.map { it.dayOfWeek }.toSet(),
        )
    }
}
