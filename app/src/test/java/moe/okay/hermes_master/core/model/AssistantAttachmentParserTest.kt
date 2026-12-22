package moe.okay.hermes_master.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantAttachmentParserTest {

    @Test
    fun extractAssistantAttachments_parsesStandaloneInlineQuotedSpacedAndVoiceMarkers() {
        val raw = """
            [[audio_as_voice]]
            MEDIA:/tmp/voice.ogg
            Here is the chart:
            MEDIA:'/workspace/My Folder/stop!.png'
            Check MEDIA:/tmp/final report.pdf. Next steps follow.
            See also MEDIA:"/home/user/notes 2026.md"
        """.trimIndent()

        val (cleaned, attachments) = extractAssistantAttachmentsAndText(rawText = raw, isStreaming = false)

        assertEquals(4, attachments.size)
        assertEquals(AttachmentKind.FILE, attachments[0].kind)
        assertEquals("/tmp/voice.ogg", attachments[0].remotePath)
        assertEquals(AttachmentKind.IMAGE, attachments[1].kind)
        assertEquals("/workspace/My Folder/stop!.png", attachments[1].remotePath)
        assertEquals("stop!.png", attachments[1].displayName)
        assertEquals(AttachmentKind.FILE, attachments[2].kind)
        assertEquals("/tmp/final report.pdf", attachments[2].remotePath)
        assertEquals("final report.pdf", attachments[2].displayName)
        assertEquals(AttachmentKind.FILE, attachments[3].kind)
        assertEquals("/home/user/notes 2026.md", attachments[3].remotePath)

        assertTrue(cleaned.contains("Here is the chart:"))
        assertTrue(cleaned.contains("Check final report.pdf. Next steps follow."))
        assertTrue(!cleaned.contains("[[audio_as_voice]]"))
        assertTrue(!cleaned.contains("MEDIA:"))
    }

    @Test
    fun extractAssistantAttachments_asDocumentForcesImagesIntoFileKind() {
        val raw = """
            [[as_document]]
            MEDIA:/tmp/raw-diagram.png
        """.trimIndent()

        val (cleaned, attachments) = extractAssistantAttachmentsAndText(rawText = raw, isStreaming = false)

        assertEquals("", cleaned)
        assertEquals(1, attachments.size)
        assertEquals(AttachmentKind.FILE, attachments[0].kind)
        assertEquals("raw-diagram.png", attachments[0].displayName)
    }

    @Test
    fun extractAssistantAttachments_ignoresFencedCodeBlocksAndIncompleteStreamingLine() {
        val withFence = """
            Example directive:
            ```markdown
            MEDIA:/tmp/example-only.png
            ![ignore](https://example.com/ignored.png)
            ```
            Done.
        """.trimIndent()

        val (cleanedFence, fenceAttachments) = extractAssistantAttachmentsAndText(withFence, isStreaming = false)
        assertTrue(fenceAttachments.isEmpty())
        assertTrue(cleanedFence.contains("MEDIA:/tmp/example-only.png"))

        val partialStream = "Generating chart...\nMEDIA:/tmp/in_progress"
        val (streamText, streamAttachments) = extractAssistantAttachmentsAndText(partialStream, isStreaming = true)
        assertTrue(streamAttachments.isEmpty())
        assertEquals(partialStream, streamText)

        val finishedStream = "$partialStream.png\n"
        val (finalText, finalAttachments) = extractAssistantAttachmentsAndText(finishedStream, isStreaming = true)
        assertEquals("Generating chart...", finalText)
        assertEquals(1, finalAttachments.size)
        assertEquals("/tmp/in_progress.png", finalAttachments[0].remotePath)
    }

    @Test
    fun extractAssistantAttachments_extractsMarkdownImagesAndDeduplicates() {
        val raw = """
            ![Architecture Diagram](https://cdn.example.com/arch.png)
            MEDIA:https://cdn.example.com/arch.png
            ![Local Shot](/workspace/shot.jpg)
            Prose done.
        """.trimIndent()

        val (cleaned, attachments) = extractAssistantAttachmentsAndText(rawText = raw, isStreaming = false)

        assertEquals("Prose done.", cleaned)
        assertEquals(2, attachments.size)
        assertEquals("https://cdn.example.com/arch.png", attachments[0].remotePath)
        assertEquals(AttachmentKind.IMAGE, attachments[0].kind)
        assertEquals("/workspace/shot.jpg", attachments[1].remotePath)
        assertEquals("shot.jpg", attachments[1].displayName)
    }
}
