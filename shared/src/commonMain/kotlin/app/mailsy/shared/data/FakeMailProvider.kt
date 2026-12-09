package app.mailsy.shared.data

import app.mailsy.shared.model.BurnerAccount
import app.mailsy.shared.model.MailAddress
import app.mailsy.shared.model.MailDomain
import app.mailsy.shared.model.MailEvent
import app.mailsy.shared.model.MessageDetail
import app.mailsy.shared.model.MessageSummary
import app.mailsy.shared.model.VerificationCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Deterministic in-memory MailProvider populated with the exact sample accounts
 * and messages shown in the Mailsy Tide design screenshots.
 */
class FakeMailProvider : MailProvider {

    private val availableDomains = listOf(
        MailDomain(id = "d1", domain = "mailsy.app"),
        MailDomain(id = "d2", domain = "mailsy.dev"),
    )

    private val accounts = mutableListOf(
        BurnerAccount(
            id = "acc-fox",
            address = "fox.ember27@mailsy.app",
            label = "Dev trials",
            createdAtEpochMs = 1_765_200_000_000L,
            unreadCount = 3,
        ),
        BurnerAccount(
            id = "acc-gate",
            address = "gate.b12@mailsy.app",
            label = "Airport Wi-Fi",
            createdAtEpochMs = 1_765_190_000_000L,
            unreadCount = 0,
        ),
        BurnerAccount(
            id = "acc-mint",
            address = "mint.lynx08@mailsy.dev",
            label = "Concert presale",
            createdAtEpochMs = 1_765_180_000_000L,
            unreadCount = 1,
        ),
        BurnerAccount(
            id = "acc-slow",
            address = "slow.river51@mailsy.app",
            label = null,
            createdAtEpochMs = 1_765_170_000_000L,
            unreadCount = 0,
        ),
    )

    private val detailsByAccount: MutableMap<String, MutableList<MessageDetail>> = mutableMapOf(
        "acc-fox" to mutableListOf(
            MessageDetail(
                id = "msg-github",
                accountId = "acc-fox",
                from = MailAddress(name = "GitHub", address = "noreply@github.com"),
                to = "fox.ember27@mailsy.app",
                subject = "Your verification code",
                receivedAtFullLabel = "Today, 5:56 PM",
                receivedAtEpochMs = 1_765_235_760_000L,
                seen = false,
                htmlBody = """
                    <div style="font-family:-apple-system,sans-serif;">
                      <img src="https://github.githubassets.com/images/email/logo.png" alt="GitHub" />
                      <h2>Finish signing in</h2>
                      <p>Enter this code on the sign-in page to verify your email address.</p>
                      <div class="code-box">482 910</div>
                      <p>The code expires in 15 minutes and works once.</p>
                      <hr />
                      <p class="footnote">Didn't try to sign in? You can ignore this email.</p>
                    </div>
                """.trimIndent(),
                textBody = "Finish signing in\n\nEnter this code on the sign-in page to verify your email address.\n\n482 910\n\nThe code expires in 15 minutes and works once.\n\nDidn't try to sign in? You can ignore this email.",
                hasRemoteImages = true,
                detectedCode = VerificationCode.fromRaw("482910"),
            ),
            MessageDetail(
                id = "msg-figma",
                accountId = "acc-fox",
                from = MailAddress(name = "Figma", address = "no-reply@figma.com"),
                to = "fox.ember27@mailsy.app",
                subject = "Confirm your email to get started",
                receivedAtFullLabel = "Today, 5:52 PM",
                receivedAtEpochMs = 1_765_235_520_000L,
                seen = false,
                htmlBody = "<p>Verify this address and your first file is ready to open.</p>",
                textBody = "Verify this address and your first file is ready to open.",
                hasRemoteImages = false,
            ),
            MessageDetail(
                id = "msg-stripe",
                accountId = "acc-fox",
                from = MailAddress(name = "Stripe", address = "receipts@stripe.com"),
                to = "fox.ember27@mailsy.app",
                subject = "Your receipt from Northbeam Studio",
                receivedAtFullLabel = "Today, 5:40 PM",
                receivedAtEpochMs = 1_765_234_800_000L,
                seen = false,
                htmlBody = "<p>\$12.00 paid with the card ending in 4242.</p>",
                textBody = "\$12.00 paid with the card ending in 4242.",
                hasRemoteImages = false,
            ),
            MessageDetail(
                id = "msg-linear",
                accountId = "acc-fox",
                from = MailAddress(name = "Linear", address = "notifications@linear.app"),
                to = "fox.ember27@mailsy.app",
                subject = "Your login link",
                receivedAtFullLabel = "Today, 4:58 PM",
                receivedAtEpochMs = 1_765_232_280_000L,
                seen = true,
                htmlBody = "<p>Use this link to log in. It works once.</p>",
                textBody = "Use this link to log in. It works once.",
                hasRemoteImages = false,
            ),
            MessageDetail(
                id = "msg-vercel",
                accountId = "acc-fox",
                from = MailAddress(name = "Vercel", address = "notifications@vercel.com"),
                to = "fox.ember27@mailsy.app",
                subject = "Your preview deployment is ready",
                receivedAtFullLabel = "Today, 2:58 PM",
                receivedAtEpochMs = 1_765_225_080_000L,
                seen = true,
                htmlBody = "<p>The latest commit built without errors.</p>",
                textBody = "The latest commit built without errors.",
                hasRemoteImages = false,
            ),
        ),
        "acc-mint" to mutableListOf(
            MessageDetail(
                id = "msg-presale",
                accountId = "acc-mint",
                from = MailAddress(name = "Ticketmaster", address = "presale@ticketmaster.com"),
                to = "mint.lynx08@mailsy.dev",
                subject = "Your presale access code",
                receivedAtFullLabel = "Today, 3:15 PM",
                receivedAtEpochMs = 1_765_226_100_000L,
                seen = false,
                htmlBody = "<p>Your presale passcode is 914 205.</p>",
                textBody = "Your presale passcode is 914 205.",
                hasRemoteImages = false,
                detectedCode = VerificationCode.fromRaw("914205"),
            ),
        ),
    )

    private val shortTimeByMessageId = mapOf(
        "msg-github" to "2m",
        "msg-figma" to "6m",
        "msg-stripe" to "18m",
        "msg-linear" to "1h",
        "msg-vercel" to "3h",
        "msg-presale" to "2h",
    )

    private val previewByMessageId = mapOf(
        "msg-github" to "Enter this code to finish signing in. It expire...",
        "msg-figma" to "Verify this address and your first file is read...",
        "msg-stripe" to "\$12.00 paid with the card ending in 4242.",
        "msg-linear" to "Use this link to log in. It works once.",
        "msg-vercel" to "The latest commit built without errors.",
        "msg-presale" to "Your presale passcode is 914 205.",
    )

    fun seedAccounts(): List<BurnerAccount> = accounts.map { acc ->
        val unread = detailsByAccount[acc.id]?.count { !it.seen } ?: 0
        acc.copy(unreadCount = unread)
    }

    override suspend fun domains(): List<MailDomain> = availableDomains

    override suspend fun create(username: String, domain: MailDomain): BurnerAccount {
        val address = "$username@${domain.domain}"
        if (accounts.any { it.address.equals(address, ignoreCase = true) }) {
            throw IllegalStateException("That address is already taken.")
        }
        val account = BurnerAccount(
            id = "acc-${accounts.size + 1}-$username",
            address = address,
            label = null,
            createdAtEpochMs = 1_765_236_000_000L,
            unreadCount = 0,
        )
        accounts.add(0, account)
        detailsByAccount[account.id] = mutableListOf()
        return account
    }

    override suspend fun dispose(account: BurnerAccount) {
        accounts.removeAll { it.id == account.id }
        detailsByAccount.remove(account.id)
    }

    override suspend fun messages(account: BurnerAccount, page: Int): List<MessageSummary> {
        if (page > 1) return emptyList()
        return (detailsByAccount[account.id] ?: emptyList()).map { detail ->
            MessageSummary(
                id = detail.id,
                accountId = detail.accountId,
                from = detail.from,
                subject = detail.subject,
                preview = previewByMessageId[detail.id] ?: detail.textBody.lineSequence().firstOrNull().orEmpty(),
                receivedAtLabel = shortTimeByMessageId[detail.id] ?: "now",
                receivedAtEpochMs = detail.receivedAtEpochMs,
                seen = detail.seen,
                detectedCode = detail.detectedCode,
            )
        }
    }

    override suspend fun message(account: BurnerAccount, id: String): MessageDetail {
        return detailsByAccount[account.id]?.firstOrNull { it.id == id }
            ?: throw NoSuchElementException("Message $id not found")
    }

    override suspend fun setSeen(account: BurnerAccount, id: String, seen: Boolean) {
        val list = detailsByAccount[account.id] ?: return
        val idx = list.indexOfFirst { it.id == id }
        if (idx >= 0) {
            list[idx] = list[idx].copy(seen = seen)
        }
    }

    override suspend fun delete(account: BurnerAccount, id: String) {
        detailsByAccount[account.id]?.removeAll { it.id == id }
    }

    override fun events(account: BurnerAccount): Flow<MailEvent> =
        flowOf(MailEvent.Connected(account.id))
}
