package `in`.bluetext.dualcalculator.ui

import android.content.SharedPreferences
import java.io.File

internal fun saveRecycleOrigin(prefs: SharedPreferences, binName: String, originalPath: String) {
    val current = prefs.getStringSet("recycle_origins", emptySet())?.toMutableSet() ?: mutableSetOf()
    current.removeAll { it.startsWith("$binName|||") }
    current.add("$binName|||$originalPath")
    prefs.edit().putStringSet("recycle_origins", current).apply()
}

internal fun getRecycleOrigin(prefs: SharedPreferences, binName: String): String? {
    return prefs.getStringSet("recycle_origins", emptySet())
        ?.firstOrNull { it.startsWith("$binName|||") }
        ?.substringAfter("|||")
}

internal fun moveFileToRecycleBin(
    prefs: SharedPreferences,
    recycleDir: File,
    file: File
): Boolean = try {
    val destName = "${System.currentTimeMillis()}_${file.name}"
    val dest = File(recycleDir, destName)
    val moved = if (file.renameTo(dest)) {
        true
    } else if (file.isDirectory) {
        file.copyRecursively(dest, overwrite = true) && file.deleteRecursively()
    } else {
        file.copyTo(dest, overwrite = true)
        file.delete()
    }
    if (moved) saveRecycleOrigin(prefs, destName, file.absolutePath)
    moved
} catch (_: Exception) {
    false
}

internal fun restoreFileFromRecycleBin(
    prefs: SharedPreferences,
    rootDir: File,
    file: File
): Boolean = try {
    val originalPath = getRecycleOrigin(prefs, file.name)
    val cleanName = file.name.substringAfter("_", file.name)
    val dest = if (!originalPath.isNullOrBlank()) {
        File(originalPath).also { it.parentFile?.mkdirs() }
    } else {
        File(File(rootDir, "Download").apply { mkdirs() }, cleanName)
    }
    val restored = if (file.renameTo(dest)) {
        true
    } else if (file.isDirectory) {
        file.copyRecursively(dest, overwrite = true) && file.deleteRecursively()
    } else {
        file.copyTo(dest, overwrite = true)
        file.delete()
    }
    if (restored) {
        val current = prefs.getStringSet("recycle_origins", emptySet())?.toMutableSet() ?: mutableSetOf()
        current.removeAll { it.startsWith("${file.name}|||") }
        prefs.edit().putStringSet("recycle_origins", current).apply()
    }
    restored
} catch (_: Exception) {
    false
}
