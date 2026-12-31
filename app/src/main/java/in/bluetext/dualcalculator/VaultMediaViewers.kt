package `in`.bluetext.dualcalculator

import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import `in`.bluetext.dualcalculator.data.VaultFile

internal fun decodeVaultSampledBitmap(path: String, reqW: Int, reqH: Int): Bitmap? {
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

internal fun VaultActivity.showMediaGallery(items: List<VaultFile>, startIndex: Int) {
    if (items.isEmpty()) return
    val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
    dialog.window?.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)

    val root = FrameLayout(this).apply { setBackgroundColor(0xFF000000.toInt()) }
    val recycler = RecyclerView(this).apply {
        layoutManager = LinearLayoutManager(this@showMediaGallery, LinearLayoutManager.HORIZONTAL, false)
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }
    PagerSnapHelper().attachToRecyclerView(recycler)

    val dm = resources.displayMetrics
    recycler.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val page = FrameLayout(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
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
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setImageBitmap(decodeVaultSampledBitmap(file.absolutePath, dm.widthPixels, dm.heightPixels))
                }
                page.addView(iv)
            } else if (item.mimeType.startsWith("video/")) {
                val vv = VideoView(page.context).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER
                    )
                    setVideoURI(Uri.fromFile(file))
                    val mc = MediaController(this@showMediaGallery)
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
        layoutParams = FrameLayout.LayoutParams(
            (48 * dm.density).toInt(),
            (48 * dm.density).toInt(),
            Gravity.TOP or Gravity.END
        ).apply {
            topMargin = (28 * dm.density).toInt()
            rightMargin = (12 * dm.density).toInt()
        }
        setOnClickListener { dialog.dismiss() }
    }
    root.addView(closeBtn)

    dialog.setContentView(root)
    dialog.show()
}

internal fun VaultActivity.showAudioPlayer(f: VaultFile) {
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
