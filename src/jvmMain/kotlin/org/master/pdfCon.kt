package org.master

import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import useTRENDString
import java.io.File

fun main(){
    val coverFilePath = "src/jvmMain/resources/CoverTextFullFormated.pdf"
    val watermark = "Geheimnis"

    val coverTxt = extractAllTextFromPDF(coverFilePath)
    val result = useTRENDString(coverTxt, watermark)

    val watermarkedText = result.value.toString()

    val outputPath = coverFilePath.substringBeforeLast("/") + "/watermarkedPDF.pdf"
    val watermarkedPDFPath = String2PDF(outputPath, watermarkedText)
    println("Watermarked PDF saved at: $watermarkedPDFPath")



    val pdfExtractedText = extractAllTextFromPDF(watermarkedPDFPath)

    val (trendResult, decod) = useTRENDString(pdfExtractedText)
    val decodedStringMessage = decod //trendResult.value?.first()?.watermarkContent?.let { bitToString(it.joinToString(""){ it.toUByte().toString(2).padStart(8, '0')  }) }
    println(decodedStringMessage)
    if (decodedStringMessage.equals(watermark)) {
        println("Correct decoded")
    }
}

fun String2PDF(filePath: String, content: String): String {
    val document = Loader.loadPDF(File(filePath))

    // Optional: alte Seiten entfernen, wenn du von Grund auf neu schreibst
    while (document.numberOfPages > 0) {
        document.removePage(0)
    }

    // Neue Seite hinzufügen
    val page = PDPage(PDRectangle.A4)
    document.addPage(page)

    // Text auf Seite schreiben
    PDPageContentStream(document, page).use { contentStream ->
        contentStream.beginText()
        contentStream.setFont(PDType1Font(Standard14Fonts.FontName.HELVETICA), 12f)
        contentStream.newLineAtOffset(50f, 750f)

        // Zeilenweise schreiben
        for (line in content.split("\n")) {
            contentStream.showText(line)
            contentStream.newLineAtOffset(0f, -15f)
        }

        contentStream.endText()
    }



    // Speichern unter neuem Namen
    document.save(filePath)
    document.close()
    return filePath
}