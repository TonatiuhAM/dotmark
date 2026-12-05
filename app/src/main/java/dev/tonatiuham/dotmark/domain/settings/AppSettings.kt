package dev.tonatiuham.dotmark.domain.settings

import java.time.LocalDate
import java.time.LocalTime

/**
 * The three daily review notifications of spec 13 section 2, each with its default time. Pure Kotlin so the
 * domain stays free of Android types.
 */
enum class NotificationKind(val defaultTime: LocalTime) {
    /** Morning migration ritual, 9:00. */
    RITUAL(LocalTime.of(9, 0)),

    /** Afternoon review, 14:00. */
    AFTERNOON(LocalTime.of(14, 0)),

    /** Night review, 19:00. */
    NIGHT(LocalTime.of(19, 0)),
}

/** One notification of spec 15 section 2: switched on or off and the time of day it is sent. */
data class NotificationSetting(
    val kind: NotificationKind,
    val enabled: Boolean = true,
    val time: LocalTime = kind.defaultTime,
)

/** Allowed number of recently finished tasks shown on the home (spec 15 section 2); 0 hides the block. */
val RECENT_DONE_RANGE: IntRange = 0..20

/**
 * Every option of spec 15 section 2 plus the date of the last completed ritual (spec 10), with their spec
 * defaults. Lives in the local preferences and never in the markdown file. The active file and the recents are
 * not here: they keep their own accessors on the store (spec 04 section 5).
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.AUTOMATIC,
    val accent: Accent = Accent.MAUVE,
    val leftHanded: Boolean = false,
    val notifications: List<NotificationSetting> = NotificationKind.entries.map { NotificationSetting(it) },
    val showNotes: Boolean = true,
    val recentDoneCount: Int = 5,
    val lastRitualDate: LocalDate? = null,
) {
    /** The setting of [kind]; every kind is always present in [notifications]. */
    fun notification(kind: NotificationKind): NotificationSetting =
        notifications.first { it.kind == kind }
}
