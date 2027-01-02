package com.riangle.nimbra.model

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.riangle.nimbra.core.Account
import com.riangle.nimbra.core.InboxCategories
import com.riangle.nimbra.core.KnownOpenPgpKey
import com.riangle.nimbra.core.MailFilter
import com.riangle.nimbra.core.MailboxEntry
import com.riangle.nimbra.core.Preferences
import com.riangle.nimbra.core.ScheduledSend
import com.riangle.nimbra.core.SnoozedThread
import com.riangle.nimbra.core.Space
import com.riangle.nimbra.core.ThreadRow
import com.riangle.nimbra.design.ThemeColors
import com.riangle.nimbra.engine.MailError
import kotlin.reflect.KProperty

/** The state at one moment, which the model replaces at each change ([AppState] says what each field is). */
data class AppData(
    override val phase: Phase = Phase.Starting,
    override val allAccounts: List<Account> = emptyList(),
    override val accountId: String? = null,
    override val spaces: List<Space> = emptyList(),
    override val activeSpace: String = "",
    override val spaceAccountIds: List<String> = emptyList(),
    override val spaceDefaultAccount: String? = null,
    override val spaceLandings: Int = 0,
    override val split: InboxSplit? = null,
    override val categories: Map<String, InboxCategories> = emptyMap(),
    override val listings: Map<ListingKey, Listing> = emptyMap(),
    override val mailboxes: Map<String, List<MailboxEntry>> = emptyMap(),
    override val sharedFolders: Map<String, List<SharedFolder>> = emptyMap(),
    override val unread: Map<String, Map<String, Int>> = emptyMap(),
    override val totals: Map<String, Map<String, Int>> = emptyMap(),
    override val snoozes: Map<String, List<SnoozedThread>> = emptyMap(),
    override val showsEveryAccount: Boolean = false,
    override val inboxMergesAccounts: Boolean = false,
    override val inboxFilter: InboxFilter = InboxFilter.All,
    override val appearance: Appearance = Appearance.System,
    override val opened: Map<ThreadKey, OpenedThread> = emptyMap(),
    override val unreadable: Set<ThreadKey> = emptySet(),
    override val unreadableReasons: Map<ThreadKey, Words> = emptyMap(),
    override val preferences: Preferences? = null,
    override val readingOptions: ReadingOptions = ReadingOptions(),
    override val otherView: Set<String> = emptySet(),
    override val imagesAllowed: Set<String> = emptySet(),
    override val readerImagesFlipped: Set<ThreadKey> = emptySet(),
    override val toast: Toast? = null,
    override val selection: ThreadSelection? = null,
    override val isOffline: Boolean = false,
    override val hasNetwork: Boolean = true,
    override val isOfflineConfirmed: Boolean = false,
    override val lastShown: ListingKey? = null,
    override val signedOut: Set<String> = emptySet(),
    override val isSigningIn: Boolean = false,
    override val alert: MailError? = null,
    override val addingAccount: AddAccountStart? = null,
    override val search: SearchState = SearchState(),
    override val blockedSenders: Map<String, List<String>> = emptyMap(),
    override val waitingMail: List<ThreadRow> = emptyList(),
    override val gatekeeperOn: Map<String, Boolean> = emptyMap(),
    override val templates: TemplatesState = TemplatesState(),
    override val filters: Map<String, List<MailFilter>> = emptyMap(),
    override val filterForm: FilterForm? = null,
    override val notifications: NotificationsState = NotificationsState(),
    override val composer: Composer? = null,
    override val switchingAccounts: Set<String> = emptySet(),
    override val outbox: List<OutboxItem> = emptyList(),
    override val waitingMessages: Map<String, Int> = emptyMap(),
    override val queuedChanges: Map<String, Int> = emptyMap(),
    override val scheduledSends: Map<String, List<ScheduledSend>> = emptyMap(),
    override val scheduledDrafts: Map<ScheduledKey, ScheduledDraft> = emptyMap(),
    override val sendingScheduled: Set<ScheduledKey> = emptySet(),
    override val heldSends: List<HeldSend> = emptyList(),
    override val themeColors: ThemeColors = ThemeColors.Nimbra,
    override val swipes: Swipes = Swipes.standard,
    override val inboxType: InboxType = InboxType.Standard,
    override val zeroLook: ZeroLook = ZeroLook.SunAndMoon,
    override val accountColors: Boolean = false,
    override val showsSettings: Boolean = false,
    override val settingsOpening: SettingsOpening = SettingsOpening.Home,
    override val settings: SettingsState = SettingsState(),
    override val accountPictures: AccountPictures = AccountPictures(),
    override val contacts: ContactsState = ContactsState(),
    override val signatures: Map<String, List<com.riangle.nimbra.core.SignatureInfo>> = emptyMap(),
    override val accountKeys: Map<String, AccountKeys> = emptyMap(),
    override val keysRefused: Map<String, Words> = emptyMap(),
    override val keyBook: List<KnownOpenPgpKey>? = null,
    override val firstSyncing: Set<String> = emptySet(),
    override val grouper: SenderGrouper? = null,
    override val openGroup: SenderGroupRef? = null,
    override val openGroupRows: List<ThreadRow> = emptyList(),
    override val groupSearches: Map<SenderGroupRef, SenderGroupSearch> = emptyMap(),
    override val wholeGroups: Set<SenderGroupRef> = emptySet(),
    override val groupAsk: GroupAsk? = null,
    override val groupNeedsAccess: GroupAsk? = null,
    override val groupMove: GroupMove? = null,
) : AppState {
    override val accounts: List<Account> = if (allAccounts.none { it.off }) allAccounts else allAccounts.filterNot { it.off }
}

/**
 * The state as the screens read it: one object for as long as they are up, each of its fields
 * observed on its own. What reads a field is drawn again when that field changes, and only then:
 * a count that moves while mail comes in leaves the list, its rows and the bars alone.
 *
 * Being always the same object, it says nothing as a key: `remember` and effects take the
 * fields they depend on, or [androidx.compose.runtime.derivedStateOf] for what is worked out from several.
 */
@Stable
class LiveAppState(first: AppData) : AppState {
    private val fields = mutableListOf<Field<*>>()

    override val phase by Field(first) { it.phase }
    override val allAccounts by Field(first) { it.allAccounts }
    override val accountId by Field(first) { it.accountId }
    override val spaces by Field(first) { it.spaces }
    override val activeSpace by Field(first) { it.activeSpace }
    override val spaceAccountIds by Field(first) { it.spaceAccountIds }
    override val spaceDefaultAccount by Field(first) { it.spaceDefaultAccount }
    override val spaceLandings by Field(first) { it.spaceLandings }
    override val split by Field(first) { it.split }
    override val categories by Field(first) { it.categories }
    override val listings by Field(first) { it.listings }
    override val mailboxes by Field(first) { it.mailboxes }
    override val sharedFolders by Field(first) { it.sharedFolders }
    override val unread by Field(first) { it.unread }
    override val totals by Field(first) { it.totals }
    override val snoozes by Field(first) { it.snoozes }
    override val showsEveryAccount by Field(first) { it.showsEveryAccount }
    override val inboxMergesAccounts by Field(first) { it.inboxMergesAccounts }
    override val inboxFilter by Field(first) { it.inboxFilter }
    override val appearance by Field(first) { it.appearance }
    override val opened by Field(first) { it.opened }
    override val unreadable by Field(first) { it.unreadable }
    override val unreadableReasons by Field(first) { it.unreadableReasons }
    override val preferences by Field(first) { it.preferences }
    override val readingOptions by Field(first) { it.readingOptions }
    override val otherView by Field(first) { it.otherView }
    override val imagesAllowed by Field(first) { it.imagesAllowed }
    override val readerImagesFlipped by Field(first) { it.readerImagesFlipped }
    override val toast by Field(first) { it.toast }
    override val selection by Field(first) { it.selection }
    override val isOffline by Field(first) { it.isOffline }
    override val hasNetwork by Field(first) { it.hasNetwork }
    override val isOfflineConfirmed by Field(first) { it.isOfflineConfirmed }
    override val lastShown by Field(first) { it.lastShown }
    override val signedOut by Field(first) { it.signedOut }
    override val isSigningIn by Field(first) { it.isSigningIn }
    override val alert by Field(first) { it.alert }
    override val addingAccount by Field(first) { it.addingAccount }
    override val search by Field(first) { it.search }
    override val blockedSenders by Field(first) { it.blockedSenders }
    override val waitingMail by Field(first) { it.waitingMail }
    override val gatekeeperOn by Field(first) { it.gatekeeperOn }
    override val templates by Field(first) { it.templates }
    override val filters by Field(first) { it.filters }
    override val filterForm by Field(first) { it.filterForm }
    override val notifications by Field(first) { it.notifications }
    override val composer by Field(first) { it.composer }
    override val switchingAccounts by Field(first) { it.switchingAccounts }
    override val outbox by Field(first) { it.outbox }
    override val waitingMessages by Field(first) { it.waitingMessages }
    override val queuedChanges by Field(first) { it.queuedChanges }
    override val scheduledSends by Field(first) { it.scheduledSends }
    override val scheduledDrafts by Field(first) { it.scheduledDrafts }
    override val sendingScheduled by Field(first) { it.sendingScheduled }
    override val heldSends by Field(first) { it.heldSends }
    override val themeColors by Field(first) { it.themeColors }
    override val swipes by Field(first) { it.swipes }
    override val inboxType by Field(first) { it.inboxType }
    override val zeroLook by Field(first) { it.zeroLook }
    override val accountColors by Field(first) { it.accountColors }
    override val showsSettings by Field(first) { it.showsSettings }
    override val settingsOpening by Field(first) { it.settingsOpening }
    override val settings by Field(first) { it.settings }
    override val accountPictures by Field(first) { it.accountPictures }
    override val contacts by Field(first) { it.contacts }
    override val signatures by Field(first) { it.signatures }
    override val accountKeys by Field(first) { it.accountKeys }
    override val keysRefused by Field(first) { it.keysRefused }
    override val keyBook by Field(first) { it.keyBook }
    override val firstSyncing by Field(first) { it.firstSyncing }
    override val grouper by Field(first) { it.grouper }
    override val openGroup by Field(first) { it.openGroup }
    override val openGroupRows by Field(first) { it.openGroupRows }
    override val groupSearches by Field(first) { it.groupSearches }
    override val wholeGroups by Field(first) { it.wholeGroups }
    override val groupAsk by Field(first) { it.groupAsk }
    override val groupNeedsAccess by Field(first) { it.groupNeedsAccess }
    override val groupMove by Field(first) { it.groupMove }
    override val accounts by Field(first) { it.accounts }

    /** Shows [now]: the fields that differ change, each keeping its value while it is equal. */
    fun show(now: AppData) = fields.forEach { it.show(now) }

    private inner class Field<T>(first: AppData, private val read: (AppData) -> T) {
        private var value by mutableStateOf(read(first))

        init {
            fields += this
        }

        operator fun getValue(state: LiveAppState, property: KProperty<*>): T = value

        fun show(now: AppData) {
            value = read(now)
        }
    }
}
