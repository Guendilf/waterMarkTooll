package org.benchmark.text
import org.benchmark.image.extractPdfImagesBenchmark
import org.image.extractImgFromPDF
import java.io.File


//fun loadWikiStream(name: String = "wikipedia_de_articles.txt"): Sequence<String> = sequence {
//    File(name).bufferedReader().use { reader ->
//        val builder = StringBuilder()
//
//        reader.forEachLine { line ->
//            if (line.startsWith("### ")) {
//                if (builder.isNotEmpty()) {
//                    yield(builder.toString().trim())  // Artikel liefern
//                    builder.setLength(0)
//                }
//            }
//            builder.append(line).append("\n")
//        }
//
//        // letzten Artikel nicht vergessen
//        if (builder.isNotEmpty()) {
//            yield(builder.toString().trim())
//        }
//    }
//}
//
//fun main() {
//    val wikiFiles = loadWikiStream()
//    for (file in wikiFiles) {
//        //val watermarked = watermarkWhitespace(file, "geheim") //returns a watermarked string
//        //val diff = SSIM(file, watermarked)
//        //println(diff)
//        print(3)
//    }
//}