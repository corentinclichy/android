package com.riangle.nimbra.model

import com.riangle.nimbra.core.ThreadRow
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Threads under an overline in a mailbox's list, as the 11 frames group them (iOS:
 * ThreadGroup.swift): by how long ago they came, as the Mac groups them (TODAY, YESTERDAY,
 * THIS WEEK, LAST WEEK, then NOVEMBER and 2025), and by when they come back (TODAY, TOMORROW,
 * THIS WEEK, NEXT WEEK, LATER) in Snoozed and Reminders. The screen words each [Title].
 */
data class ThreadGroup(val title: Title, val threads: List<ThreadRow>) {
    sealed interface Title {
        data object Today : Title
        data object Yesterday : Title
        data object Tomorrow : Title
        data object ThisWeek : Title
        data object LastWeek : Title
        data object NextWeek : Title
        data object Later : Title

        /** A month of this year. */
        data class InMonth(val month: Month) : Title

        /** An earlier year. */
        data class InYear(val year: Int) : Title
    }

    /** How a list groups its threads. */
    enum class Kind {
        /** By how long ago each came: today, yesterday, this week, last week, a month of this year, an earlier year. */
        Past,

        /** By when each comes back: today, tomorrow, this week, next week, later. */
        Upcoming,
    }

    companion object {
        /** The threads in order, under their overlines; [date] is when each is placed. */
        fun group(
            threads: List<ThreadRow>,
            kind: Kind,
            date: (ThreadRow) -> Long = { it.timestampMs },
            now: Instant = Instant.now(),
            zone: ZoneId = ZoneId.systemDefault(),
            locale: Locale = Locale.getDefault(),
        ): List<ThreadGroup> {
            val groups = LinkedHashMap<Title, MutableList<ThreadRow>>()
            for (thread in threads) {
                groups.getOrPut(title(date(thread), kind, now, zone, locale)) { mutableListOf() }.add(thread)
            }
            return groups.map { (title, rows) -> ThreadGroup(title, rows) }
        }

        /**
         * The Inbox's threads as it lists them: with Starred first on (Settings › Appearance)
         * and a thread starred, the starred ones above the rest without groups, as the Mac
         * does; otherwise the groups alone.
         */
        fun inbox(
            threads: List<ThreadRow>,
            starredFirst: Boolean,
            now: Instant = Instant.now(),
            zone: ZoneId = ZoneId.systemDefault(),
            locale: Locale = Locale.getDefault(),
        ): InboxLayout {
            if (!starredFirst || threads.none { it.starred }) {
                return InboxLayout(starred = null, groups = group(threads, Kind.Past, now = now, zone = zone, locale = locale))
            }
            return InboxLayout(
                starred = threads.filter { it.starred },
                groups = group(threads.filter { !it.starred }, Kind.Past, now = now, zone = zone, locale = locale),
            )
        }

        private fun title(ms: Long, kind: Kind, now: Instant, zone: ZoneId, locale: Locale): Title {
            val day = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
            val today = now.atZone(zone).toLocalDate()
            val firstDay: DayOfWeek = WeekFields.of(locale).firstDayOfWeek
            fun weekStart(date: LocalDate) = date.with(TemporalAdjusters.previousOrSame(firstDay))
            val sameWeek = weekStart(day) == weekStart(today)
            return when (kind) {
                Kind.Past -> when {
                    // Or ahead: a sender's clock running fast.
                    day >= today -> Title.Today
                    day == today.minusDays(1) -> Title.Yesterday
                    sameWeek -> Title.ThisWeek
                    weekStart(day) == weekStart(today).minusWeeks(1) -> Title.LastWeek
                    day.year == today.year -> Title.InMonth(day.month)
                    else -> Title.InYear(day.year)
                }
                Kind.Upcoming -> when {
                    day == today -> Title.Today
                    day == today.plusDays(1) -> Title.Tomorrow
                    sameWeek -> Title.ThisWeek
                    weekStart(day) == weekStart(today).plusWeeks(1) -> Title.NextWeek
                    else -> Title.Later
                }
            }
        }
    }
}

/**
 * How the Inbox lists its threads ([ThreadGroup.inbox]). [starred]: with Starred first, the
 * starred threads under STARRED, in the list's order; [groups] are then the rest, under
 * EVERYTHING ELSE. Null: no sections, the groups are all.
 */
data class InboxLayout(val starred: List<ThreadRow>?, val groups: List<ThreadGroup>)
