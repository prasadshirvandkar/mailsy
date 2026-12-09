package app.mailsy.shared.data

import app.mailsy.shared.model.BurnerAccount
import app.mailsy.shared.model.MailDomain
import app.mailsy.shared.model.MailEvent
import app.mailsy.shared.model.MessageDetail
import app.mailsy.shared.model.MessageSummary
import kotlinx.coroutines.flow.Flow

interface MailProvider {
    suspend fun domains(): List<MailDomain>
    suspend fun create(username: String, domain: MailDomain): BurnerAccount
    suspend fun dispose(account: BurnerAccount)
    suspend fun messages(account: BurnerAccount, page: Int = 1): List<MessageSummary>
    suspend fun message(account: BurnerAccount, id: String): MessageDetail
    suspend fun setSeen(account: BurnerAccount, id: String, seen: Boolean)
    suspend fun delete(account: BurnerAccount, id: String)
    fun events(account: BurnerAccount): Flow<MailEvent>
}
