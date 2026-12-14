package com.lmorda.ondeviceai.data

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import kotlin.math.min

private const val COLOR_ERROR = "C62828"
private const val EMU_PER_INCH = 914_400.0
private const val MAX_IMAGE_WIDTH_EMU = 6.0 * EMU_PER_INCH
private const val MAX_IMAGE_HEIGHT_EMU = 4.5 * EMU_PER_INCH

private const val NS_W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
private const val NS_R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
private const val NS_WP = "http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
private const val NS_A = "http://schemas.openxmlformats.org/drawingml/2006/main"
private const val NS_PIC = "http://schemas.openxmlformats.org/drawingml/2006/picture"
private const val NS_PACKAGE_RELS = "http://schemas.openxmlformats.org/package/2006/relationships"
private const val REL_IMAGE = "$NS_R/image"
private const val REL_DOCUMENT = "$NS_R/officeDocument"
private const val MIME_DOCUMENT = "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"

private const val CONTENT_TYPES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
    """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
    """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
    """<Default Extension="xml" ContentType="application/xml"/>""" +
    """<Default Extension="jpeg" ContentType="image/jpeg"/>""" +
    """<Override PartName="/word/document.xml" ContentType="$MIME_DOCUMENT"/>""" +
    "</Types>"

private const val ROOT_RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
    """<Relationships xmlns="$NS_PACKAGE_RELS">""" +
    """<Relationship Id="rId1" Type="$REL_DOCUMENT" Target="word/document.xml"/>""" +
    "</Relationships>"

class DocxBuilder @Inject constructor() {

    fun write(title: String, entries: List<DocxEntry>, output: OutputStream) {
        ZipOutputStream(output).use { zip ->
            zip.put("[Content_Types].xml", CONTENT_TYPES)
            zip.put("_rels/.rels", ROOT_RELS)
            zip.put("word/_rels/document.xml.rels", documentRels(entries.size))
            zip.put("word/document.xml", document(title, entries))
            entries.forEachIndexed { index, entry ->
                zip.putNextEntry(ZipEntry("word/media/image${index + 1}.jpeg"))
                entry.photo.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    private fun ZipOutputStream.put(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun documentRels(imageCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="$NS_PACKAGE_RELS">""")
        for (n in 1..imageCount) {
            append("""<Relationship Id="rIdImg$n" Type="$REL_IMAGE" Target="media/image$n.jpeg"/>""")
        }
        append("</Relationships>")
    }

    private fun document(title: String, entries: List<DocxEntry>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<w:document xmlns:w="$NS_W" xmlns:r="$NS_R" xmlns:wp="$NS_WP" xmlns:a="$NS_A" xmlns:pic="$NS_PIC">""")
        append("<w:body>")
        append(paragraph(title, sizeHalfPoints = 40, bold = true))
        entries.forEachIndexed { index, entry ->
            append(paragraph(entry.heading, sizeHalfPoints = 24, bold = true))
            append(image(index + 1, entry))
            append(paragraph(entry.text, sizeHalfPoints = 24, bold = false))
            entry.error?.let {
                append(paragraph("Error: $it", sizeHalfPoints = 20, bold = false, colorHex = COLOR_ERROR))
            }
            entry.result?.let {
                append(paragraph(it, sizeHalfPoints = 24, bold = true, colorHex = entry.resultColorHex))
            }
            append(paragraph("", sizeHalfPoints = 24, bold = false))
        }
        append("</w:body></w:document>")
    }

    private fun paragraph(text: String, sizeHalfPoints: Int, bold: Boolean, colorHex: String? = null): String {
        val boldTag = if (bold) "<w:b/>" else ""
        val colorTag = colorHex?.let { """<w:color w:val="$it"/>""" }.orEmpty()
        return """<w:p><w:r><w:rPr>$boldTag$colorTag<w:sz w:val="$sizeHalfPoints"/></w:rPr>""" +
            """<w:t xml:space="preserve">${text.escapeXml()}</w:t></w:r></w:p>"""
    }

    private fun image(n: Int, entry: DocxEntry): String {
        val width = entry.photoWidth.coerceAtLeast(1).toDouble()
        val height = entry.photoHeight.coerceAtLeast(1).toDouble()
        val scale = min(MAX_IMAGE_WIDTH_EMU / width, MAX_IMAGE_HEIGHT_EMU / height)
        val cx = (width * scale).toLong()
        val cy = (height * scale).toLong()
        return "<w:p><w:r><w:drawing>" +
            """<wp:inline distT="0" distB="0" distL="0" distR="0"><wp:extent cx="$cx" cy="$cy"/>""" +
            """<wp:docPr id="$n" name="Photo $n"/>""" +
            """<a:graphic><a:graphicData uri="$NS_PIC">""" +
            """<pic:pic><pic:nvPicPr><pic:cNvPr id="$n" name="image$n.jpeg"/><pic:cNvPicPr/></pic:nvPicPr>""" +
            """<pic:blipFill><a:blip r:embed="rIdImg$n"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""" +
            """<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm>""" +
            """<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>""" +
            "</a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"
    }

    private fun String.escapeXml(): String = this
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
