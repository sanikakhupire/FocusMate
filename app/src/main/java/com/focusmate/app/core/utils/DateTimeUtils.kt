package com.focusmate.app.core.utils

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object DateTimeUtils {
    fun startOfTodayMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun startOfDaysAgoMillis(daysAgo: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDate.now(zoneId).minusDays(daysAgo).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun toLocalDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
    }
}
