package app.mailsy.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class MailDomain(
    val id: String,
    val domain: String,
    val isActive: Boolean = true,
)

@Serializable
data class BurnerAccount(
    val id: String,
    val address: String,
    val label: String? = null,
    val createdAtEpochMs: Long,
    val unreadCount: Int = 0,
) {
    val displayLabel: String
        get() = label?.takeIf { it.isNotBlank() } ?: "No label"
}

@Serializable
data class MailAddress(
    val name: String,
    val address: String,
) {
    val domain: String
        get() = address.substringAfter("@", missingDelimiterValue = address).lowercase()

    val initial: String
        get() = (name.firstOrNull() ?: address.firstOrNull() ?: '?').uppercaseChar().toString()
}

@Serializable
data class VerificationCode(
    val raw: String,
    val formatted: String,
) {
    companion object {
        fun fromRaw(raw: String): VerificationCode {
            val clean = raw.replace(" ", "").replace("-", "")
            val formatted = if (clean.length == 6 && clean.all { it.isDigit() }) {
                "${clean.substring(0, 3)} ${clean.substring(3)}"
            } else if (clean.length == 8 && clean.all { it.isDigit() }) {
                "${clean.substring(0, 4)} ${clean.substring(4)}"
            } else {
                raw
            }
            return VerificationCode(raw = clean, formatted = formatted)
        }
    }
}

@Serializable
data class MessageSummary(
    val id: String,
    val accountId: String,
    val from: MailAddress,
    val subject: String,
    val preview: String,
    val receivedAtLabel: String,
    val receivedAtEpochMs: Long,
    val seen: Boolean,
    val detectedCode: VerificationCode? = null,
)

@Serializable
data class MessageDetail(
    val id: String,
    val accountId: String,
    val from: MailAddress,
    val to: String,
    val subject: String,
    val receivedAtFullLabel: String,
    val receivedAtEpochMs: Long,
    val seen: Boolean,
    val htmlBody: String?,
    val textBody: String,
    val hasRemoteImages: Boolean = false,
    val detectedCode: VerificationCode? = null,
)

sealed interface MailEvent {
    data class Connected(val accountId: String) : MailEvent
    data class Disconnected(val accountId: String, val reason: String? = null) : MailEvent
    data class NewMessage(val summary: MessageSummary) : MailEvent
    data class MessageUpdated(val summary: MessageSummary) : MailEvent
    data class MessageDeleted(val accountId: String, val messageId: String) : MailEvent
}

enum class RefreshInterval(val label: String, val description: String, val intervalSeconds: Int?) {
    LIVE("Live", "New mail appears the moment it arrives.", null),
    FIFTEEN_SECONDS("15s", "Checks for new mail every 15 seconds.", 15),
    ONE_MINUTE("1m", "Checks for new mail every minute.", 60),
    MANUAL("Manual", "Pull down to check for new mail.", null),
}

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}
