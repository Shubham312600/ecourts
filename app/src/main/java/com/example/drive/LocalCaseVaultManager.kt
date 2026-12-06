package com.example.drive

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "LocalCaseVaultManager"
private const val GOOGLE_DRIVE_PACKAGE = "com.google.android.apps.docs"

data class VaultFileToWrite(
    val fileName: String,
    val mimeType: String,
    val badge: String,
    val bytes: ByteArray
)

data class VaultSavedFileRef(
    val fileName: String,
    val badge: String,
    val shareUri: String
)

data class VaultSaveResult(
    val folderName: String,
    val folderPath: String,
    val folderOpenUri: String,
    val savedFiles: List<VaultSavedFileRef>,
    val shareUris: List<String>,
    val wasFolderRenamed: Boolean = false,
    val previousFolderName: String? = null
)

/**
 * Zero-permission Case Vault & Google Drive App Share manager.
 *
 * 1. If the user picked a custom folder via Android's Storage Access Framework (`OpenDocumentTree`),
 *    creates `eCourts AI / <Case Title>` subfolders, supports folder renaming via `DocumentsContract`,
 *    and writes formatted `.docx` + Official Order `.pdf` files directly inside that folder.
 * 2. Otherwise, writes directly to `Downloads / eCourts AI / <Case Title>` via `MediaStore.Downloads`
 *    (Android 10+) or app-scoped Downloads directory (Android 8–9) — zero storage permissions required.
 * 3. Always stages `FileProvider` URIs so the user can 1-tap "Upload to Google Drive App" or open files.
 */
object LocalCaseVaultManager {

    fun sanitizeName(raw: String, fallback: String = "Case_Folder"): String {
        val cleaned = raw
            .replace(Regex("[/\\\\:*?\"<>|\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
            .take(96)
        return cleaned.ifBlank { fallback }
    }

    fun resolveTreeDisplayName(context: Context, treeUri: Uri): String {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val tail = docId.substringAfter(':', docId)
                .trim('/')
                .ifBlank { "Selected Folder" }
            if (tail.contains('/')) tail else "Storage / $tail"
        }.getOrElse {
            treeUri.lastPathSegment?.substringAfter(':')?.ifBlank { "Custom Vault Folder" }
                ?: "Custom Vault Folder"
        }
    }

    suspend fun saveFilesToVault(
        context: Context,
        treeUriString: String?,
        treeDisplayLabel: String,
        caseFolderName: String,
        renameExistingFolderName: String? = null,
        files: List<VaultFileToWrite>
    ): VaultSaveResult = withContext(Dispatchers.IO) {
        val cleanCaseFolder = sanitizeName(caseFolderName, "Court Case")
        val cleanOldFolder = renameExistingFolderName?.takeIf { it.isNotBlank() }?.let { sanitizeName(it, "") }

        // Always stage shareable copies in FileProvider cache/exports so "Upload to Drive App" & "Open" work reliably
        val exportDir = File(context.cacheDir, "exports/${cleanCaseFolder.replace(' ', '_')}").apply {
            if (!exists()) mkdirs()
        }
        val authority = "${context.packageName}.fileprovider"
        val stagedShareUris = mutableMapOf<String, String>()
        files.forEach { fileSpec ->
            val safeFile = sanitizeName(fileSpec.fileName, "document.bin")
            val cached = File(exportDir, safeFile)
            cached.writeBytes(fileSpec.bytes)
            val shareUri = FileProvider.getUriForFile(context, authority, cached)
            stagedShareUris[fileSpec.fileName] = shareUri.toString()
        }

        val parsedTreeUri = treeUriString?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (parsedTreeUri != null && hasPersistedTreePermission(context, parsedTreeUri)) {
            val safResult = runCatching {
                saveToSafTree(
                    context = context,
                    treeUri = parsedTreeUri,
                    treeDisplayLabel = treeDisplayLabel,
                    caseFolderName = cleanCaseFolder,
                    renameExistingFolderName = cleanOldFolder,
                    files = files,
                    stagedShareUris = stagedShareUris
                )
            }.onFailure { err ->
                Log.w(TAG, "SAF vault write failed, falling back to Downloads/eCourts AI", err)
            }.getOrNull()
            if (safResult != null) return@withContext safResult
        }

        // Fallback: save to Downloads / eCourts AI / <Case Title> via MediaStore (zero permissions)
        val savedRefs = mutableListOf<VaultSavedFileRef>()
        files.forEach { fileSpec ->
            val safeFile = sanitizeName(fileSpec.fileName, "document.bin")
            writeToPublicDownloads(
                context = context,
                relativeSubPath = "${Environment.DIRECTORY_DOWNLOADS}/$DEFAULT_DRIVE_ROOT_FOLDER/$cleanCaseFolder",
                fileName = safeFile,
                mimeType = fileSpec.mimeType,
                bytes = fileSpec.bytes
            )
            savedRefs.add(
                VaultSavedFileRef(
                    fileName = safeFile,
                    badge = fileSpec.badge,
                    shareUri = stagedShareUris[fileSpec.fileName].orEmpty()
                )
            )
        }

        VaultSaveResult(
            folderName = cleanCaseFolder,
            folderPath = "Downloads / $DEFAULT_DRIVE_ROOT_FOLDER / $cleanCaseFolder",
            folderOpenUri = savedRefs.firstOrNull()?.shareUri.orEmpty(),
            savedFiles = savedRefs,
            shareUris = savedRefs.mapNotNull { it.shareUri.takeIf(String::isNotBlank) },
            wasFolderRenamed = false,
            previousFolderName = null
        )
    }

    private fun hasPersistedTreePermission(context: Context, treeUri: Uri): Boolean {
        return context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == treeUri && perm.isWritePermission
        }
    }

    private fun saveToSafTree(
        context: Context,
        treeUri: Uri,
        treeDisplayLabel: String,
        caseFolderName: String,
        renameExistingFolderName: String?,
        files: List<VaultFileToWrite>,
        stagedShareUris: Map<String, String>
    ): VaultSaveResult {
        val resolver = context.contentResolver
        val treeRootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val treeRootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeRootDocId)

        // Ensure "eCourts AI" root subfolder inside the user-selected tree (unless selected folder IS already eCourts AI)
        val ecourtsRootUri = if (treeDisplayLabel.endsWith(DEFAULT_DRIVE_ROOT_FOLDER, ignoreCase = true)) {
            treeRootUri
        } else {
            findChildDocument(context, treeUri, treeRootDocId, DEFAULT_DRIVE_ROOT_FOLDER, isDirectory = true)?.first
                ?: DocumentsContract.createDocument(
                    resolver,
                    treeRootUri,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    DEFAULT_DRIVE_ROOT_FOLDER
                )
                ?: treeRootUri
        }
        val ecourtsRootDocId = DocumentsContract.getDocumentId(ecourtsRootUri)

        var wasRenamed = false
        var renamedFrom: String? = null

        var targetFolderUri = findChildDocument(context, treeUri, ecourtsRootDocId, caseFolderName, isDirectory = true)?.first

        if (targetFolderUri == null && !renameExistingFolderName.isNullOrBlank() &&
            !renameExistingFolderName.equals(caseFolderName, ignoreCase = true)
        ) {
            val oldFolder = findChildDocument(context, treeUri, ecourtsRootDocId, renameExistingFolderName, isDirectory = true)
            if (oldFolder != null) {
                val renamedUri = runCatching {
                    DocumentsContract.renameDocument(resolver, oldFolder.first, caseFolderName)
                }.getOrNull()
                if (renamedUri != null) {
                    targetFolderUri = renamedUri
                    wasRenamed = true
                    renamedFrom = oldFolder.second
                }
            }
        }

        if (targetFolderUri == null) {
            targetFolderUri = DocumentsContract.createDocument(
                resolver,
                ecourtsRootUri,
                DocumentsContract.Document.MIME_TYPE_DIR,
                caseFolderName
            ) ?: throw IllegalStateException("Could not create folder '$caseFolderName' in selected vault.")
        }

        val targetFolderDocId = DocumentsContract.getDocumentId(targetFolderUri)
        val savedRefs = mutableListOf<VaultSavedFileRef>()

        files.forEach { fileSpec ->
            val safeFile = sanitizeName(fileSpec.fileName, "document.bin")
            // Replace existing file with same name to avoid duplicates
            findChildDocument(context, treeUri, targetFolderDocId, safeFile, isDirectory = false)?.first?.let { existing ->
                runCatching { DocumentsContract.deleteDocument(resolver, existing) }
            }
            val createdDocUri = DocumentsContract.createDocument(
                resolver,
                targetFolderUri,
                fileSpec.mimeType,
                safeFile
            ) ?: throw IllegalStateException("Could not write '$safeFile' to Case Vault.")
            resolver.openOutputStream(createdDocUri, "w")?.use { out ->
                out.write(fileSpec.bytes)
                out.flush()
            }
            savedRefs.add(
                VaultSavedFileRef(
                    fileName = safeFile,
                    badge = fileSpec.badge,
                    shareUri = stagedShareUris[fileSpec.fileName] ?: createdDocUri.toString()
                )
            )
        }

        val pathDisplay = if (treeDisplayLabel.endsWith(DEFAULT_DRIVE_ROOT_FOLDER, ignoreCase = true)) {
            "$treeDisplayLabel / $caseFolderName"
        } else {
            "$treeDisplayLabel / $DEFAULT_DRIVE_ROOT_FOLDER / $caseFolderName"
        }

        return VaultSaveResult(
            folderName = caseFolderName,
            folderPath = pathDisplay,
            folderOpenUri = targetFolderUri.toString(),
            savedFiles = savedRefs,
            shareUris = savedRefs.mapNotNull { it.shareUri.takeIf(String::isNotBlank) },
            wasFolderRenamed = wasRenamed,
            previousFolderName = renamedFrom
        )
    }

    private fun findChildDocument(
        context: Context,
        treeUri: Uri,
        parentDocId: String,
        targetName: String,
        isDirectory: Boolean
    ): Pair<Uri, String>? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else continue
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                if (isDir == isDirectory && name.equals(targetName, ignoreCase = true)) {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    return docUri to name
                }
            }
        }
        return null
    }

    private fun writeToPublicDownloads(
        context: Context,
        relativeSubPath: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, relativeSubPath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val inserted = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (inserted != null) {
                try {
                    val stream = resolver.openOutputStream(inserted)
                        ?: throw java.io.IOException("Failed to open MediaStore output stream.")
                    stream.use { out ->
                        out.write(bytes)
                        out.flush()
                    }
                    val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                    resolver.update(inserted, done, null, null)
                    return
                } catch (err: Exception) {
                    runCatching { resolver.delete(inserted, null, null) }
                    throw err
                }
            }
        }
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val sub = relativeSubPath.removePrefix("${Environment.DIRECTORY_DOWNLOADS}/")
        val targetDir = File(baseDir, sub).apply { if (!exists()) mkdirs() }
        File(targetDir, fileName).writeBytes(bytes)
    }

    /**
     * Launches Android's share flow targeting the installed Google Drive Android app (with
     * graceful fallback to the standard system share sheet) so users can upload generated
     * `.docx` and Official Order `.pdf` files immediately without OAuth Error 403.
     */
    fun shareFilesToGoogleDriveApp(
        context: Context,
        uriStrings: List<String>,
        folderTitle: String
    ): Result<Unit> = runCatching {
        val uris = uriStrings.mapNotNull { str -> runCatching { Uri.parse(str) }.getOrNull() }
        if (uris.isEmpty()) throw IllegalStateException("No generated files are ready to share.")

        val baseIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                putExtra(Intent.EXTRA_SUBJECT, folderTitle)
                putExtra(Intent.EXTRA_TITLE, folderTitle)
                clipData = ClipData.newRawUri(folderTitle, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val clip = ClipData.newRawUri(folderTitle, uris.first()).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                putExtra(Intent.EXTRA_SUBJECT, folderTitle)
                putExtra(Intent.EXTRA_TITLE, folderTitle)
                clipData = clip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        // Prefer Google Drive app directly when installed and able to handle the intent
        val driveIntent = Intent(baseIntent).apply {
            setPackage(GOOGLE_DRIVE_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedDrive = driveIntent.resolveActivity(context.packageManager) != null &&
            runCatching { context.startActivity(driveIntent) }.isSuccess
        if (!launchedDrive) {
            val chooser = Intent.createChooser(baseIntent, "Upload '$folderTitle' to Google Drive").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun openSingleLocalFile(context: Context, uriString: String, fileName: String): Result<Unit> = runCatching {
        val uri = Uri.parse(uriString)
        val mime = when {
            fileName.endsWith(".pdf", ignoreCase = true) -> MIME_PDF
            fileName.endsWith(".docx", ignoreCase = true) -> MIME_DOCX
            fileName.endsWith(".xlsx", ignoreCase = true) -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            fileName.endsWith(".csv", ignoreCase = true) -> "text/csv"
            else -> "*/*"
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open $fileName").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
