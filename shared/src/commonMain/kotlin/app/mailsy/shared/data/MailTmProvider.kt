package app.mailsy.shared.data

import app.mailsy.shared.logic.OtpCodeDetector
import app.mailsy.shared.model.BurnerAccount
import app.mailsy.shared.model.MailAddress
import app.mailsy.shared.model.MailDomain
import app.mailsy.shared.model.MailEvent
import app.mailsy.shared.model.MessageDetail
import app.mailsy.shared.model.MessageSummary
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

/**
 * Where mail.tm burner logins live. A persistent implementation (the iOS Keychain one)
 * is what lets burners survive an app restart.
 */
interface CredentialStore {
    fun saveCredentials(accountId: String, address: String, password: String, token: String)
    fun getToken(accountId: String): String?
    fun getPassword(accountId: String): String?
    fun getAddress(accountId: String): String?
    fun getLabel(accountId: String): String?

    /** Sets or clears (null) a saved burner's label; does nothing for an unknown burner. */
    fun saveLabel(accountId: String, label: String?)

    /** Every saved burner's account id, newest first. */
    fun accountIds(): List<String>
    fun deleteCredentials(accountId: String)
}

class InMemoryCredentialStore : CredentialStore {
    private class Entry(val address: String, val password: String, val token: String, var label: String? = null)

    private val entries = LinkedHashMap<String, Entry>()

    override fun saveCredentials(accountId: String, address: String, password: String, token: String) {
        entries[accountId] = Entry(address, password, token, entries[accountId]?.label)
    }

    override fun getToken(accountId: String): String? = entries[accountId]?.token
    override fun getPassword(accountId: String): String? = entries[accountId]?.password
    override fun getAddress(accountId: String): String? = entries[accountId]?.address
    override fun getLabel(accountId: String): String? = entries[accountId]?.label
    override fun saveLabel(accountId: String, label: String?) {
        entries[accountId]?.label = label
    }
    override fun accountIds(): List<String> = entries.keys.reversed()
    override fun deleteCredentials(accountId: String) {
        entries.remove(accountId)
    }
}

/**
 * Real MailProvider backed by https://api.mail.tm (Hydra JSON-LD).
 * Enforces an 8 QPS client-side rate limit and exponential backoff on HTTP 429.
 */
class MailTmProvider(
    private val credentialStore: CredentialStore = InMemoryCredentialStore(),
    private val baseUrl: String = "https://api.mail.tm",
) : MailProvider {
    /** Swift can't see Kotlin default arguments; this gives it `MailTmProvider()`. */
    constructor() : this(InMemoryCredentialStore())


    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = HttpClient {
        install(ContentNegotiation) {
            json(json)
            // mail.tm (API Platform / Hydra) answers with application/ld+json, not application/json.
            json(json, contentType = ContentType("application", "ld+json"))
        }
    }

    // 8 QPS limiter -> minimum 130ms spacing between requests
    private val rateMutex = Mutex()
    private var lastRequestTimeMs = 0L

    private suspend fun <T> rateLimited(block: suspend () -> HttpResponse): HttpResponse {
        var attempt = 0
        while (true) {
            rateMutex.withLock {
                // Simple spacing delay to respect 8 QPS
                delay(130)
            }
            val response = block()
            if (response.status == HttpStatusCode.TooManyRequests && attempt < 3) {
                attempt++
                delay(1000L * attempt)
                continue
            }
            return response
        }
    }

    @Serializable
    private data class DomainsResponse(
        @SerialName("hydra:member") val members: List<DomainDto> = emptyList(),
    )

    @Serializable
    private data class DomainDto(
        val id: String,
        val domain: String,
        val isActive: Boolean = true,
    )

    @Serializable
    private data class AccountRequest(
        val address: String,
        val password: String,
    )

    @Serializable
    private data class AccountDto(
        val id: String,
        val address: String,
    )

    @Serializable
    private data class TokenDto(
        val id: String,
        val token: String,
    )

    @Serializable
    private data class MessagesResponse(
        @SerialName("hydra:member") val members: List<MessageSummaryDto> = emptyList(),
    )

    @Serializable
    private data class AddressDto(
        val name: String? = null,
        val address: String = "",
    )

    @Serializable
    private data class MessageSummaryDto(
        val id: String,
        val from: AddressDto? = null,
        val subject: String? = null,
        val intro: String? = null,
        val seen: Boolean = false,
        val createdAt: String? = null,
    )

    @Serializable
    private data class MessageDetailDto(
        val id: String,
        val from: AddressDto? = null,
        val to: List<AddressDto> = emptyList(),
        val subject: String? = null,
        val intro: String? = null,
        val text: String? = null,
        val html: List<String> = emptyList(),
        val seen: Boolean = false,
        val createdAt: String? = null,
    )

    @Serializable
    private data class PatchSeenRequest(val seen: Boolean)

    override suspend fun domains(): List<MailDomain> {
        val resp = rateLimited<DomainsResponse> { client.get("$baseUrl/domains") }
        val dto: DomainsResponse = resp.body()
        return dto.members.filter { it.isActive }.map { MailDomain(it.id, it.domain, it.isActive) }
    }

    override suspend fun create(username: String, domain: MailDomain): BurnerAccount {
        val address = "$username@${domain.domain}"
        val password = randomPassword()

        val createResp = rateLimited<AccountDto> {
            client.post("$baseUrl/accounts") {
                contentType(ContentType.Application.Json)
                setBody(AccountRequest(address = address, password = password))
            }
        }
        if (createResp.status == HttpStatusCode.UnprocessableEntity) {
            throw IllegalStateException("That address is already taken.")
        }
        if (createResp.status.value !in 200..299) {
            throw IllegalStateException("Can't reach the mail server. Pull down to try again.")
        }
        val created: AccountDto = createResp.body()

        // mail.tm normalises the address (it drops dots from the local part), so log in with
        // the address it hands back rather than the one we asked for.
        val tokenResp = rateLimited<TokenDto> {
            client.post("$baseUrl/token") {
                contentType(ContentType.Application.Json)
                setBody(AccountRequest(address = created.address, password = password))
            }
        }
        if (!tokenResp.status.isSuccess()) {
            throw IllegalStateException("Can't reach the mail server. Pull down to try again.")
        }
        val tokenDto: TokenDto = tokenResp.body()
        credentialStore.saveCredentials(created.id, created.address, password, tokenDto.token)

        return BurnerAccount(
            id = created.id,
            address = created.address,
            label = null,
            createdAtEpochMs = 0L,
            unreadCount = 0,
        )
    }

    /**
     * Burners saved by earlier launches, newest first. Each one logs in again with its stored
     * password for a fresh token. One mail.tm no longer recognises is forgotten; one that can't
     * be reached right now is kept with its old token.
     */
    suspend fun restoreAccounts(): List<BurnerAccount> = credentialStore.accountIds().mapNotNull { id ->
        val address = credentialStore.getAddress(id) ?: return@mapNotNull null
        val password = credentialStore.getPassword(id) ?: return@mapNotNull null
        val tokenResp = try {
            rateLimited<TokenDto> {
                client.post("$baseUrl/token") {
                    contentType(ContentType.Application.Json)
                    setBody(AccountRequest(address = address, password = password))
                }
            }
        } catch (e: Throwable) {
            null
        }
        when {
            tokenResp == null -> Unit
            tokenResp.status == HttpStatusCode.Unauthorized -> {
                credentialStore.deleteCredentials(id)
                return@mapNotNull null
            }
            tokenResp.status.isSuccess() -> {
                val fresh: TokenDto = tokenResp.body()
                credentialStore.saveCredentials(id, address, password, fresh.token)
            }
        }
        BurnerAccount(
            id = id,
            address = address,
            label = credentialStore.getLabel(id),
            createdAtEpochMs = 0L,
            unreadCount = 0,
        )
    }

    fun saveLabel(accountId: String, label: String?) = credentialStore.saveLabel(accountId, label)

    override suspend fun dispose(account: BurnerAccount) {
        val token = credentialStore.getToken(account.id) ?: return
        rateLimited<Unit> {
            client.delete("$baseUrl/accounts/${account.id}") {
                bearerAuth(token)
            }
        }
        credentialStore.deleteCredentials(account.id)
    }

    override suspend fun messages(account: BurnerAccount, page: Int): List<MessageSummary> {
        val token = credentialStore.getToken(account.id)
            ?: throw IllegalStateException("Missing session token for ${account.address}")

        val resp = rateLimited<MessagesResponse> {
            client.get("$baseUrl/messages?page=$page") {
                bearerAuth(token)
            }
        }
        val dto: MessagesResponse = resp.body()
        return dto.members.map { item ->
            val subject = item.subject?.ifBlank { "(No subject)" } ?: "(No subject)"
            val intro = item.intro.orEmpty()
            val senderName = item.from?.name?.ifBlank { null }
                ?: item.from?.address?.substringBefore("@")
                ?: "Unknown"
            val senderAddress = item.from?.address.orEmpty()

            MessageSummary(
                id = item.id,
                accountId = account.id,
                from = MailAddress(name = senderName, address = senderAddress),
                subject = subject,
                preview = intro,
                receivedAtLabel = "now",
                receivedAtEpochMs = 0L,
                seen = item.seen,
                detectedCode = OtpCodeDetector.detect(subject, intro),
            )
        }
    }

    override suspend fun message(account: BurnerAccount, id: String): MessageDetail {
        val token = credentialStore.getToken(account.id)
            ?: throw IllegalStateException("Missing session token for ${account.address}")

        val resp = rateLimited<MessageDetailDto> {
            client.get("$baseUrl/messages/$id") {
                bearerAuth(token)
            }
        }
        val dto: MessageDetailDto = resp.body()
        val subject = dto.subject?.ifBlank { "(No subject)" } ?: "(No subject)"
        val html = dto.html.takeIf { it.isNotEmpty() }?.joinToString("\n")
        val text = dto.text ?: dto.intro.orEmpty()
        val senderName = dto.from?.name?.ifBlank { null }
            ?: dto.from?.address?.substringBefore("@")
            ?: "Unknown"
        val hasRemoteImages = html?.contains(Regex("""<img[^>]+src\s*=\s*["']https?://""", RegexOption.IGNORE_CASE)) == true

        return MessageDetail(
            id = dto.id,
            accountId = account.id,
            from = MailAddress(name = senderName, address = dto.from?.address.orEmpty()),
            to = dto.to.firstOrNull()?.address ?: account.address,
            subject = subject,
            receivedAtFullLabel = dto.createdAt ?: "Today",
            receivedAtEpochMs = 0L,
            seen = dto.seen,
            htmlBody = html,
            textBody = text,
            hasRemoteImages = hasRemoteImages,
            detectedCode = OtpCodeDetector.detect(subject, text.ifBlank { html.orEmpty() }),
        )
    }

    override suspend fun setSeen(account: BurnerAccount, id: String, seen: Boolean) {
        val token = credentialStore.getToken(account.id) ?: return
        rateLimited<Unit> {
            client.patch("$baseUrl/messages/$id") {
                bearerAuth(token)
                contentType(ContentType.parse("application/merge-patch+json"))
                setBody(PatchSeenRequest(seen = seen))
            }
        }
    }

    override suspend fun delete(account: BurnerAccount, id: String) {
        val token = credentialStore.getToken(account.id) ?: return
        rateLimited<Unit> {
            client.delete("$baseUrl/messages/$id") {
                bearerAuth(token)
            }
        }
    }

    override fun events(account: BurnerAccount): Flow<MailEvent> = flow {
        emit(MailEvent.Connected(account.id))
        // Fallback polling loop when SSE is unavailable
        while (true) {
            delay(15_000)
            try {
                val list = messages(account, page = 1)
                list.firstOrNull()?.let { emit(MailEvent.MessageUpdated(it)) }
            } catch (e: Throwable) {
                emit(MailEvent.Disconnected(account.id, e.message))
            }
        }
    }

    private fun randomPassword(): String {
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!@#"
        return (1..16).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }
}
