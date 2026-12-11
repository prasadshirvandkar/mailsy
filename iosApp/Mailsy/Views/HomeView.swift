import Shared
import SwiftUI
import UIKit

struct HomeView: View {
    @Environment(\.tide) private var tide
    let state: InboxUiState
    let onRefresh: () -> Void
    let onOpenMessage: (String) -> Void
    let onOpenSwitcher: () -> Void
    let onOpenSettings: () -> Void

    @State private var copiedAddress = false
    @State private var copiedCodeId: String? = nil

    var body: some View {
        let activeAddress = state.activeAccount?.address ?? ""
        let isEmpty = state.messages.isEmpty

        VStack(spacing: 0) {
            if isEmpty {
                emptyInboxContent(address: activeAddress)
            } else {
                ScrollView {
                    LazyVStack(spacing: 0) {
                        HStack {
                            Text("Inbox")
                                .font(.system(size: 20, weight: .bold))
                                .foregroundStyle(tide.textPrimary)
                            Spacer()
                            if state.unreadCount > 0 {
                                Text("\(state.unreadCount) unread")
                                    .font(.system(size: 13.5))
                                    .foregroundStyle(tide.textSecondary)
                            }
                        }
                        .padding(.horizontal, 20)
                        .padding(.top, 12)
                        .padding(.bottom, 14)

                        if let hero = state.heroCodeMessage {
                            heroCodeCard(hero)
                                .padding(.horizontal, 14)
                                .padding(.bottom, 12)
                        }

                        let remaining = state.heroCodeMessage != nil
                            ? state.messages.filter { $0.id != state.heroCodeMessage?.id }
                            : state.messages

                        ForEach(remaining, id: \.id) { msg in
                            emailRow(msg)
                        }
                    }
                    .padding(.bottom, 28)
                }
                .refreshable { onRefresh() }
            }
        }
        .safeAreaInset(edge: .bottom) {
            bottomAddressBar(address: activeAddress, showCopyButton: !isEmpty)
        }
        .background(tide.background.ignoresSafeArea())
    }

    /// Floating Liquid Glass bar above the home indicator: active burner, copy, settings.
    @ViewBuilder
    private func bottomAddressBar(address: String, showCopyButton: Bool) -> some View {
        GlassEffectContainer(spacing: 10) {
            HStack(spacing: 10) {
                Button(action: onOpenSwitcher) {
                    HStack(spacing: 8) {
                        ListeningDotView(isConnected: state.isConnected, dotSize: 7, showHalo: true)

                        Text(state.isConnected ? address : "Offline · \(address)")
                            .font(.system(size: 13.5, weight: .medium, design: .monospaced))
                            .foregroundStyle(tide.textPrimary)
                            .lineLimit(1)
                            .truncationMode(.middle)

                        Spacer(minLength: 0)

                        if state.unreadCount > 0 && showCopyButton {
                            Text("\(state.unreadCount)")
                                .font(.system(size: 11.5, weight: .semibold))
                                .foregroundStyle(tide.textPrimary)
                                .frame(width: 22, height: 22)
                                .background(tide.accentBadgeBg, in: Circle())
                        }

                        Image(systemName: "chevron.up")
                            .font(.system(size: 11, weight: .semibold))
                            .foregroundStyle(tide.textSecondary)
                    }
                    .padding(.horizontal, 16)
                    .frame(height: 52)
                    .contentShape(Capsule())
                }
                .buttonStyle(.plain)
                .glassEffect(.regular.interactive(), in: .capsule)
                .accessibilityLabel("Switch burner, \(address)")

                if showCopyButton {
                    Button {
                        copyToClipboard(address)
                        withAnimation(.bouncy) { copiedAddress = true }
                        Task {
                            try? await Task.sleep(nanoseconds: 1_800_000_000)
                            withAnimation(.smooth) { copiedAddress = false }
                        }
                    } label: {
                        Image(systemName: copiedAddress ? "checkmark" : "square.on.square")
                            .font(.system(size: 17, weight: .medium))
                            .foregroundStyle(copiedAddress ? tide.onLive : tide.onAccent)
                            .frame(width: 52, height: 52)
                            .contentShape(Circle())
                    }
                    .buttonStyle(.plain)
                    .glassEffect(.regular.tint(copiedAddress ? tide.live : tide.accent).interactive(), in: .circle)
                    .accessibilityLabel(copiedAddress ? "Address copied" : "Copy address")
                }

                Button(action: onOpenSettings) {
                    Image(systemName: "slider.horizontal.3")
                        .font(.system(size: 18, weight: .medium))
                        .foregroundStyle(tide.textPrimary)
                        .frame(width: 52, height: 52)
                        .contentShape(Circle())
                }
                .buttonStyle(.plain)
                .glassEffect(.regular.interactive(), in: .circle)
                .accessibilityLabel("Settings")
            }
        }
        .padding(.horizontal, 16)
        .padding(.bottom, 6)
    }

    @ViewBuilder
    private func heroCodeCard(_ message: MessageSummary) -> some View {
        let isCopied = copiedCodeId == message.id

        Button { onOpenMessage(message.id) } label: {
            HStack(alignment: .top, spacing: 14) {
                TideAvatarView(initial: message.from.initial, domain: message.from.domain, size: 42)

                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Text(message.from.name)
                            .font(.system(size: 15.5, weight: .semibold))
                            .foregroundStyle(tide.textPrimary)
                        if !message.seen {
                            Circle()
                                .fill(tide.unreadDot)
                                .frame(width: 7, height: 7)
                        }
                        Spacer()
                        Text(message.receivedAtLabel)
                            .font(.system(size: 12.5))
                            .foregroundStyle(tide.textSecondary)
                    }

                    Text(message.subject)
                        .font(.system(size: 14.5, weight: .medium))
                        .foregroundStyle(tide.textPrimary)
                        .lineLimit(1)

                    Text(message.preview)
                        .font(.system(size: 13.5))
                        .foregroundStyle(tide.textSecondary)
                        .lineLimit(1)

                    if let code = message.detectedCode {
                        Button {
                            copyToClipboard(code.raw)
                            withAnimation(.bouncy) { copiedCodeId = message.id }
                            Task {
                                try? await Task.sleep(nanoseconds: 1_800_000_000)
                                withAnimation(.smooth) {
                                    if copiedCodeId == message.id { copiedCodeId = nil }
                                }
                            }
                        } label: {
                            HStack(spacing: 10) {
                                if isCopied {
                                    Image(systemName: "checkmark")
                                        .font(.system(size: 13, weight: .semibold))
                                    Text("Copied")
                                        .font(.system(size: 14, weight: .semibold))
                                } else {
                                    Text("Copy")
                                        .font(.system(size: 14, weight: .medium))
                                    Text(code.formatted)
                                        .font(.system(size: 15, weight: .semibold, design: .monospaced))
                                }
                            }
                            .foregroundStyle(isCopied ? tide.onLive : tide.textPrimary)
                            .padding(.horizontal, 16)
                            .frame(height: 40)
                            .background(isCopied ? tide.live : tide.surfaceRaised, in: Capsule())
                            .overlay(Capsule().strokeBorder(isCopied ? tide.live : tide.border, lineWidth: 1))
                        }
                        .buttonStyle(.plain)
                        .padding(.top, 8)
                    }
                }
            }
            .padding(16)
            .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 22, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 22, style: .continuous).strokeBorder(tide.border, lineWidth: 1))
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private func emailRow(_ message: MessageSummary) -> some View {
        let primaryColor = message.seen ? tide.textRead : tide.textPrimary

        Button { onOpenMessage(message.id) } label: {
            HStack(alignment: .top, spacing: 14) {
                TideAvatarView(initial: message.from.initial, domain: message.from.domain, size: 42)

                VStack(alignment: .leading, spacing: 3) {
                    HStack {
                        Text(message.from.name)
                            .font(.system(size: 15.5, weight: message.seen ? .regular : .semibold))
                            .foregroundStyle(primaryColor)
                        if !message.seen {
                            Circle()
                                .fill(tide.unreadDot)
                                .frame(width: 7, height: 7)
                        }
                        Spacer()
                        Text(message.receivedAtLabel)
                            .font(.system(size: 12.5))
                            .foregroundStyle(tide.textSecondary)
                    }

                    Text(message.subject)
                        .font(.system(size: 14.5, weight: message.seen ? .regular : .medium))
                        .foregroundStyle(primaryColor)
                        .lineLimit(1)

                    Text(message.preview)
                        .font(.system(size: 13.5))
                        .foregroundStyle(tide.textSecondary)
                        .lineLimit(1)
                }
            }
            .padding(.horizontal, 24)
            .padding(.vertical, 14)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private func emptyInboxContent(address: String) -> some View {
        VStack(spacing: 0) {
            Spacer()

            ZStack {
                Circle().stroke(tide.border, lineWidth: 1).frame(width: 116, height: 116)
                Circle().stroke(tide.border, lineWidth: 1).frame(width: 82, height: 82)
                Circle().stroke(tide.border.opacity(0.7), lineWidth: 1).frame(width: 64, height: 64)
                ListeningDotView(isConnected: state.isConnected, dotSize: 10, showHalo: false)
            }

            Text("Inbox is quiet")
                .font(.system(size: 21, weight: .bold))
                .foregroundStyle(tide.textPrimary)
                .padding(.top, 22)

            Text(state.isConnected ? "Listening for incoming mail" : "Offline — pull down to retry")
                .font(.system(size: 14.5))
                .foregroundStyle(tide.textSecondary)
                .padding(.top, 6)

            Spacer()

            let parts = address.split(separator: "@", maxSplits: 1)
            let localPart = parts.first.map(String.init) ?? address
            let domainPart = parts.count > 1 ? "@\(parts[1])" : ""

            (Text(localPart).foregroundColor(tide.textPrimary).fontWeight(.semibold) +
             Text(domainPart).foregroundColor(tide.textSecondary))
                .font(.system(size: 16.5, design: .monospaced))
                .lineLimit(1)
                .truncationMode(.middle)
                .padding(.bottom, 14)

            HStack(spacing: 10) {
                Button(action: onOpenSwitcher) {
                    HStack(spacing: 6) {
                        Image(systemName: "plus")
                            .font(.system(size: 15, weight: .medium))
                        Text("New")
                            .font(.system(size: 15.5, weight: .medium))
                    }
                    .foregroundStyle(tide.textPrimary)
                    .frame(width: 114, height: 54)
                    .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(tide.border, lineWidth: 1))
                }
                .buttonStyle(.plain)

                Button {
                    copyToClipboard(address)
                    withAnimation(.bouncy) { copiedAddress = true }
                    Task {
                        try? await Task.sleep(nanoseconds: 1_800_000_000)
                        withAnimation(.smooth) { copiedAddress = false }
                    }
                } label: {
                    HStack(spacing: 6) {
                        if copiedAddress {
                            Image(systemName: "checkmark")
                                .font(.system(size: 15, weight: .semibold))
                            Text("Copied")
                                .font(.system(size: 16, weight: .semibold))
                        } else {
                            Text("Copy address")
                                .font(.system(size: 16, weight: .semibold))
                        }
                    }
                    .foregroundStyle(copiedAddress ? tide.onLive : tide.onAccent)
                    .frame(maxWidth: .infinity)
                    .frame(height: 54)
                    .background(copiedAddress ? tide.live : tide.accent, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 24)
        }
    }

    private func copyToClipboard(_ value: String) {
        UIPasteboard.general.string = value
        UINotificationFeedbackGenerator().notificationOccurred(.success)
    }
}
