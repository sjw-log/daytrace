package com.daytrace.app.ui

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** "12월 1일 화요일" — the app is Korean-only for now (PLAN.md: no English support). */
fun formatKoreanDate(date: LocalDate): String =
    "${date.monthNumber}월 ${date.dayOfMonth}일 ${date.dayOfWeek.koreanName()}"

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
