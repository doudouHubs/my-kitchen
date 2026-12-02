package com.jiating.caidan.domain

import java.time.LocalDate

object WeekCalendar {
    private val shortLabels = listOf("一", "二", "三", "四", "五", "六", "日")
    private val fullLabels = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    fun mondayOf(date: LocalDate): LocalDate =
        date.minusDays((date.dayOfWeek.value - 1).toLong())

    fun thisWeekStart(today: LocalDate = LocalDate.now()): LocalDate = mondayOf(today)

    fun daysOf(weekStart: LocalDate): List<LocalDate> =
        (0..6).map { weekStart.plusDays(it.toLong()) }

    fun formatMonthDay(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

    fun formatRange(weekStart: LocalDate): String {
        val end = weekStart.plusDays(6)
        return "${formatMonthDay(weekStart)}至${formatMonthDay(end)}"
    }

    fun weekdayShort(date: LocalDate): String = shortLabels[date.dayOfWeek.value - 1]

    fun weekdayFull(date: LocalDate): String = fullLabels[date.dayOfWeek.value - 1]

    /**
     * 今天已经有菜时停在今天。今天空着、同周其他天有菜时，打开最先安排的那一天，
     * 这样第一次打开就能看到示例菜单。
     */
    fun defaultSelectedDate(
        today: LocalDate,
        weekStart: LocalDate,
        plannedDays: Set<Int>,
    ): LocalDate {
        val weekEnd = weekStart.plusDays(6)
        val todayInWeek = !today.isBefore(weekStart) && !today.isAfter(weekEnd)
        if (todayInWeek && today.dayOfWeek.value in plannedDays) return today
        val first = plannedDays.minOrNull()
        if (first != null) return weekStart.plusDays((first - 1).toLong())
        return if (todayInWeek) today else weekStart
    }
}

class WeekSelection(initial: LocalDate = WeekCalendar.thisWeekStart()) {
    private val week = kotlinx.coroutines.flow.MutableStateFlow(WeekCalendar.mondayOf(initial))
    val weekStart: kotlinx.coroutines.flow.StateFlow<LocalDate> = week

    fun current(): LocalDate = week.value

    fun select(date: LocalDate) {
        week.value = WeekCalendar.mondayOf(date)
    }
}
