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
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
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
import `in`.bluetext.dualcalculator.data.VaultStorage
import `in`.bluetext.dualcalculator.databinding.ActivityVaultBinding
import `in`.bluetext.dualcalculator.ui.ThemePalette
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
        MESSAGES("Messages", "+ New Message")
    }

    private lateinit var binding: ActivityVaultBinding
    private lateinit var storage: VaultStorage
    private var data = VaultData()
    private var currentTab = Tab.ALL
    private var isGridView = false
    private var unlocked = false
    private var pickingFile = false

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

    override fun onStop() {
        super.onStop()
        if (!pickingFile && unlocked && !isChangingConfigurations) {
            finish()
        }
    }

    private fun onUnlocked() {
        unlocked = true
        data = storage.load()
        binding.vaultRoot.visibility = View.VISIBLE
        renderTabs()
        renderList()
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
                if (storage.verifyPassword(et.text.toString())) {
                    onUnlocked()
                } else {
                    Toast.makeText(this, "Wrong password", Toast.LENGTH_SHORT).show()
                    showPasswordPrompt()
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
        val cbBio = com.google.android.material.checkbox.MaterialCheckBox(this).apply {
            text = "Use biometric / device lock"
            isChecked = storage.useBiometric
        }
        container.addView(TextView(this).apply { text = "Secret Calculation Code"; textSize = 12f })
        container.addView(etCode)
        container.addView(TextView(this).apply { text = "Change Password"; textSize = 12f })
        container.addView(etNewPwd)
        container.addView(cbBio)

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
                storage.useBiometric = cbBio.isChecked
                Toast.makeText(this, "Security updated", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun renderTabs() {
        val density = resources.displayMetrics.density
        val accent = ThemePalette.get(this, "teal")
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
                    backgroundTintList = ColorStateList.valueOf(accent.primary)
                    setTextColor(accent.onPrimary)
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
        binding.vaultList.removeAllViews()
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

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

        fun renderFileItem(f: VaultFile) {
            val sizeKb = (f.sizeBytes / 1024L).coerceAtLeast(1L)
            val isImage = f.mimeType.startsWith("image/")
            val isVideo = f.mimeType.startsWith("video/")
            if (isImage || isVideo) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(10), dp(8), dp(10))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = 12f * density
                        setColor(ContextCompat.getColor(context, R.color.pane_bg_inactive))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(8) }
                    setOnClickListener {
                        val idx = mediaItems.indexOf(f).coerceAtLeast(0)
                        showMediaGallery(mediaItems, idx)
                    }
                }
                val thumbBox = FrameLayout(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(56), dp(56)).apply { marginEnd = dp(12) }
                    setBackgroundColor(0xFF1E293B.toInt())
                }
                if (isImage) {
                    thumbBox.addView(ImageView(this).apply {
                        layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        setImageBitmap(decodeSampledBitmap(storage.getStoredFile(f).absolutePath, dp(56), dp(56)))
                    })
                } else {
                    thumbBox.addView(TextView(this).apply {
                        text = "▶"
                        textSize = 22f
                        setTextColor(0xFFFFFFFF.toInt())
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
                    text = if (isImage) "Photo · ${sizeKb} KB · Tap to view" else "Video · ${sizeKb} KB · Tap to play"
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                })
                row.addView(textCol)
                row.addView(MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
                    text = "✕"
                    textSize = 13f
                    minWidth = 0
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
                    setOnClickListener {
                        confirmDelete(if (isImage) "Delete photo?" else "Delete video?") {
                            storage.deleteStoredFile(f)
                            data.files.remove(f)
                            storage.save(data)
                            renderList()
                        }
                    }
                })
                binding.vaultList.addView(row)
            } else if (f.mimeType.startsWith("audio/")) {
                card(f.displayName, "Music · ${sizeKb} KB · Tap to play", {
                    showAudioPlayer(f)
                }) {
                    confirmDelete("Delete audio?") {
                        storage.deleteStoredFile(f)
                        data.files.remove(f)
                        storage.save(data)
                        renderList()
                    }
                }
            } else {
                card(f.displayName, "${f.mimeType} · ${sizeKb} KB", {
                    Toast.makeText(this, "Stored securely in Private Locker (${sizeKb} KB)", Toast.LENGTH_SHORT).show()
                }) {
                    confirmDelete("Delete file?") {
                        storage.deleteStoredFile(f)
                        data.files.remove(f)
                        storage.save(data)
                        renderList()
                    }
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

        val photos = data.files.filter { it.mimeType.startsWith("image/") }
        val videos = data.files.filter { it.mimeType.startsWith("video/") }
        val music = data.files.filter { it.mimeType.startsWith("audio/") }
        val otherFiles = data.files.filter {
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
                    data.files.forEach { renderFileItem(it) }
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
        }
    }

    private fun onAddClicked() {
        when (currentTab) {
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
