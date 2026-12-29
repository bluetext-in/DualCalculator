package `in`.bluetext.dualcalculator

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AlertDialog
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.MediaController
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import `in`.bluetext.dualcalculator.data.VaultStorage
import `in`.bluetext.dualcalculator.databinding.ActivityMediaToolsBinding

class MediaToolsActivity : AppCompatActivity() {

    enum class Mode(val title: String, val pickLabel: String) {
        GALLERY("Gallery", "Select Photos"),
        VIDEO("Video Player", "Pick Video"),
        MUSIC("Music Player", "Pick Audio"),
        DOCUMENTS("Documents", "Pick Files"),
        ARCHIVES("Archives", "Pick ZIP"),
        BROWSER("Browser", "Go")
    }

    private lateinit var binding: ActivityMediaToolsBinding
    private lateinit var vaultStorage: VaultStorage
    private lateinit var mode: Mode

    private val selectedUris = mutableListOf<Uri>()
    private var mediaPlayer: MediaPlayer? = null
    private var webView: WebView? = null
    private var etUrl: EditText? = null

    private val multiImagePicker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult
        selectedUris.clear()
        selectedUris.addAll(uris)
        renderGallery()
    }

    private val singleVideoPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        selectedUris.clear()
        selectedUris.add(uri)
        renderVideo(uri)
    }

    private val singleAudioPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        selectedUris.clear()
        selectedUris.add(uri)
        renderMusic(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMediaToolsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.mediaRoot) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        vaultStorage = VaultStorage(this)
        val modeName = intent.getStringExtra(EXTRA_MODE) ?: Mode.GALLERY.name
        mode = Mode.entries.firstOrNull { it.name == modeName } ?: Mode.GALLERY

        binding.tvMediaTitle.text = mode.title
        binding.btnMediaAction.text = mode.pickLabel
        binding.btnMediaBack.setOnClickListener { finish() }

        binding.btnMoveToLocker.setOnClickListener { moveSelectedToLocker() }

        when (mode) {
            Mode.GALLERY -> {
                binding.btnMediaAction.setOnClickListener { multiImagePicker.launch(arrayOf("image/*")) }
                renderGallery()
            }
            Mode.VIDEO -> {
                binding.btnMediaAction.setOnClickListener { singleVideoPicker.launch(arrayOf("video/*")) }
                showEmptyHint("Tap \"Pick Video\" to play a video in-app and optionally move it to your locker.")
            }
            Mode.MUSIC -> {
                binding.btnMediaAction.setOnClickListener { singleAudioPicker.launch(arrayOf("audio/*")) }
                showEmptyHint("Tap \"Pick Audio\" to play music in-app and optionally move it to your locker.")
            }
            Mode.DOCUMENTS -> {
                binding.btnMediaAction.setOnClickListener {
                    multiImagePicker.launch(arrayOf("application/pdf", "text/*", "application/msword", "application/vnd.openxmlformats-officedocument.*"))
                }
                showEmptyHint("Tap \"Pick Files\" to browse documents and move them to your Private Locker.")
            }
            Mode.ARCHIVES -> {
                binding.btnMediaAction.setOnClickListener {
                    multiImagePicker.launch(arrayOf("application/zip", "application/x-zip-compressed"))
                }
                showEmptyHint("Tap \"Pick ZIP\" to select archives and move them to your Private Locker (built-in ZIP viewer).")
            }
            Mode.BROWSER -> {
                binding.btnMediaAction.setOnClickListener { navigateUrl(etUrl?.text?.toString().orEmpty()) }
                setupBrowser()
            }
        }
    }

    override fun onDestroy() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        webView?.destroy()
        super.onDestroy()
    }

    private fun showEmptyHint(msg: String) {
        binding.mediaContent.removeAllViews()
        binding.mediaBottomBar.visibility = View.GONE
        binding.mediaContent.addView(TextView(this).apply {
            text = msg
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        })
    }

    private fun renderGallery() {
        binding.mediaContent.removeAllViews()
        if (selectedUris.isEmpty()) {
            showEmptyHint("Tap \"Select Photos\" to choose one or more images.\nYou can preview them here or move them to your locker.")
            return
        }
        binding.mediaBottomBar.visibility = View.VISIBLE
        binding.btnMoveToLocker.text = "Move ${selectedUris.size} Photo(s) to Locker"

        val density = resources.displayMetrics.density
        val gap = (6 * density).toInt()
        val cols = 3
        val cellW = (resources.displayMetrics.widthPixels - (24 * density).toInt() - gap * (cols - 1)) / cols

        val scroll = ScrollView(this)
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (12 * density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        grid.addView(TextView(this).apply {
            text = "${selectedUris.size} photo(s) selected · Tap any photo to preview"
            textSize = 11f
            setPadding(0, 0, 0, (8 * density).toInt())
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        })

        var i = 0
        while (i < selectedUris.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = gap }
            }
            for (c in 0 until cols) {
                val uri = selectedUris.getOrNull(i + c)
                val iv = ImageView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(cellW, cellW).apply {
                        if (c < cols - 1) marginEnd = gap
                    }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    if (uri != null) setImageURI(uri)
                }
                row.addView(iv)
            }
            grid.addView(row)
            i += cols
        }
        scroll.addView(grid)
        binding.mediaContent.addView(scroll)
    }

    private fun renderVideo(uri: Uri) {
        binding.mediaContent.removeAllViews()
        binding.mediaBottomBar.visibility = View.VISIBLE
        binding.btnMoveToLocker.text = "Move Video to Locker"

        val box = FrameLayout(this).apply { setBackgroundColor(0xFF000000.toInt()) }
        val vv = VideoView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
            setVideoURI(uri)
            val mc = MediaController(this@MediaToolsActivity)
            mc.setAnchorView(this)
            setMediaController(mc)
            setOnPreparedListener { start() }
        }
        box.addView(vv)
        binding.mediaContent.addView(box)
    }

    private fun renderMusic(uri: Uri) {
        binding.mediaContent.removeAllViews()
        binding.mediaBottomBar.visibility = View.VISIBLE
        binding.btnMoveToLocker.text = "Move Audio to Locker"

        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}

        val mp = MediaPlayer()
        mediaPlayer = mp
        try {
            mp.setDataSource(this, uri)
            mp.prepare()
            mp.start()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not play audio file", Toast.LENGTH_SHORT).show()
            return
        }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }
        col.addView(TextView(this).apply {
            text = "♪"
            textSize = 64f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(context, R.color.brand_primary))
        })
        col.addView(TextView(this).apply {
            text = uri.lastPathSegment ?: "Audio"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 24)
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
        })
        val playBtn = MaterialButton(this).apply {
            text = "Pause"
            setOnClickListener {
                if (mp.isPlaying) {
                    mp.pause()
                    text = "Play"
                } else {
                    mp.start()
                    text = "Pause"
                }
            }
        }
        col.addView(playBtn)
        binding.mediaContent.addView(col)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupBrowser() {
        binding.mediaContent.removeAllViews()
        binding.mediaBottomBar.visibility = View.GONE

        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val btnBack = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = "‹"
            textSize = 18f
            minWidth = 0
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            setOnClickListener { if (webView?.canGoBack() == true) webView?.goBack() }
        }
        val btnFwd = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = "›"
            textSize = 18f
            minWidth = 0
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            setOnClickListener { if (webView?.canGoForward() == true) webView?.goForward() }
        }
        val input = EditText(this).apply {
            hint = "Enter URL or search..."
            isSingleLine = true
            textSize = 13f
            imeOptions = EditorInfo.IME_ACTION_GO
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    navigateUrl(text.toString())
                    true
                } else false
            }
        }
        etUrl = input
        val btnHistory = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = "⏱"
            textSize = 15f
            minWidth = 0
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            setOnClickListener { showBrowserHistory() }
        }
        val detectedMediaUrls = LinkedHashSet<String>()
        val btnGo = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = "Go"
            textSize = 12f
            minWidth = 0
            setPadding(dp(6), 0, dp(6), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36))
            setOnClickListener { navigateUrl(input.text.toString()) }
        }
        input.setOnKeyListener { _, keyCode, event ->
            if (keyCode == android.view.KeyEvent.KEYCODE_ENTER && event.action == android.view.KeyEvent.ACTION_DOWN) {
                navigateUrl(input.text.toString())
                true
            } else false
        }
        binding.mediaBottomBar.visibility = View.VISIBLE
        fun updateDownloadButton() {
            val count = detectedMediaUrls.size
            binding.btnMoveToLocker.text = if (count > 0) {
                "⬇ Download Video / File ($count detected)"
            } else {
                "⬇ Download Video / File"
            }
        }
        updateDownloadButton()
        binding.btnMoveToLocker.setOnClickListener {
            val currentUrl = webView?.url ?: input.text.toString().trim()
            val ua = webView?.settings?.userAgentString.orEmpty()
            val isDirectMedia = currentUrl.isNotBlank() && isDownloadableUrl(currentUrl)
            if (isDirectMedia) {
                startDownload(currentUrl, ua, null, null)
            } else if (detectedMediaUrls.isNotEmpty()) {
                val items = detectedMediaUrls.toList().reversed()
                val labels = items.map { url ->
                    val name = URLUtil.guessFileName(url, null, null)
                    "$name\n${url.take(70)}"
                }.toTypedArray()
                AlertDialog.Builder(this)
                    .setTitle("Detected Videos & Files (${items.size})")
                    .setItems(labels) { _, which ->
                        startDownload(items[which], ua, null, null)
                    }
                    .setNeutralButton("Download Page URL") { _, _ ->
                        if (currentUrl.startsWith("http")) {
                            startDownload(currentUrl, ua, null, null)
                        }
                    }
                    .setPositiveButton("Close", null)
                    .show()
            } else if (currentUrl.startsWith("http")) {
                AlertDialog.Builder(this)
                    .setTitle("Download File or Video")
                    .setMessage("No direct video/file link was auto-detected yet. Play a video or open a direct file link, or download the current URL.")
                    .setPositiveButton("Download URL") { _, _ ->
                        startDownload(currentUrl, ua, null, null)
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            } else {
                Toast.makeText(this, "Open a website, video, or file URL first", Toast.LENGTH_SHORT).show()
            }
        }

        val btnReload = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle).apply {
            text = "↻"
            textSize = 16f
            minWidth = 0
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            setOnClickListener { webView?.reload() }
        }
        bar.addView(btnBack)
        bar.addView(btnFwd)
        bar.addView(input)
        bar.addView(btnGo)
        bar.addView(btnReload)
        bar.addView(btnHistory)

        val progress = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3))
            max = 100
            visibility = View.GONE
        }

        val wv = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            setBackgroundColor(0xFFFFFFFF.toInt())
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = true
                setSupportMultipleWindows(false)
                loadWithOverviewMode = true
                useWideViewPort = true
                mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                mediaPlaybackRequiresUserGesture = false
                builtInZoomControls = true
                displayZoomControls = false
            }
            android.webkit.CookieManager.getInstance().setAcceptCookie(true)
            android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val u = request?.url?.toString().orEmpty()
                    if (isDownloadableUrl(u)) {
                        startDownload(u, view?.settings?.userAgentString.orEmpty(), null, null)
                        return true
                    }
                    return !(u.startsWith("http://") || u.startsWith("https://"))
                }

                override fun onLoadResource(view: WebView?, url: String?) {
                    super.onLoadResource(view, url)
                    val u = url.orEmpty()
                    if (isDownloadableUrl(u) && detectedMediaUrls.add(u)) {
                        runOnUiThread { updateDownloadButton() }
                    }
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    progress.visibility = View.VISIBLE
                    if (!url.isNullOrBlank()) {
                        etUrl?.setText(url)
                    }
                    detectedMediaUrls.clear()
                    updateDownloadButton()
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    progress.visibility = View.GONE
                    if (!url.isNullOrBlank()) {
                        etUrl?.setText(url)
                        saveBrowserHistory(url)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: android.webkit.WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        progress.visibility = View.GONE
                        Toast.makeText(
                            this@MediaToolsActivity,
                            "Load error: ${error?.description}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progress.progress = newProgress
                    progress.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
                }
            }
            setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                startDownload(url, userAgent, contentDisposition, mimetype)
            }
            loadUrl("https://www.google.com")
        }
        webView = wv

        container.addView(bar)
        container.addView(progress)
        container.addView(wv)
        binding.mediaContent.addView(container)
    }

    private fun isDownloadableUrl(url: String): Boolean {
        val clean = url.substringBefore("?").substringBefore("#").lowercase()
        return clean.endsWith(".mp4") || clean.endsWith(".webm") || clean.endsWith(".mov") ||
            clean.endsWith(".mkv") || clean.endsWith(".m3u8") || clean.endsWith(".mp3") ||
            clean.endsWith(".m4a") || clean.endsWith(".wav") || clean.endsWith(".pdf") ||
            clean.endsWith(".zip") || clean.endsWith(".rar") || clean.endsWith(".apk") ||
            clean.endsWith(".doc") || clean.endsWith(".docx") || clean.endsWith(".xls") ||
            clean.endsWith(".xlsx") || clean.endsWith(".ppt") || clean.endsWith(".pptx")
    }

    private fun startDownload(url: String, userAgent: String, contentDisposition: String?, mimetype: String?) {
        try {
            val req = DownloadManager.Request(Uri.parse(url)).apply {
                if (!mimetype.isNullOrBlank()) setMimeType(mimetype)
                if (userAgent.isNotBlank()) addRequestHeader("User-Agent", userAgent)
                val cookies = android.webkit.CookieManager.getInstance().getCookie(url)
                if (!cookies.isNullOrBlank()) addRequestHeader("Cookie", cookies)
                val filename = URLUtil.guessFileName(url, contentDisposition, mimetype)
                setTitle(filename)
                setDescription("Downloading...")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
            }
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(req)
            Toast.makeText(this, "Download started", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not start download", Toast.LENGTH_SHORT).show()
        }
    }

    private fun browserPrefs() = getSharedPreferences("dc_browser_prefs", Context.MODE_PRIVATE)

    private fun saveBrowserHistory(url: String) {
        if (!url.startsWith("http")) return
        val prefs = browserPrefs()
        val list = prefs.getString("history", "").orEmpty()
            .split("\n")
            .filter { it.isNotBlank() && it != url }
            .toMutableList()
        list.add(0, url)
        val trimmed = list.take(50)
        prefs.edit().putString("history", trimmed.joinToString("\n")).apply()
    }

    private fun showBrowserHistory() {
        val prefs = browserPrefs()
        val items = prefs.getString("history", "").orEmpty()
            .split("\n")
            .filter { it.isNotBlank() }
        if (items.isEmpty()) {
            Toast.makeText(this, "No browsing history yet", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Browser History")
            .setItems(items.toTypedArray()) { _, which ->
                webView?.loadUrl(items[which])
            }
            .setNeutralButton("Clear") { _, _ ->
                prefs.edit().remove("history").apply()
                Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show()
            }
            .setPositiveButton("Close", null)
            .show()
    }

    private fun navigateUrl(raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) return
        val url = when {
            q.startsWith("http://") || q.startsWith("https://") -> q
            q.contains(".") && !q.contains(" ") -> "https://$q"
            else -> "https://www.google.com/search?q=${Uri.encode(q)}"
        }
        webView?.loadUrl(url)
    }

    private fun moveSelectedToLocker() {
        if (selectedUris.isEmpty()) return
        val data = vaultStorage.load()
        var added = 0
        var moved = 0
        for (uri in selectedUris) {
            val imported = vaultStorage.importFile(uri)
            if (imported != null) {
                data.files.add(0, imported)
                added++
                if (vaultStorage.tryDeleteOriginal(uri)) moved++
            }
        }
        if (added > 0) {
            vaultStorage.save(data)
            val msg = if (moved == added) {
                "Moved $added item(s) to locker"
            } else {
                "Saved $added item(s) to locker ($moved original removed)"
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            selectedUris.clear()
            binding.mediaBottomBar.visibility = View.GONE
            if (mode == Mode.GALLERY) renderGallery()
        } else {
            Toast.makeText(this, "Could not move files to locker", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
    }
}
