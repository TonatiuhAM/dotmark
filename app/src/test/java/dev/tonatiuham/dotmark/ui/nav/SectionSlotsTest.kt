package dev.tonatiuham.dotmark.ui.nav

import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * The pure mapping of a screen to its place in each form (spec 17 §3.2, §3.3, §4.3; UI-SPEC R-4, ADR-230, ADR-232): the
 * slide rank that decides which way the list moves, the slot the pill sits on, and the motion of a change.
 */
class SectionSlotsTest {
    private val pendientes = Screen.Entries(ListScreen.PENDIENTES)
    private val notas = Screen.Entries(ListScreen.NOTAS)
    private val terminadas = Screen.Entries(ListScreen.TERMINADAS)
    private val migradas = Screen.Entries(ListScreen.MIGRADAS)
    private val canceladas = Screen.Entries(ListScreen.CANCELADAS)
    private val day = Screen.Day(LocalDate.of(2026, 12, 1))

    @Test
    fun onOnePaneTheRankFollowsTheCapsuleThenTheMasOptions() {
        val ranks = listOf(pendientes, notas, terminadas, migradas, canceladas, Screen.Ritual)
            .map { slideRank(it, NavForm.ONE_PANE) }
        assertEquals(listOf(0, 1, 2, 3, 4, 5), ranks)
    }

    @Test
    fun onTheSidebarTheRankFollowsThePantallasRows() {
        val ranks = listOf(pendientes, terminadas, migradas, canceladas, notas, Screen.Ritual)
            .map { slideRank(it, NavForm.SIDEBAR) }
        assertEquals(listOf(0, 1, 2, 3, 4, 5), ranks)
    }

    @Test
    fun aDayAndTheSettingsHaveNoRankInEitherForm() {
        NavForm.entries.forEach { form ->
            assertNull(slideRank(day, form))
            assertNull(slideRank(Screen.Settings, form))
        }
    }

    @Test
    fun onOnePaneTheMasOptionsAndTheRitualPutThePillOnMas() {
        val slots = listOf(pendientes, notas, terminadas, migradas, canceladas, Screen.Ritual)
            .map { pillSlot(it, NavForm.ONE_PANE) }
        // The ritual case is the unit test of ADR-232: on one pane the ritual shows no capsule, so only the mapping proves it.
        assertEquals(listOf(0, 1, 2, 3, 3, 3), slots)
    }

    @Test
    fun onTheSidebarThePillSlotIsTheRank() {
        listOf(pendientes, notas, terminadas, migradas, canceladas, Screen.Ritual).forEach {
            assertEquals(slideRank(it, NavForm.SIDEBAR), pillSlot(it, NavForm.SIDEBAR))
        }
    }

    @Test
    fun aDayAndTheSettingsHaveNoPillInEitherForm() {
        NavForm.entries.forEach { form ->
            assertNull(pillSlot(day, form))
            assertNull(pillSlot(Screen.Settings, form))
        }
    }

    @Test
    fun goingLowerSlidesFromBelowAndGoingHigherFromAbove() {
        assertEquals(SectionMotion.SLIDE_FROM_BELOW, sectionMotion(pendientes, notas, NavForm.ONE_PANE, reduceMotion = false))
        assertEquals(SectionMotion.SLIDE_FROM_ABOVE, sectionMotion(notas, pendientes, NavForm.ONE_PANE, reduceMotion = false))
        assertEquals(SectionMotion.SLIDE_FROM_BELOW, sectionMotion(migradas, Screen.Ritual, NavForm.ONE_PANE, reduceMotion = false))
        assertEquals(SectionMotion.SLIDE_FROM_ABOVE, sectionMotion(Screen.Ritual, pendientes, NavForm.SIDEBAR, reduceMotion = false))
    }

    @Test
    fun theSameChangeSlidesTheOtherWayOnTheOtherForm() {
        // R-4, ADR-230: "lower" is read in the order of the form shown.
        assertEquals(SectionMotion.SLIDE_FROM_BELOW, sectionMotion(notas, terminadas, NavForm.ONE_PANE, reduceMotion = false))
        assertEquals(SectionMotion.SLIDE_FROM_ABOVE, sectionMotion(notas, terminadas, NavForm.SIDEBAR, reduceMotion = false))
    }

    @Test
    fun aChangeToOrFromANonSectionOrToTheSameScreenFades() {
        NavForm.entries.forEach { form ->
            assertEquals(SectionMotion.FADE, sectionMotion(pendientes, day, form, reduceMotion = false))
            assertEquals(SectionMotion.FADE, sectionMotion(day, pendientes, form, reduceMotion = false))
            assertEquals(SectionMotion.FADE, sectionMotion(notas, Screen.Settings, form, reduceMotion = false))
            assertEquals(SectionMotion.FADE, sectionMotion(Screen.Settings, notas, form, reduceMotion = false))
            assertEquals(SectionMotion.FADE, sectionMotion(notas, notas, form, reduceMotion = false))
        }
    }

    @Test
    fun withReduceMotionEveryChangeIsTheReducedFade() {
        NavForm.entries.forEach { form ->
            listOf(pendientes to notas, notas to pendientes, pendientes to day, Screen.Settings to notas, notas to notas)
                .forEach { (from, to) ->
                    assertEquals(SectionMotion.FADE_REDUCED, sectionMotion(from, to, form, reduceMotion = true))
                }
        }
    }
}
