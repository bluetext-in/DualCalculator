package `in`.bluetext.dualcalculator

import `in`.bluetext.dualcalculator.data.VaultData
import `in`.bluetext.dualcalculator.data.VaultFile
import `in`.bluetext.dualcalculator.data.VaultFolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class VaultStorageTest {

    @Test
    fun vaultFolder_and_fileAssignment() {
        val data = VaultData()
        val folder = VaultFolder(name = "Work")
        data.folders.add(folder)

        val file = VaultFile(
            displayName = "receipt.pdf",
            mimeType = "application/pdf",
            sizeBytes = 2048L,
            storedFileName = "abc.bin",
            folderId = folder.id
        )
        data.files.add(file)

        assertEquals(1, data.folders.size)
        assertEquals(folder.id, data.files.first().folderId)
        assertNull(data.files.first().trashedAt)
    }

    @Test
    fun vaultFile_softDeleteAndRestore() {
        val file = VaultFile(
            displayName = "photo.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 1024L,
            storedFileName = "p.bin"
        )
        assertNull(file.trashedAt)

        file.trashedAt = 123456789L
        assertNotNull(file.trashedAt)

        file.trashedAt = null
        assertNull(file.trashedAt)
    }

    @Test
    fun vaultFile_renamePreservesStoredFileName() {
        val file = VaultFile(
            displayName = "old.mp4",
            mimeType = "video/mp4",
            sizeBytes = 4096L,
            storedFileName = "uuid.bin"
        )
        file.displayName = "vacation.mp4"
        assertEquals("vacation.mp4", file.displayName)
        assertEquals("uuid.bin", file.storedFileName)
    }
}
