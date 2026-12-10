package ru.mquitr.electrocookv2.domain.today

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimingTest {
    private val zone = ZoneId.of("Europe/Helsinki")
    private val day = LocalDate.of(2026, 12, 10)
    private val time = LocalTime.of(14, 0)
    private fun at(hour: Int, minute: Int = 0) = day.atTime(hour, minute).atZone(zone)

    @Test fun firstScheduleBeforeAndAfterTime() {
        assertEquals(day, ReminderTiming.firstDate(at(13, 59), time))
        assertEquals(day.plusDays(1), ReminderTiming.firstDate(at(14), time))
        assertEquals(day.plusDays(1), ReminderTiming.firstDate(at(16), time))
    }

    @Test fun restartKeepsOverdueReminderToday() {
        assertEquals(day, ReminderTiming.nextDate(at(15), time, day, emptySet()))
    }

    @Test fun completedReminderIsNotScheduledAgain() {
        assertEquals(day.plusDays(1), ReminderTiming.nextDate(at(13), time, day, setOf(day)))
        assertFalse(ReminderTiming.maySend(at(14), day, setOf(day)))
    }

    @Test fun tomorrowScheduleIsNotMovedEarlierOnRestart() {
        assertEquals(day.plusDays(1), ReminderTiming.nextDate(at(10), time, day.plusDays(1), emptySet()))
    }

    @Test fun staleDateDoesNotSendYesterdayNotification() {
        val yesterday = day.minusDays(1)
        assertFalse(ReminderTiming.maySend(at(15), yesterday, emptySet()))
        assertEquals(day, ReminderTiming.nextDate(at(15), time, yesterday, emptySet()))
    }

    @Test fun newDayAllowsReminderAgain() {
        assertTrue(ReminderTiming.maySend(at(14), day, setOf(day.minusDays(1))))
        assertFalse(ReminderTiming.maySend(at(14), null, emptySet()))
    }

    @Test fun clockMovedBackDoesNotRepeatRecordedDates() {
        assertEquals(day.plusDays(2), ReminderTiming.nextDate(at(13), time, day, setOf(day, day.plusDays(1))))
        assertTrue(ReminderTiming.maySend(at(14), day, setOf(day.plusDays(5))))
    }

    @Test fun newTimeZoneUsesLocalCalendarDate() {
        val inOtherZone = ZonedDateTime.of(day, LocalTime.of(14, 5), ZoneId.of("Asia/Yekaterinburg"))
        assertEquals(day, ReminderTiming.nextDate(inOtherZone, time, day, emptySet()))
        assertTrue(ReminderTiming.maySend(inOtherZone, day, emptySet()))
    }
}
