import SwiftUI

/// Another app (Drift's "Burner Email") asking for a fresh address, through an x-callback-url:
///
///     mailsy://x-callback-url/new-burner?label=shop.example.com&x-source=Drift
///         &x-success=drift://mailsy-burner&x-cancel=drift://mailsy-burner?cancelled=1
///
/// Like a reply-paid envelope: the request carries the address to answer to. Mailsy asks the
/// person first, then opens `x-success` with `address=` added, or `x-cancel`. Only the address
/// goes back; the password and token stay in the Keychain, and the mail lands in Mailsy.
struct BurnerRequest: Identifiable, Equatable {
    let id = UUID()
    let label: String?
    let source: String?
    let success: URL
    let cancel: URL?

    /// Nil unless [url] is a well-formed request whose answer goes to another app, never to a
    /// website or back to Mailsy itself.
    static func parse(_ url: URL) -> BurnerRequest? {
        guard url.scheme?.lowercased() == "mailsy", url.host?.lowercased() == "x-callback-url",
              url.path.lowercased() == "/new-burner",
              let items = URLComponents(url: url, resolvingAgainstBaseURL: false)?.queryItems
        else { return nil }
        func value(_ name: String) -> String? {
            items.first { $0.name == name }?.value?.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty
        }
        guard let success = value("x-success").flatMap(URL.init(string:)), isAppURL(success) else { return nil }
        let cancel = value("x-cancel").flatMap(URL.init(string:)).flatMap { isAppURL($0) ? $0 : nil }
        return BurnerRequest(
            label: value("label").map { String($0.prefix(60)) },
            source: value("x-source").map { String($0.prefix(40)) },
            success: success,
            cancel: cancel
        )
    }

    /// The URL to open once the burner exists: [success] with `address=` added.
    func successURL(address: String) -> URL? {
        guard var parts = URLComponents(url: success, resolvingAgainstBaseURL: false) else { return nil }
        parts.queryItems = (parts.queryItems ?? []) + [URLQueryItem(name: "address", value: address)]
        return parts.url
    }

    private static func isAppURL(_ url: URL) -> Bool {
        guard let scheme = url.scheme?.lowercased() else { return false }
        return !["http", "https", "mailsy", "javascript", "file", "data"].contains(scheme)
    }
}

private extension String {
    var nilIfEmpty: String? { isEmpty ? nil : self }
}

struct BurnerRequestView: View {
    @Environment(\.tide) private var tide
    let request: BurnerRequest
    let onCreate: (_ done: @escaping (_ error: String?) -> Void) -> Void
    let onCancel: () -> Void
    @State private var working = false
    @State private var error: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(request.label.map { "New burner for \($0)?" } ?? "New burner?")
                .font(.system(size: 20, weight: .bold))
                .foregroundStyle(tide.textPrimary)
            Text("\(request.source ?? "An app") asked for a fresh address. It gets the address only; the mail arrives here in Mailsy, codes and all.")
                .font(.system(size: 14.5))
                .foregroundStyle(tide.textSecondary)
                .fixedSize(horizontal: false, vertical: true)
            if let error {
                Text(error).font(.system(size: 14)).foregroundStyle(tide.destructiveText)
            }
            Button {
                working = true
                error = nil
                onCreate { failure in
                    working = false
                    error = failure
                }
            } label: {
                HStack(spacing: 10) {
                    if working { ProgressView().tint(tide.onAccent) }
                    Text(error == nil ? "Create Burner" : "Try Again")
                }
                .font(.system(size: 15.5, weight: .semibold))
                .foregroundStyle(tide.onAccent)
                .frame(maxWidth: .infinity)
                .frame(height: 48)
                .background(tide.accent, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            }
            .buttonStyle(.plain)
            .disabled(working)
            .padding(.top, 6)
            Button("Cancel", action: onCancel)
                .font(.system(size: 15.5, weight: .semibold))
                .foregroundStyle(tide.textPrimary)
                .frame(maxWidth: .infinity)
                .frame(height: 48)
                .background(tide.surfaceRaised, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                .buttonStyle(.plain)
                .disabled(working)
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(tide.surfaceCard.ignoresSafeArea())
        .interactiveDismissDisabled(working)
    }
}
