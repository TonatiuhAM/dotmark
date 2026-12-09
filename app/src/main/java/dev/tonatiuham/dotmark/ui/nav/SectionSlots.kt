package dev.tonatiuham.dotmark.ui.nav

import dev.tonatiuham.dotmark.ui.Screen

/** The form the navigation controls take: the capsule of one pane or the sidebar of two panes (spec 17 §3.2, §3.3). */
enum class NavForm { ONE_PANE, SIDEBAR }

/** The place of [screen] in the order of [form], or null when it is not a section. */
fun slideRank(screen: Screen, form: NavForm): Int? = null

/** The segment or row the pill sits on for [screen] in [form], or null (no pill). */
fun pillSlot(screen: Screen, form: NavForm): Int? = null

/** How the content changes from one screen to another (spec 17 §4.3). */
enum class SectionMotion { SLIDE_FROM_BELOW, SLIDE_FROM_ABOVE, FADE, FADE_REDUCED }

/** The motion of a change from [from] to [to] on [form]. */
fun sectionMotion(from: Screen, to: Screen, form: NavForm, reduceMotion: Boolean): SectionMotion = SectionMotion.FADE
