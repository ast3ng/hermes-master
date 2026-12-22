package moe.okay.hermes_master.core.model

import java.util.Locale
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

enum class AttachmentKind {
    IMAGE,
    FILE,
}

enum class AttachmentUploadStatus {
    READY,
    UPLOADING,
    UPLOADED,
    FAILED,
}

data class ComposerAttachment(
    val id: String,
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val kind: AttachmentKind,
    val sizeBytes: Long,
    val status: AttachmentUploadStatus = AttachmentUploadStatus.READY,
    val errorMessage: String? = null,
)

data class ChatAttachment(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val kind: AttachmentKind,
    val sizeBytes: Long? = null,
    val localUri: String? = null,
    val remotePath: String? = null,
    val refText: String? = null,
) {
    val isHttpUrl: Boolean
        get() = remotePath?.let {
            it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
        } == true
}

class DownloadedFilePayload(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DownloadedFilePayload) return false
        return fileName == other.fileName &&
            mimeType == other.mimeType &&
            bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

class OutgoingAttachmentPayload(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val kind: AttachmentKind,
    val bytes: ByteArray,
    val localUri: String? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is OutgoingAttachmentPayload) return false
        return id == other.id &&
            displayName == other.displayName &&
            mimeType == other.mimeType &&
            kind == other.kind &&
            bytes.contentEquals(other.bytes) &&
            localUri == other.localUri
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + displayName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + kind.hashCode()
        result = 31 * result + bytes.contentHashCode()
        result = 31 * result + (localUri?.hashCode() ?: 0)
        return result
    }
}

fun formatAttachmentSize(bytes: Long): String {
    val safeBytes = bytes.coerceAtLeast(0L)
    return when {
        safeBytes < 1024L -> "$safeBytes B"
        safeBytes < 1024L * 1024L -> "${(safeBytes / 1024L).coerceAtLeast(1L)} KB"
        else -> String.format(Locale.US, "%.1f MB", safeBytes / (1024.0 * 1024.0))
    }
}

fun sniffRasterImageMime(bytes: ByteArray): String? {
    if (bytes.size >= 8 &&
        bytes[0] == 0x89.toByte() &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte() &&
        bytes[4] == 0x0D.toByte() &&
        bytes[5] == 0x0A.toByte() &&
        bytes[6] == 0x1A.toByte() &&
        bytes[7] == 0x0A.toByte()
    ) {
        return "image/png"
    }
    if (bytes.size >= 3 &&
        bytes[0] == 0xFF.toByte() &&
        bytes[1] == 0xD8.toByte() &&
        bytes[2] == 0xFF.toByte()
    ) {
        return "image/jpeg"
    }
    if (bytes.size >= 6) {
        val header = String(bytes, 0, 6, Charsets.US_ASCII)
        if (header == "GIF87a" || header == "GIF89a") {
            return "image/gif"
        }
    }
    if (bytes.size >= 12) {
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val webp = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff == "RIFF" && webp == "WEBP") {
            return "image/webp"
        }
    }
    return null
}

private val IMAGE_ATTACHED_MARKER_REGEX = Regex("""\[Image attached at:\s*([^\]]+)]""", RegexOption.IGNORE_CASE)
private val FILE_REF_TOKEN_REGEX = Regex("""@file:(`[^`]+`|"[^"]+"|'[^']+'|\S+)""")

private val MEDIA_DELIVERY_EXTS = listOf(
    "png", "jpg", "jpeg", "gif", "webp", "bmp", "tiff", "svg",
    "mp4", "mov", "avi", "mkv", "webm", "3gp",
    "mp3", "m2a", "wav", "ogg", "opus", "m4a", "flac",
    "pdf", "docx", "doc", "odt", "rtf", "txt", "md", "epub",
    "xlsx", "xls", "ods", "csv", "tsv", "json", "xml", "yaml", "yml",
    "kmz", "kml", "geojson", "gpx", "pptx", "ppt", "odp", "key",
    "zip", "tar", "gz", "tgz", "bz2", "xz", "7z", "rar",
    "apk", "ipa", "html", "htm",
).sortedByDescending { it.length }

private val RASTER_IMAGE_EXTS = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp")

private val PREVIEWABLE_TEXT_EXTS = setOf(
    "txt", "log", "md", "markdown", "json", "csv", "tsv", "yaml", "yml", "toml",
    "xml", "html", "htm", "css", "js", "jsx", "ts", "tsx", "mjs", "cjs",
    "kt", "kts", "java", "py", "sh", "zsh", "bash", "c", "cpp", "h", "hpp",
    "go", "rs", "rb", "sql", "ini", "conf", "cfg", "gradle", "properties", "svg",
)

private val MEDIA_EXT_ALTERNATION = MEDIA_DELIVERY_EXTS.joinToString("|")
private val MEDIA_PATH_ANCHORED =
    """(?:~/|/|[A-Za-z]:[/\\])\S+?(?:[^\S\n]+\S+?)*?\.(?:$MEDIA_EXT_ALTERNATION)(?=[.,;:!?](?:\s|$)|[\s`"'*_,;:)\]}]|MEDIA:|$)"""
private val MEDIA_PATH_BARE = """[^\s`"]+"""

private val MEDIA_LINE_REGEX = Regex(
    """(?m)^[\t ]*[`"']?MEDIA:\s*(`[^`\n]+`|"[^"\n]+"|'[^'\n]+'|""" +
        MEDIA_PATH_ANCHORED + "|" + MEDIA_PATH_BARE +
        """)[`"']?[\t ]*$""",
)

private val MEDIA_INLINE_REGEX = Regex(
    """[`"']?MEDIA:\s*(`[^`\n]+`|"[^"\n]+"|'[^'\n]+'|""" +
        MEDIA_PATH_ANCHORED + "|" + MEDIA_PATH_BARE +
        """)[`"']?""",
)

private val MARKDOWN_IMAGE_REGEX = Regex("""!\[([^\]\n]*)\]\(([^)\s]+(?:\s+[^)\s]+)*?)(?:\s+"[^"]*")?\)""")
private val VOICE_OR_DOCUMENT_CONTROL_REGEX = Regex("""\[\[(?:audio_as_voice|as_document)\]\]""", RegexOption.IGNORE_CASE)
private val PLAUSIBLE_DOT_EXT_REGEX = Regex("""\.[^.]""")
private val TRAILING_SENTENCE_PUNCT = setOf('.', ',', ';', ':', '!', '?')

fun isPreviewableTextAttachment(mimeType: String, displayName: String): Boolean {
    val lowerMime = mimeType.lowercase(Locale.ROOT)
    val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return lowerMime.startsWith("text/") ||
        lowerMime == "application/json" ||
        lowerMime == "application/xml" ||
        lowerMime == "application/yaml" ||
        lowerMime == "application/x-yaml" ||
        lowerMime == "application/toml" ||
        lowerMime == "application/javascript" ||
        lowerMime == "image/svg+xml" ||
        ext in PREVIEWABLE_TEXT_EXTS
}

fun mergeUniqueChatAttachments(
    existing: List<ChatAttachment>,
    incoming: List<ChatAttachment>,
): List<ChatAttachment> {
    if (incoming.isEmpty()) return existing
    if (existing.isEmpty()) return incoming
    val merged = existing.toMutableList()
    val seen = existing.mapTo(HashSet()) { attachmentDedupeKey(it) }
    for (item in incoming) {
        if (seen.add(attachmentDedupeKey(item))) {
            merged.add(item)
        }
    }
    return merged
}

private fun attachmentDedupeKey(attachment: ChatAttachment): String {
    val normalizedLocation = (attachment.remotePath ?: attachment.localUri ?: attachment.refText ?: attachment.displayName)
        .trim()
    return "${attachment.kind}:$normalizedLocation"
}

fun extractAssistantAttachmentsAndText(
    rawText: String,
    contentArray: JsonArray? = null,
    isStreaming: Boolean = false,
): Pair<String, List<ChatAttachment>> {
    val attachments = mutableListOf<ChatAttachment>()
    val seenKeys = HashSet<String>()

    fun addUnique(attachment: ChatAttachment) {
        if (seenKeys.add(attachmentDedupeKey(attachment))) {
            attachments.add(attachment)
        }
    }

    contentArray?.forEachIndexed { idx, part ->
        val obj = part as? JsonObject ?: return@forEachIndexed
        val partType = (obj["type"] as? JsonPrimitive)?.contentOrNull
        if (partType == "image_url" || partType == "input_image") {
            val imageUrlObj = obj["image_url"] as? JsonObject
            val rawUrl = (imageUrlObj?.get("url") as? JsonPrimitive)?.contentOrNull
                ?: (obj["url"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["path"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["file_path"] as? JsonPrimitive)?.contentOrNull
            if (!rawUrl.isNullOrBlank()) {
                val cleaned = rawUrl.trim()
                val isInlineData = cleaned.startsWith("data:", ignoreCase = true)
                val name = if (isInlineData) {
                    "image-${idx + 1}.png"
                } else {
                    attachmentBaseName(cleaned, fallback = "image-${idx + 1}.png")
                }
                addUnique(
                    ChatAttachment(
                        id = "ast-part-img-${attachments.size}",
                        displayName = name,
                        mimeType = guessMimeFromFileName(name, fallback = "image/png"),
                        kind = AttachmentKind.IMAGE,
                        localUri = cleaned.takeIf { isInlineData },
                        remotePath = cleaned.takeUnless { isInlineData },
                    ),
                )
            }
        }
    }

    if (rawText.isEmpty()) {
        return "" to attachments
    }

    val normalized = rawText.replace("\r\n", "\n")
    val lines = normalized.split('\n')
    val holdTrailingLine = isStreaming && !normalized.endsWith('\n')
    val parseLimit = if (holdTrailingLine) (lines.size - 1).coerceAtLeast(0) else lines.size

    var inFence = false
    var didModifyText = false
    val forceAsDocument = normalized.contains("[[as_document]]", ignoreCase = true)
    val outputLines = ArrayList<String>(lines.size)

    for (index in lines.indices) {
        val originalLine = lines[index]
        val trimmed = originalLine.trim()
        val isFenceBoundary = trimmed.startsWith("```")

        if (isFenceBoundary) {
            inFence = !inFence
            outputLines.add(originalLine)
            continue
        }

        if (inFence || index >= parseLimit) {
            outputLines.add(originalLine)
            continue
        }

        // Strip Hermes control markers such as [[audio_as_voice]] and [[as_document]] outside code fences.
        var workingLine = VOICE_OR_DOCUMENT_CONTROL_REGEX.replace(originalLine, "")
        val hadControlMarker = workingLine != originalLine
        if (hadControlMarker) {
            didModifyText = true
            if (workingLine.isBlank()) {
                continue
            }
        }

        // 1. Standalone MEDIA: line -> extract attachment and drop line completely.
        val standaloneMatch = MEDIA_LINE_REGEX.matchEntire(workingLine)
        if (standaloneMatch != null) {
            val captured = standaloneMatch.groupValues[1]
            val parsed = parseMediaCapture(captured, forceAsDocument = forceAsDocument, idPrefix = "ast-media", index = attachments.size)
            if (parsed != null) {
                addUnique(parsed.first)
                didModifyText = true
                continue
            }
        }

        // 2. Inline MEDIA: tokens within prose -> extract and replace with clean filename (or drop if line becomes empty).
        if (workingLine.contains("MEDIA:")) {
            var replacedInline = false
            workingLine = MEDIA_INLINE_REGEX.replace(workingLine) { match ->
                val captured = match.groupValues[1]
                val parsed = parseMediaCapture(captured, forceAsDocument = forceAsDocument, idPrefix = "ast-media", index = attachments.size)
                if (parsed != null) {
                    addUnique(parsed.first)
                    replacedInline = true
                    didModifyText = true
                    val label = parsed.first.displayName
                    "$label${parsed.second}"
                } else {
                    match.value
                }
            }
            if (replacedInline && workingLine.isBlank()) {
                continue
            }
        }

        // 3. Markdown image ![alt](src) outside code fences -> extract and strip syntax if source is supported.
        if (workingLine.contains("![")) {
            var extractedMarkdownImage = false
            workingLine = MARKDOWN_IMAGE_REGEX.replace(workingLine) { match ->
                val alt = match.groupValues[1].trim()
                val rawSrc = match.groupValues[2].trim().removeSurrounding("<", ">")
                val supported = rawSrc.startsWith("http://", ignoreCase = true) ||
                    rawSrc.startsWith("https://", ignoreCase = true) ||
                    rawSrc.startsWith("data:image/", ignoreCase = true) ||
                    rawSrc.startsWith("file://", ignoreCase = true) ||
                    rawSrc.startsWith("/") ||
                    rawSrc.startsWith("~/")
                if (supported) {
                    val isInlineData = rawSrc.startsWith("data:", ignoreCase = true)
                    val cleanRemote = if (isInlineData) null else unwrapLocalFileUri(rawSrc)
                    val name = when {
                        alt.isNotBlank() && !isInlineData -> alt.takeIf { '.' in it } ?: attachmentBaseName(cleanRemote ?: rawSrc, alt)
                        isInlineData -> alt.ifBlank { "image-${attachments.size + 1}.png" }
                        else -> attachmentBaseName(cleanRemote ?: rawSrc, fallback = "image.png")
                    }
                    addUnique(
                        ChatAttachment(
                            id = "ast-md-img-${attachments.size}",
                            displayName = name,
                            mimeType = guessMimeFromFileName(name, fallback = "image/png"),
                            kind = AttachmentKind.IMAGE,
                            localUri = rawSrc.takeIf { isInlineData },
                            remotePath = cleanRemote,
                        ),
                    )
                    extractedMarkdownImage = true
                    didModifyText = true
                    ""
                } else {
                    match.value
                }
            }
            if (extractedMarkdownImage && workingLine.isBlank()) {
                continue
            }
        }

        outputLines.add(workingLine)
    }

    if (!didModifyText) {
        return rawText to attachments
    }
    val collapsed = collapseExcessBlankLines(outputLines.joinToString("\n"))
    val finalOutput = if (isStreaming) collapsed.trim('\n') else collapsed.trim()
    return finalOutput to attachments
}

private fun parseMediaCapture(
    rawCaptured: String,
    forceAsDocument: Boolean,
    idPrefix: String,
    index: Int,
): Pair<ChatAttachment, String>? {
    val raw = rawCaptured.trim()
    if (raw.isEmpty()) return null
    val isQuoted = raw.length >= 2 &&
        ((raw.first() == '`' && raw.last() == '`') ||
            (raw.first() == '"' && raw.last() == '"') ||
            (raw.first() == '\'' && raw.last() == '\''))

    val unquoted = unquoteMediaCapture(raw)
    val (pathToken, punctuation) = if (isQuoted) {
        unquoted to ""
    } else {
        splitTrailingMediaPunctuation(unquoted)
    }

    if (!isPlausibleMediaPath(pathToken)) return null
    val resolvedPath = unwrapLocalFileUri(pathToken)
    val displayName = attachmentBaseName(resolvedPath, fallback = "attachment")
    val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val kind = if (!forceAsDocument && ext in RASTER_IMAGE_EXTS) {
        AttachmentKind.IMAGE
    } else {
        AttachmentKind.FILE
    }
    val fallbackMime = if (kind == AttachmentKind.IMAGE) "image/png" else "application/octet-stream"
    val attachment = ChatAttachment(
        id = "$idPrefix-$index",
        displayName = displayName,
        mimeType = guessMimeFromFileName(displayName, fallback = fallbackMime),
        kind = kind,
        remotePath = resolvedPath,
    )
    return attachment to punctuation
}

private fun unquoteMediaCapture(value: String): String {
    val trimmed = value.trim()
    if (trimmed.length >= 2) {
        val first = trimmed.first()
        val last = trimmed.last()
        if ((first == '`' && last == '`') || (first == '"' && last == '"') || (first == '\'' && last == '\'')) {
            return trimmed.substring(1, trimmed.length - 1)
        }
    }
    val last = trimmed.lastOrNull()
    return if (last == '`' || last == '"') trimmed.dropLast(1) else trimmed
}

private fun splitTrailingMediaPunctuation(value: String): Pair<String, String> {
    var end = value.length
    while (end > 0 && value[end - 1] in TRAILING_SENTENCE_PUNCT) {
        val candidate = value.substring(0, end - 1)
        if (!isPlausibleMediaPath(candidate)) break
        end -= 1
    }
    return value.substring(0, end) to value.substring(end)
}

private fun isPlausibleMediaPath(value: String): Boolean =
    value.isNotBlank() && (value.contains('/') || value.contains('\\') || PLAUSIBLE_DOT_EXT_REGEX.containsMatchIn(value))

private fun unwrapLocalFileUri(raw: String): String {
    if (!raw.startsWith("file://", ignoreCase = true)) return raw
    val withoutScheme = raw.substring(7)
    return java.net.URLDecoder.decode(withoutScheme.replace("+", "%2B"), Charsets.UTF_8.name())
}

private fun collapseExcessBlankLines(text: String): String =
    text.replace(Regex("\n{3,}"), "\n\n")

fun parseHistoryAttachmentsAndText(
    rawText: String,
    contentArray: JsonArray? = null,
): Pair<String, List<ChatAttachment>> {
    val attachments = mutableListOf<ChatAttachment>()
    val seenKeys = HashSet<String>()

    fun addUniqueAttachment(attachment: ChatAttachment) {
        val dedupeKey = "${attachment.kind}:${attachment.remotePath ?: attachment.localUri ?: attachment.refText ?: attachment.displayName}"
        if (seenKeys.add(dedupeKey)) {
            attachments.add(attachment)
        }
    }

    contentArray?.forEachIndexed { idx, part ->
        val obj = part as? JsonObject ?: return@forEachIndexed
        val partType = (obj["type"] as? JsonPrimitive)?.contentOrNull
        if (partType == "image_url" || partType == "input_image") {
            val imageUrlObj = obj["image_url"] as? JsonObject
            val rawUrl = (imageUrlObj?.get("url") as? JsonPrimitive)?.contentOrNull
                ?: (obj["url"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["path"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["file_path"] as? JsonPrimitive)?.contentOrNull
            if (!rawUrl.isNullOrBlank()) {
                val cleaned = rawUrl.trim()
                val isInlineData = cleaned.startsWith("data:", ignoreCase = true)
                val name = if (isInlineData) {
                    "image-${idx + 1}.png"
                } else {
                    attachmentBaseName(cleaned, fallback = "image-${idx + 1}.png")
                }
                addUniqueAttachment(
                    ChatAttachment(
                        id = "hist-img-${attachments.size}",
                        displayName = name,
                        mimeType = guessMimeFromFileName(name, fallback = "image/png"),
                        kind = AttachmentKind.IMAGE,
                        localUri = cleaned.takeIf { isInlineData },
                        remotePath = cleaned.takeUnless { isInlineData },
                    ),
                )
            }
        }
    }

    var workingText = IMAGE_ATTACHED_MARKER_REGEX.replace(rawText) { match ->
        val path = match.groupValues[1].trim()
        if (path.isNotEmpty()) {
            val name = attachmentBaseName(path, fallback = "image.png")
            addUniqueAttachment(
                ChatAttachment(
                    id = "hist-img-${attachments.size}",
                    displayName = name,
                    mimeType = guessMimeFromFileName(name, fallback = "image/png"),
                    kind = AttachmentKind.IMAGE,
                    remotePath = path,
                ),
            )
        }
        ""
    }

    val cleanedLines = mutableListOf<String>()
    workingText.lines().forEach { line ->
        val matches = FILE_REF_TOKEN_REGEX.findAll(line).toList()
        matches.forEach { match ->
            val fullToken = match.value
            val quoted = match.groupValues[1]
            val cleanRefPath = stripOuterRefQuotes(quoted).trim()
            if (cleanRefPath.isNotEmpty()) {
                val name = attachmentBaseName(cleanRefPath, fallback = "attachment")
                addUniqueAttachment(
                    ChatAttachment(
                        id = "hist-file-${attachments.size}",
                        displayName = name,
                        mimeType = guessMimeFromFileName(name, fallback = "application/octet-stream"),
                        kind = AttachmentKind.FILE,
                        remotePath = cleanRefPath,
                        refText = fullToken,
                    ),
                )
            }
        }
        val lineWithoutPureFileRefs = FILE_REF_TOKEN_REGEX.replace(line, "").trim()
        if (matches.isEmpty() || lineWithoutPureFileRefs.isNotEmpty()) {
            cleanedLines.add(if (matches.isEmpty()) line else lineWithoutPureFileRefs)
        }
    }

    val finalText = cleanedLines.joinToString("\n").trim()
    return finalText to attachments
}

private fun stripOuterRefQuotes(value: String): String {
    if (value.length >= 2) {
        val first = value.first()
        val last = value.last()
        if ((first == '`' && last == '`') ||
            (first == '"' && last == '"') ||
            (first == '\'' && last == '\'')
        ) {
            return value.substring(1, value.length - 1)
        }
    }
    return value
}

fun attachmentBaseName(path: String, fallback: String): String {
    val clean = path.substringBefore('?').substringBefore('#').trimEnd('/', '\\')
    val lastSlash = clean.lastIndexOfAny(charArrayOf('/', '\\'))
    val base = if (lastSlash >= 0) clean.substring(lastSlash + 1) else clean
    return base.ifBlank { fallback }
}

fun guessMimeFromFileName(fileName: String, fallback: String): String {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return when (ext) {
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "bmp" -> "image/bmp"
        "svg" -> "image/svg+xml"
        "pdf" -> "application/pdf"
        "txt", "log", "md", "markdown" -> "text/plain"
        "json" -> "application/json"
        "csv" -> "text/csv"
        "tsv" -> "text/tab-separated-values"
        "yaml", "yml" -> "application/yaml"
        "toml" -> "application/toml"
        "xml" -> "application/xml"
        "html", "htm" -> "text/html"
        "css" -> "text/css"
        "js", "mjs", "cjs" -> "text/javascript"
        "ts", "tsx", "jsx", "kt", "kts", "java", "py", "sh", "zsh", "bash", "c", "cpp", "h", "hpp", "go", "rs", "rb", "sql" -> "text/plain"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        "zip" -> "application/zip"
        "tar", "gz", "tgz", "7z", "rar" -> "application/octet-stream"
        "mp3", "wav", "ogg", "m4a", "flac", "opus" -> "audio/$ext"
        "mp4", "webm", "mov", "mkv", "avi" -> "video/$ext"
        else -> fallback
    }
}
