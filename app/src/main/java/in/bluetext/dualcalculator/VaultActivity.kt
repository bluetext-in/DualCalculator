package `in`.bluetext.dualcalculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import androidx.documentfile.provider.DocumentFile
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.MediaController
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import `in`.bluetext.dualcalculator.data.VaultContact
import `in`.bluetext.dualcalculator.data.VaultData
import `in`.bluetext.dualcalculator.data.VaultFile
import `in`.bluetext.dualcalculator.data.VaultMessage
import `in`.bluetext.dualcalculator.data.VaultNote
import `in`.bluetext.dualcalculator.data.VaultPassword
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableIntStateOf
import `in`.bluetext.dualcalculator.ui.LockerHomeScreen
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme
import `in`.bluetext.dualcalculator.data.VaultFolder
import `in`.bluetext.dualcalculator.data.VaultStorage
import `in`.bluetext.dualcalculator.databinding.ActivityVaultBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VaultActivity : AppCompatActivity() {

    private enum class Tab(val label: String, val addLabel: String) {
        ALL("All", "+ Move Files / Media"),
        PHOTOS("Photos", "+ Move Photos"),
        VIDEOS("Videos", "+ Move Videos"),
        MUSIC("Music", "+ Move Music / Audio"),
        FILES("Files", "+ Move Files"),
        NOTES_CREDS("Notes / Creds", "+ New Note / Password"),
        CONTACTS("Contacts", "+ New Contact"),
        MESSAGES("Messages", "+ New Message"),
        TRASH("Trash", "Empty Trash")
    }

    private lateinit var binding: ActivityVaultBinding
    private lateinit var storage: VaultStorage
    private val lockerVersion = mutableIntStateOf(0)
    private var data = VaultData()
    private var currentTab = Tab.ALL
    private var isGridView = false
    private var searchQuery = ""
    private var unlocked = false
    private var pickingFile = false
    private val selectedFileIds = mutableSetOf<String>()
    private var pendingRestoreFiles: List<VaultFile> = emptyList()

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
                selectedFileIds.remove(f.id)
                restored++
            } catch (_: Exception) {
                dest.delete()
            }
        }
        storage.save(data)
        renderList()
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
            storage.save(data)
            renderList()
            val msg = if (movedCount == addedCount) {
                "Moved $addedCount item(s) to locker"
            } else {
                "Saved $addedCount item(s) ($movedCount moved)"
            }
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

        binding.btnLock.setOnClickListener { finish() }
        binding.btnToggleView.setOnClickListener {
            isGridView = !isGridView
            binding.btnToggleView.text = if (isGridView) "List" else "Grid"
            renderList()
        }
        binding.btnVaultSettings.setOnClickListener { showSecuritySettings() }
        binding.btnVaultAdd.setOnClickListener { onAddClicked() }

        if (!storage.hasPassword()) {
            showSetupPasswordDialog()
        } else {
            authenticate()
        }
    }

    private var backgroundedAt = 0L

    override fun onStop() {
        super.onStop()
        if (!pickingFile && unlocked && !isChangingConfigurations) {
            if (storage.autoLockSeconds <= 0) {
                finish()
            } else {
                backgroundedAt = System.currentTimeMillis()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (unlocked && backgroundedAt > 0L) {
            val elapsedSec = (System.currentTimeMillis() - backgroundedAt) / 1000L
            backgroundedAt = 0L
            if (storage.autoLockSeconds in 1..elapsedSec.toInt()) {
                finish()
            }
        }
    }

    private fun onUnlocked() {
        unlocked = true
        data = storage.load()
        if (storage.purgeExpiredTrash(data) > 0) {
            storage.save(data)
        }
        lockerVersion.intValue++
        setContent {
            DualCalcTheme {
                val ver = lockerVersion.intValue
                val currentData = androidx.compose.runtime.remember(ver) { data }
                LockerHomeScreen(
                    data = currentData,
                    vaultFilesDir = storage.filesDir,
                    onBack = { finish() },
                    onSecurityClick = { showSecuritySettings() },
                    onAddClick = { onAddClicked() },
                    onFileClick = { file ->
                        val mediaItems = data.files.filter {
                            it.trashedAt == null && (it.mimeType.startsWith("image/") || it.mimeType.startsWith("video/"))
                        }
                        val idx = mediaItems.indexOfFirst { it.id == file.id }
                        if (idx >= 0) {
                            showMediaGallery(mediaItems, idx)
                        } else {
                            Toast.makeText(this, file.displayName, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onTrashFiles = { chosen ->
                        val now = System.currentTimeMillis()
                        chosen.forEach { it.trashedAt = now }
                        storage.save(data)
                        lockerVersion.intValue++
                    },
                    onRestoreFiles = { chosen ->
                        chosen.forEach { it.trashedAt = null }
                        storage.save(data)
                        lockerVersion.intValue++
                    },
                    onPermanentDeleteFiles = { chosen ->
                        chosen.forEach { f ->
                            runCatching { java.io.File(storage.filesDir, f.storedFileName).delete() }
                            data.files.removeAll { it.id == f.id }
                        }
                        storage.save(data)
                        lockerVersion.intValue++
                    },
                    onCreateFolder = { name ->
                        data.folders.add(VaultFolder(name = name))
                        storage.save(data)
                        lockerVersion.intValue++
                    },
                    onAddContact = { name, phone, email ->
                        data.contacts.add(VaultContact(name = name, phone = phone, email = email))
                        storage.save(data)
                        lockerVersion.intValue++
                    },
                    onDeleteContact = { contact ->
                        data.contacts.removeAll { it.id == contact.id }
                        storage.save(data)
                        lockerVersion.intValue++
                    },
                    onAddMessage = { sender, body ->
                        data.messages.add(VaultMessage(sender = sender, body = body))
                        storage.save(data)
                        lockerVersion.intValue++
                    },
                    onDeleteMessage = { msg ->
                        data.messages.removeAll { it.id == msg.id }
                        storage.save(data)
                        lockerVersion.intValue++
                    }
                )
            }
        }
    }

    private fun showSetupPasswordDialog() {
        val density = resources.displayMetrics.density
        val pad = (16 * density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }
        val etPwd = EditText(this).apply {
            hint = "Custom password (numbers or text)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val etCode = EditText(this).apply {
            hint = "Secret calculator code (default: 1234)"
            setText(storage.secretCode)
            inputType = InputType.TYPE_CLASS_TEXT
        }
        container.addView(etPwd)
        container.addView(etCode)

        AlertDialog.Builder(this)
            .setTitle("Set Up Private Locker")
            .setMessage("Create a password to lock your files, notes, passwords, contacts & messages.")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("Save & Open") { _, _ ->
                val pwd = etPwd.text.toString()
                if (pwd.length < 4) {
                    Toast.makeText(this, "Password must be at least 4 characters", Toast.LENGTH_SHORT).show()
                    showSetupPasswordDialog()
                    return@setPositiveButton
                }
                storage.setPassword(pwd)
                val code = etCode.text.toString().trim()
                if (code.isNotEmpty()) storage.secretCode = code
                onUnlocked()
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .show()
    }

    private fun authenticate() {
        val canBio = storage.useBiometric && BiometricManager.from(this)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS

        if (canBio) {
            val executor = ContextCompat.getMainExecutor(this)
            val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    showPasswordPrompt()
                }

                override fun onAuthenticationFailed() = Unit
            })
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Private Locker")
                .setSubtitle("Use fingerprint, face, device lock, or cancel for password")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build()
            prompt.authenticate(info)
        } else {
            showPasswordPrompt()
        }
    }

    private fun showPasswordPrompt() {
        val density = resources.displayMetrics.density
        val pad = (16 * density).toInt()
        val et = EditText(this).apply {
            hint = "Enter locker password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val box = LinearLayout(this).apply {
            setPadding(pad, pad / 2, pad, 0)
            addView(et, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        AlertDialog.Builder(this)
            .setTitle("Unlock Private Locker")
            .setView(box)
            .setCancelable(false)
            .setPositiveButton("Unlock") { _, _ ->
                val entered = et.text.toString()
                when {
                    storage.verifyPassword(entered) -> onUnlocked()
                    storage.verifyDecoyPassword(entered) -> {
                        unlocked = true
                        data = VaultData()
                        binding.vaultRoot.visibility = View.VISIBLE
                        binding.btnVaultSettings.visibility = View.GONE
                        renderTabs()
                        renderList()
                    }
                    else -> {
                        Toast.makeText(this, "Wrong password", Toast.LENGTH_SHORT).show()
                        showPasswordPrompt()
                    }
                }
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .show()
    }

    private fun showSecuritySettings() {
        val density = resources.displayMetrics.density
        val pad = (16 * density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }
        val etCode = EditText(this).apply {
            hint = "Secret calculator code (e.g. 1234 or 99*99)"
            setText(storage.secretCode)
        }
        val etNewPwd = EditText(this).apply {
            hint = "New password (leave blank to keep)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val etDecoyPwd = EditText(this).apply {
            hint = if (storage.hasDecoyPassword()) "Decoy password set (type to replace)" else "Optional decoy password (opens empty vault)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val cbBio = com.google.android.material.checkbox.MaterialCheckBox(this).apply {
            text = "Use biometric / device lock"
            isChecked = storage.useBiometric
        }
        val lockOptions = arrayOf("Immediate (0s)", "30 seconds", "2 minutes", "5 minutes")
        val lockValues = intArrayOf(0, 30, 120, 300)
        var selectedLockIdx = lockValues.indexOfFirst { it == storage.autoLockSeconds }.coerceAtLeast(0)
        val btnAutoLock = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Auto-lock: ${lockOptions[selectedLockIdx]}"
            isAllCaps = false
            setOnClickListener {
                selectedLockIdx = (selectedLockIdx + 1) % lockValues.size
                text = "Auto-lock: ${lockOptions[selectedLockIdx]}"
            }
        }
        container.addView(TextView(this).apply { text = "Secret Calculation Code"; textSize = 12f })
        container.addView(etCode)
        container.addView(TextView(this).apply { text = "Change Password"; textSize = 12f })
        container.addView(etNewPwd)
        container.addView(TextView(this).apply { text = "Decoy Password (Panic Lock)"; textSize = 12f })
        container.addView(etDecoyPwd)
        container.addView(cbBio)
        container.addView(btnAutoLock)

        AlertDialog.Builder(this)
            .setTitle("Locker Security")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val code = etCode.text.toString().trim()
                if (code.isNotEmpty()) storage.secretCode = code
                val np = etNewPwd.text.toString()
                if (np.isNotEmpty()) {
                    if (np.length >= 4) {
                        storage.setPassword(np)
                    } else {
                        Toast.makeText(this, "Password too short (min 4)", Toast.LENGTH_SHORT).show()
                    }
                }
                val dpwd = etDecoyPwd.text.toString()
                if (dpwd.isNotEmpty()) {
                    if (dpwd.length >= 4) {
                        storage.setDecoyPassword(dpwd)
                    } else {
                        Toast.makeText(this, "Decoy password too short (min 4)", Toast.LENGTH_SHORT).show()
                    }
                }
                storage.useBiometric = cbBio.isChecked
                storage.autoLockSeconds = lockValues[selectedLockIdx]
                Toast.makeText(this, "Security updated", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton(if (storage.hasDecoyPassword()) "Clear Decoy" else "Close") { _, _ ->
                if (storage.hasDecoyPassword()) {
                    storage.clearDecoyPassword()
                    Toast.makeText(this, "Decoy password cleared", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun renderTabs() {
        val density = resources.displayMetrics.density
        val primary = ContextCompat.getColor(this, R.color.brand_primary)
        binding.vaultTabs.removeAllViews()
        for (tab in Tab.entries) {
            val selected = tab == currentTab
            binding.vaultTabs.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = tab.label
                textSize = 13f
                insetTop = 0
                insetBottom = 0
                minWidth = 0
                setPadding((14 * density).toInt(), 0, (14 * density).toInt(), 0)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    (36 * density).toInt()
                ).apply { marginEnd = (6 * density).toInt() }
                if (selected) {
                    backgroundTintList = ColorStateList.valueOf(primary)
                    setTextColor(0xFFFFFFFF.toInt())
                }
                setOnClickListener {
                    currentTab = tab
                    renderTabs()
                    renderList()
                }
            })
        }
        binding.btnVaultAdd.text = currentTab.addLabel
    }

    private fun renderList() {
        lockerVersion.intValue++
        if (unlocked) return
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val hadSearchFocus = (binding.vaultList.findViewWithTag<View>("vault_search_input")?.hasFocus() == true)
        binding.vaultList.removeAllViews()

        if (currentTab != Tab.TRASH && selectedFileIds.isEmpty()) {
            val toolRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            val searchInput = EditText(this).apply {
                tag = "vault_search_input"
                hint = "Search…"
                textSize = 13f
                isSingleLine = true
                setPadding(dp(14), dp(8), dp(14), dp(8))
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                setHintTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 18f * density
                    setColor(ContextCompat.getColor(context, R.color.pane_bg_inactive))
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(8) }
                setText(searchQuery)
                setSelection(text.length)
                addTextChangedListener(object : android.text.TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: android.text.Editable?) {
                        val next = s?.toString() ?: ""
                        if (next != searchQuery) {
                            searchQuery = next
                            renderList()
                        }
                    }
                })
            }
            val currentOrder = storage.sortOrder
            val sortLabel = when {
                currentOrder.startsWith("name") -> "Name"
                currentOrder.startsWith("size") -> "Size"
                currentOrder.startsWith("type") -> "Type"
                else -> "Date"
            } + if (currentOrder.endsWith("_asc")) " ↑" else " ↓"
            val sortBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = sortLabel
                textSize = 12f
                insetTop = 0
                insetBottom = 0
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(12), 0, dp(12), 0)
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38))
                setOnClickListener {
                    val options = arrayOf(
                        "Date modified ↓ (Newest first)",
                        "Date modified ↑ (Oldest first)",
                        "Name ↑ (A–Z)",
                        "Name ↓ (Z–A)",
                        "Size ↓ (Largest first)",
                        "Size ↑ (Smallest first)",
                        "Type ↑ (Extension)"
                    )
                    val keys = arrayOf(
                        "date_desc", "date_asc",
                        "name_asc", "name_desc",
                        "size_desc", "size_asc",
                        "type_asc"
                    )
                    val checked = keys.indexOf(storage.sortOrder).coerceAtLeast(0)
                    AlertDialog.Builder(this@VaultActivity)
                        .setTitle("Sort by")
                        .setSingleChoiceItems(options, checked) { dialog, which ->
                            storage.sortOrder = keys[which]
                            dialog.dismiss()
                            renderList()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            toolRow.addView(searchInput)
            toolRow.addView(sortBtn)
            binding.vaultList.addView(toolRow)

            // Locker Storage vs Device Free Space card
            val activeCount = data.files.count { it.trashedAt == null }
            val lockerBytes = data.files.filter { it.trashedAt == null }.sumOf { it.sizeBytes }
            val trashCount = data.files.count { it.trashedAt != null }
            val deviceFreeBytes = try {
                android.os.StatFs(filesDir.path).availableBytes
            } catch (_: Exception) {
                0L
            }
            val totalPool = (lockerBytes + deviceFreeBytes).coerceAtLeast(1L)
            val usedPct = ((lockerBytes.toDouble() / totalPool.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            val lockerMb = lockerBytes / (1024.0 * 1024.0)
            val lockerText = if (lockerMb >= 1024.0) String.format(Locale.US, "%.2f GB", lockerMb / 1024.0)
            else if (lockerMb >= 1.0) String.format(Locale.US, "%.2f MB", lockerMb)
            else "${(lockerBytes / 1024L).coerceAtLeast(0L)} KB"
            val freeGb = deviceFreeBytes / (1024.0 * 1024.0 * 1024.0)

            val storageCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 16f * density
                    setColor(ContextCompat.getColor(context, R.color.pane_bg_inactive))
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            }
            val storageHeader = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            storageHeader.addView(TextView(this).apply {
                text = "Locker Storage"
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            storageHeader.addView(TextView(this).apply {
                text = "$usedPct%"
                textSize = 12f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            })
            storageCard.addView(storageHeader)
            storageCard.addView(TextView(this).apply {
                text = buildString {
                    append("$lockerText used by Locker · ")
                    append(String.format(Locale.US, "%.1f GB free on device", freeGb))
                    append(" ($activeCount item(s)")
                    if (trashCount > 0) append(", $trashCount in Trash")
                    append(")")
                }
                textSize = 11f
                setPadding(0, dp(2), 0, dp(6))
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            })
            storageCard.addView(android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = usedPct.coerceAtLeast(if (lockerBytes > 0L) 1 else 0)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6))
            })
            binding.vaultList.addView(storageCard)

            if (hadSearchFocus) searchInput.requestFocus()
        }

        fun card(title: String, subtitle: String, onClick: () -> Unit, onDelete: () -> Unit) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(8), dp(12))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 12f * density
                    setColor(ContextCompat.getColor(context, R.color.pane_bg_inactive))
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
                setOnClickListener { onClick() }
            }
            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            textCol.addView(TextView(this).apply {
                text = title
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            })
            if (subtitle.isNotBlank()) {
                textCol.addView(TextView(this).apply {
                    text = subtitle
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                    maxLines = 2
                })
            }
            row.addView(textCol)
            row.addView(MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
                text = "✕"
                textSize = 13f
                minWidth = 0
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
                setOnClickListener { onDelete() }
            })
            binding.vaultList.addView(row)
        }

        fun empty(msg: String) {
            binding.vaultList.addView(TextView(this).apply {
                text = msg
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(0, dp(32), 0, dp(32))
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            })
        }

        val mediaItems = data.files.filter { it.mimeType.startsWith("image/") || it.mimeType.startsWith("video/") }

        val allSelectable = data.files
        if (selectedFileIds.isNotEmpty()) {
            val bar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(4), dp(6), dp(4))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 16f * density
                    setColor(ContextCompat.getColor(context, R.color.brand_primary))
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(46)
                ).apply { bottomMargin = dp(10) }
            }
            bar.addView(TextView(this).apply {
                text = getString(R.string.app_name).let { "${selectedFileIds.size} selected" }
                textSize = 13f
                maxLines = 1
                setTypeface(null, Typeface.BOLD)
                setTextColor(0xFFFFFFFF.toInt())
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            fun barBtn(label: String, color: Int = 0xFFFFFFFF.toInt(), onClick: () -> Unit) =
                MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
                    text = label
                    textSize = 12f
                    minWidth = 0
                    minimumWidth = 0
                    insetTop = 0
                    insetBottom = 0
                    setPadding(dp(10), 0, dp(10), 0)
                    setTextColor(color)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        dp(36)
                    )
                    setOnClickListener { onClick() }
                }
            bar.addView(barBtn("All") {
                selectedFileIds.addAll(allSelectable.map { it.id })
                renderList()
            })
            bar.addView(barBtn("Move") {
                val chosen = data.files.filter { it.id in selectedFileIds }
                val folderNames = (listOf("Root (No folder)") + data.folders.map { it.name } + listOf("+ New folder")).toTypedArray()
                AlertDialog.Builder(this@VaultActivity)
                    .setTitle("Move ${chosen.size} item(s) to folder")
                    .setItems(folderNames) { _, which ->
                        when (which) {
                            0 -> {
                                chosen.forEach { it.folderId = null }
                                selectedFileIds.clear()
                                storage.save(data)
                                renderList()
                                Toast.makeText(this@VaultActivity, "Moved to Root", Toast.LENGTH_SHORT).show()
                            }
                            folderNames.lastIndex -> {
                                val et = EditText(this@VaultActivity).apply { hint = "Folder name" }
                                AlertDialog.Builder(this@VaultActivity)
                                    .setTitle("New Folder")
                                    .setView(et)
                                    .setPositiveButton("Create & Move") { _, _ ->
                                        val name = et.text.toString().trim()
                                        if (name.isNotEmpty()) {
                                            val newFolder = `in`.bluetext.dualcalculator.data.VaultFolder(name = name)
                                            data.folders.add(newFolder)
                                            chosen.forEach { it.folderId = newFolder.id }
                                            selectedFileIds.clear()
                                            storage.save(data)
                                            renderList()
                                            Toast.makeText(this@VaultActivity, "Moved to $name", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .setNegativeButton("Cancel", null)
                                    .show()
                            }
                            else -> {
                                val target = data.folders[which - 1]
                                chosen.forEach { it.folderId = target.id }
                                selectedFileIds.clear()
                                storage.save(data)
                                renderList()
                                Toast.makeText(this@VaultActivity, "Moved to ${target.name}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    .show()
            })
            bar.addView(barBtn("Restore") {
                pendingRestoreFiles = data.files.filter { it.id in selectedFileIds }
                pickingFile = true
                restorePicker.launch(null)
            })
            bar.addView(barBtn("Delete", 0xFFFFDAD6.toInt()) {
                confirmDelete("Delete ${selectedFileIds.size} selected item(s)?") {
                    val toDel = data.files.filter { it.id in selectedFileIds }
                    toDel.forEach { storage.deleteStoredFile(it) }
                    data.files.removeAll(toDel.toSet())
                    selectedFileIds.clear()
                    storage.save(data)
                    renderList()
                }
            })
            bar.addView(barBtn("✕") {
                selectedFileIds.clear()
                renderList()
            })
            binding.vaultList.addView(bar)
        }

        fun formatFileSize(bytes: Long): String {
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
            return String.format(Locale.US, "%.2f MB", kb / 1024.0)
        }

        fun loadVideoThumb(path: String): Bitmap? {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(path)
                retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (_: Exception) {
                null
            } finally {
                try { retriever.release() } catch (_: Exception) {}
            }
        }

        fun showFileDetails(f: VaultFile) {
            val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(f.addedAt))
            AlertDialog.Builder(this)
                .setTitle(f.displayName)
                .setMessage(
                    "Type: ${f.mimeType}\n" +
                        "Size: ${formatFileSize(f.sizeBytes)}\n" +
                        "Added: $dateStr"
                )
                .setPositiveButton("Restore") { _, _ ->
                    pendingRestoreFiles = listOf(f)
                    pickingFile = true
                    restorePicker.launch(null)
                }
                .setNeutralButton("Rename") { _, _ ->
                    val et = EditText(this).apply {
                        setText(f.displayName)
                        setSelection(text.length)
                    }
                    AlertDialog.Builder(this)
                        .setTitle("Rename file")
                        .setView(et)
                        .setPositiveButton("Save") { _, _ ->
                            val newName = et.text.toString().trim()
                            if (newName.isNotEmpty()) {
                                f.displayName = newName
                                storage.save(data)
                                renderList()
                            }
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
                .setNegativeButton("Move to Trash") { _, _ ->
                    f.trashedAt = System.currentTimeMillis()
                    selectedFileIds.remove(f.id)
                    storage.save(data)
                    renderList()
                    Toast.makeText(this, "Moved to Trash (30 days)", Toast.LENGTH_SHORT).show()
                }
                .show()
        }

        fun renderFileItem(f: VaultFile) {
            val sizeLabel = formatFileSize(f.sizeBytes)
            val isImage = f.mimeType.startsWith("image/")
            val isVideo = f.mimeType.startsWith("video/")
            val isSelected = f.id in selectedFileIds
            if (isImage || isVideo) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(10), dp(8), dp(10))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = 12f * density
                        setColor(ContextCompat.getColor(context, R.color.pane_bg_inactive))
                        if (isSelected) setStroke(dp(2), ContextCompat.getColor(context, R.color.brand_primary))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                    setOnClickListener {
                        if (selectedFileIds.isNotEmpty()) {
                            if (!selectedFileIds.add(f.id)) selectedFileIds.remove(f.id)
                            renderList()
                        } else {
                            val idx = mediaItems.indexOf(f).coerceAtLeast(0)
                            showMediaGallery(mediaItems, idx)
                        }
                    }
                    setOnLongClickListener {
                        if (!selectedFileIds.add(f.id)) selectedFileIds.remove(f.id)
                        renderList()
                        true
                    }
                }
                val thumbBox = FrameLayout(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(56), dp(56)).apply { marginEnd = dp(12) }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = 10f * density
                        setColor(0xFF1E293B.toInt())
                    }
                    clipToOutline = true
                }
                val filePath = storage.getStoredFile(f).absolutePath
                if (isImage) {
                    thumbBox.addView(ImageView(this).apply {
                        layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        setImageBitmap(decodeSampledBitmap(filePath, dp(56), dp(56)))
                    })
                } else {
                    val vThumb = loadVideoThumb(filePath)
                    if (vThumb != null) {
                        thumbBox.addView(ImageView(this).apply {
                            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            setImageBitmap(vThumb)
                        })
                    }
                    thumbBox.addView(TextView(this).apply {
                        text = "▶"
                        textSize = 18f
                        setTextColor(0xFFFFFFFF.toInt())
                        setBackgroundColor(0x55000000)
                        gravity = Gravity.CENTER
                        layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    })
                }
                row.addView(thumbBox)
                val textCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
                textCol.addView(TextView(this).apply {
                    text = f.displayName
                    textSize = 14f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                    maxLines = 1
                })
                textCol.addView(TextView(this).apply {
                    text = if (isImage) "Photo · $sizeLabel" else "Video · $sizeLabel"
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                })
                row.addView(textCol)
                if (selectedFileIds.isNotEmpty()) {
                    row.addView(TextView(this).apply {
                        text = if (isSelected) "✓" else ""
                        textSize = 14f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(0xFFFFFFFF.toInt())
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = 8f * density
                            if (isSelected) {
                                setColor(ContextCompat.getColor(context, R.color.brand_primary))
                            } else {
                                setColor(0x00000000)
                                setStroke(dp(2), ContextCompat.getColor(context, R.color.brand_primary))
                            }
                        }
                        layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)).apply {
                            marginEnd = dp(8)
                        }
                    })
                } else {
                    row.addView(MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
                        text = "ⓘ"
                        textSize = 15f
                        minWidth = 0
                        layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
                        setOnClickListener { showFileDetails(f) }
                    })
                }
                binding.vaultList.addView(row)
            } else if (f.mimeType.startsWith("audio/")) {
                card(f.displayName, "Music · $sizeLabel · Tap to play", {
                    if (selectedFileIds.isNotEmpty()) {
                        if (!selectedFileIds.add(f.id)) selectedFileIds.remove(f.id)
                        renderList()
                    } else {
                        showAudioPlayer(f)
                    }
                }) {
                    showFileDetails(f)
                }
            } else {
                val isZip = f.displayName.endsWith(".zip", ignoreCase = true) ||
                    f.mimeType.equals("application/zip", ignoreCase = true)
                card(f.displayName, if (isZip) "ZIP Archive · $sizeLabel · Tap to browse" else "${f.mimeType} · $sizeLabel", {
                    if (selectedFileIds.isNotEmpty()) {
                        if (!selectedFileIds.add(f.id)) selectedFileIds.remove(f.id)
                        renderList()
                    } else if (isZip) {
                        val stored = storage.getStoredFile(f)
                        val entriesText = try {
                            java.util.zip.ZipFile(stored).use { zf ->
                                val list = mutableListOf<String>()
                                val en = zf.entries()
                                while (en.hasMoreElements() && list.size < 200) {
                                    val e = en.nextElement()
                                    val prefix = if (e.isDirectory) "📁 " else "📄 "
                                    val sz = if (e.isDirectory || e.size < 0) "" else " (${formatFileSize(e.size)})"
                                    list.add("$prefix${e.name}$sz")
                                }
                                if (list.isEmpty()) "Empty archive" else list.joinToString("\n")
                            }
                        } catch (ex: Exception) {
                            "Could not open ZIP: ${ex.message}"
                        }
                        AlertDialog.Builder(this)
                            .setTitle(f.displayName)
                            .setMessage(entriesText)
                            .setPositiveButton("Close", null)
                            .setNeutralButton("Restore") { _, _ ->
                                pendingRestoreFiles = listOf(f)
                                pickingFile = true
                                restorePicker.launch(null)
                            }
                            .show()
                    } else {
                        showFileDetails(f)
                    }
                }) {
                    showFileDetails(f)
                }
            }
        }

        fun renderMediaGrid(items: List<VaultFile>) {
            val cols = 3
            val gap = dp(6)
            val usableW = (resources.displayMetrics.widthPixels - dp(24) - gap * (cols - 1)) / cols
            var i = 0
            while (i < items.size) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = gap }
                }
                for (c in 0 until cols) {
                    val item = items.getOrNull(i + c)
                    val cell = FrameLayout(this).apply {
                        layoutParams = LinearLayout.LayoutParams(usableW, usableW).apply {
                            if (c < cols - 1) marginEnd = gap
                        }
                        if (item != null) {
                            background = GradientDrawable().apply {
                                shape = GradientDrawable.RECTANGLE
                                cornerRadius = 10f * density
                                setColor(0xFF1E293B.toInt())
                            }
                            clipToOutline = true
                        }
                    }
                    if (item != null) {
                        val isImg = item.mimeType.startsWith("image/")
                        val isVid = item.mimeType.startsWith("video/")
                        if (isImg) {
                            cell.addView(ImageView(this).apply {
                                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                                scaleType = ImageView.ScaleType.CENTER_CROP
                                setImageBitmap(decodeSampledBitmap(storage.getStoredFile(item).absolutePath, usableW, usableW))
                            })
                        } else {
                            cell.addView(TextView(this).apply {
                                text = if (isVid) "▶" else "♪"
                                textSize = 26f
                                setTextColor(0xFFFFFFFF.toInt())
                                gravity = Gravity.CENTER
                                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            })
                        }
                        cell.setOnClickListener {
                            if (isImg || isVid) {
                                val idx = mediaItems.indexOf(item).coerceAtLeast(0)
                                showMediaGallery(mediaItems, idx)
                            } else {
                                showAudioPlayer(item)
                            }
                        }
                        cell.setOnLongClickListener {
                            confirmDelete("Delete ${item.displayName}?") {
                                storage.deleteStoredFile(item)
                                data.files.remove(item)
                                storage.save(data)
                                renderList()
                            }
                            true
                        }
                    }
                    row.addView(cell)
                }
                binding.vaultList.addView(row)
                i += cols
            }
        }

        val q = searchQuery.trim().lowercase(Locale.getDefault())
        val activeFiles = data.files
            .filter { it.trashedAt == null && (q.isEmpty() || it.displayName.lowercase(Locale.getDefault()).contains(q) || it.mimeType.lowercase(Locale.getDefault()).contains(q)) }
            .let { list ->
                when (storage.sortOrder) {
                    "name_asc" -> list.sortedBy { it.displayName.lowercase(Locale.getDefault()) }
                    "size_desc" -> list.sortedByDescending { it.sizeBytes }
                    else -> list.sortedByDescending { it.addedAt }
                }
            }
        val trashedFiles = data.files.filter { it.trashedAt != null }.sortedByDescending { it.trashedAt ?: 0L }

        val photos = activeFiles.filter { it.mimeType.startsWith("image/") }
        val videos = activeFiles.filter { it.mimeType.startsWith("video/") }
        val music = activeFiles.filter { it.mimeType.startsWith("audio/") }
        val otherFiles = activeFiles.filter {
            !it.mimeType.startsWith("image/") &&
                !it.mimeType.startsWith("video/") &&
                !it.mimeType.startsWith("audio/")
        }

        val df = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        when (currentTab) {
            Tab.ALL -> {
                val hasAny = data.files.isNotEmpty() || data.notes.isNotEmpty() ||
                    data.passwords.isNotEmpty() || data.contacts.isNotEmpty() || data.messages.isNotEmpty()
                if (!hasAny) empty("Your locker is empty.\nTap below to move photos, videos, music, or files.")
                if (isGridView) {
                    val gridMedia = photos + videos + music
                    if (gridMedia.isNotEmpty()) renderMediaGrid(gridMedia)
                    otherFiles.forEach { renderFileItem(it) }
                } else {
                    activeFiles.forEach { renderFileItem(it) }
                }
                data.notes.forEach { n ->
                    card(n.title.ifBlank { "Untitled Note" }, n.body, { showNoteDialog(n) }) {
                        confirmDelete("Delete note?") { data.notes.remove(n); storage.save(data); renderList() }
                    }
                }
                data.passwords.forEach { p ->
                    card(p.title, "Password · ${p.username}", { copyText("Password", p.password) }) {
                        confirmDelete("Delete password?") { data.passwords.remove(p); storage.save(data); renderList() }
                    }
                }
                data.contacts.forEach { c ->
                    card(c.name, listOf(c.phone, c.email).filter { it.isNotBlank() }.joinToString(" · "), { copyText("Phone", c.phone) }) {
                        confirmDelete("Delete contact?") { data.contacts.remove(c); storage.save(data); renderList() }
                    }
                }
                data.messages.forEach { m ->
                    card(m.sender, "${df.format(Date(m.timestamp))} · ${m.body}", { copyText("Message", m.body) }) {
                        confirmDelete("Delete message?") { data.messages.remove(m); storage.save(data); renderList() }
                    }
                }
            }
            Tab.PHOTOS -> {
                if (photos.isEmpty()) empty("No hidden photos yet.\nTap below to move one or more photos.")
                else if (isGridView) renderMediaGrid(photos) else photos.forEach { renderFileItem(it) }
            }
            Tab.VIDEOS -> {
                if (videos.isEmpty()) empty("No hidden videos yet.\nTap below to move one or more videos.")
                else if (isGridView) renderMediaGrid(videos) else videos.forEach { renderFileItem(it) }
            }
            Tab.MUSIC -> {
                if (music.isEmpty()) empty("No hidden music yet.\nTap below to move audio files.")
                else if (isGridView) renderMediaGrid(music) else music.forEach { renderFileItem(it) }
            }
            Tab.FILES -> {
                if (otherFiles.isEmpty()) empty("No other hidden files yet.")
                otherFiles.forEach { renderFileItem(it) }
            }
            Tab.NOTES_CREDS -> {
                if (data.notes.isEmpty() && data.passwords.isEmpty()) empty("No private notes or passwords yet.")
                data.notes.forEach { n ->
                    card(n.title.ifBlank { "Untitled Note" }, n.body, { showNoteDialog(n) }) {
                        confirmDelete("Delete note?") { data.notes.remove(n); storage.save(data); renderList() }
                    }
                }
                data.passwords.forEach { p ->
                    card(p.title, "Password · ${p.username}", { copyText("Password", p.password) }) {
                        confirmDelete("Delete password?") { data.passwords.remove(p); storage.save(data); renderList() }
                    }
                }
            }
            Tab.CONTACTS -> {
                if (data.contacts.isEmpty()) empty("No private contacts yet.")
                data.contacts.forEach { c ->
                    card(c.name, listOf(c.phone, c.email).filter { it.isNotBlank() }.joinToString(" · "), { copyText("Phone", c.phone) }) {
                        confirmDelete("Delete contact?") { data.contacts.remove(c); storage.save(data); renderList() }
                    }
                }
            }
            Tab.MESSAGES -> {
                if (data.messages.isEmpty()) empty("No private messages yet.")
                data.messages.forEach { m ->
                    card(m.sender, "${df.format(Date(m.timestamp))} · ${m.body}", { copyText("Message", m.body) }) {
                        confirmDelete("Delete message?") { data.messages.remove(m); storage.save(data); renderList() }
                    }
                }
            }
            Tab.TRASH -> {
                if (trashedFiles.isEmpty()) empty("Trash is empty.\nDeleted items stay here for 30 days.")
                trashedFiles.forEach { f ->
                    card(f.displayName, "Tap to restore · Delete to remove permanently", {
                        f.trashedAt = null
                        storage.save(data)
                        renderList()
                        Toast.makeText(this, "Restored ${f.displayName}", Toast.LENGTH_SHORT).show()
                    }) {
                        confirmDelete("Permanently delete ${f.displayName}?") {
                            storage.deleteStoredFile(f)
                            data.files.remove(f)
                            storage.save(data)
                            renderList()
                        }
                    }
                }
            }
        }
    }

    private fun onAddClicked() {
        when (currentTab) {
            Tab.TRASH -> {
                val trashed = data.files.filter { it.trashedAt != null }
                if (trashed.isEmpty()) {
                    Toast.makeText(this, "Trash is already empty", Toast.LENGTH_SHORT).show()
                    return
                }
                confirmDelete("Permanently delete ${trashed.size} item(s) in Trash?") {
                    trashed.forEach { storage.deleteStoredFile(it) }
                    data.files.removeAll(trashed.toSet())
                    storage.save(data)
                    renderList()
                }
            }
            Tab.ALL, Tab.FILES -> {
                pickingFile = true
                filePicker.launch(arrayOf("*/*"))
            }
            Tab.PHOTOS -> {
                pickingFile = true
                filePicker.launch(arrayOf("image/*"))
            }
            Tab.VIDEOS -> {
                pickingFile = true
                filePicker.launch(arrayOf("video/*"))
            }
            Tab.MUSIC -> {
                pickingFile = true
                filePicker.launch(arrayOf("audio/*"))
            }
            Tab.NOTES_CREDS -> {
                AlertDialog.Builder(this)
                    .setTitle("Add to Notes / Creds")
                    .setItems(arrayOf("New Note", "New Password / Credential")) { _, which ->
                        if (which == 0) showNoteDialog(null) else showPasswordDialog()
                    }
                    .show()
            }
            Tab.CONTACTS -> showContactDialog()
            Tab.MESSAGES -> showMessageDialog()
        }
    }

    private fun showNoteDialog(existing: VaultNote?) {
        val box = paddedBox()
        val etTitle = EditText(this).apply { hint = "Title"; setText(existing?.title.orEmpty()) }
        val etBody = EditText(this).apply { hint = "Note"; minLines = 3; setText(existing?.body.orEmpty()) }
        box.addView(etTitle); box.addView(etBody)
        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "New Note" else "Edit Note")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                if (existing == null) {
                    data.notes.add(0, VaultNote(title = etTitle.text.toString().trim(), body = etBody.text.toString()))
                } else {
                    existing.title = etTitle.text.toString().trim()
                    existing.body = etBody.text.toString()
                    existing.updatedAt = System.currentTimeMillis()
                }
                storage.save(data)
                renderList()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPasswordDialog() {
        val box = paddedBox()
        val etTitle = EditText(this).apply { hint = "Site / App" }
        val etUser = EditText(this).apply { hint = "Username / Email" }
        val etPwd = EditText(this).apply { hint = "Password"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        box.addView(etTitle); box.addView(etUser); box.addView(etPwd)
        AlertDialog.Builder(this)
            .setTitle("New Password")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                data.passwords.add(0, VaultPassword(title = etTitle.text.toString().trim(), username = etUser.text.toString().trim(), password = etPwd.text.toString()))
                storage.save(data)
                renderList()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showContactDialog() {
        val box = paddedBox()
        val etName = EditText(this).apply { hint = "Name" }
        val etPhone = EditText(this).apply { hint = "Phone"; inputType = InputType.TYPE_CLASS_PHONE }
        val etEmail = EditText(this).apply { hint = "Email (optional)"; inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS }
        box.addView(etName); box.addView(etPhone); box.addView(etEmail)
        AlertDialog.Builder(this)
            .setTitle("New Contact")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                data.contacts.add(0, VaultContact(name = etName.text.toString().trim(), phone = etPhone.text.toString().trim(), email = etEmail.text.toString().trim()))
                storage.save(data)
                renderList()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showMessageDialog() {
        val box = paddedBox()
        val etSender = EditText(this).apply { hint = "From / Title" }
        val etBody = EditText(this).apply { hint = "Message"; minLines = 3 }
        box.addView(etSender); box.addView(etBody)
        AlertDialog.Builder(this)
            .setTitle("New Message")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                data.messages.add(0, VaultMessage(sender = etSender.text.toString().trim(), body = etBody.text.toString()))
                storage.save(data)
                renderList()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun paddedBox(): LinearLayout {
        val pad = (16 * resources.displayMetrics.density).toInt()
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }
    }

    private fun copyText(label: String, text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(this, "$label copied", Toast.LENGTH_SHORT).show()
    }

    private fun confirmDelete(title: String, onConfirm: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setPositiveButton("Delete") { _, _ -> onConfirm() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun decodeSampledBitmap(path: String, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            var sample = 1
            while (opts.outHeight / sample > reqH * 2 && opts.outWidth / sample > reqW * 2) {
                sample *= 2
            }
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (_: Exception) {
            null
        }
    }

    private fun showMediaGallery(items: List<VaultFile>, startIndex: Int) {
        if (items.isEmpty()) return
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.window?.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)

        val root = FrameLayout(this).apply { setBackgroundColor(0xFF000000.toInt()) }
        val recycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@VaultActivity, LinearLayoutManager.HORIZONTAL, false)
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        PagerSnapHelper().attachToRecyclerView(recycler)

        val dm = resources.displayMetrics
        recycler.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount(): Int = items.size

            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val page = FrameLayout(parent.context).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                }
                return object : RecyclerView.ViewHolder(page) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val page = holder.itemView as FrameLayout
                page.removeAllViews()
                val item = items[position]
                val file = storage.getStoredFile(item)
                if (item.mimeType.startsWith("image/")) {
                    val iv = ImageView(page.context).apply {
                        layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setImageBitmap(decodeSampledBitmap(file.absolutePath, dm.widthPixels, dm.heightPixels))
                    }
                    page.addView(iv)
                } else if (item.mimeType.startsWith("video/")) {
                    val vv = VideoView(page.context).apply {
                        layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
                        setVideoURI(Uri.fromFile(file))
                        val mc = MediaController(this@VaultActivity)
                        mc.setAnchorView(this)
                        setMediaController(mc)
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                    }
                    page.addView(vv)
                }
            }
        }
        recycler.scrollToPosition(startIndex)
        root.addView(recycler)

        val closeBtn = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = "✕"
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            layoutParams = FrameLayout.LayoutParams((48 * dm.density).toInt(), (48 * dm.density).toInt(), Gravity.TOP or Gravity.END).apply {
                topMargin = (28 * dm.density).toInt()
                rightMargin = (12 * dm.density).toInt()
            }
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(closeBtn)

        dialog.setContentView(root)
        dialog.show()
    }

    private fun showAudioPlayer(f: VaultFile) {
        val file = storage.getStoredFile(f)
        val mp = MediaPlayer()
        try {
            mp.setDataSource(file.absolutePath)
            mp.prepare()
            mp.start()
        } catch (_: Exception) {
            mp.release()
            Toast.makeText(this, "Cannot play this audio file", Toast.LENGTH_SHORT).show()
            return
        }
        val dlg = AlertDialog.Builder(this)
            .setTitle("♪ ${f.displayName}")
            .setMessage("Playing...")
            .setPositiveButton("Close", null)
            .setNeutralButton("Pause", null)
            .create()
        dlg.setOnShowListener {
            val btn = dlg.getButton(AlertDialog.BUTTON_NEUTRAL)
            btn.setOnClickListener {
                if (mp.isPlaying) {
                    mp.pause()
                    btn.text = "Play"
                } else {
                    mp.start()
                    btn.text = "Pause"
                }
            }
        }
        dlg.setOnDismissListener {
            try { mp.stop() } catch (_: Exception) {}
            mp.release()
        }
        dlg.show()
    }
}
