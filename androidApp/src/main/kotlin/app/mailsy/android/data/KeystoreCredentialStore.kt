package app.mailsy.android.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import app.mailsy.shared.data.CredentialStore
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps each burner's address, password, token and label so burners survive app restarts.
 * Every entry is encrypted with an AES-GCM key that lives in the Android Keystore and never
 * leaves it; the ciphertext sits in app-private SharedPreferences (backups are off in the
 * manifest, and the key is device-bound, so nothing is readable off-device).
 */
class KeystoreCredentialStore(context: Context) : CredentialStore {
    private val prefs = context.getSharedPreferences("mailsy_burners", Context.MODE_PRIVATE)

    private data class Entry(
        val address: String,
        val password: String,
        val token: String,
        val createdAt: Long,
        val label: String?,
    )

    @Synchronized
    override fun saveCredentials(accountId: String, address: String, password: String, token: String) {
        val existing = read(accountId)
        write(
            accountId,
            Entry(
                address = address,
                password = password,
                token = token,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                label = existing?.label,
            ),
        )
    }

    override fun getToken(accountId: String): String? = read(accountId)?.token
    override fun getPassword(accountId: String): String? = read(accountId)?.password
    override fun getAddress(accountId: String): String? = read(accountId)?.address
    override fun getLabel(accountId: String): String? = read(accountId)?.label

    @Synchronized
    override fun saveLabel(accountId: String, label: String?) {
        val existing = read(accountId) ?: return
        write(accountId, existing.copy(label = label))
    }

    /** Saved burners, newest first. */
    override fun accountIds(): List<String> = prefs.all.keys
        .mapNotNull { id -> read(id)?.let { id to it.createdAt } }
        .sortedByDescending { it.second }
        .map { it.first }

    @Synchronized
    override fun deleteCredentials(accountId: String) {
        prefs.edit().remove(accountId).apply()
    }

    private fun read(accountId: String): Entry? {
        val stored = prefs.getString(accountId, null) ?: return null
        return try {
            val json = JSONObject(decrypt(stored))
            Entry(
                address = json.getString("address"),
                password = json.getString("password"),
                token = json.getString("token"),
                createdAt = json.optLong("createdAt", 0L),
                label = if (json.isNull("label")) null else json.optString("label"),
            )
        } catch (e: Exception) {
            // Unreadable (for example the Keystore key was reset): forget it rather than crash.
            prefs.edit().remove(accountId).apply()
            null
        }
    }

    private fun write(accountId: String, entry: Entry) {
        val json = JSONObject()
            .put("address", entry.address)
            .put("password", entry.password)
            .put("token", entry.token)
            .put("createdAt", entry.createdAt)
            .put("label", entry.label ?: JSONObject.NULL)
        prefs.edit().putString(accountId, encrypt(json.toString())).apply()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val sealed = cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(sealed, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val sealed = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, sealed, 0, IV_BYTES))
        return String(cipher.doFinal(sealed, IV_BYTES, sealed.size - IV_BYTES), Charsets.UTF_8)
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val KEY_ALIAS = "mailsy_burners_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
    }
}
