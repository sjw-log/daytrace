package com.daytrace.app.ui

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** "12월 1일 화요일" — the app is Korean-only for now (PLAN.md: no English support). */
fun formatKoreanDate(date: LocalDate): String =
    "${date.monthNumber}월 ${date.dayOfMonth}일 ${date.dayOfWeek.koreanName()}"

/** Relative for nearby days ("오늘", "내일", "어제"), otherwise "12월 3일 (목)". */
fun formatShortDate(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "오늘"
    today.plus(1, DateTimeUnit.DAY) -> "내일"
    today.minus(1, DateTimeUnit.DAY) -> "어제"
    else -> "${date.monthNumber}월 ${date.dayOfMonth}일 (${date.dayOfWeek.koreanName().first()})"
}

/** 24-hour "09:05". */
fun formatTime(time: LocalTime): String =
    "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"

fun formatTimeRange(start: LocalTime, end: LocalTime?): String =
    if (end == null) formatTime(start) else "${formatTime(start)}–${formatTime(end)}"

fun DayOfWeek.koreanName(): String = when (this) {
    DayOfWeek.MONDAY -> "월요일"
    DayOfWeek.TUESDAY -> "화요일"
    DayOfWeek.WEDNESDAY -> "수요일"
    DayOfWeek.THURSDAY -> "목요일"
    DayOfWeek.FRIDAY -> "금요일"
    DayOfWeek.SATURDAY -> "토요일"
    DayOfWeek.SUNDAY -> "일요일"
    else -> error("Unknown day of week: $this")
}
