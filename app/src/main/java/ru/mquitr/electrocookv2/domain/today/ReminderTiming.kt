package ru.mquitr.electrocookv2.domain.today

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** Календарная дата хранится отдельно от UTC-времени для смены часового пояса. */
object ReminderTiming {
    const val MAX_RETRIES = 3
    const val RETRY_DELAY_MINUTES = 15L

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

    fun retryAt(
        now: ZonedDateTime,
        scheduledDate: LocalDate?,
        sentDates: Set<LocalDate>,
        retriesAlreadyScheduled: Int
    ): ZonedDateTime? {
        if (retriesAlreadyScheduled !in 0 until MAX_RETRIES ||
            !maySend(now, scheduledDate, sentDates)
        ) return null
        return now.plusMinutes(RETRY_DELAY_MINUTES)
            .takeIf { it.toLocalDate() == scheduledDate }
    }

    fun keepRetry(
        now: ZonedDateTime,
        scheduledDate: LocalDate?,
        scheduledMillis: Long,
        retriesAlreadyScheduled: Int,
        sentDates: Set<LocalDate>
    ): Boolean =
        retriesAlreadyScheduled in 1..MAX_RETRIES &&
            scheduledMillis > 0L &&
            maySend(now, scheduledDate, sentDates) &&
            Instant.ofEpochMilli(scheduledMillis).atZone(now.zone).toLocalDate() == scheduledDate

    fun maySend(now: ZonedDateTime, scheduledDate: LocalDate?, sentDates: Set<LocalDate>): Boolean =
        scheduledDate != null && scheduledDate == now.toLocalDate() && scheduledDate !in sentDates
}
