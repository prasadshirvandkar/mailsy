package app.mailsy.shared.vm

import app.mailsy.shared.data.FakeMailProvider
import app.mailsy.shared.data.MailProvider
import app.mailsy.shared.data.MailTmProvider
import app.mailsy.shared.logic.BurnerNameGenerator
import app.mailsy.shared.model.AppThemeMode
import app.mailsy.shared.model.BurnerAccount
import app.mailsy.shared.model.MailDomain
import app.mailsy.shared.model.MessageDetail
import app.mailsy.shared.model.MessageSummary
import app.mailsy.shared.model.RefreshInterval
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingDispose(
    val account: BurnerAccount,
    val previousIndex: Int,
)

data class InboxUiState(
    val accounts: List<BurnerAccount> = emptyList(),
    val activeAccount: BurnerAccount? = null,
    val domains: List<MailDomain> = emptyList(),
    val messages: List<MessageSummary> = emptyList(),
    val selectedMessage: MessageDetail? = null,
    val isConnected: Boolean = true,
    val isRefreshing: Boolean = false,
    val isCreatingBurner: Boolean = false,
    val burnerCreationError: String? = null,
    val pendingDispose: PendingDispose? = null,
    val errorMessage: String? = null,
    val refreshInterval: RefreshInterval = RefreshInterval.LIVE,
    val blockRemoteImages: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val useRealMailTm: Boolean = false,
) {
    /** Swift can't see Kotlin default arguments; this gives it `InboxUiState()`. */
    constructor() : this(accounts = emptyList())

    val unreadCount: Int
        get() = messages.count { !it.seen }

    val heroCodeMessage: MessageSummary?
        get() = messages.firstOrNull { !it.seen && it.detectedCode != null }
}

/** Longest label kept for a burner made for another app. */
private const val MAX_LABEL = 60

class InboxViewModel(
    private val fakeProvider: FakeMailProvider = FakeMailProvider(),
    private val liveProvider: MailTmProvider = MailTmProvider(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    startWithRealMailTm: Boolean = false,
) {
    /** Swift can't see Kotlin default arguments or build a CoroutineScope; this is its entry point. */
    constructor(fakeProvider: FakeMailProvider, liveProvider: MailTmProvider, useRealMailTm: Boolean) :
        this(
            fakeProvider,
            liveProvider,
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            startWithRealMailTm = useRealMailTm,
        )

    private val _state = MutableStateFlow(InboxUiState(useRealMailTm = startWithRealMailTm))
    val state: StateFlow<InboxUiState> = _state.asStateFlow()

    private var disposeJob: Job? = null
    private var pollingJob: Job? = null
    private var initialLoad: Job? = null

    private val activeProvider: MailProvider
        get() = if (_state.value.useRealMailTm) liveProvider else fakeProvider

    init {
        loadInitialData()
    }

    /**
     * mail.tm now and then refuses a generated username (HTTP 422), and nothing is created when
     * it does, so the automatic first burner tries a couple of fresh names before giving up.
     */
    private suspend fun createFirstBurner(provider: MailProvider, domain: MailDomain): BurnerAccount {
        var lastError: Throwable? = null
        repeat(3) {
            try {
                return provider.create(BurnerNameGenerator.generate(), domain)
            } catch (e: IllegalStateException) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Couldn't create a burner.")
    }

    private fun loadInitialData() {
        initialLoad = scope.launch {
            _state.update { it.copy(isRefreshing = true, errorMessage = null) }
            try {
                val provider = activeProvider
                val domains = provider.domains()
                val seeded = when (provider) {
                    is FakeMailProvider -> provider.seedAccounts()
                    is MailTmProvider -> provider.restoreAccounts()
                    else -> emptyList()
                }
                val active = seeded.firstOrNull() ?: createFirstBurner(provider, domains.first())
                val accounts = if (seeded.isNotEmpty()) seeded else listOf(active)
                val messages = provider.messages(active, page = 1)
                _state.update {
                    it.copy(
                        accounts = accounts,
                        activeAccount = active,
                        domains = domains,
                        messages = messages,
                        selectedMessage = null,
                        isConnected = true,
                        isRefreshing = false,
                    )
                }
                restartAutoRefresh()
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        isRefreshing = false,
                        isConnected = false,
                        errorMessage = "Can't reach the mail server. Pull down to try again.",
                    )
                }
            }
        }
    }

    fun selectAccount(accountId: String) {
        val target = _state.value.accounts.firstOrNull { it.id == accountId } ?: return
        scope.launch {
            _state.update { it.copy(activeAccount = target, selectedMessage = null, isRefreshing = true) }
            try {
                val messages = activeProvider.messages(target, page = 1)
                _state.update {
                    it.copy(
                        messages = messages,
                        isRefreshing = false,
                        isConnected = true,
                        errorMessage = null,
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        isRefreshing = false,
                        isConnected = false,
                        errorMessage = "Can't reach the mail server. Pull down to try again.",
                    )
                }
            }
        }
    }

    fun createBurner(username: String, domain: MailDomain, onSuccess: () -> Unit = {}) {
        val clean = username.trim().lowercase()
        if (!BurnerNameGenerator.isValidUsername(clean)) {
            _state.update {
                it.copy(burnerCreationError = "Use lowercase letters, digits, ., _ or - (3–40 chars).")
            }
            return
        }
        scope.launch {
            _state.update { it.copy(isCreatingBurner = true, burnerCreationError = null) }
            try {
                val created = activeProvider.create(clean, resolveDomain(domain))
                val updatedAccounts = listOf(created) + _state.value.accounts
                _state.update {
                    it.copy(
                        accounts = updatedAccounts,
                        activeAccount = created,
                        messages = emptyList(),
                        selectedMessage = null,
                        isCreatingBurner = false,
                        burnerCreationError = null,
                    )
                }
                onSuccess()
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        isCreatingBurner = false,
                        burnerCreationError = e.message ?: "Could not create burner.",
                    )
                }
            }
        }
    }

    /**
     * A burner another app asked for (Drift's "Burner Email", say), after the person confirmed it.
     * It gets a generated name, is labelled with what it is for (usually the site's host), joins
     * the list and becomes the active inbox, so the code that arrives is the first thing Mailsy
     * shows. Only the address goes back to the app: the password and token stay here.
     *
     * Waits for the first load, so the new burner can't be overwritten by the restored list.
     * [onResult] gets the address, or null and a message to show.
     */
    fun createBurnerForApp(label: String?, onResult: (address: String?, error: String?) -> Unit) {
        val cleanLabel = label?.trim()?.take(MAX_LABEL)?.takeIf { it.isNotEmpty() }
        scope.launch {
            initialLoad?.join()
            _state.update { it.copy(isCreatingBurner = true, burnerCreationError = null) }
            try {
                val provider = activeProvider
                val domain = _state.value.domains.firstOrNull()
                    ?: provider.domains().also { loaded -> _state.update { it.copy(domains = loaded) } }.first()
                val created = createFirstBurner(provider, domain).copy(label = cleanLabel)
                if (cleanLabel != null && provider === liveProvider) liveProvider.saveLabel(created.id, cleanLabel)
                _state.update { current ->
                    current.copy(
                        accounts = listOf(created) + current.accounts.filterNot { it.id == created.id },
                        activeAccount = created,
                        messages = emptyList(),
                        selectedMessage = null,
                        isCreatingBurner = false,
                    )
                }
                onResult(created.address, null)
            } catch (e: Throwable) {
                _state.update { it.copy(isCreatingBurner = false) }
                onResult(null, "Couldn't create a burner. Check your connection and try again.")
            }
        }
    }

    /**
     * The sheet may hold a placeholder domain if domains never loaded. Use the provider's own list,
     * loading it now if needed, so a burner is never requested on a domain the server doesn't offer.
     */
    private suspend fun resolveDomain(requested: MailDomain): MailDomain {
        val known = _state.value.domains.ifEmpty {
            activeProvider.domains().also { loaded -> _state.update { it.copy(domains = loaded) } }
        }
        return known.firstOrNull { it.domain == requested.domain }
            ?: known.firstOrNull()
            ?: throw IllegalStateException("Can't reach the mail server. Pull down to try again.")
    }

    fun clearBurnerError() {
        _state.update { it.copy(burnerCreationError = null) }
    }

    fun updateBurnerLabel(accountId: String, newLabel: String?) {
        val trimmed = newLabel?.trim()?.takeIf { it.isNotEmpty() }
        _state.update { current ->
            val updated = current.accounts.map { acc ->
                if (acc.id == accountId) acc.copy(label = trimmed) else acc
            }
            val updatedActive = if (current.activeAccount?.id == accountId) {
                current.activeAccount.copy(label = trimmed)
            } else {
                current.activeAccount
            }
            current.copy(accounts = updated, activeAccount = updatedActive)
        }
        if (_state.value.useRealMailTm) {
            liveProvider.saveLabel(accountId, trimmed)
        }
    }

    /**
     * Immediately removes the burner from UI and schedules remote disposal after 5 seconds.
     * Calling [undoDispose] within 5 seconds cancels deletion and restores the burner.
     */
    fun requestDisposeBurner(account: BurnerAccount) {
        // Flush any previous pending dispose immediately
        disposeJob?.cancel()
        _state.value.pendingDispose?.let { prev ->
            scope.launch { runCatching { activeProvider.dispose(prev.account) } }
        }

        val currentAccounts = _state.value.accounts
        val index = currentAccounts.indexOfFirst { it.id == account.id }.coerceAtLeast(0)
        val remaining = currentAccounts.filterNot { it.id == account.id }

        _state.update {
            it.copy(
                accounts = remaining,
                pendingDispose = PendingDispose(account = account, previousIndex = index),
            )
        }

        if (_state.value.activeAccount?.id == account.id) {
            if (remaining.isNotEmpty()) {
                selectAccount(remaining.first().id)
            } else {
                // If the last burner goes, create a new random one immediately
                val domain = _state.value.domains.firstOrNull()
                if (domain != null) {
                    createBurner(BurnerNameGenerator.generate(), domain)
                }
            }
        }

        disposeJob = scope.launch {
            delay(5_000)
            val pending = _state.value.pendingDispose ?: return@launch
            _state.update { it.copy(pendingDispose = null) }
            runCatching { activeProvider.dispose(pending.account) }
        }
    }

    fun undoDispose() {
        disposeJob?.cancel()
        val pending = _state.value.pendingDispose ?: return
        val restored = _state.value.accounts.toMutableList()
        val insertAt = pending.previousIndex.coerceIn(0, restored.size)
        restored.add(insertAt, pending.account)
        _state.update {
            it.copy(
                accounts = restored,
                pendingDispose = null,
            )
        }
    }

    fun refresh() {
        // If the first load never finished (offline at launch, phone asleep), there is no burner
        // to refresh yet: start over instead of doing nothing.
        val active = _state.value.activeAccount ?: return loadInitialData()
        scope.launch {
            _state.update { it.copy(isRefreshing = true, errorMessage = null) }
            try {
                val messages = activeProvider.messages(active, page = 1)
                val unread = messages.count { !it.seen }
                _state.update { current ->
                    val updatedAccounts = current.accounts.map { acc ->
                        if (acc.id == active.id) acc.copy(unreadCount = unread) else acc
                    }
                    current.copy(
                        accounts = updatedAccounts,
                        activeAccount = active.copy(unreadCount = unread),
                        messages = messages,
                        isRefreshing = false,
                        isConnected = true,
                    )
                }
            } catch (e: Throwable) {
                _state.update {
                    it.copy(
                        isRefreshing = false,
                        isConnected = false,
                        errorMessage = "Can't reach the mail server. Pull down to try again.",
                    )
                }
            }
        }
    }

    fun openMessage(messageId: String) {
        val active = _state.value.activeAccount ?: return
        scope.launch {
            try {
                val detail = activeProvider.message(active, messageId)
                if (!detail.seen) {
                    activeProvider.setSeen(active, messageId, seen = true)
                }
                val updatedMessages = activeProvider.messages(active, page = 1)
                val unread = updatedMessages.count { !it.seen }
                _state.update { current ->
                    val updatedAccounts = current.accounts.map { acc ->
                        if (acc.id == active.id) acc.copy(unreadCount = unread) else acc
                    }
                    current.copy(
                        accounts = updatedAccounts,
                        activeAccount = active.copy(unreadCount = unread),
                        selectedMessage = detail.copy(seen = true),
                        messages = updatedMessages,
                    )
                }
            } catch (e: Throwable) {
                _state.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun toggleSelectedMessageUnread() {
        val active = _state.value.activeAccount ?: return
        val selected = _state.value.selectedMessage ?: return
        val newSeen = !selected.seen
        scope.launch {
            runCatching { activeProvider.setSeen(active, selected.id, seen = newSeen) }
            val updatedMessages = runCatching { activeProvider.messages(active, page = 1) }
                .getOrElse { _state.value.messages }
            val unread = updatedMessages.count { !it.seen }
            _state.update { current ->
                val updatedAccounts = current.accounts.map { acc ->
                    if (acc.id == active.id) acc.copy(unreadCount = unread) else acc
                }
                current.copy(
                    accounts = updatedAccounts,
                    activeAccount = active.copy(unreadCount = unread),
                    selectedMessage = selected.copy(seen = newSeen),
                    messages = updatedMessages,
                )
            }
        }
    }

    fun deleteSelectedMessage(onDeleted: () -> Unit = {}) {
        val active = _state.value.activeAccount ?: return
        val selected = _state.value.selectedMessage ?: return
        scope.launch {
            runCatching { activeProvider.delete(active, selected.id) }
            val updatedMessages = _state.value.messages.filterNot { it.id == selected.id }
            val unread = updatedMessages.count { !it.seen }
            _state.update { current ->
                val updatedAccounts = current.accounts.map { acc ->
                    if (acc.id == active.id) acc.copy(unreadCount = unread) else acc
                }
                current.copy(
                    accounts = updatedAccounts,
                    activeAccount = active.copy(unreadCount = unread),
                    selectedMessage = null,
                    messages = updatedMessages,
                )
            }
            onDeleted()
        }
    }

    fun closeMessage() {
        _state.update { it.copy(selectedMessage = null) }
    }

    fun setRefreshInterval(interval: RefreshInterval) {
        _state.update { it.copy(refreshInterval = interval) }
        restartAutoRefresh()
    }

    fun setBlockRemoteImages(block: Boolean) {
        _state.update { it.copy(blockRemoteImages = block) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        _state.update { it.copy(themeMode = mode) }
    }

    /** Call when the app comes back to the foreground: retries if the last load failed. */
    fun onAppForeground() {
        val current = _state.value
        if (current.isRefreshing) return
        if (current.activeAccount == null || !current.isConnected) refresh()
    }

    fun setUseRealMailTm(enabled: Boolean) {
        if (_state.value.useRealMailTm == enabled) return
        _state.update { it.copy(useRealMailTm = enabled) }
        loadInitialData()
    }

    private fun restartAutoRefresh() {
        pollingJob?.cancel()
        val intervalSeconds = when (_state.value.refreshInterval) {
            RefreshInterval.LIVE -> 10
            RefreshInterval.FIFTEEN_SECONDS -> 15
            RefreshInterval.ONE_MINUTE -> 60
            RefreshInterval.MANUAL -> null
        } ?: return

        pollingJob = scope.launch {
            while (true) {
                delay(intervalSeconds * 1000L)
                if (_state.value.useRealMailTm) {
                    refresh()
                }
            }
        }
    }

    fun clear() {
        disposeJob?.cancel()
        pollingJob?.cancel()
        scope.cancel()
    }
}
