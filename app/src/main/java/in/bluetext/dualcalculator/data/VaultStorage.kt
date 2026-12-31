package `in`.bluetext.dualcalculator.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.content.edit
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class VaultStorage(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val filesDir: File = File(context.filesDir, "vault_files").apply {
        mkdirs()
        runCatching { File(this, ".nomedia").createNewFile() }
    }

    fun hasPassword(): Boolean = !prefs.getString(KEY_PWD_HASH, null).isNullOrEmpty()

    fun setPassword(password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        prefs.edit { putString(KEY_PWD_SALT, salt); putString(KEY_PWD_HASH, sha256("$salt:$password")) }
    }

    fun verifyPassword(password: String): Boolean {
        val salt = prefs.getString(KEY_PWD_SALT, null) ?: return false
        val expected = prefs.getString(KEY_PWD_HASH, null) ?: return false
        return sha256("$salt:$password") == expected
    }

    fun hasDecoyPassword(): Boolean = !prefs.getString(KEY_DECOY_HASH, null).isNullOrEmpty()

    fun setDecoyPassword(password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        prefs.edit { putString(KEY_DECOY_SALT, salt); putString(KEY_DECOY_HASH, sha256("$salt:$password")) }
    }

    fun clearDecoyPassword() { prefs.edit { remove(KEY_DECOY_SALT); remove(KEY_DECOY_HASH) } }

    fun verifyDecoyPassword(password: String): Boolean {
        val salt = prefs.getString(KEY_DECOY_SALT, null) ?: return false
        val expected = prefs.getString(KEY_DECOY_HASH, null) ?: return false
        return sha256("$salt:$password") == expected
    }

    var useBiometric: Boolean
        get() = prefs.getBoolean(KEY_USE_BIOMETRIC, true)
        set(value) = prefs.edit { putBoolean(KEY_USE_BIOMETRIC, value) }

    var lastRestoreTreeUri: String?
        get() = prefs.getString(KEY_LAST_RESTORE_URI, null)
        set(value) = prefs.edit { putString(KEY_LAST_RESTORE_URI, value) }

    var sortOrder: String
        get() = prefs.getString(KEY_SORT_ORDER, "date_desc") ?: "date_desc"
        set(value) = prefs.edit { putString(KEY_SORT_ORDER, value) }

    var autoLockSeconds: Int
        get() = prefs.getInt(KEY_AUTO_LOCK_SEC, 0)
        set(value) = prefs.edit { putInt(KEY_AUTO_LOCK_SEC, value) }

    var secretCode: String
        get() = prefs.getString(KEY_SECRET_CODE, DEFAULT_SECRET_CODE) ?: DEFAULT_SECRET_CODE
        set(value) = prefs.edit { putString(KEY_SECRET_CODE, value.trim()) }

    fun matchesSecretCode(expression: String): Boolean {
        val code = secretCode.trim()
        if (code.isEmpty()) return false
        return expression.trim().replace(" ", "") == code.replace(" ", "")
    }

    fun purgeExpiredTrash(data: VaultData, days: Long = 30L): Int {
        val cutoff = System.currentTimeMillis() - (days * 24L * 60L * 60L * 1000L)
        val expired = data.files.filter { it.trashedAt != null && it.trashedAt!! < cutoff }
        expired.forEach { deleteStoredFile(it) }
        data.files.removeAll(expired.toSet())
        return expired.size
    }

    fun load(): VaultData = prefs.getString(KEY_VAULT_DATA, null)?.let(VaultJsonCodec::decode) ?: VaultData()

    fun save(data: VaultData) { prefs.edit { putString(KEY_VAULT_DATA, VaultJsonCodec.encode(data)) } }

    fun importFile(uri: Uri): VaultFile? {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var displayName = "file_${System.currentTimeMillis()}"
            var sizeBytes = 0L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nIdx >= 0 && !c.isNull(nIdx)) displayName = c.getString(nIdx)
                    if (sIdx >= 0 && !c.isNull(sIdx)) sizeBytes = c.getLong(sIdx)
                }
            }
            val storedName = "${UUID.randomUUID()}.bin"
            val dest = File(filesDir, storedName)
            resolver.openInputStream(uri)?.use { input -> dest.outputStream().use { output -> input.copyTo(output) } } ?: return null
            if (sizeBytes <= 0L) sizeBytes = dest.length()
            VaultFile(displayName = displayName, mimeType = mimeType, sizeBytes = sizeBytes, storedFileName = storedName)
        } catch (_: Exception) {
            null
        }
    }

    fun tryDeleteOriginal(uri: Uri): Boolean = try {
        DocumentsContract.deleteDocument(context.contentResolver, uri)
    } catch (_: Exception) {
        false
    }

    fun getStoredFile(vaultFile: VaultFile): File = File(filesDir, vaultFile.storedFileName)

    fun deleteStoredFile(vaultFile: VaultFile) { getStoredFile(vaultFile).takeIf { it.exists() }?.delete() }

    private fun sha256(input: String): String = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8)).toHex()

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    companion object {
        private const val PREFS_NAME = "dc_secure_store"
        private const val KEY_PWD_SALT = "pwd_salt"
        private const val KEY_PWD_HASH = "pwd_hash"
        private const val KEY_USE_BIOMETRIC = "use_biometric"
        private const val KEY_SECRET_CODE = "secret_code"
        private const val KEY_VAULT_DATA = "vault_data_v1"
        private const val KEY_DECOY_SALT = "decoy_salt"
        private const val KEY_DECOY_HASH = "decoy_hash"
        private const val KEY_LAST_RESTORE_URI = "last_restore_uri"
        private const val KEY_SORT_ORDER = "sort_order"
        private const val KEY_AUTO_LOCK_SEC = "auto_lock_sec"
        const val DEFAULT_SECRET_CODE = "1234"
    }
}
