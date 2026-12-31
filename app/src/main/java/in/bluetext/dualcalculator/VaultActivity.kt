package `in`.bluetext.dualcalculator

import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.documentfile.provider.DocumentFile
import `in`.bluetext.dualcalculator.data.VaultContact
import `in`.bluetext.dualcalculator.data.VaultData
import `in`.bluetext.dualcalculator.data.VaultFile
import `in`.bluetext.dualcalculator.data.VaultFolder
import `in`.bluetext.dualcalculator.data.VaultMessage
import `in`.bluetext.dualcalculator.data.VaultStorage
import `in`.bluetext.dualcalculator.databinding.ActivityVaultBinding
import `in`.bluetext.dualcalculator.ui.LockerHomeScreen
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import java.io.File

class VaultActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVaultBinding
    internal lateinit var storage: VaultStorage
    internal val lockerVersion = mutableIntStateOf(0)
    internal var data = VaultData()
    private var unlocked = false
    private var isDecoyMode = false
    private var pickingFile = false
    private var pendingRestoreFiles: List<VaultFile> = emptyList()
    private var backgroundedAt = 0L

    private val restorePicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        pickingFile = false
        val toRestore = pendingRestoreFiles
        pendingRestoreFiles = emptyList()
        if (treeUri == null || toRestore.isEmpty()) return@registerForActivityResult
        storage.lastRestoreTreeUri = treeUri.toString()
        val targetDir = DocumentFile.fromTreeUri(this, treeUri) ?: return@registerForActivityResult
        var restored = 0
        for (f in toRestore) {
            val src = storage.getStoredFile(f)
            if (!src.exists()) continue
            val dest = targetDir.createFile(f.mimeType.ifBlank { "*/*" }, f.displayName) ?: continue
            try {
                contentResolver.openOutputStream(dest.uri)?.use { out ->
                    src.inputStream().use { inp -> inp.copyTo(out) }
                }
                storage.deleteStoredFile(f)
                data.files.remove(f)
                restored++
            } catch (_: Exception) {
                dest.delete()
            }
        }
        saveIfReal()
        lockerVersion.intValue++
        Toast.makeText(this, "Restored $restored item(s)", Toast.LENGTH_SHORT).show()
    }

    private val filePicker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        pickingFile = false
        if (uris.isEmpty()) return@registerForActivityResult
        var addedCount = 0
        var movedCount = 0
        for (uri in uris) {
            val imported = storage.importFile(uri)
            if (imported != null) {
                data.files.add(0, imported)
                addedCount++
                if (storage.tryDeleteOriginal(uri)) movedCount++
            }
        }
        if (addedCount > 0) {
            saveIfReal()
            lockerVersion.intValue++
            val msg = if (movedCount == addedCount) "Moved $addedCount item(s) to locker"
            else "Saved $addedCount item(s) ($movedCount moved)"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Could not import selected files", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        binding = ActivityVaultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.vaultRoot) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        storage = VaultStorage(this)
        binding.vaultRoot.visibility = View.INVISIBLE
        if (!storage.hasPassword()) showSetupPasswordDialog() else authenticate()
    }

    override fun onStop() {
        super.onStop()
        if (!pickingFile && unlocked && !isChangingConfigurations) {
            if (storage.autoLockSeconds <= 0) finish()
            else backgroundedAt = System.currentTimeMillis()
        }
    }

    override fun onStart() {
        super.onStart()
        if (unlocked && backgroundedAt > 0L) {
            val elapsedSec = (System.currentTimeMillis() - backgroundedAt) / 1000L
            backgroundedAt = 0L
            if (storage.autoLockSeconds in 1..elapsedSec.toInt()) finish()
        }
    }

    private fun saveIfReal() {
        if (!isDecoyMode) storage.save(data)
    }

    internal fun onUnlocked(isDecoy: Boolean) {
        unlocked = true
        isDecoyMode = isDecoy
        data = if (isDecoy) VaultData() else storage.load()
        if (!isDecoy && storage.purgeExpiredTrash(data) > 0) storage.save(data)
        lockerVersion.intValue++
        setContent {
            DualCalcTheme {
                val ver = lockerVersion.intValue
                val currentData = remember(ver) { data }
                LockerHomeScreen(
                    data = currentData,
                    vaultFilesDir = storage.filesDir,
                    onBack = { finish() },
                    onSecurityClick = { if (!isDecoyMode) showSecuritySettings() },
                    onAddClick = {
                        if (!isDecoyMode) {
                            pickingFile = true
                            filePicker.launch(arrayOf("*/*"))
                        }
                    },
                    onFileClick = { file ->
                        val mediaItems = data.files.filter {
                            it.trashedAt == null && (it.mimeType.startsWith("image/") || it.mimeType.startsWith("video/"))
                        }
                        val idx = mediaItems.indexOfFirst { it.id == file.id }
                        if (idx >= 0) showMediaGallery(mediaItems, idx)
                        else if (file.mimeType.startsWith("audio/")) showAudioPlayer(file)
                        else Toast.makeText(this, file.displayName, Toast.LENGTH_SHORT).show()
                    },
                    onTrashFiles = { chosen ->
                        val now = System.currentTimeMillis()
                        chosen.forEach { it.trashedAt = now }
                        saveIfReal(); lockerVersion.intValue++
                    },
                    onRestoreFiles = { chosen ->
                        chosen.forEach { it.trashedAt = null }
                        saveIfReal(); lockerVersion.intValue++
                    },
                    onPermanentDeleteFiles = { chosen ->
                        chosen.forEach { f ->
                            runCatching { File(storage.filesDir, f.storedFileName).delete() }
                            data.files.removeAll { it.id == f.id }
                        }
                        saveIfReal(); lockerVersion.intValue++
                    },
                    onCreateFolder = { name ->
                        data.folders.add(VaultFolder(name = name))
                        saveIfReal(); lockerVersion.intValue++
                    },
                    onAddContact = { name, phone, email ->
                        data.contacts.add(VaultContact(name = name, phone = phone, email = email))
                        saveIfReal(); lockerVersion.intValue++
                    },
                    onDeleteContact = { contact ->
                        data.contacts.removeAll { it.id == contact.id }
                        saveIfReal(); lockerVersion.intValue++
                    },
                    onAddMessage = { sender, body ->
                        data.messages.add(VaultMessage(sender = sender, body = body))
                        saveIfReal(); lockerVersion.intValue++
                    },
                    onDeleteMessage = { msg ->
                        data.messages.removeAll { it.id == msg.id }
                        saveIfReal(); lockerVersion.intValue++
                    }
                )
            }
        }
    }
}
