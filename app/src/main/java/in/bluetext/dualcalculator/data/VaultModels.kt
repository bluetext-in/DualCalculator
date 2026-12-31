package `in`.bluetext.dualcalculator.data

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
