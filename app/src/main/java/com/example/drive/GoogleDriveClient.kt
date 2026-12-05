package com.example.drive

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

private const val DRIVE_FILES_API = "https://www.googleapis.com/drive/v3/files"
private const val DRIVE_UPLOAD_API = "https://www.googleapis.com/upload/drive/v3/files"
private const val MIME_FOLDER = "application/vnd.google-apps.folder"
const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
const val MIME_PDF = "application/pdf"
const val DEFAULT_DRIVE_ROOT_FOLDER = "eCourts AI"

class DriveUnauthorizedException(message: String) : IOException(message)

data class DriveFileRef(
    val id: String,
    val name: String,
    val mimeType: String,
    val webViewLink: String
)

data class DriveFolderResult(
    val rootFolder: DriveFileRef,
    val caseFolder: DriveFileRef,
    val wasRenamed: Boolean = false,
    val previousName: String? = null
)

class GoogleDriveClient {

    fun sanitizeDriveName(raw: String, fallback: String = "Case Folder"): String {
        val cleaned = raw
            .replace(Regex("[/\\\\:*?\"<>|\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
            .take(120)
        return cleaned.ifBlank { fallback }
    }

    suspend fun ensureCaseFolder(
        accessToken: String,
        caseTitleFolderName: String,
        rootFolderName: String = DEFAULT_DRIVE_ROOT_FOLDER,
        renameExistingFolderName: String? = null,
        alternateExistingNames: List<String> = emptyList()
    ): DriveFolderResult = withContext(Dispatchers.IO) {
        val cleanRoot = sanitizeDriveName(rootFolderName, DEFAULT_DRIVE_ROOT_FOLDER)
        val cleanTarget = sanitizeDriveName(caseTitleFolderName, "Untitled Case")
        val rootFolder = findOrCreateFolder(accessToken, cleanRoot, parentId = null)

        // 1. If a specific old folder name was requested to be renamed to the Case Title, rename it!
        val candidateRenameNames = buildList {
            if (!renameExistingFolderName.isNullOrBlank()) {
                add(sanitizeDriveName(renameExistingFolderName, ""))
            }
            alternateExistingNames.forEach { alt ->
                val cleanAlt = sanitizeDriveName(alt, "")
                if (cleanAlt.isNotBlank() && !cleanAlt.equals(cleanTarget, ignoreCase = true)) {
                    add(cleanAlt)
                }
            }
        }.filter { it.isNotBlank() }.distinct()

        // First check if target folder already exists
        val existingTarget = findFolderByName(accessToken, cleanTarget, parentId = rootFolder.id, exactMatch = true)

        if (existingTarget != null && renameExistingFolderName.isNullOrBlank()) {
            return@withContext DriveFolderResult(
                rootFolder = rootFolder,
                caseFolder = existingTarget,
                wasRenamed = false
            )
        }

        // Look for an existing folder to rename (e.g. previously saved under Case Number or user-specified name)
        for (oldName in candidateRenameNames) {
            if (oldName.equals(cleanTarget, ignoreCase = true)) continue
            val existingOld = findFolderByName(accessToken, oldName, parentId = rootFolder.id, exactMatch = false)
            if (existingOld != null) {
                val renamed = renameFileOrFolder(accessToken, existingOld.id, cleanTarget)
                return@withContext DriveFolderResult(
                    rootFolder = rootFolder,
                    caseFolder = renamed,
                    wasRenamed = true,
                    previousName = existingOld.name
                )
            }
        }

        if (existingTarget != null) {
            return@withContext DriveFolderResult(
                rootFolder = rootFolder,
                caseFolder = existingTarget,
                wasRenamed = false
            )
        }

        val created = createFolder(accessToken, cleanTarget, parentId = rootFolder.id)
        DriveFolderResult(
            rootFolder = rootFolder,
            caseFolder = created,
            wasRenamed = false
        )
    }

    suspend fun findOrCreateFolder(
        accessToken: String,
        name: String,
        parentId: String? = null
    ): DriveFileRef = withContext(Dispatchers.IO) {
        val cleanName = sanitizeDriveName(name, DEFAULT_DRIVE_ROOT_FOLDER)
        findFolderByName(accessToken, cleanName, parentId = parentId, exactMatch = true)
            ?: createFolder(accessToken, cleanName, parentId = parentId)
    }

    suspend fun findFolderByName(
        accessToken: String,
        name: String,
        parentId: String? = null,
        exactMatch: Boolean = true
    ): DriveFileRef? = withContext(Dispatchers.IO) {
        val escaped = escapeDriveQuery(name)
        val nameClause = if (exactMatch) "name = '$escaped'" else "name contains '$escaped'"
        val parentClause = if (!parentId.isNullOrBlank()) " and '$parentId' in parents" else ""
        val q = "mimeType = '$MIME_FOLDER' and trashed = false and $nameClause$parentClause"
        val url = "$DRIVE_FILES_API?q=${urlEncode(q)}&fields=files(id,name,mimeType,webViewLink)&pageSize=10&orderBy=modifiedTime%20desc"
        val json = executeJsonRequest(
            urlString = url,
            method = "GET",
            accessToken = accessToken
        )
        val files = json.optJSONArray("files") ?: JSONArray()
        if (files.length() == 0) return@withContext null
        // Prefer exact case-insensitive match when non-exact search returns multiple
        var chosen: JSONObject? = null
        for (i in 0 until files.length()) {
            val item = files.optJSONObject(i) ?: continue
            if (item.optString("name").equals(name, ignoreCase = true)) {
                chosen = item
                break
            }
        }
        parseFileRef(chosen ?: files.getJSONObject(0))
    }

    suspend fun createFolder(
        accessToken: String,
        name: String,
        parentId: String? = null
    ): DriveFileRef = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("name", sanitizeDriveName(name, "Folder"))
            put("mimeType", MIME_FOLDER)
            if (!parentId.isNullOrBlank()) {
                put("parents", JSONArray().put(parentId))
            }
        }
        val json = executeJsonRequest(
            urlString = "$DRIVE_FILES_API?fields=id,name,mimeType,webViewLink",
            method = "POST",
            accessToken = accessToken,
            jsonBody = body.toString()
        )
        parseFileRef(json)
    }

    suspend fun renameFileOrFolder(
        accessToken: String,
        fileId: String,
        newName: String
    ): DriveFileRef = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("name", sanitizeDriveName(newName, "Renamed Folder"))
        }
        val json = executeJsonRequest(
            urlString = "$DRIVE_FILES_API/${urlEncode(fileId)}?fields=id,name,mimeType,webViewLink",
            method = "PATCH",
            accessToken = accessToken,
            jsonBody = body.toString()
        )
        parseFileRef(json)
    }

    suspend fun uploadMultipartFile(
        accessToken: String,
        parentFolderId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): DriveFileRef = withContext(Dispatchers.IO) {
        val cleanFileName = sanitizeDriveName(fileName, "document.bin")
        val metadata = JSONObject().apply {
            put("name", cleanFileName)
            put("mimeType", mimeType)
            if (parentFolderId.isNotBlank()) {
                put("parents", JSONArray().put(parentFolderId))
            }
        }.toString()

        val boundary = "ecourts_ai_${UUID.randomUUID().toString().replace("-", "")}"
        val payload = ByteArrayOutputStream().apply {
            write("--$boundary\r\n".toByteArray(StandardCharsets.UTF_8))
            write("Content-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray(StandardCharsets.UTF_8))
            write(metadata.toByteArray(StandardCharsets.UTF_8))
            write("\r\n--$boundary\r\n".toByteArray(StandardCharsets.UTF_8))
            write("Content-Type: $mimeType\r\n\r\n".toByteArray(StandardCharsets.UTF_8))
            write(bytes)
            write("\r\n--$boundary--\r\n".toByteArray(StandardCharsets.UTF_8))
        }.toByteArray()

        val conn = (URL("$DRIVE_UPLOAD_API?uploadType=multipart&fields=id,name,mimeType,webViewLink").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 25_000
            readTimeout = 45_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            setFixedLengthStreamingMode(payload.size)
        }
        try {
            conn.outputStream.use { it.write(payload) }
            val code = conn.responseCode
            val responseBody = readResponseStream(conn, code)
            handleStatusErrors(code, responseBody)
            parseFileRef(JSONObject(responseBody))
        } finally {
            conn.disconnect()
        }
    }

    private fun executeJsonRequest(
        urlString: String,
        method: String,
        accessToken: String,
        jsonBody: String? = null
    ): JSONObject {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
            if (method == "PATCH") {
                // HttpURLConnection supports PATCH via POST + X-HTTP-Method-Override reliably across all Android levels
                requestMethod = "POST"
                setRequestProperty("X-HTTP-Method-Override", "PATCH")
            } else {
                requestMethod = method
            }
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        try {
            if (jsonBody != null) {
                conn.outputStream.use { it.write(jsonBody.toByteArray(StandardCharsets.UTF_8)) }
            }
            val code = conn.responseCode
            val body = readResponseStream(conn, code)
            handleStatusErrors(code, body)
            return if (body.isBlank()) JSONObject() else JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun readResponseStream(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    private fun handleStatusErrors(code: Int, body: String) {
        if (code in 200..299) return
        val apiMessage = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        val detail = apiMessage.ifBlank { body.take(220).ifBlank { "HTTP $code" } }
        if (code == 401) {
            throw DriveUnauthorizedException("Google Drive access token expired ($detail).")
        }
        if (code == 403 && detail.contains("Drive API has not been used", ignoreCase = true)) {
            throw IOException("Google Drive API is not enabled on the Cloud project yet ($detail).")
        }
        throw IOException("Google Drive request failed (HTTP $code): $detail")
    }

    private fun parseFileRef(obj: JSONObject): DriveFileRef {
        val id = obj.optString("id")
        val mime = obj.optString("mimeType")
        val fallbackLink = if (mime == MIME_FOLDER) {
            "https://drive.google.com/drive/folders/$id"
        } else {
            "https://drive.google.com/file/d/$id/view"
        }
        return DriveFileRef(
            id = id,
            name = obj.optString("name"),
            mimeType = mime,
            webViewLink = obj.optString("webViewLink").ifBlank { fallbackLink }
        )
    }

    private fun escapeDriveQuery(value: String): String =
        value.replace("\\", "\\\\").replace("'", "\\'")

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())
}
