package app.mailsy.shared

import app.mailsy.shared.data.FakeMailProvider
import app.mailsy.shared.logic.BurnerNameGenerator
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FakeMailProviderTest {

    @Test
    fun seedAccountsMatchDesignScreenshots() = runTest {
        val provider = FakeMailProvider()
        val accounts = provider.seedAccounts()
        assertEquals(4, accounts.size)
        assertEquals("fox.ember27@mailsy.app", accounts[0].address)
        assertEquals("Dev trials", accounts[0].label)
        assertEquals(3, accounts[0].unreadCount)

        val messages = provider.messages(accounts[0])
        assertEquals(5, messages.size)
        assertEquals("GitHub", messages[0].from.name)
        assertEquals("482910", messages[0].detectedCode?.raw)
        assertEquals("482 910", messages[0].detectedCode?.formatted)
    }

    @Test
    fun createAndDisposeBurnerWorks() = runTest {
        val provider = FakeMailProvider()
        val domain = provider.domains().first()
        val created = provider.create("loud.heron63", domain)
        assertEquals("loud.heron63@mailsy.app", created.address)
        assertTrue(provider.messages(created).isEmpty())

        provider.dispose(created)
        assertFalse(provider.seedAccounts().any { it.id == created.id })
    }

    @Test
    fun burnerNameGeneratorProducesValidNames() {
        repeat(20) {
            val name = BurnerNameGenerator.generate()
            assertTrue(BurnerNameGenerator.isValidUsername(name), "Invalid generated name: $name")
            assertNotNull(Regex("^[a-z]+\\.[a-z]+\\d{2}$").matchEntire(name))
        }
    }
}
