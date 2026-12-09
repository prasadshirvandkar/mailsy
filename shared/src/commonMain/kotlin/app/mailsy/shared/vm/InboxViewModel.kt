package app.mailsy.shared.vm

import app.mailsy.shared.data.FakeMailProvider
import app.mailsy.shared.data.MailProvider
import app.mailsy.shared.logic.BurnerNameGenerator
import app.mailsy.shared.model.AppThemeMode
import app.mailsy.shared.model.BurnerAccount
import app.mailsy.shared.model.MailDomain
import app.mailsy.shared.model.MessageDetail
import app.mailsy.shared.model.MessageSummary
import app.mailsy.shared.model.RefreshInterval
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InboxUiState(
    val accounts: List<BurnerAccount> = emptyList(),
    val activeAccount: BurnerAccount? = null,
    val domains: List<MailDomain> = emptyList(),
    val messages: List<MessageSummary> = emptyList(),
    val selectedMessage: MessageDetail? = null,
    val isConnected: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val refreshInterval: RefreshInterval = RefreshInterval.LIVE,
    val blockRemoteImages: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
) {
    val unreadCount: Int
        get() = messages.count { !it.seen }
}

class InboxViewModel(
    private val provider: MailProvider,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {
    private val _state = MutableStateFlow(InboxUiState())
    val state: StateFlow<InboxUiState> = _state.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        scope.launch {
            _state.update { it.copy(isRefreshing = true, errorMessage = null) }
            try {
                val domains = provider.domains()
                val seeded = if (provider is FakeMailProvider) {
                    provider.seedAccounts()
                } else {
                    emptyList()
                }
                val active = seeded.firstOrNull() ?: run {
                    val domain = domains.first()
                    provider.create(BurnerNameGenerator.generate(), domain)
                }
                val accounts = if (seeded.isNotEmpty()) seeded else listOf(active)
                val messages = provider.messages(active, page = 1)
                _state.update {
                    it.copy(
                        accounts = accounts,
                        activeAccount = active,
                        domains = domains,
                        messages = messages,
                        isConnected = true,
                        isRefreshing = false,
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

    fun selectAccount(accountId: String) {
        val target = _state.value.accounts.firstOrNull { it.id == accountId } ?: return
        scope.launch {
            _state.update { it.copy(activeAccount = target, selectedMessage = null, isRefreshing = true) }
            try {
                val messages = provider.messages(target, page = 1)
                _state.update { it.copy(messages = messages, isRefreshing = false, errorMessage = null) }
            } catch (e: Throwable) {
                _state.update { it.copy(isRefreshing = false, errorMessage = e.message) }
            }
        }
    }

    fun refresh() {
        val active = _state.value.activeAccount ?: return
        scope.launch {
            _state.update { it.copy(isRefreshing = true, errorMessage = null) }
            try {
                val messages = provider.messages(active, page = 1)
                _state.update { it.copy(messages = messages, isRefreshing = false, isConnected = true) }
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
                val detail = provider.message(active, messageId)
                if (!detail.seen) {
                    provider.setSeen(active, messageId, seen = true)
                }
                val updatedMessages = provider.messages(active, page = 1)
                _state.update {
                    it.copy(
                        selectedMessage = detail.copy(seen = true),
                        messages = updatedMessages,
                    )
                }
            } catch (e: Throwable) {
                _state.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    fun closeMessage() {
        _state.update { it.copy(selectedMessage = null) }
    }

    fun clear() {
        scope.cancel()
    }
}
