import Shared
import SwiftUI

@main
struct MailsyApp: App {
    init() {
        SharedModuleKt.doInitKoinIos()
    }

    var body: some Scene {
        WindowGroup {
            Phase1PlainInboxView()
        }
    }
}

struct Phase1PlainInboxView: View {
    @State private var viewModel = InboxViewModel(provider: FakeMailProvider())
    @State private var uiState: InboxUiState = InboxUiState()

    var body: some View {
        NavigationStack {
            List {
                if let account = uiState.activeAccount {
                    Section("Active Burner") {
                        Text(account.address)
                            .font(.system(.subheadline, design: .monospaced))
                    }
                }
                Section("Inbox") {
                    ForEach(uiState.messages, id: \.id) { message in
                        VStack(alignment: .leading, spacing: 4) {
                            HStack {
                                Text(message.from.name)
                                    .font(.headline)
                                Spacer()
                                Text(message.receivedAtLabel)
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            Text(message.subject)
                                .font(.subheadline)
                            Text(message.preview)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                            if let code = message.detectedCode {
                                Text("Code: \(code.formatted)")
                                    .font(.system(.caption, design: .monospaced))
                            }
                        }
                        .padding(.vertical, 2)
                    }
                }
            }
            .navigationTitle("Mailsy")
        }
        .task {
            for await next in viewModel.state {
                uiState = next
            }
        }
    }
}
