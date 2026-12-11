import Shared
import SwiftUI

struct BurnerSwitcherSheetView: View {
    @Environment(\.tide) private var tide
    let state: InboxUiState
    let onDismiss: () -> Void
    let onCreateBurner: (String, MailDomain) -> Void
    let onSelectBurner: (String) -> Void
    let onDisposeBurner: (BurnerAccount) -> Void
    let onRenameBurner: (String, String?) -> Void
    let onConnectGmailOrImap: () -> Void

    @State private var username = "loud.heron63"
    @State private var selectedDomain: MailDomain?
    @State private var renaming: BurnerAccount?
    @State private var draftLabel = ""

    var body: some View {
        let currentDomain = selectedDomain ?? state.domains.first ?? MailDomain(id: "d1", domain: "mailsy.app", isActive: true)

        VStack(alignment: .leading, spacing: 14) {
            Text("New burner")
                .font(.system(size: 21, weight: .bold))
                .foregroundStyle(tide.textPrimary)
                .padding(.top, 28)

            // Split username + @domain input
            HStack(spacing: 0) {
                TextField("username", text: $username)
                    .font(.system(size: 15.5, weight: .medium, design: .monospaced))
                    .foregroundStyle(tide.textPrimary)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .padding(.horizontal, 16)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(tide.surfaceInput)

                Rectangle()
                    .fill(tide.border)
                    .frame(width: 1)

                Menu {
                    ForEach(state.domains, id: \.id) { domain in
                        Button("@\(domain.domain)") {
                            selectedDomain = domain
                        }
                    }
                } label: {
                    HStack {
                        Text("@\(currentDomain.domain)")
                            .font(.system(size: 13.5, design: .monospaced))
                            .foregroundStyle(tide.textSecondary)
                            .lineLimit(1)
                        Spacer()
                        Image(systemName: "chevron.down")
                            .font(.system(size: 11, weight: .semibold))
                            .foregroundStyle(tide.textSecondary)
                    }
                    .padding(.horizontal, 14)
                    .frame(width: 146, height: 54)
                    .background(tide.surfaceRaised)
                }
            }
            .frame(height: 54)
            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(tide.border, lineWidth: 1))

            if let error = state.burnerCreationError {
                Text(error)
                    .font(.system(size: 12.5))
                    .foregroundStyle(tide.destructiveText)
            }

            HStack(spacing: 10) {
                Button {
                    username = BurnerNameGenerator.shared.generate()
                } label: {
                    HStack(spacing: 8) {
                        Image(systemName: "shuffle")
                        Text("Random")
                    }
                    .font(.system(size: 15, weight: .medium))
                    .foregroundStyle(tide.textPrimary)
                    .frame(width: 130, height: 48)
                    .background(tide.surfaceRaised, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(tide.border, lineWidth: 1))
                }
                .buttonStyle(.plain)

                Button {
                    onCreateBurner(username, currentDomain)
                } label: {
                    Text(state.isCreatingBurner ? "Creating..." : "Create")
                        .font(.system(size: 15.5, weight: .semibold))
                        .foregroundStyle(tide.onAccent)
                        .frame(maxWidth: .infinity)
                        .frame(height: 48)
                        .background(tide.accent, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .buttonStyle(.plain)
            }

            Text("Active burners")
                .font(.system(size: 13.5, weight: .medium))
                .foregroundStyle(tide.textSecondary)
                .padding(.top, 8)

            List {
                ForEach(state.accounts, id: \.id) { account in
                    Button {
                        onSelectBurner(account.id)
                        onDismiss()
                    } label: {
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(account.displayLabel)
                                    .font(.system(size: 15.5, weight: account.label == nil ? .regular : .medium))
                                    .foregroundStyle(account.label == nil ? tide.textSecondary : tide.textPrimary)
                                Text(account.address)
                                    .font(.system(size: 13, design: .monospaced))
                                    .foregroundStyle(tide.textSecondary)
                            }
                            Spacer()
                            if account.unreadCount > 0 {
                                Text("\(account.unreadCount)")
                                    .font(.system(size: 12, weight: .semibold))
                                    .foregroundStyle(tide.textPrimary)
                                    .frame(width: 24, height: 24)
                                    .background(tide.accentBadgeBg, in: Circle())
                            }
                            if account.id == state.activeAccount?.id {
                                Image(systemName: "checkmark")
                                    .font(.system(size: 14, weight: .semibold))
                                    .foregroundStyle(tide.accentSoft)
                            }
                        }
                        .padding(.vertical, 6)
                    }
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets(top: 2, leading: 0, bottom: 2, trailing: 0))
                    .listRowSeparator(.hidden)
                    .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                        Button(role: .destructive) {
                            onDisposeBurner(account)
                        } label: {
                            Label("Dispose", systemImage: "trash")
                        }
                        .tint(Color(hex: 0xB3343C))
                    }
                    .swipeActions(edge: .leading) {
                        Button { startRename(account) } label: {
                            Label("Rename", systemImage: "pencil")
                        }
                        .tint(tide.accent)
                    }
                    .contextMenu {
                        Button { startRename(account) } label: {
                            Label("Rename", systemImage: "pencil")
                        }
                        Button(role: .destructive) { onDisposeBurner(account) } label: {
                            Label("Dispose", systemImage: "trash")
                        }
                    }
                }
            }
            .listStyle(.plain)
            .scrollContentBackground(.hidden)

            Button(action: onConnectGmailOrImap) {
                HStack(spacing: 12) {
                    Image(systemName: "envelope")
                        .foregroundStyle(tide.textSecondary)
                    Text("Connect Gmail or IMAP")
                        .font(.system(size: 15, weight: .medium))
                        .foregroundStyle(tide.textPrimary)
                    Spacer()
                    Image(systemName: "chevron.right")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(tide.textSecondary)
                }
                .padding(.horizontal, 16)
                .frame(height: 52)
                .background(tide.surfaceInput, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(tide.border, lineWidth: 1))
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, 20)
        .padding(.bottom, 20)
        .background(tide.surfaceCard.ignoresSafeArea())
        .alert(
            "Rename burner",
            isPresented: Binding(get: { renaming != nil }, set: { if !$0 { renaming = nil } }),
            presenting: renaming
        ) { account in
            TextField("Label", text: $draftLabel)
            Button("Save") { onRenameBurner(account.id, draftLabel) }
            Button("Cancel", role: .cancel) {}
        } message: { account in
            Text(account.address)
        }
    }

    private func startRename(_ account: BurnerAccount) {
        draftLabel = account.label ?? ""
        renaming = account
    }
}
