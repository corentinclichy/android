package com.riangle.nimbra.model

import com.riangle.nimbra.core.ThreadAction
import com.riangle.nimbra.core.ThreadRow

// Threads read, unread or starred here while a listing was on its way.

/**
 * A thread marked read or unread, or starred or not, here. A listing read from the engine
 * before it had the change brings the row as it was, and would undo on screen what was just
 * done: the change is made again on what such a listing brings ([keepingChanged]).
 */
internal class ChangedRow(val thread: ThreadKey, val change: (ThreadRow) -> ThreadRow, val atMs: Long) {
    /** When the engine had it, in [AppModel.listingTurn]s; null until it answers. */
    var hadAt: Long? = null
}

/** What [this] changes of a row that stays listed; null for the others. */
internal val ThreadAction.rowChange: ((ThreadRow) -> ThreadRow)?
    get() = when (this) {
        ThreadAction.MARK_READ -> { row -> row.copy(unread = false) }
        ThreadAction.MARK_UNREAD -> { row -> row.copy(unread = true) }
        ThreadAction.STAR -> { row -> row.copy(starred = true) }
        ThreadAction.UNSTAR -> { row -> row.copy(starred = false) }
        else -> null
    }

/** The turn of a listing about to be read, given back to [keepingOutLeft] with what it brings. */
internal fun AppModel.startListing(): Long = ++listingTurn

/** [action] is shown on [threads] and about to go to the engine; each is then [hadChange] or [forgetChange]. */
internal fun AppModel.noteChanged(threads: List<ThreadKey>, action: ThreadAction): List<ChangedRow> {
    val now = upkeep.now()
    // No listing is that long on its way: one read since has the change.
    changed.removeAll { it.hadAt != null && now - it.atMs >= LEFT_KEPT_MS }
    val change = action.rowChange ?: return emptyList()
    return threads.map { ChangedRow(it, change, now) }.also { changed += it }
}

/** The engine has [row]: a listing read from now on does too. */
internal fun AppModel.hadChange(row: ChangedRow) {
    row.hadAt = ++listingTurn
}

/** [row] was refused, or never sent: listings show what they bring. */
internal fun AppModel.forgetChange(row: ChangedRow) {
    changed.remove(row)
}

/** [rows], as [listing] brings them, with what was changed here after it was read, at [since]. */
internal fun AppModel.keepingChanged(rows: List<ThreadRow>, listing: ListingKey, since: Long): List<ThreadRow> {
    val later = changed.filter { change -> change.hadAt.let { it == null || it > since } }.groupBy { it.thread }
    if (later.isEmpty()) return rows
    return rows.map { row ->
        later[ThreadKey(row.accountId ?: listing.accountId, row.id)].orEmpty().fold(row) { now, it -> it.change(now) }
    }
}
