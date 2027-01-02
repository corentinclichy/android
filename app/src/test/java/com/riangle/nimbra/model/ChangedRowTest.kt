package com.riangle.nimbra.model

import com.riangle.nimbra.core.AllInboxesPage
import com.riangle.nimbra.core.LabelCount
import com.riangle.nimbra.core.Mailbox
import com.riangle.nimbra.core.NimbraException
import com.riangle.nimbra.core.ThreadAction
import com.riangle.nimbra.engine.EngineHost
import com.riangle.nimbra.engine.MailEngine
import com.riangle.nimbra.engine.OAuthConfig
import com.riangle.nimbra.model.FakeEngine.Companion.gmail
import com.riangle.nimbra.model.FakeEngine.Companion.imap
import com.riangle.nimbra.model.FakeEngine.Companion.row
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * A thread read or starred here while its listing is on its way, read from the engine before
 * the change: the listing lands with the change kept.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChangedRowTest {
    private val inbox = ListingKey("i1", Mailbox.Inbox)
    private val a = ThreadKey("i1", "a")

    /** Runs the engine's calls where they are made, so a test can act in the middle of one. */
    private object InPlace : CoroutineDispatcher() {
        override fun dispatch(context: CoroutineContext, block: Runnable) = block.run()
    }

    private val base = FakeEngine(listOf(imap)).also { it.cached[inbox] = listOf(row("a", unread = true), row("b", unread = true)) }

    /** Runs once, after a refresh read its rows and before it hands them over. */
    private var meanwhile: (suspend () -> Unit)? = null

    private fun act() {
        val now = meanwhile ?: return
        meanwhile = null
        runBlocking { now() }
    }

    private fun model(scope: TestScope): AppModel {
        val engine = object : MailEngine by base {
            override fun counts(accountId: String, labelIds: List<String>): List<LabelCount> {
                act()
                return base.counts(accountId, labelIds)
            }

            override fun allInboxes(perAccount: UInt): AllInboxesPage = base.allInboxes(perAccount).also { act() }
        }
        return AppModel(
            open = { EngineHost(engine, OAuthConfig.make("", "", "x"), InPlace, functions = FakeFunctions()) },
            scope = TestScope(UnconfinedTestDispatcher(scope.testScheduler)),
            upkeep = Upkeep(now = { 1_800_000_000_000L }, sleep = {}),
        ).also { it.start() }
    }

    private fun AppModel.row(id: String, key: ListingKey = inbox) = state.value.listings[key]!!.threads.first { it.id == id }

    /** Refreshes the inbox, [change] made on the way; says it was. */
    private suspend fun AppModel.refreshing(key: ListingKey = inbox, change: suspend () -> Unit) {
        meanwhile = change
        refreshListing(key)
        assertNull("changed on the way", meanwhile)
    }

    @Test fun aThreadReadDuringARefreshStaysRead() = runTest {
        val model = model(this)
        model.refreshing { model.markRead(a) }
        assertEquals(false to true, model.row("a").unread to model.row("b").unread)
    }

    @Test fun aThreadStarredDuringARefreshStaysStarred() = runTest {
        val model = model(this)
        model.refreshing { model.toggleStar(a) }
        assertEquals(true to false, model.row("a").starred to model.row("b").starred)
    }

    @Test fun theLastOfTwoChangesIsKept() = runTest {
        val model = model(this)
        model.refreshing {
            model.markRead(a)
            model.markUnread(a)
        }
        assertEquals(true, model.row("a").unread)
    }

    @Test fun manyReadAtOnceDuringARefreshStayRead() = runTest {
        val model = model(this)
        model.refreshing { model.runBulk(BulkAction.Apply(ThreadAction.MARK_READ), listOf(a, ThreadKey("i1", "b"))) }
        assertEquals(false to false, model.row("a").unread to model.row("b").unread)
    }

    @Test fun allInboxesKeepsItToo() = runTest {
        base.accountList = listOf(gmail, imap)
        base.allInboxRows = listOf(row("a", account = "i1", unread = true), row("g", account = "g1", unread = true))
        val model = model(this)
        model.showListing(ListingKey.allInboxes)
        model.refreshing(ListingKey.allInboxes) { model.markRead(a) }
        assertEquals(false to true, model.row("a", ListingKey.allInboxes).unread to model.row("g", ListingKey.allInboxes).unread)
    }

    @Test fun aRefusedChangeShowsWhatTheListingBrings() = runTest {
        val model = model(this)
        base.fail("apply", NimbraException.Failed("The server said no."))
        model.refreshing { model.markRead(a) }
        assertEquals(true, model.row("a").unread)
    }

    @Test fun aRefreshStartedAfterTheChangeSaysHowItIs() = runTest {
        val model = model(this)
        model.markRead(a)
        // A new reply came, or it was marked unread on another device.
        model.refreshListing(inbox)
        assertEquals(true, model.row("a").unread)
    }
}
