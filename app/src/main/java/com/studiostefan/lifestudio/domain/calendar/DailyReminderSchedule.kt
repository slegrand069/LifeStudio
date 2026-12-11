package com.studiostefan.lifestudio.domain.calendar

import com.studiostefan.lifestudio.core.data.DailyReminderSettings
import java.time.LocalDateTime
import java.time.LocalDate

object DailyReminderSchedule {
    fun shouldNotify(settings: DailyReminderSettings, date: LocalDate): Boolean =
        settings.enabled && date.dayOfWeek.value in settings.weekdays

    fun nextTrigger(settings: DailyReminderSettings, now: LocalDateTime): LocalDateTime? {
        if (!settings.enabled || settings.weekdays.isEmpty()) return null
        return (0L..7L).asSequence().map { now.toLocalDate().plusDays(it) }
            .filter { it.dayOfWeek.value in settings.weekdays }
            .map { it.atTime(settings.hour, settings.minute) }
            .firstOrNull { it.isAfter(now) }
    }
}
