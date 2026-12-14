package com.lmorda.ondeviceai.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream

class DocxBuilderTest {

    private val docxBuilder = DocxBuilder()

    @Test
    fun `write packages document, relationships and one image per entry`() {
        val photo = File.createTempFile("photo", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val entries = listOf(
            DocxEntry("First", photo, photoWidth = 1280, photoHeight = 960, text = "A red <truck> & trailer"),
            DocxEntry(
                "Second",
                photo,
                photoWidth = 960,
                photoHeight = 1280,
                text = "Could not be described",
                error = "[ErrorCode 11] Policy check",
                result = "Result: Failed",
                resultColorHex = "C62828",
            ),
        )

        val docx = ByteArrayOutputStream()
            .also { docxBuilder.write(title = "Log", entries = entries, output = it) }
            .toByteArray()

        val parts = unzip(docx)
        assertEquals(
            setOf(
                "[Content_Types].xml",
                "_rels/.rels",
                "word/_rels/document.xml.rels",
                "word/document.xml",
                "word/media/image1.jpeg",
                "word/media/image2.jpeg",
            ),
            parts.keys,
        )
        val document = parts.getValue("word/document.xml").decodeToString()
        assertTrue(document.contains("A red &lt;truck&gt; &amp; trailer"))
        assertTrue(document.contains("""r:embed="rIdImg2""""))
        assertTrue(document.contains("""<w:color w:val="C62828"/>"""))
        assertTrue(document.contains("Result: Failed"))
        assertTrue(document.contains("Error: [ErrorCode 11] Policy check"))
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> = buildMap {
        ZipInputStream(bytes.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { put(it.name, zip.readBytes()) }
        }
    }
}
