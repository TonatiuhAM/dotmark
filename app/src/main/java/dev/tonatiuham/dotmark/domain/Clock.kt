package dev.tonatiuham.dotmark.domain

import java.time.LocalDate

/** Source of "today" for the domain layer; tests inject a fixed date (TEST-01). */
fun interface Clock {
    fun today(): LocalDate
}

object SystemClock : Clock {
    override fun today(): LocalDate = LocalDate.now()
}
