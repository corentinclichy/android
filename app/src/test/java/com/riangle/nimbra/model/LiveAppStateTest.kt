package com.riangle.nimbra.model

import androidx.compose.runtime.snapshots.Snapshot
import com.riangle.nimbra.core.Mailbox
import com.riangle.nimbra.model.FakeEngine.Companion.row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LiveAppStateTest {
    private val key = ListingKey("g1", Mailbox.Inbox)
    private val before = AppData(
        phase = Phase.SignedIn,
        allAccounts = listOf(FakeEngine.gmail),
        accountId = "g1",
        listings = mapOf(key to Listing(listOf(row("t1")))),
    )

    /** How many of its fields [change] writes. */
    private fun LiveAppState.writes(change: LiveAppState.() -> Unit): Int {
        var count = 0
        val snapshot = Snapshot.takeMutableSnapshot(writeObserver = { count++ })
        snapshot.enter { change() }
        snapshot.apply().check()
        snapshot.dispose()
        return count
    }

    @Test fun everyFieldSaysWhatTheModelKeeps() {
        val now = before.copy(
            allAccounts = listOf(FakeEngine.gmail.copy(off = true), FakeEngine.gmail.copy(id = "g2")), accountId = "g2", activeSpace = "s1",
            isOffline = true, hasNetwork = false, unread = mapOf("g2" to mapOf("INBOX" to 3)), showsSettings = true, spaceLandings = 2,
        )
        val live = LiveAppState(before)
        live.show(now)
        val getters = AppState::class.java.methods.filter { it.parameterCount == 0 && (it.name.startsWith("get") || it.name.startsWith("is") || it.name.startsWith("has")) }
        assert(getters.size > 70)
        for (getter in getters) assertEquals(getter.name, getter.invoke(now), getter.invoke(live))
    }

    @Test fun aChangeTellsOnlyItsOwnField() {
        val live = LiveAppState(before)
        assertEquals(1, live.writes { show(before.copy(queuedChanges = mapOf("g1" to 4))) })
    }

    @Test fun equalRowsReadAgainChangeNothing() {
        val live = LiveAppState(before)
        val listed = live.listings
        val again = before.copy(listings = mapOf(key to Listing(listOf(row("t1")))))
        assertEquals(0, live.writes { show(again) })
        assertSame(listed, live.listings)
    }
}
