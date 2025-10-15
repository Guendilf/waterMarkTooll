package org.benchmark.image

import decodeOpenStego
import me.tongfei.progressbar.ProgressBar
import org.image.*
import sun.font.GlyphRenderData.Bitmap
import java.awt.image.BufferedImage
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import javax.imageio.ImageWriter
import javax.imageio.stream.FileImageOutputStream
import javax.imageio.stream.ImageOutputStream
import kotlin.math.round


fun main(){

    val watermarkFolder = "src/jvmMain/resources/benchmarking/image/Watermarked"

    val rocketWatermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/rocket32x32.png"
    val tuWatermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/TUDO32x32.png"
    val rocketWatermark = loadBinaryImage(File(rocketWatermarkPath))
    val tuWatermark = loadBinaryImage(File(tuWatermarkPath))
    val flatRocketWatermark = rocketWatermark.flatMap { it.toList() }.toIntArray()
    val flatTuWatermark = tuWatermark.flatMap { it.toList() }.toIntArray()

    val qualities = listOf(1.0, 0.9, 0.8, 0.7, 0.6, 0.5, 0.4, 0.3, 0.2, 0.1)
    val methods = listOf("dctZhao", "dftHamidi", "dwtJia", "OpenStego", "LSB")
    //val methods = listOf("dftHamidi")

    val outputFolder = "src/jvmMain/resources/benchmarking/image/jpg"

//    val csvFile = File("$outputFolder/results.csv")
//
//    var tabelle = "Qualität"
//    for (method in methods) {
//        tabelle += ",$method,${method}"
//        val methodDir = File("$outputFolder/$method")
//        if (!methodDir.exists()) {
//            methodDir.mkdirs()
//        }
//    }
//    tabelle += "\nQualität"
//    for (method in methods) {
//        tabelle += ",NC,Pixel Differenz"
//    }
//    tabelle+= "\n"
//    ProgressBar("Qualität", qualities.size.toLong()).use { pb ->
//        for (quality in qualities) {
//            tabelle += "$quality"
//            val resultsForQuality = mutableListOf<Double>()
//
//            for (method in methods) {
//
//                val allNc = mutableListOf<Double>()
//                val allPixel = mutableListOf<Int>()
//                val dir = File("$watermarkFolder/${method}")
//
//                for (file in dir.listFiles() ?: emptyArray()) {
//                    if (file.name.endsWith(".png", ignoreCase = true) &&
//                        file.name.contains("rocket_watermarked")
//                    ) {
//
//                        val splitName = file.name.split("_")
//                        val jpgFileName = "$outputFolder/$method/${splitName[0]}_${splitName[1]}_${quality}"
//                        saveJPG(ImageIO.read(file), "${jpgFileName}_watermarked.jpg", quality.toFloat())
//
//                        val watermarkedBuf = ImageIO.read(File("${jpgFileName}_watermarked.jpg"))
//                        val watermarked = image2channel(watermarkedBuf).toRGB()
//
//                        var recWatermark = Array(32) { IntArray(32) { 0 } }
//
//                        when (method) {
//                            "dctZhao" -> {
//                                recWatermark = decodeArnold(watermarked.channel2, 8, 32, dctPositions)
//                                saveBinaryImage(recWatermark, "${jpgFileName}_extracted.jpg")
//                            }
//
//                            "dftHamidi" -> {
//                                val result = decodeHamidi(
//                                    dumyCover,
//                                    watermarked.channel2,
//                                    watermarkSize = 32,
//                                    outputPath = "${jpgFileName}_extracted.jpg"
//                                )
//                                recWatermark = loadBinaryImage(File(result))
//                            }
//
//                            "dwtJia" -> {
//                                val result = decodeJia(
//                                    "${jpgFileName}_watermarked.jpg",
//                                    orig_width = 32,
//                                    orig_height = 32,
//                                    output = "${jpgFileName}_extracted.jpg",
//                                    channel = 2
//                                )
//                                recWatermark = loadBinaryImage(File(result))
//
//                            }
//
//                            "OpenStego" -> {
//                                val result = decodeOpenStego("${jpgFileName}_watermarked.jpg", output = "${jpgFileName}_extracted.jpg")
//                                if (result.contains("ERROR")) {
//                                    println("OpenStego could not extract watermark from ${file.name}")
//                                    allNc.add(0.toDouble())
//                                    allPixel.add(32*32)
//                                    continue
//                                }
//                                recWatermark = loadBinaryImage(File(result))
//                            }
//
//                            "LSB" -> {
//                                recWatermark = decodeLSB(watermarked.channel2, 32, 32, 6, 32)
//                                saveBinaryImage(recWatermark, "${jpgFileName}_extracted.jpg")
//                            }
//
//                            else -> {
//                                println("unknown method: $method")
//                                return
//                            }
//                        }
//
//                        allNc.add(round(normalizedCorrelation(rocketWatermark, recWatermark) * 1000) / 1000.0)
//                        allPixel.add(pixelDifference(rocketWatermark, recWatermark))
//                    }
//                }
//                tabelle += ",${allNc.average()},${allPixel.average()}"
//            }
//            tabelle += "\n"
//            pb.step()
//        }
//    }
//    println(tabelle)
//    csvFile.appendText(tabelle)
//    println("Beispiel fertig")

    println()
    jpgImgNet(outputFolder, methods, qualities, watermarkFolder, rocketWatermark)
    println("fertig")



}



fun jpgImgNet(outputFolder:String, methods: List<String>, qualities: List<Double>, watermarkFolder: String, rocketWatermark: Array<IntArray>){
    val csvFile = File("$outputFolder/results_ImgNet.csv")
    var tabelle = "Qualität"
    for (method in methods) {
        tabelle += ",$method,${method}"
        val methodDir = File("$outputFolder/$method/imgNet")
        if (!methodDir.exists()) {
            methodDir.mkdirs()
        }
    }
    tabelle += "\nQualität"
    for (method in methods) {
        tabelle += ",NC,Pixel Differenz"
    }
    tabelle+= "\n"
    ProgressBar("Qualität", qualities.size.toLong()).use { pb ->
        for (quality in qualities) {
            tabelle += "$quality"
            val resultsForQuality = mutableListOf<Double>()

            for (method in methods) {

                val allNc = mutableListOf<Double>()
                val allPixel = mutableListOf<Int>()
                val dir = File("$watermarkFolder/${method}/imgNet")

                for (file in dir.listFiles() ?: emptyArray()) {
                    if (file.name.endsWith(".png", ignoreCase = true) &&
                        file.name.contains("rocket_watermarked")
                    ) {

                        val splitName = file.name.split("_")
                        val jpgFileName = "$outputFolder/$method/imgNet/${quality}"
                        saveJPG(ImageIO.read(file), "${jpgFileName}_watermarked.jpg", quality.toFloat())

                        val watermarkedBuf = ImageIO.read(File("${jpgFileName}_watermarked.jpg"))
                        val watermarked = image2channel(watermarkedBuf).toRGB()

                        var recWatermark = Array(32) { IntArray(32) { 0 } }

                        when (method) {
                            "dctZhao" -> {
                                recWatermark = decodeArnold(watermarked.channel2, 8, 32, dctPositions)
                                saveBinaryImage(recWatermark, "${jpgFileName}_extracted.jpg")
                            }

                            "dftHamidi" -> {
                                val result = decodeHamidi(
                                    dumyCover,
                                    watermarked.channel2,
                                    watermarkSize = 32,
                                    outputPath = "${jpgFileName}_extracted.jpg"
                                )
                                recWatermark = loadBinaryImage(File(result))
                            }

                            "dwtJia" -> {
                                val result = decodeJia(
                                    "${jpgFileName}_watermarked.jpg",
                                    orig_width = 32,
                                    orig_height = 32,
                                    output = "${jpgFileName}_extracted.jpg",
                                    channel = 2
                                )
                                recWatermark = loadBinaryImage(File(result))

                            }

                            "OpenStego" -> {
                                val result = decodeOpenStego("${jpgFileName}_watermarked.jpg", output = "${jpgFileName}_extracted.jpg")
                                if (result.contains("ERROR")) {
                                    println("OpenStego could not extract watermark from ${file.name}")
                                    allNc.add(0.toDouble())
                                    allPixel.add(32*32)
                                    continue
                                }
                                recWatermark = loadBinaryImage(File(result))
                            }

                            "LSB" -> {
                                recWatermark = decodeLSB(watermarked.channel2, 32, 32, 6, 32)
                                saveBinaryImage(recWatermark, "${jpgFileName}_extracted.jpg")
                            }

                            else -> {
                                println("unknown method: $method")
                                return
                            }
                        }

                        allNc.add(round(normalizedCorrelation(rocketWatermark, recWatermark) * 1000) / 1000.0)
                        allPixel.add(pixelDifference(rocketWatermark, recWatermark))
                    }
                }
                tabelle += ",${allNc.average()},${allPixel.average()}"
            }
            tabelle += "\n"
            pb.step()
        }
    }
    println(tabelle)
    csvFile.appendText(tabelle)
    println("fertig")
}











































