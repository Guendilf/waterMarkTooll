//import com.groupdocs.watermark.Watermarker
//import com.groupdocs.watermark.options.WatermarkOptions
//import com.groupdocs.watermark.watermarks.*
import java.io.File

//https://reference.groupdocs.com/watermark/net/groupdocs.watermark/watermark/#watermark-class
//https://github.com/groupdocs-watermark/GroupDocs.Watermark-for-Java/tree/master
fun main() {
    val inputFilePath = "src/main/resources/CoverText.pdf"
    val outputFilePath = "src/main/resources/output_with_watermark.pdf"


    if (!File(inputFilePath).exists()) {
        println("Die Eingabedatei existiert nicht: $inputFilePath")
        return
    }


//    val watermarker = Watermarker(inputFilePath)
//
//    val font = Font("Arial", 19f, FontStyle.Bold)
//    val watermark = TextWatermark("Inhalt", font)
//
//    watermark.foregroundColor = Color.getRed()
//    watermark.backgroundColor = Color.getBlue()
//    watermark.textAlignment = TextAlignment.Center // geht nicht
//    watermark.opacity = 0.2
//
//
//    watermarker.add(watermark)
//
//    watermarker.save(outputFilePath)

    println("Wasserzeichen erfolgreich hinzugefügt! Ausgabedatei: $outputFilePath")
}