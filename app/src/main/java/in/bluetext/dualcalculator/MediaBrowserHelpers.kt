package `in`.bluetext.dualcalculator

import android.app.DownloadManager
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.widget.Toast
import androidx.core.net.toUri

internal fun saveBrowserHistory(prefs: SharedPreferences, url: String) {
    if (!url.startsWith("http")) return
    val list = prefs.getString("history", "").orEmpty()
        .split("\n")
        .filter { it.isNotBlank() && it != url }
        .toMutableList()
    list.add(0, url)
    prefs.edit().putString("history", list.take(50).joinToString("\n")).apply()
}

internal fun loadBrowserHistory(prefs: SharedPreferences): List<String> =
    prefs.getString("history", "").orEmpty().split("\n").filter { it.isNotBlank() }

internal fun normalizeBrowserUrl(raw: String): String? {
    val q = raw.trim()
    if (q.isEmpty()) return null
    return when {
        q.startsWith("http://") || q.startsWith("https://") -> q
        q.contains(".") && !q.contains(" ") -> "https://$q"
        else -> "https://www.google.com/search?q=${Uri.encode(q)}"
    }
}

internal fun startBrowserDownload(
    context: Context,
    url: String,
    userAgent: String,
    contentDisposition: String?,
    mimetype: String?
) {
    try {
        val req = DownloadManager.Request(url.toUri()).apply {
            if (!mimetype.isNullOrBlank()) setMimeType(mimetype)
            if (userAgent.isNotBlank()) addRequestHeader("User-Agent", userAgent)
            val cookies = CookieManager.getInstance().getCookie(url)
            if (!cookies.isNullOrBlank()) addRequestHeader("Cookie", cookies)
            val filename = URLUtil.guessFileName(url, contentDisposition, mimetype)
            setTitle(filename)
            setDescription("Downloading...")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        dm.enqueue(req)
        Toast.makeText(context, "Download started", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, "Could not start download", Toast.LENGTH_SHORT).show()
    }
}

internal fun isDownloadableUrl(url: String): Boolean {
    val clean = url.substringBefore("?").substringBefore("#").lowercase()
    return clean.endsWith(".mp4") || clean.endsWith(".webm") || clean.endsWith(".mov") ||
        clean.endsWith(".mkv") || clean.endsWith(".m3u8") || clean.endsWith(".mp3") ||
        clean.endsWith(".m4a") || clean.endsWith(".wav") || clean.endsWith(".pdf") ||
        clean.endsWith(".zip") || clean.endsWith(".rar") || clean.endsWith(".apk") ||
        clean.endsWith(".doc") || clean.endsWith(".docx") || clean.endsWith(".xls") ||
        clean.endsWith(".xlsx") || clean.endsWith(".ppt") || clean.endsWith(".pptx")
}
