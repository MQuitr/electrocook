package ru.mquitr.electrocookv2.domain.today

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** Календарная дата хранится отдельно от UTC-времени для смены часового пояса. */
object ReminderTiming {
    fun firstDate(now: ZonedDateTime, time: LocalTime): LocalDate {
        val today = now.toLocalDate()
        return if (today.atTime(time).atZone(now.zone).isAfter(now)) today else today.plusDays(1)
    }

    fun nextDate(
        now: ZonedDateTime,
        time: LocalTime,
        pendingDate: LocalDate?,
        sentDates: Set<LocalDate>
    ): LocalDate {
        val today = now.toLocalDate()
        var target = pendingDate?.coerceIn(today, today.plusDays(1)) ?: firstDate(now, time)
        while (target in sentDates) target = target.plusDays(1)
        return target
    }

    fun maySend(now: ZonedDateTime, scheduledDate: LocalDate?, sentDates: Set<LocalDate>): Boolean =
        scheduledDate != null && scheduledDate == now.toLocalDate() && scheduledDate !in sentDates
}
