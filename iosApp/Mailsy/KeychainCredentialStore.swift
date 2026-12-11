import Foundation
import Security
import Shared

/// Keeps mail.tm burner logins in the Keychain so burners survive app restarts.
///
/// One generic-password item per burner: the item's account is the mail.tm account id and its
/// data is a small JSON record. Items stay on this device (not synced to iCloud) and are readable
/// once the phone has been unlocked after boot.
final class KeychainCredentialStore: NSObject, CredentialStore {
    private let service = "app.mailsy.burners"

    private struct Entry: Codable {
        var address: String
        var password: String
        var token: String
        var createdAt: Date
    }

    func saveCredentials(accountId: String, address: String, password: String, token: String) {
        let createdAt = read(accountId)?.createdAt ?? Date()
        let entry = Entry(address: address, password: password, token: token, createdAt: createdAt)
        guard let data = try? JSONEncoder().encode(entry) else { return }

        let query = itemQuery(accountId)
        let status = SecItemUpdate(query as CFDictionary, [kSecValueData as String: data] as CFDictionary)
        if status == errSecItemNotFound {
            var add = query
            add[kSecValueData as String] = data
            add[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            SecItemAdd(add as CFDictionary, nil)
        }
    }

    func getToken(accountId: String) -> String? { read(accountId)?.token }
    func getPassword(accountId: String) -> String? { read(accountId)?.password }
    func getAddress(accountId: String) -> String? { read(accountId)?.address }

    func accountIds() -> [String] {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecMatchLimit as String: kSecMatchLimitAll,
            kSecReturnAttributes as String: true,
        ]
        var result: CFTypeRef?
        guard SecItemCopyMatching(query as CFDictionary, &result) == errSecSuccess,
              let items = result as? [[String: Any]] else { return [] }

        return items
            .compactMap { $0[kSecAttrAccount as String] as? String }
            .compactMap { id in read(id).map { (id, $0.createdAt) } }
            .sorted { $0.1 > $1.1 }
            .map(\.0)
    }

    func deleteCredentials(accountId: String) {
        SecItemDelete(itemQuery(accountId) as CFDictionary)
    }

    private func itemQuery(_ accountId: String) -> [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: accountId,
        ]
    }

    private func read(_ accountId: String) -> Entry? {
        var query = itemQuery(accountId)
        query[kSecMatchLimit as String] = kSecMatchLimitOne
        query[kSecReturnData as String] = true
        var result: CFTypeRef?
        guard SecItemCopyMatching(query as CFDictionary, &result) == errSecSuccess,
              let data = result as? Data else { return nil }
        return try? JSONDecoder().decode(Entry.self, from: data)
    }
}
