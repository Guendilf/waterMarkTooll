package org.benchmark.csv

import org.maschine.csvAutoDecode
import org.maschine.csvParseAssTxt
import org.master.stringToBit
import java.io.File

fun useTextMethodsForCsv(){
    val csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv"
    val watermarkString = "Masterarbeit: Maximilia Muster 14.10.25"
    val watermarkBitString = stringToBit(watermarkString)
    val watermarkBit: List<Int> = watermarkBitString.map { it.digitToInt() }
    val methodList = listOf("unicodeEmbedding", "unicodeTag", "snow", "innamark")
    for (filePath in File(csvFolder).listFiles() ?: emptyArray()) {
        if (filePath.isFile && filePath.extension == "csv") {
            for (method in methodList) {


                println("\n-------------------$method-------------------\n")
                val csvPath = filePath.absolutePath
                val fileName = filePath.name
                val outputPath =
                    "src/jvmMain/resources/benchmarking/csv/watermarked/${method}_" + fileName.substringBeforeLast(".") + "_Watermarked.csv"
                val outputWatermarked = csvParseAssTxt(csvPath, watermarkBit, method, outputPath)
                val extractedBits = csvAutoDecode(outputWatermarked)
                println()
                println("$method on $fileName:")
                println(extractedBits)
                println()
            }
        }
    }
    println("fertig")
}

fun decodeFolder(csvFolder:String, logPath:String){
    //val csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows"

    val methodList = listOf("le", "dqc", "dsqc", "unicodeEmbedding", "unicodeTag", "snow", "innamark")
    val logFile = File(csvFolder + logPath)
    logFile.writeText("$csvFolder \n")
    for (filePath in File(csvFolder).listFiles() ?: emptyArray()) {
        if (filePath.isFile && filePath.extension == "csv") {

            val csvPath = filePath.absolutePath
            val fileName = filePath.name

            val extractedBits = csvAutoDecode(csvPath)
            println()
            println("on $fileName:")
            println(extractedBits)
            println()
            println()

            logFile.appendText("on $fileName:\n")
            logFile.appendText("$extractedBits \n\n")
        }
    }
    println("fertig")
}

fun main(){
    var csvFolder:String
    var logFolder:String

    //decode only office
    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\only_office"
    logFolder = "/extract_Watermarks_CSV_only.txt"
    //decodeFolder(csvFolder, logFolder)

    //decode Excel
    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\excel"
    logFolder = "/extract_Watermarks_CSV_Excel.txt"
    //decodeFolder(csvFolder, logFolder)

    //decode Excel online
    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\excel_online"
    logFolder = "/extract_Watermarks_CSV_Excel_online.txt"
    decodeFolder(csvFolder, logFolder)

    //decode notepad++
    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\notepad++"
    logFolder = "/extract_Watermarks_CSV_Notepad.txt"
    //decodeFolder(csvFolder, logFolder)

    //decode vs code
    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\vsCode"
    logFolder = "/extract_Watermarks_CSV_vsCode.txt"
    //decodeFolder(csvFolder, logFolder)

    //decode libre office
    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\libre_office"
    logFolder = "/extract_Watermarks_CSV_libre.txt"
    //decodeFolder(csvFolder, logFolder)

    //decode open office
    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\open_office"
    logFolder = "/extract_Watermarks_CSV_open.txt"
    //decodeFolder(csvFolder, logFolder)

    println("fertig")
}