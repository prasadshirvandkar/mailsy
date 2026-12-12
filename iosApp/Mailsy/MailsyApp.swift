import Shared
import SwiftUI

@main
struct MailsyApp: App {
    init() {
        SharedModuleKt.doInitKoinIos()
    }

    var body: some Scene {
        WindowGroup {
            MailsyRootView()
        }
    }
}

/// Real devices talk to api.mail.tm from launch; the simulator keeps the sample inbox.
/// Either can be switched in Settings.
#if targetEnvironment(simulator)
private let startsWithRealMailTm = false
#else
private let startsWithRealMailTm = true
#endif

private enum Route: Hashable {
    case reader
    case settings
}

struct MailsyRootView: View {
    @Environment(\.colorScheme) private var systemColorScheme
    @Environment(\.scenePhase) private var scenePhase
    @State private var viewModel = InboxViewModel(fakeProvider: FakeMailProvider(), liveProvider: MailTmProvider(credentialStore: KeychainCredentialStore(), baseUrl: "https://api.mail.tm"), useRealMailTm: startsWithRealMailTm)
    @State private var uiState: InboxUiState = InboxUiState()
    @State private var path: [Route] = []
    @State private var showBurnerSheet = false
    @State private var showNotAvailableSheet = false
    @State private var burnerRequest: BurnerRequest?
    @Environment(\.openURL) private var openURL

    private var activePalette: TidePalette {
        switch uiState.themeMode {
        case .dark: return .dark
        case .light: return .light
        case .system: return systemColorScheme == .dark ? .dark : .light
        default: return .dark
        }
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            NavigationStack(path: $path) {
                HomeView(
                    state: uiState,
                    onRefresh: { viewModel.refresh() },
                    onOpenMessage: { id in
                        viewModel.openMessage(messageId: id)
                        path.append(.reader)
                    },
                    onOpenSwitcher: { showBurnerSheet = true },
                    onOpenSettings: { path.append(.settings) }
                )
                .toolbar(.hidden, for: .navigationBar)
                .navigationDestination(for: Route.self) { route in
                    switch route {
                    case .reader:
                        if let detail = uiState.selectedMessage {
                            EmailReaderView(
                                message: detail,
                                blockRemoteImagesSetting: uiState.blockRemoteImages,
                                onToggleUnread: { viewModel.toggleSelectedMessageUnread() },
                                onDelete: {
                                    viewModel.deleteSelectedMessage {
                                        if !path.isEmpty { path.removeLast() }
                                    }
                                }
                            )
                        }
                    case .settings:
                        SettingsView(
                            state: uiState,
                            onOpenBurners: { showBurnerSheet = true },
                            onAddGmailOrImap: { showNotAvailableSheet = true },
                            onSelectRefreshInterval: { viewModel.setRefreshInterval(interval: $0) },
                            onToggleBlockRemoteImages: { viewModel.setBlockRemoteImages(block: $0) },
                            onSelectThemeMode: { viewModel.setThemeMode(mode: $0) },
                            onToggleRealMailTm: { viewModel.setUseRealMailTm(enabled: $0) }
                        )
                    }
                }
            }

            if let pending = uiState.pendingDispose {
                HStack {
                    Text("Disposed \(pending.account.address)")
                        .font(.system(size: 13.5))
                        .foregroundStyle(activePalette.textPrimary)
                        .lineLimit(1)
                    Spacer()
                    Button("Undo") {
                        viewModel.undoDispose()
                    }
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(activePalette.accentSoft)
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .background(activePalette.surfaceRaised, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                .padding(.horizontal, 16)
                .padding(.bottom, 74) // clears Home's floating address bar
            }
        }
        .tint(activePalette.textPrimary)
        // Covers the back button, the edge swipe and the delete pop alike.
        .onChange(of: path) { _, newPath in
            if !newPath.contains(.reader), uiState.selectedMessage != nil {
                viewModel.closeMessage()
            }
        }
        // Retry a load that failed while the app was in the background or offline.
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { viewModel.onAppForeground() }
        }
        .environment(\.tide, activePalette)
        .preferredColorScheme(uiState.themeMode == .dark ? .dark : (uiState.themeMode == .light ? .light : nil))
        .sheet(isPresented: $showBurnerSheet) {
            BurnerSwitcherSheetView(
                state: uiState,
                onDismiss: { showBurnerSheet = false },
                onCreateBurner: { username, domain in
                    viewModel.createBurner(username: username, domain: domain) {
                        showBurnerSheet = false
                    }
                },
                onSelectBurner: { viewModel.selectAccount(accountId: $0) },
                onDisposeBurner: { viewModel.requestDisposeBurner(account: $0) },
                onRenameBurner: { viewModel.updateBurnerLabel(accountId: $0, newLabel: $1) },
                onConnectGmailOrImap: {
                    showBurnerSheet = false
                    showNotAvailableSheet = true
                }
            )
            .presentationDetents([.large])
            .presentationDragIndicator(.visible)
            .environment(\.tide, activePalette)
        }
        .sheet(isPresented: $showNotAvailableSheet) {
            VStack(alignment: .leading, spacing: 12) {
                Text("Not available yet")
                    .font(.system(size: 20, weight: .bold))
                    .foregroundStyle(activePalette.textPrimary)
                Text("Gmail and IMAP support is planned for a future release. Version 1 focuses on fast disposable burners.")
                    .font(.system(size: 14.5))
                    .foregroundStyle(activePalette.textSecondary)
                Button("Got it") { showNotAvailableSheet = false }
                    .font(.system(size: 15.5, weight: .semibold))
                    .foregroundStyle(activePalette.onAccent)
                    .frame(maxWidth: .infinity)
                    .frame(height: 48)
                    .background(activePalette.accent, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .buttonStyle(.plain)
                    .padding(.top, 8)
            }
            .padding(24)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .background(activePalette.surfaceCard.ignoresSafeArea())
            .presentationDetents([.height(220)])
            .presentationDragIndicator(.visible)
        }
        // Another app asking for a burner (see BurnerRequest).
        .onOpenURL { url in
            if let request = BurnerRequest.parse(url) { burnerRequest = request }
        }
        .sheet(item: $burnerRequest, onDismiss: nil) { request in
            BurnerRequestView(
                request: request,
                onCreate: { done in
                    viewModel.createBurnerForApp(label: request.label) { address, error in
                        if let address, let back = request.successURL(address: address) {
                            burnerRequest = nil
                            openURL(back)
                        } else {
                            done(error ?? "Couldn't create a burner.")
                        }
                    }
                },
                onCancel: {
                    burnerRequest = nil
                    if let cancel = request.cancel { openURL(cancel) }
                }
            )
            .presentationDetents([.height(300)])
            .presentationDragIndicator(.visible)
            .environment(\.tide, activePalette)
        }
        .task {
            for await next in viewModel.state {
                uiState = next
            }
        }
    }
}
