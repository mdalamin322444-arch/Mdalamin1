package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.AttachmentKind
import com.example.data.model.PendingAttachment
import com.example.data.model.ProjectFileEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ImportedZipProject(
    val name: String,
    val files: List<Pair<String, String>>,
    val skippedBinaryCount: Int
)

class ProjectFileManager(private val context: Context) {

    private val maxInlineBytes = 15L * 1024L * 1024L // 15MB safety ceiling (under 20MB Gemini limit)
    private val maxZipFiles = 80
    private val maxTextCharsPerFile = 40_000

    suspend fun readAttachment(uri: Uri): PendingAttachment = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(uri) ?: "attachment"
        val mimeType = context.contentResolver.getType(uri) ?: guessMimeType(displayName)
        val ext = displayName.substringAfterLast('.', "").lowercase()

        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxInlineBytes) {
                    throw IllegalArgumentException("File exceeds 15 MB limit.")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: throw IllegalArgumentException("Could not read selected file.")

        val kind = when {
            mimeType.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp") -> AttachmentKind.IMAGE
            mimeType == "application/pdf" || ext == "pdf" -> AttachmentKind.PDF
            mimeType.contains("zip") || ext == "zip" -> AttachmentKind.ZIP
            ext == "csv" || mimeType == "text/csv" -> AttachmentKind.CSV
            ext in CODE_EXTENSIONS -> AttachmentKind.CODE
            else -> AttachmentKind.TEXT
        }

        val bitmap = if (kind == AttachmentKind.IMAGE) {
            decodeScaledBitmap(bytes, 1280)
        } else null

        val zipEntries = if (kind == AttachmentKind.ZIP) {
            listZipEntriesSafely(bytes)
        } else emptyList()

        val textContent = when (kind) {
            AttachmentKind.TEXT, AttachmentKind.CSV, AttachmentKind.CODE -> {
                String(bytes, Charsets.UTF_8).take(maxTextCharsPerFile)
            }
            AttachmentKind.ZIP -> {
                zipEntries.take(120).joinToString("\n")
            }
            else -> null
        }

        PendingAttachment(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            mimeType = mimeType,
            sizeBytes = bytes.size.toLong(),
            kind = kind,
            textContent = textContent,
            bitmap = bitmap,
            rawBytes = if (kind == AttachmentKind.PDF || kind == AttachmentKind.ZIP) bytes else null,
            zipEntries = zipEntries
        )
    }

    suspend fun importZipIntoFiles(zipBytes: ByteArray, defaultName: String): ImportedZipProject =
        withContext(Dispatchers.IO) {
            val extracted = mutableListOf<Pair<String, String>>()
            var skippedBinary = 0
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null && extracted.size < maxZipFiles) {
                    val safeName = sanitizeZipEntryPath(entry.name)
                    if (!entry.isDirectory && safeName != null) {
                        val ext = safeName.substringAfterLast('.', "").lowercase()
                        if (ext in TEXT_OR_CODE_EXTENSIONS || safeName.endsWith("Dockerfile", true) || safeName.endsWith("Makefile", true)) {
                            val raw = readLimitedEntry(zis, 120_000)
                            if (raw != null && !looksBinary(raw)) {
                                extracted.add(safeName to String(raw, Charsets.UTF_8).take(maxTextCharsPerFile))
                            } else {
                                skippedBinary++
                            }
                        } else {
                            skippedBinary++
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            ImportedZipProject(
                name = defaultName.removeSuffix(".zip").ifBlank { "Imported Project" },
                files = extracted,
                skippedBinaryCount = skippedBinary
            )
        }

    suspend fun exportProjectZip(uri: Uri, files: List<ProjectFileEntry>) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { os ->
            ZipOutputStream(os).use { zos ->
                files.forEach { file ->
                    val safePath = sanitizeZipEntryPath(file.relativePath) ?: return@forEach
                    val entry = ZipEntry(safePath)
                    zos.putNextEntry(entry)
                    zos.write(file.content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }
        } ?: throw IllegalStateException("Could not open destination file for ZIP export.")
    }

    suspend fun writeTextToUri(uri: Uri, content: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { os ->
            os.write(content.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Could not open destination file for writing.")
    }

    suspend fun readTextFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("Could not read backup file.")
    }

    suspend fun saveBitmapToUri(uri: Uri, bitmap: Bitmap) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { os ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, os)
        } ?: throw IllegalStateException("Could not save image.")
    }

    suspend fun saveGeneratedImageInternally(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "generated_images").apply { mkdirs() }
        val file = File(dir, "img_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { os ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, os)
        }
        file.absolutePath
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    private fun listZipEntriesSafely(bytes: ByteArray): List<String> {
        val entries = mutableListOf<String>()
        runCatching {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null && entries.size < 200) {
                    val safe = sanitizeZipEntryPath(entry.name)
                    if (!entry.isDirectory && safe != null) {
                        entries.add(safe)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return entries
    }

    private fun sanitizeZipEntryPath(rawPath: String): String? {
        val normalized = rawPath.replace('\\', '/').trimStart('/')
        if (normalized.isBlank()) return null
        val segments = normalized.split('/').filter { it.isNotBlank() && it != "." }
        if (segments.any { it == ".." }) return null // Prevent Zip Slip traversal
        return segments.joinToString("/")
    }

    private fun readLimitedEntry(zis: ZipInputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var total = 0
        while (true) {
            val read = zis.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun looksBinary(bytes: ByteArray): Boolean {
        val sample = bytes.take(512)
        return sample.any { it == 0.toByte() }
    }

    private fun decodeScaledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun guessMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "pdf" -> "application/pdf"
        "zip" -> "application/zip"
        "csv" -> "text/csv"
        "json" -> "application/json"
        "xml" -> "application/xml"
        else -> "text/plain"
    }

    companion object {
        private val CODE_EXTENSIONS = setOf(
            "kt", "kts", "java", "py", "js", "ts", "tsx", "jsx", "dart", "c", "cpp", "h",
            "html", "css", "scss", "xml", "json", "yaml", "yml", "sql", "sh", "gradle", "toml", "pro"
        )
        private val TEXT_OR_CODE_EXTENSIONS = CODE_EXTENSIONS + setOf("txt", "md", "csv", "properties", "env", "gitignore")
    }
}

fun detectLanguageFromPath(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
    "kt", "kts" -> "kotlin"
    "java" -> "java"
    "py" -> "python"
    "js", "jsx" -> "javascript"
    "ts", "tsx" -> "typescript"
    "dart" -> "dart"
    "xml", "html" -> "xml"
    "css" -> "css"
    "json" -> "json"
    "csv" -> "csv"
    "sql" -> "sql"
    "md" -> "markdown"
    "c", "cpp", "h" -> "cpp"
    else -> "text"
}

/**
 * Simple line-level diff summary for showing before/after changes in the Project Workspace.
 */
data class DiffLine(val prefix: Char, val text: String)

fun computeSimpleDiff(oldText: String, newText: String): List<DiffLine> {
    val oldLines = oldText.lines()
    val newLines = newText.lines()
    val result = mutableListOf<DiffLine>()
    val max = maxOf(oldLines.size, newLines.size)
    var i = 0
    while (i < max && result.size < 250) {
        val o = oldLines.getOrNull(i)
        val n = newLines.getOrNull(i)
        when {
            o == n && o != null -> result.add(DiffLine(' ', o))
            else -> {
                if (o != null) result.add(DiffLine('-', o))
                if (n != null) result.add(DiffLine('+', n))
            }
        }
        i++
    }
    return result
}
