package com.mochaive.voteit.feature.profile

import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.Instant

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.KOREAN)
private val DATE_FORMAT = DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN)

/** PRD 7.2: 날짜는 오늘이면 "HH:mm", 그 외에는 "M월 d일". */
fun formatActivityDate(
    createdAt: Instant,
    now: Instant = Clock.System.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val created = java.time.Instant.ofEpochSecond(createdAt.epochSeconds, createdAt.nanosecondsOfSecond.toLong())
        .atZone(zone)
    val today = java.time.Instant.ofEpochSecond(now.epochSeconds).atZone(zone).toLocalDate()
    return if (created.toLocalDate() == today) created.format(TIME_FORMAT) else created.format(DATE_FORMAT)
}
