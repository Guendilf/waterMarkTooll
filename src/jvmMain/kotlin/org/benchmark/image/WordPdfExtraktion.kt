package org.benchmark.image

import minus
import org.image.changeImageInPdf
import org.image.changeImageInWord
import org.image.loadBinaryImage
import org.image.normalizedCorrelation
import org.image.pixelDifference
import round
import java.io.File
import kotlin.collections.set


fun main(){
    val coverPathWord= "src/jvmMain/resources/benchmarking/image/Cover/all_images.docx"
    val coverPathPDF= "src/jvmMain/resources/benchmarking/image/Cover/all_images.pdf"
    val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/rocket32x32.png"

    val UserKonvertFromWord = "src/jvmMain/resources/benchmarking/image/PDF/UserKonvertFromWord"

    //val methods = listOf("dctZhao", "dftHamidi", "dwtJia", "OpenStego", "LSB")
    val methods = listOf("dwtJia", "dftHamidi")

//    watermarkingImageDocx(coverPathWord, watermarkPath, methods)
//    extractWordImagesBenchmark(watermarkPath, methods)
    println("\n-----------------------------------\n\n-------------------------------\n")

//    watermarkingImagePdf(coverPathPDF, watermarkPath, methods) //create baseline watermarked pdf
    //manuelle bearbeitung der PDF Datein unter "src/jvmMain/resources/benchmarking/image/PDF/$methode" speicehrn
    extractPdfImagesBenchmark(watermarkPath, methods)
    println("\n-----------------------------------\n\n-------------------------------\n")

    //nach der konvertierung des word dokument in der GUI zu einer PDF
//    extractFromPDFKonvertFromWord(watermarkPath)

    print("fertig")

}
fun extractFromPDFKonvertFromWord(watermarkPath:String){
    val origWatermark = loadBinaryImage(File(watermarkPath))
    var folder = File("src/jvmMain/resources/benchmarking/image/PDF/UserKonvertFromWord")
    val files = folder.listFiles { file -> file.isFile && file.extension == "pdf" }
    var ncs = mutableListOf<Double>()
    var pixels = mutableListOf<Double>()
    if (files != null) {
        for (file in files) {
            print("Extrahiere aus ${file.name}\n")
            val fileParts = file.name.replace(".", "_").split("_")
            changeImageInPdf(
                file.absolutePath,
                null,
                fileParts[0],
                outputPath = folder.path + "/original_${fileParts[0]}_"
            )
            //auswertung
            var nc = 0.0
            var pixel = 0
            for (i in 0 until 4) {
                var recWater =
                    loadBinaryImage(File(folder.path + "/original_${fileParts[0]}_extracted_$i.png"))
                nc += normalizedCorrelation(origWatermark, recWater)
                pixel += pixelDifference(origWatermark, recWater)
            }
            println("${fileParts[0]} NC=${round(nc/4,3)} PixelDiff=${pixel/4.0}")
            ncs.add(round(nc/4,3))
            pixels.add(pixel/4.0)
        }
    }
    println()
    for (i in ncs.indices){
        println("NC=${ncs[i]} PixelDiff=${pixels[i]}")
    }

}

fun watermarkingImagePdf(coverPathPdf: String, watermarkPath: String, methods: List<String>){
    val outputPathWatermarked = "src/jvmMain/resources/benchmarking/image/PDF"
    val origWatermark = loadBinaryImage(File(watermarkPath))
    val results = mutableListOf<Pair<Double, Double>>()
    for (method in methods) {
        changeImageInPdf(
            coverPathPdf,
            watermarkPath,
            method,
            outputPath = outputPathWatermarked + "/${method}_watermarked.pdf"
        )
        changeImageInPdf(
            outputPathWatermarked + "/${method}_watermarked.pdf",
            null,
            method,
            outputPath = outputPathWatermarked + "/${method}/baseline_"
        )
        var nc = 0.0
        var pixel = 0
        for (i in 0 until 4) {
            val recWater = loadBinaryImage(File(outputPathWatermarked + "/${method}/baseline_extracted_$i.png"))
            nc += normalizedCorrelation(origWatermark, recWater)
            pixel += pixelDifference(origWatermark, recWater)
        }
        results.add(
            Pair(round(nc/4, 3), pixel/4.0)
        )
    }
    print("on basline:\n" +
            "$results\n")
}

fun extractPdfImagesBenchmark(watermarkPath:String, methods:List<String>){
    val origWatermark = loadBinaryImage(File(watermarkPath))
    val results = mutableMapOf<String, MutableList<Pair<String, Pair<Double, Double>>>>()

    for (methode in methods) {
        var folder = File("src/jvmMain/resources/benchmarking/image/PDF/$methode")
        val files = folder.listFiles { file -> file.isFile && file.extension == "pdf" }
        if (files != null) {
            val methodResults = mutableListOf<Pair<String, Pair<Double, Double>>>()
            for (file in files) {
                print("Extrahiere aus ${file.name}\n")
                val fileParts = file.name.replace(".", "_").split("_")
                changeImageInPdf(
                    file.absolutePath,
                    null,
                    methode,
                    outputPath = folder.path + "/${fileParts[fileParts.size - 2]}_"
                )
                //auswertung
                var nc = 0.0
                var pixel = 0
                for (i in 0 until 4) {
                    var recWater =
                        loadBinaryImage(File(folder.path + "/${fileParts[fileParts.size - 2]}_extracted_$i.png"))
                    nc += normalizedCorrelation(origWatermark, recWater)
                    pixel += pixelDifference(origWatermark, recWater)
                }
                methodResults.add(
                    fileParts[fileParts.size - 2] to (round(nc/4, 3) to pixel/4.0)
                )
            }
            results[methode] = methodResults
        }
    }
    print(results)
}


fun extractWordImagesBenchmark(watermarkPath:String, methods:List<String>){
    val origWatermark = loadBinaryImage(File(watermarkPath))
    val results = mutableMapOf<String, MutableList<Pair<String, Pair<Double, Double>>>>()

    for (methode in methods) {
        var folder = File("src/jvmMain/resources/benchmarking/image/WordPdf/$methode")
        val files = folder.listFiles { file -> file.isFile && file.extension == "docx" }
        if (files != null) {
            val methodResults = mutableListOf<Pair<String, Pair<Double, Double>>>()
            for (file in files) {
                val fileParts = file.name.replace(".", "_").split("_")
                changeImageInWord(
                    file.absolutePath,
                    null,
                    methode,
                    outputPath = folder.path + "/${fileParts[fileParts.size - 2]}_"
                )
                //auswertung
                var nc = 0.0
                var pixel = 0
                for (i in 0 until 4) {
                    var recWater =
                        loadBinaryImage(File(folder.path + "/${fileParts[fileParts.size - 2]}_extracted_$i.png"))
                    nc += normalizedCorrelation(origWatermark, recWater)
                    pixel += pixelDifference(origWatermark, recWater)
                }
                methodResults.add(
                    fileParts[fileParts.size - 2] to (round(nc/4, 3) to pixel/4.0)
                )
            }
            results[methode] = methodResults
        }
    }
    print(results)
}

fun watermarkingImageDocx(coverPathWord: String, watermarkPath: String, methods: List<String>) {

    val outputPathWatermarked = "src/jvmMain/resources/benchmarking/image/WordPdf"
    for (method in methods) {
        changeImageInWord(
            coverPathWord,
            watermarkPath,
            method,
            outputPath = outputPathWatermarked + "/${method}_watermarked.docx"
        )
        changeImageInWord(
            outputPathWatermarked + "/${method}_watermarked.docx",
            null,
            method,
            outputPath = outputPathWatermarked + "/${method}/baseline_"
        )
    }
}
