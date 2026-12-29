package `in`.bluetext.dualcalculator.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

data class VaultNote(
    val id: String = UUID.randomUUID().toString(),
    var title: String,
    var body: String,
    var updatedAt: Long = System.currentTimeMillis()
)

data class VaultPassword(
    val id: String = UUID.randomUUID().toString(),
    var title: String,
    var username: String,
    var password: String,
    var note: String = ""
)

data class VaultContact(
    val id: String = UUID.randomUUID().toString(),
    var name: String,
    var phone: String,
    var email: String = "",
    var note: String = ""
)

data class VaultMessage(
    val id: String = UUID.randomUUID().toString(),
    var sender: String,
    var body: String,
    var timestamp: Long = System.currentTimeMillis()
)

data class VaultFolder(
    val id: String = UUID.randomUUID().toString(),
    var name: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class VaultFile(
    val id: String = UUID.randomUUID().toString(),
    var displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val storedFileName: String,
    val addedAt: Long = System.currentTimeMillis(),
    var folderId: String? = null,
    var trashedAt: Long? = null,
    var isEncrypted: Boolean = false
)

data class VaultData(
    val notes: MutableList<VaultNote> = mutableListOf(),
    val passwords: MutableList<VaultPassword> = mutableListOf(),
    val contacts: MutableList<VaultContact> = mutableListOf(),
    val messages: MutableList<VaultMessage> = mutableListOf(),
    val files: MutableList<VaultFile> = mutableListOf(),
    val folders: MutableList<VaultFolder> = mutableListOf()
)

class VaultStorage(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val filesDir: File = File(context.filesDir, "vault_files").apply {
        mkdirs()
        runCatching { File(this, ".nomedia").createNewFile() }
    }

    fun hasPassword(): Boolean = !prefs.getString(KEY_PWD_HASH, null).isNullOrEmpty()

    fun setPassword(password: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = saltBytes.toHex()
        val hash = sha256("$salt:$password")
        prefs.edit {
            putString(KEY_PWD_SALT, salt)
            putString(KEY_PWD_HASH, hash)
        }
    }

    fun verifyPassword(password: String): Boolean {
        val salt = prefs.getString(KEY_PWD_SALT, null) ?: return false
        val expected = prefs.getString(KEY_PWD_HASH, null) ?: return false
        return sha256("$salt:$password") == expected
    }

    fun hasDecoyPassword(): Boolean = !prefs.getString(KEY_DECOY_HASH, null).isNullOrEmpty()

    fun setDecoyPassword(password: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = saltBytes.toHex()
        val hash = sha256("$salt:$password")
        prefs.edit {
            putString(KEY_DECOY_SALT, salt)
            putString(KEY_DECOY_HASH, hash)
        }
    }

    fun clearDecoyPassword() {
        prefs.edit {
            remove(KEY_DECOY_SALT)
            remove(KEY_DECOY_HASH)
        }
    }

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
        val normalizedInput = expression.trim().replace(" ", "")
        val normalizedCode = code.replace(" ", "")
        return normalizedInput == normalizedCode
    }

    fun purgeExpiredTrash(data: VaultData, days: Long = 30L): Int {
        val cutoff = System.currentTimeMillis() - (days * 24L * 60L * 60L * 1000L)
        val expired = data.files.filter { it.trashedAt != null && it.trashedAt!! < cutoff }
        expired.forEach { deleteStoredFile(it) }
        data.files.removeAll(expired.toSet())
        return expired.size
    }

    fun load(): VaultData {
        val raw = prefs.getString(KEY_VAULT_DATA, null) ?: return VaultData()
        return try {
            val root = JSONObject(raw)
            val data = VaultData()

            root.optJSONArray("notes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    data.notes.add(
                        VaultNote(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", ""),
                            body = o.optString("body", ""),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            root.optJSONArray("passwords")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    data.passwords.add(
                        VaultPassword(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", ""),
                            username = o.optString("username", ""),
                            password = o.optString("password", ""),
                            note = o.optString("note", "")
                        )
                    )
                }
            }
            root.optJSONArray("contacts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    data.contacts.add(
                        VaultContact(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            name = o.optString("name", ""),
                            phone = o.optString("phone", ""),
                            email = o.optString("email", ""),
                            note = o.optString("note", "")
                        )
                    )
                }
            }
            root.optJSONArray("messages")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    data.messages.add(
                        VaultMessage(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            sender = o.optString("sender", ""),
                            body = o.optString("body", ""),
                            timestamp = o.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }
            root.optJSONArray("files")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    data.files.add(
                        VaultFile(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            displayName = o.optString("displayName", "file"),
                            mimeType = o.optString("mimeType", "application/octet-stream"),
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            storedFileName = o.optString("storedFileName", ""),
                            addedAt = o.optLong("addedAt", System.currentTimeMillis()),
                            folderId = o.optString("folderId", "").ifBlank { null },
                            trashedAt = if (o.has("trashedAt") && !o.isNull("trashedAt")) o.optLong("trashedAt") else null,
                            isEncrypted = o.optBoolean("isEncrypted", false)
                        )
                    )
                }
            }
            root.optJSONArray("folders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    data.folders.add(
                        VaultFolder(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            name = o.optString("name", "Folder"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            data
        } catch (_: Exception) {
            VaultData()
        }
    }

    fun save(data: VaultData) {
        val root = JSONObject()
        root.put("notes", JSONArray().apply {
            data.notes.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("body", n.body)
                    put("updatedAt", n.updatedAt)
                })
            }
        })
        root.put("passwords", JSONArray().apply {
            data.passwords.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("username", p.username)
                    put("password", p.password)
                    put("note", p.note)
                })
            }
        })
        root.put("contacts", JSONArray().apply {
            data.contacts.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("email", c.email)
                    put("note", c.note)
                })
            }
        })
        root.put("messages", JSONArray().apply {
            data.messages.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("sender", m.sender)
                    put("body", m.body)
                    put("timestamp", m.timestamp)
                })
            }
        })
        root.put("files", JSONArray().apply {
            data.files.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("displayName", f.displayName)
                    put("mimeType", f.mimeType)
                    put("sizeBytes", f.sizeBytes)
                    put("storedFileName", f.storedFileName)
                    put("addedAt", f.addedAt)
                    put("folderId", f.folderId ?: JSONObject.NULL)
                    put("trashedAt", f.trashedAt ?: JSONObject.NULL)
                    put("isEncrypted", f.isEncrypted)
                })
            }
        })
        root.put("folders", JSONArray().apply {
            data.folders.forEach { fld ->
                put(JSONObject().apply {
                    put("id", fld.id)
                    put("name", fld.name)
                    put("createdAt", fld.createdAt)
                })
            }
        })
        prefs.edit { putString(KEY_VAULT_DATA, root.toString()) }
    }

    fun importFile(uri: Uri): VaultFile? {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var displayName = "file_${System.currentTimeMillis()}"
            var sizeBytes = 0L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) displayName = c.getString(nameIdx)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) sizeBytes = c.getLong(sizeIdx)
                }
            }

            val storedName = "${UUID.randomUUID()}.bin"
            val dest = File(filesDir, storedName)
            resolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            if (sizeBytes <= 0L) sizeBytes = dest.length()
            VaultFile(
                displayName = displayName,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                storedFileName = storedName
            )
        } catch (_: Exception) {
            null
        }
    }

    fun tryDeleteOriginal(uri: Uri): Boolean {
        return try {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } catch (_: Exception) {
            false
        }
    }

    fun getStoredFile(vaultFile: VaultFile): File = File(filesDir, vaultFile.storedFileName)

    fun deleteStoredFile(vaultFile: VaultFile) {
        val f = getStoredFile(vaultFile)
        if (f.exists()) f.delete()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.toHex()
    }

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
