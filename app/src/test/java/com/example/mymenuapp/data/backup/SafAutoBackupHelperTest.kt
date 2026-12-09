package com.example.mymenuapp.data.backup

import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

class SafAutoBackupHelperTest {

    private class FakeSafTreeGateway : SafTreeGateway {
        var persistedUris = mutableSetOf<Uri>()
        var folderDisplayName: String? = "IronLog Backups"
        var existingFileUri: Uri? = null
        var createdFileUri: Uri? = mockk<Uri>()
        var createFileResultBytes = ByteArray(0)
        var openOutputModeSeen: String? = null
        var simulateNonTruncatingWrite = false
        var throwSecurityOnFind = false
        var persistedCalled = false
        var releasedCalled = false
        var createdCount = 0
        var reportedSizeBytes: Long? = null

        override fun persistTreePermission(treeUri: Uri) {
            persistedCalled = true
            persistedUris += treeUri
        }

        override fun releaseTreePermission(treeUri: Uri) {
            releasedCalled = true
            persistedUris -= treeUri
        }

        override fun hasPersistedWritePermission(treeUri: Uri): Boolean =
            treeUri in persistedUris

        override fun queryFolderDisplayName(treeUri: Uri): String? = folderDisplayName

        override fun findChildDocument(treeUri: Uri, fileName: String): Uri? {
            if (throwSecurityOnFind) throw SecurityException("Permission revoked")
            return existingFileUri
        }

        override fun createChildDocument(treeUri: Uri, mimeType: String, fileName: String): Uri? {
            createdCount++
            return createdFileUri
        }

        override fun openOutputStream(documentUri: Uri, mode: String): OutputStream {
            openOutputModeSeen = mode
            val existingTail = if (simulateNonTruncatingWrite) createFileResultBytes else ByteArray(0)
            return object : ByteArrayOutputStream() {
                override fun close() {
                    val written = toByteArray()
                    createFileResultBytes = if (!simulateNonTruncatingWrite || written.size >= existingTail.size) {
                        written
                    } else {
                        written + existingTail.copyOfRange(written.size, existingTail.size)
                    }
                }
            }
        }

        override fun openInputStream(documentUri: Uri): InputStream =
            createFileResultBytes.inputStream()

        override fun querySizeBytes(documentUri: Uri): Long? =
            reportedSizeBytes ?: createFileResultBytes.size.toLong().takeIf { it > 0L }
    }

    private val gateway = FakeSafTreeGateway()
    private val helper = SafAutoBackupHelper(UnconfinedTestDispatcher(), gateway)
    private val folderUri = mockk<Uri> {
        every { lastPathSegment } returns "primary:Documents/IronLog"
    }

    @Test
    fun `writeBackupToFolder creates ironlog-auto-backup json when absent and verifies content`() = runTest {
        val json = """{"formatVersion":1,"ok":true}"""

        val result = helper.writeBackupToFolder(folderUri, json)

        assertTrue("expected success, got ${result.exceptionOrNull()}", result.isSuccess)
        val value = result.getOrThrow()
        assertEquals(gateway.createdFileUri, value.documentUri)
        assertEquals(SafAutoBackupHelper.AUTO_BACKUP_FILE_NAME, value.fileName)
        assertEquals(json.toByteArray(Charsets.UTF_8).size.toLong(), value.bytesWritten)
        assertEquals("wt", gateway.openOutputModeSeen)
        assertEquals(1, gateway.createdCount)
        assertEquals(json, String(gateway.createFileResultBytes, Charsets.UTF_8))
    }

    @Test
    fun `writeBackupToFolder reuses and overwrites existing document without creating duplicate`() = runTest {
        val existingUri = mockk<Uri>()
        gateway.existingFileUri = existingUri
        gateway.createFileResultBytes = """{"old":"very long previous backup content"}""".toByteArray()
        val fresh = """{"fresh":1}"""

        val result = helper.writeBackupToFolder(folderUri, fresh)

        assertTrue(result.isSuccess)
        assertEquals(existingUri, result.getOrThrow().documentUri)
        assertEquals(0, gateway.createdCount)
        assertEquals(fresh, String(gateway.createFileResultBytes, Charsets.UTF_8))
    }

    @Test
    fun `writeBackupToFolder fails verification when provider leaves old tail`() = runTest {
        val existingUri = mockk<Uri>()
        gateway.existingFileUri = existingUri
        gateway.createFileResultBytes = "0123456789abcdef".toByteArray()
        gateway.simulateNonTruncatingWrite = true

        val result = helper.writeBackupToFolder(folderUri, "short")

        assertTrue(result.isFailure)
    }

    @Test
    fun `writeBackupToFolder surfaces clear message when SecurityException occurs`() = runTest {
        gateway.throwSecurityOnFind = true

        val result = helper.writeBackupToFolder(folderUri, "{}")

        assertTrue(result.isFailure)
        assertEquals(
            "Folder access lost — reconnect the backup folder and try again.",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun `resolveFolderDisplayName prefers provider display name and falls back to path segment`() = runTest {
        assertEquals("IronLog Backups", helper.resolveFolderDisplayName(folderUri))

        gateway.folderDisplayName = null
        assertEquals("IronLog", helper.resolveFolderDisplayName(folderUri))

        every { folderUri.lastPathSegment } returns null
        assertEquals("Selected folder", helper.resolveFolderDisplayName(folderUri))
    }

    @Test
    fun `persist and release folder permission update persisted state`() = runTest {
        assertFalse(helper.hasPersistedWritePermission(folderUri))

        val persisted = helper.persistFolderPermission(folderUri)
        assertTrue(persisted.isSuccess)
        assertTrue(gateway.persistedCalled)
        assertTrue(helper.hasPersistedWritePermission(folderUri))

        helper.releaseFolderPermission(folderUri)
        assertTrue(gateway.releasedCalled)
        assertFalse(helper.hasPersistedWritePermission(folderUri))
    }
}
