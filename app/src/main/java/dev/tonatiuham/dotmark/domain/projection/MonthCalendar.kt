package dev.tonatiuham.dotmark.domain.projection

import java.time.LocalDate
import java.time.YearMonth

/** RED stub of the Fechas calendar rules (C-01, ADR-208); the real rules arrive in the GREEN commit. */
fun monthWeeks(month: YearMonth): List<List<LocalDate?>> = emptyList()

fun previousMonthWithEntries(index: List<MonthGroup>, month: YearMonth): YearMonth? = null

fun nextMonthWithEntries(index: List<MonthGroup>, month: YearMonth): YearMonth? = null

fun initialMonth(shownDay: LocalDate?, index: List<MonthGroup>): YearMonth? = null

fun daysIn(index: List<MonthGroup>, month: YearMonth): Set<LocalDate> = emptySet()
