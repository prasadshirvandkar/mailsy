package app.mailsy.shared

import app.mailsy.shared.data.FakeMailProvider
import app.mailsy.shared.data.MailTmProvider
import app.mailsy.shared.model.RefreshInterval
import app.mailsy.shared.vm.InboxViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * A burner made for another app (Drift's "Burner Email"), on the sample inbox. The view model runs
 * on the test's scheduler, with auto-refresh off so its polling loop never starts.
 */
class BurnerForAppTest {

    @Test
    fun createsLabelledActiveBurnerAndReturnsOnlyItsAddress() = runTest {
        val vm = InboxViewModel(FakeMailProvider(), MailTmProvider(), scope = CoroutineScope(coroutineContext + Job()))
        vm.setRefreshInterval(RefreshInterval.MANUAL)
        var address: String? = null
        var error: String? = "not called"
        vm.createBurnerForApp("  shop.example.com ") { a, e -> address = a; error = e }
        advanceUntilIdle()

        assertNull(error)
        assertNotNull(address)
        val state = vm.state.value
        assertEquals(address, state.activeAccount?.address)
        assertEquals(address, state.accounts.first().address)
        assertEquals("shop.example.com", state.activeAccount?.label)
        // The restored sample list is still there, under the new burner.
        assertEquals(5, state.accounts.size)
        vm.clear()
    }

    @Test
    fun blankLabelIsDroppedAndLongOnesAreCut() = runTest {
        val vm = InboxViewModel(FakeMailProvider(), MailTmProvider(), scope = CoroutineScope(coroutineContext + Job()))
        vm.setRefreshInterval(RefreshInterval.MANUAL)
        vm.createBurnerForApp("   ") { _, _ -> }
        advanceUntilIdle()
        assertNull(vm.state.value.activeAccount?.label)

        vm.createBurnerForApp("x".repeat(200)) { _, _ -> }
        advanceUntilIdle()
        assertEquals(60, vm.state.value.activeAccount?.label?.length)
        vm.clear()
    }
}
