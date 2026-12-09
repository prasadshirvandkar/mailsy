import Shared
import SwiftUI
import UIKit
import WebKit

struct EmailReaderView: View {
    @Environment(\.tide) private var tide
    let message: MessageDetail
    let blockRemoteImagesSetting: Bool
    let onBack: () -> Void
    let onToggleUnread: () -> Void
    let onDelete: () -> Void

    @State private var isHtmlMode = true
    @State private var imagesAllowed = false
    @State private var copiedCode = false

    var body: some View {
        let shouldBlockImages = blockRemoteImagesSetting && !imagesAllowed
        let showRemoteImagesBar = isHtmlMode && message.hasRemoteImages && shouldBlockImages

        VStack(spacing: 0) {
            // Top bar: <  | [HTML | Text] | unread + trash
            HStack {
                Button(action: onBack) {
                    Image(systemName: "chevron.left")
                        .font(.system(size: 19, weight: .medium))
                        .foregroundStyle(tide.textPrimary)
                        .frame(width: 44, height: 44)
                }
                .buttonStyle(.plain)

                Spacer()

                HStack(spacing: 2) {
                    segmentButton("HTML", selected: isHtmlMode) { isHtmlMode = true }
                    segmentButton("Text", selected: !isHtmlMode) { isHtmlMode = false }
                }
                .padding(3)
                .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(tide.border, lineWidth: 1))

                Spacer()

                HStack(spacing: 4) {
                    Button(action: onToggleUnread) {
                        Image(systemName: "envelope.badge")
                            .font(.system(size: 17))
                            .foregroundStyle(tide.textPrimary)
                            .frame(width: 40, height: 44)
                    }
                    .buttonStyle(.plain)

                    Button(action: onDelete) {
                        Image(systemName: "trash")
                            .font(.system(size: 17))
                            .foregroundStyle(tide.textPrimary)
                            .frame(width: 40, height: 44)
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 8)

            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    if let code = message.detectedCode {
                        HStack {
                            VStack(alignment: .leading, spacing: 4) {
                                Text("Verification code")
                                    .font(.system(size: 13.5))
                                    .foregroundStyle(tide.codeBannerLabel)
                                Text(code.formatted)
                                    .font(.system(size: 31, weight: .semibold, design: .monospaced))
                                    .foregroundStyle(tide.textPrimary)
                            }
                            Spacer()
                            Button {
                                UIPasteboard.general.string = code.raw
                                UINotificationFeedbackGenerator().notificationOccurred(.success)
                                withAnimation(.bouncy) { copiedCode = true }
                                Task {
                                    try? await Task.sleep(nanoseconds: 1_800_000_000)
                                    withAnimation(.smooth) { copiedCode = false }
                                }
                            } label: {
                                HStack(spacing: 5) {
                                    if copiedCode {
                                        Image(systemName: "checkmark")
                                        Text("Copied")
                                    } else {
                                        Text("Copy")
                                    }
                                }
                                .font(.system(size: 15.5, weight: .semibold))
                                .foregroundStyle(copiedCode ? tide.onLive : tide.onAccent)
                                .frame(width: 106, height: 50)
                                .background(copiedCode ? tide.live : tide.accent, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                            }
                            .buttonStyle(.plain)
                        }
                        .padding(18)
                        .background(tide.codeBannerBg, in: RoundedRectangle(cornerRadius: 22, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 22, style: .continuous).strokeBorder(tide.codeBannerBorder, lineWidth: 1))
                    }

                    Text(message.subject)
                        .font(.system(size: 23, weight: .bold))
                        .foregroundStyle(tide.textPrimary)

                    HStack(alignment: .top, spacing: 12) {
                        TideAvatarView(initial: message.from.initial, domain: message.from.domain, size: 40)

                        VStack(alignment: .leading, spacing: 4) {
                            HStack {
                                Text(message.from.name)
                                    .font(.system(size: 15.5, weight: .semibold))
                                    .foregroundStyle(tide.textPrimary)
                                Spacer()
                                Text(message.receivedAtFullLabel)
                                    .font(.system(size: 12.5))
                                    .foregroundStyle(tide.textSecondary)
                            }
                            HStack(spacing: 8) {
                                Text("From")
                                    .font(.system(size: 13))
                                    .foregroundStyle(tide.textSecondary)
                                    .frame(width: 34, alignment: .leading)
                                Text(message.from.address)
                                    .font(.system(size: 12.5, design: .monospaced))
                                    .foregroundStyle(tide.textRead)
                            }
                            HStack(spacing: 8) {
                                Text("To")
                                    .font(.system(size: 13))
                                    .foregroundStyle(tide.textSecondary)
                                    .frame(width: 34, alignment: .leading)
                                Text(message.to)
                                    .font(.system(size: 12.5, design: .monospaced))
                                    .foregroundStyle(tide.textRead)
                            }
                        }
                    }

                    // Email body card
                    VStack(alignment: .leading, spacing: 14) {
                        if isHtmlMode && message.hasRemoteImages && shouldBlockImages {
                            Text("Image blocked")
                                .font(.system(size: 13.5))
                                .foregroundStyle(tide.textSecondary)
                                .frame(maxWidth: .infinity)
                                .frame(height: 54)
                                .overlay(
                                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                                        .stroke(tide.border, style: StrokeStyle(lineWidth: 1.2, dash: [6, 5]))
                                )
                        }

                        if isHtmlMode && message.id == "msg-github" {
                            Text("Finish signing in")
                                .font(.system(size: 18, weight: .bold))
                                .foregroundStyle(tide.textPrimary)
                            Text("Enter this code on the sign-in page to verify your email address.")
                                .font(.system(size: 15))
                                .foregroundStyle(tide.textRead)
                            Text(message.detectedCode?.formatted ?? "482 910")
                                .font(.system(size: 24, weight: .semibold, design: .monospaced))
                                .foregroundStyle(tide.textPrimary)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 18)
                                .background(tide.surfaceRaised, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                            Text("The code expires in 15 minutes and works once.")
                                .font(.system(size: 15))
                                .foregroundStyle(tide.textRead)
                            Divider().overlay(tide.borderSubtle)
                            Text("Didn't try to sign in? You can ignore this email.")
                                .font(.system(size: 13))
                                .foregroundStyle(tide.textSecondary)
                        } else if isHtmlMode, let html = message.htmlBody, !html.isEmpty {
                            SafeHTMLWebView(html: html, blockRemoteImages: shouldBlockImages, isDark: tide.isDark)
                                .frame(minHeight: 280)
                        } else {
                            Text(message.textBody)
                                .font(.system(size: 15))
                                .foregroundStyle(tide.textRead)
                                .lineSpacing(5)
                        }
                    }
                    .padding(18)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 22, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 22, style: .continuous).strokeBorder(tide.border, lineWidth: 1))
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 24)
            }

            if showRemoteImagesBar {
                Divider().overlay(tide.borderSubtle)
                HStack {
                    Image(systemName: "shield")
                        .foregroundStyle(tide.textSecondary)
                    Text("Remote images blocked")
                        .font(.system(size: 14))
                        .foregroundStyle(tide.textSecondary)
                    Spacer()
                    Button("Load") {
                        imagesAllowed = true
                    }
                    .font(.system(size: 14.5, weight: .medium))
                    .foregroundStyle(tide.textPrimary)
                    .padding(.horizontal, 22)
                    .frame(height: 40)
                    .background(tide.surfaceCard, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).strokeBorder(tide.border, lineWidth: 1))
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
            }
        }
        .background(tide.background.ignoresSafeArea())
        .navigationBarBackButtonHidden(true)
    }

    private func segmentButton(_ title: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 14, weight: selected ? .semibold : .medium))
                .foregroundStyle(selected ? tide.textPrimary : tide.textSecondary)
                .frame(width: 68, height: 34)
                .background(selected ? tide.surfaceSelected : Color.clear, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}

private struct SafeHTMLWebView: UIViewRepresentable {
    let html: String
    let blockRemoteImages: Bool
    let isDark: Bool

    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.websiteDataStore = .nonPersistent()
        config.defaultWebpagePreferences.allowsContentJavaScript = false
        let webView = WKWebView(frame: .zero, configuration: config)
        webView.isOpaque = false
        webView.backgroundColor = .clear
        webView.scrollView.backgroundColor = .clear
        return webView
    }

    func updateUIView(_ webView: WKWebView, context: Context) {
        let csp = blockRemoteImages
            ? "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; style-src 'unsafe-inline'; img-src data:;\">"
            : "<meta http-equiv=\"Content-Security-Policy\" content=\"script-src 'none';\">"
        let fg = isDark ? "#DDE7EA" : "#10191C"
        let wrapped = """
        <!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">\(csp)
        <style>body{margin:0;background:transparent;color:\(fg);font-family:-apple-system,sans-serif;font-size:15px;line-height:1.55;}a{color:#8BD2DC;}img{max-width:100%;height:auto;}</style>
        </head><body>\(html)</body></html>
        """
        webView.loadHTMLString(wrapped, baseURL: nil)
    }
}
