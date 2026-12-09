import Shared
import SwiftUI

struct SettingsView: View {
    @Environment(\.tide) private var tide
    let state: InboxUiState
    let onBack: () -> Void
    let onOpenBurners: () -> Void
    let onAddGmailOrImap: () -> Void
    let onSelectRefreshInterval: (RefreshInterval) -> Void
    let onToggleBlockRemoteImages: (Bool) -> Void
    let onSelectThemeMode: (AppThemeMode) -> Void
    let onToggleRealMailTm: (Bool) -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 6) {
                Button(action: onBack) {
                    Image(systemName: "chevron.left")
                        .font(.system(size: 19, weight: .medium))
                        .foregroundStyle(tide.textPrimary)
                        .frame(width: 44, height: 44)
                }
                .buttonStyle(.plain)

                Text("Settings")
                    .font(.system(size: 23, weight: .bold))
                    .foregroundStyle(tide.textPrimary)
                Spacer()
            }
            .padding(.horizontal, 10)
            .padding(.vertical, 10)

            ScrollView {
                VStack(alignment: .leading, spacing: 22) {
                    // Connected accounts
                    VStack(alignment: .leading, spacing: 10) {
                        Text("Connected accounts")
                            .font(.system(size: 14, weight: .medium))
                            .foregroundStyle(tide.textSecondary)

                        VStack(spacing: 0) {
                            Button(action: onOpenBurners) {
                                HStack(spacing: 14) {
                                    Text("M")
                                        .font(.system(size: 19, weight: .bold))
                                        .foregroundStyle(tide.onAccent)
                                        .frame(width: 44, height: 44)
                                        .background(tide.accent, in: RoundedRectangle(cornerRadius: 12, style: .continuous))

                                    VStack(alignment: .leading, spacing: 3) {
                                        Text("Mailsy burners")
                                            .font(.system(size: 16, weight: .medium))
                                            .foregroundStyle(tide.textPrimary)
                                        HStack(spacing: 6) {
                                            ListeningDotView(isConnected: state.isConnected, dotSize: 7, showHalo: false)
                                            Text("\(state.accounts.count) active, \(state.isConnected ? "listening" : "offline")")
                                                .font(.system(size: 13.5))
                                                .foregroundStyle(tide.textSecondary)
                                        }
                                    }
                                    Spacer()
                                    Image(systemName: "chevron.right")
                                        .font(.system(size: 13, weight: .semibold))
                                        .foregroundStyle(tide.textSecondary)
                                }
                                .padding(16)
                            }
                            .buttonStyle(.plain)

                            Divider().overlay(tide.borderSubtle).padding(.horizontal, 16)

                            Button(action: onAddGmailOrImap) {
                                HStack(spacing: 14) {
                                    Image(systemName: "plus")
                                        .font(.system(size: 18, weight: .medium))
                                        .foregroundStyle(tide.textPrimary)
                                        .frame(width: 44, height: 44)
                                        .overlay(
                                            RoundedRectangle(cornerRadius: 12, style: .continuous)
                                                .stroke(tide.border, style: StrokeStyle(lineWidth: 1.4, dash: [5, 4]))
                                        )

                                    VStack(alignment: .leading, spacing: 2) {
                                        Text("Add Gmail or IMAP")
                                            .font(.system(size: 16, weight: .medium))
                                            .foregroundStyle(tide.textPrimary)
                                        Text("Read a permanent inbox here too")
                                            .font(.system(size: 13))
                                            .foregroundStyle(tide.textSecondary)
                                    }
                                    Spacer()
                                }
                                .padding(16)
                            }
                            .buttonStyle(.plain)
                        }
                        .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).strokeBorder(tide.border, lineWidth: 1))
                    }

                    // Auto-refresh
                    VStack(alignment: .leading, spacing: 10) {
                        Text("Auto-refresh")
                            .font(.system(size: 14, weight: .medium))
                            .foregroundStyle(tide.textSecondary)

                        HStack(spacing: 4) {
                            ForEach(RefreshInterval.allCases, id: \.name) { option in
                                let selected = option == state.refreshInterval
                                Button { onSelectRefreshInterval(option) } label: {
                                    Text(option.label)
                                        .font(.system(size: 14.5, weight: selected ? .semibold : .medium))
                                        .foregroundStyle(selected ? tide.textPrimary : tide.textSecondary)
                                        .frame(maxWidth: .infinity)
                                        .frame(height: 46)
                                        .background(selected ? tide.surfaceSelected : Color.clear, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(4)
                        .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(tide.border, lineWidth: 1))

                        Text(state.refreshInterval.description_)
                            .font(.system(size: 13))
                            .foregroundStyle(tide.textSecondary)
                    }

                    // Privacy
                    VStack(alignment: .leading, spacing: 10) {
                        Text("Privacy")
                            .font(.system(size: 14, weight: .medium))
                            .foregroundStyle(tide.textSecondary)

                        HStack {
                            VStack(alignment: .leading, spacing: 3) {
                                Text("Block remote images")
                                    .font(.system(size: 16, weight: .medium))
                                    .foregroundStyle(tide.textPrimary)
                                Text("Stops senders seeing when you open an email")
                                    .font(.system(size: 13))
                                    .foregroundStyle(tide.textSecondary)
                            }
                            Spacer()
                            Toggle("", isOn: Binding(
                                get: { state.blockRemoteImages },
                                set: { onToggleBlockRemoteImages($0) }
                            ))
                            .labelsHidden()
                            .tint(tide.accent)
                        }
                        .padding(16)
                        .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).strokeBorder(tide.border, lineWidth: 1))
                    }

                    // Theme
                    VStack(alignment: .leading, spacing: 10) {
                        Text("Theme")
                            .font(.system(size: 14, weight: .medium))
                            .foregroundStyle(tide.textSecondary)

                        HStack(spacing: 10) {
                            ForEach(AppThemeMode.allCases, id: \.name) { mode in
                                themePreviewTile(mode: mode, selected: mode == state.themeMode)
                            }
                        }
                        .padding(14)
                        .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).strokeBorder(tide.border, lineWidth: 1))
                    }

                    // Live mail.tm toggle
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Use live mail.tm server")
                                .font(.system(size: 15, weight: .medium))
                                .foregroundStyle(tide.textPrimary)
                            Text(state.useRealMailTm ? "Connected to api.mail.tm" : "Showing sample inbox data")
                                .font(.system(size: 12.5))
                                .foregroundStyle(tide.textSecondary)
                        }
                        Spacer()
                        Toggle("", isOn: Binding(
                            get: { state.useRealMailTm },
                            set: { onToggleRealMailTm($0) }
                        ))
                        .labelsHidden()
                        .tint(tide.accent)
                    }
                    .padding(16)
                    .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).strokeBorder(tide.border, lineWidth: 1))

                    HStack {
                        Spacer()
                        Link("Mail by mail.tm", destination: URL(string: "https://mail.tm")!)
                            .font(.system(size: 12.5))
                            .foregroundStyle(tide.textMuted)
                        Spacer()
                    }
                    .padding(.bottom, 24)
                }
                .padding(.horizontal, 16)
            }
        }
        .background(tide.background.ignoresSafeArea())
        .navigationBarBackButtonHidden(true)
    }

    @ViewBuilder
    private func themePreviewTile(mode: AppThemeMode, selected: Bool) -> some View {
        Button { onSelectThemeMode(mode) } label: {
            VStack(spacing: 8) {
                ZStack {
                    if mode == .dark {
                        Color(hex: 0x0A0F11)
                    } else if mode == .light {
                        Color(hex: 0xF6F9FA)
                    } else {
                        HStack(spacing: 0) {
                            Color(hex: 0x0A0F11)
                            Color(hex: 0xF6F9FA)
                        }
                    }

                    VStack(alignment: .leading, spacing: 8) {
                        Capsule().fill(tide.accent).frame(width: 34, height: 6)
                        Capsule().fill(mode == .light ? Color(hex: 0xC5D2D6) : Color(hex: 0x3E4E54)).frame(height: 5)
                        Capsule().fill(mode == .light ? Color(hex: 0xDCE5E8) : Color(hex: 0x283439)).frame(width: 46, height: 5)
                    }
                    .padding(12)
                }
                .frame(height: 74)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .strokeBorder(selected ? tide.accent : tide.border, lineWidth: selected ? 2 : 1)
                )

                Text(mode.label)
                    .font(.system(size: 13.5, weight: selected ? .semibold : .regular))
                    .foregroundStyle(selected ? tide.textPrimary : tide.textSecondary)
            }
        }
        .buttonStyle(.plain)
    }
}
