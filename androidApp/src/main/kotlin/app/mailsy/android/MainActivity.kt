package app.mailsy.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.mailsy.android.theme.LocalTidePalette
import app.mailsy.android.theme.MailsyTideTheme
import app.mailsy.android.ui.components.NotAvailableYetSheet
import app.mailsy.android.ui.screens.BurnerSwitcherSheet
import app.mailsy.android.ui.screens.EmailReaderScreen
import app.mailsy.android.ui.screens.HomeScreen
import app.mailsy.android.ui.screens.SettingsScreen
import app.mailsy.shared.vm.InboxViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import org.koin.compose.koinInject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            MailsyRootApp()
        }
    }
}

@Composable
private fun MailsyRootApp(
    viewModel: InboxViewModel = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onAppForeground() }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    var showBurnerSheet by remember { mutableStateOf(false) }
    var showNotAvailableSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.pendingDispose) {
        val pending = state.pendingDispose ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Disposed ${pending.account.address}",
            actionLabel = "Undo",
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoDispose()
        }
    }

    MailsyTideTheme(themeMode = state.themeMode) {
        val palette = LocalTidePalette.current

        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = "home",
            ) {
                composable("home") {
                    HomeScreen(
                        state = state,
                        onRefresh = { viewModel.refresh() },
                        onOpenMessage = { id ->
                            viewModel.openMessage(id)
                            navController.navigate("reader")
                        },
                        onOpenSwitcher = { showBurnerSheet = true },
                        onOpenSettings = { navController.navigate("settings") },
                    )
                }

                composable("reader") {
                    val selected = state.selectedMessage
                    if (selected != null) {
                        EmailReaderScreen(
                            message = selected,
                            blockRemoteImagesSetting = state.blockRemoteImages,
                            onBack = {
                                viewModel.closeMessage()
                                navController.popBackStack()
                            },
                            onToggleUnread = { viewModel.toggleSelectedMessageUnread() },
                            onDelete = {
                                viewModel.deleteSelectedMessage {
                                    navController.popBackStack()
                                }
                            },
                        )
                    }
                }

                composable("settings") {
                    SettingsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenBurners = { showBurnerSheet = true },
                        onAddGmailOrImap = { showNotAvailableSheet = true },
                        onSelectRefreshInterval = { viewModel.setRefreshInterval(it) },
                        onToggleBlockRemoteImages = { viewModel.setBlockRemoteImages(it) },
                        onSelectThemeMode = { viewModel.setThemeMode(it) },
                        onToggleRealMailTm = { viewModel.setUseRealMailTm(it) },
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = palette.surfaceRaised,
                    contentColor = palette.textPrimary,
                    actionColor = palette.accentSoft,
                )
            }
        }

        if (showBurnerSheet) {
            BurnerSwitcherSheet(
                state = state,
                onDismiss = { showBurnerSheet = false },
                onCreateBurner = { username, domain ->
                    viewModel.createBurner(username, domain) {
                        showBurnerSheet = false
                    }
                },
                onClearError = { viewModel.clearBurnerError() },
                onSelectBurner = { viewModel.selectAccount(it) },
                onDisposeBurner = { viewModel.requestDisposeBurner(it) },
                onUpdateLabel = { id, label -> viewModel.updateBurnerLabel(id, label) },
                onConnectGmailOrImap = {
                    showBurnerSheet = false
                    showNotAvailableSheet = true
                },
            )
        }

        if (showNotAvailableSheet) {
            NotAvailableYetSheet(onDismiss = { showNotAvailableSheet = false })
        }
    }
}
