package com.example.mymenuapp.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

data class SafAutoBackupResult(
    val documentUri: Uri,
    val fileName: String,
    val bytesWritten: Long
)

internal interface SafTreeGateway {
    fun persistTreePermission(treeUri: Uri)
    fun releaseTreePermission(treeUri: Uri)
    fun hasPersistedWritePermission(treeUri: Uri): Boolean
    fun queryFolderDisplayName(treeUri: Uri): String?
    fun findChildDocument(treeUri: Uri, fileName: String): Uri?
    fun createChildDocument(treeUri: Uri, mimeType: String, fileName: String): Uri?
    fun openOutputStream(documentUri: Uri, mode: String): OutputStream?
    fun openInputStream(documentUri: Uri): InputStream?
    fun querySizeBytes(documentUri: Uri): Long?
}

private class AndroidSafTreeGateway(
    private val context: Context
) : SafTreeGateway {

    private val resolver get() = context.contentResolver

    override fun persistTreePermission(treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        resolver.takePersistableUriPermission(treeUri, flags)
    }

    override fun releaseTreePermission(treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { resolver.releasePersistableUriPermission(treeUri, flags) }
    }

    override fun hasPersistedWritePermission(treeUri: Uri): Boolean =
        resolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isReadPermission && it.isWritePermission
        }

    override fun queryFolderDisplayName(treeUri: Uri): String? {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val fromProvider = runCatching {
            resolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
            }
        }.getOrNull()
        if (fromProvider != null) return fromProvider

        val cleanId = docId.substringAfter(':', docId).trim('/')
        return cleanId.substringAfterLast('/').ifBlank { cleanId }.ifBlank { null }
    }

    override fun findChildDocument(treeUri: Uri, fileName: String): Uri? {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        return resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            if (idCol < 0 || nameCol < 0) return@use null
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameCol)
                val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                if (name == fileName && mime != DocumentsContract.Document.MIME_TYPE_DIR) {
                    val docId = cursor.getString(idCol) ?: continue
                    return@use DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                }
            }
            null
        }
    }

    override fun createChildDocument(treeUri: Uri, mimeType: String, fileName: String): Uri? {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        return DocumentsContract.createDocument(resolver, parentDocUri, mimeType, fileName)
    }

    override fun openOutputStream(documentUri: Uri, mode: String): OutputStream? =
        resolver.openOutputStream(documentUri, mode)

    override fun openInputStream(documentUri: Uri): InputStream? =
        resolver.openInputStream(documentUri)

    override fun querySizeBytes(documentUri: Uri): Long? {
        val statSize = runCatching {
            resolver.openFileDescriptor(documentUri, "r")?.use { it.statSize }
        }.getOrNull()?.takeIf { it > 0L }
        if (statSize != null) return statSize
        return runCatching {
            resolver.query(
                documentUri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0).takeIf { it > 0L } else null
            }
        }.getOrNull()
    }
}

/** Handles SAF persistable tree permissions and overwriting [AUTO_BACKUP_FILE_NAME] via [DocumentsContract]. */
@Singleton
class SafAutoBackupHelper internal constructor(
    private val ioDispatcher: CoroutineDispatcher,
    private val gateway: SafTreeGateway
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        @Named("io_dispatcher") ioDispatcher: CoroutineDispatcher
    ) : this(ioDispatcher, AndroidSafTreeGateway(context))

    suspend fun persistFolderPermission(folderUri: Uri): Result<Unit> = withContext(ioDispatcher) {
        runCatchingCancellable {
            gateway.persistTreePermission(folderUri)
        }
    }

    suspend fun releaseFolderPermission(folderUri: Uri) = withContext(ioDispatcher) {
        gateway.releaseTreePermission(folderUri)
    }

    fun hasPersistedWritePermission(folderUri: Uri): Boolean =
        gateway.hasPersistedWritePermission(folderUri)

    suspend fun resolveFolderDisplayName(folderUri: Uri): String = withContext(ioDispatcher) {
        gateway.queryFolderDisplayName(folderUri)
            ?: folderUri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')
                ?.ifBlank { null }
            ?: "Selected folder"
    }

    suspend fun writeBackupToFolder(
        folderUri: Uri,
        jsonContent: String,
        fileName: String = AUTO_BACKUP_FILE_NAME
    ): Result<SafAutoBackupResult> = writeBackupToFolder(folderUri, fileName) { documentUri ->
        runCatchingCancellable {
            val bytes = jsonContent.toByteArray(Charsets.UTF_8)
            gateway.openOutputStream(documentUri, "wt")?.use { it.write(bytes) }
                ?: error("Cannot open folder file for writing")
            val readBack = gateway.openInputStream(documentUri)
                ?.use { it.bufferedReader(Charsets.UTF_8).readText() }
                ?: error("Folder backup could not be reopened for verification")
            check(readBack == jsonContent) {
                "Folder backup content mismatch (${readBack.length} vs ${jsonContent.length} chars)"
            }
        }
    }

    suspend fun writeBackupToFolder(
        folderUri: Uri,
        fileName: String = AUTO_BACKUP_FILE_NAME,
        writer: suspend (Uri) -> Result<Unit>
    ): Result<SafAutoBackupResult> = withContext(ioDispatcher) {
        runCatchingCancellable {
            val targetUri = try {
                gateway.findChildDocument(folderUri, fileName)
                    ?: gateway.createChildDocument(folderUri, JSON_MIME_TYPE, fileName)
                    ?: error("Could not create $fileName in the selected folder")
            } catch (e: SecurityException) {
                throw IllegalStateException(
                    "Folder access lost — reconnect the backup folder and try again.",
                    e
                )
            }
            try {
                writer(targetUri).getOrThrow()
            } catch (e: SecurityException) {
                throw IllegalStateException(
                    "Folder access lost — reconnect the backup folder and try again.",
                    e
                )
            }
            val size = gateway.querySizeBytes(targetUri) ?: 0L
            SafAutoBackupResult(
                documentUri = targetUri,
                fileName = fileName,
                bytesWritten = size
            )
        }
    }

    private inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
        runCatching(block).onFailure { if (it is CancellationException) throw it }

    companion object {
        const val AUTO_BACKUP_FILE_NAME = "ironlog-auto-backup.json"
        const val JSON_MIME_TYPE = "application/json"
    }
}
