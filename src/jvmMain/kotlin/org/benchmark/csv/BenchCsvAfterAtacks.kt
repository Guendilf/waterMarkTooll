package org.benchmark.csv

import org.maschine.csvAutoDecode
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode

val leCapacityCSV = mapOf(
    "spending" to 39,
    "all" to 39,
    "Kokad pollen" to 8,
    "LOS" to 39,
    "ResultsOR30x500-0.75" to 4,
    "Note" to 2, //Note4
    "dwp-cmg-spend-1214" to 1,
    "erionite" to 2,
    "ResultsOR30x250-0.50" to 0,
)
val dqcCapacityCSV = mapOf(
    "spending" to 39,
    "all" to 39,
    "Kokad pollen" to 39,
    "LOS" to 39,
    "ResultsOR30x500-0.75" to 39,
    "Note" to 18, //Note4
    "dwp-cmg-spend-1214" to 4,
    "erionite" to 9,
    "ResultsOR30x250-0.50" to 4,
)
val dsqcCapacityCSV = mapOf(
    "spending" to 39,
    "all" to 39,
    "Kokad pollen" to 39,
    "LOS" to 39,
    "ResultsOR30x500-0.75" to 39,
    "Note" to 20, //Note4
    "dwp-cmg-spend-1214" to 4,
    "erionite" to 9,
    "ResultsOR30x250-0.50" to 4,
)
val unicodeCapacityCSV = mapOf(
    "spending" to 39,
    "all" to 39,
    "Kokad pollen" to 39,
    "LOS" to 6,
    "ResultsOR30x500-0.75" to 39,
    "Note" to 26, //Note4
    "dwp-cmg-spend-1214" to 27,
    "erionite" to 6,
    "ResultsOR30x250-0.50" to 0,
)
val tagsCapacityCSV = mapOf(
    "spending" to 39,
    "all" to 39,
    "Kokad pollen" to 32,
    "LOS" to 0,
    "ResultsOR30x500-0.75" to 39,
    "Note" to 38, //Note4
    "dwp-cmg-spend-1214" to 39,
    "erionite" to 0,
    "ResultsOR30x250-0.50" to 18,
)
val snowCapacityCSV = mapOf(
    "spending" to 39,
    "all" to 0,
    "Kokad pollen" to 39,
    "LOS" to 39,
    "ResultsOR30x500-0.75" to 39,
    "Note" to 39, //Note4
    "dwp-cmg-spend-1214" to 39,
    "erionite" to 39,
    "ResultsOR30x250-0.50" to 39,
)
val innamarkCapacityCSV = mapOf(
    "spending" to 39,
    "all" to 39,
    "Kokad pollen" to 0,
    "LOS" to 0,
    "ResultsOR30x500-0.75" to 0,
    "Note" to 0, //Note4
    "dwp-cmg-spend-1214" to 0,
    "erionite" to 0,
    "ResultsOR30x250-0.50" to 0
)

fun matchingWatermark(a: String, b: String): Int {
    val minLen = minOf(a.length, b.length)
    var count = 0
    for (i in 0 until minLen) {
        if (a[i] == b[i]) count++
    }
    return count
}

/**
 * @ param methode (String): Corresponds to backend output to identify wich method was used for watermak decoding.
 *      Possible values: "LE", "DQC", "DSQC", "Innamark", "Snow", "Invisible", "Unicode"
 */
fun decodeFolderForAttacks(methodeFolder:String, logPath:String, methode:String, origWatermark:String){
    //val csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows"

    val methodList = listOf("add", "change", "deletRow", "deletValue")

    val logFile:File
    if (methodeFolder.contains("/")){
        logFile = File((methodeFolder + "/$logPath"))
    }
    else{
        logFile = File(methodeFolder + "\\$logPath")
    }
    logFile.writeText("")

    var corectlyDecoded = ""
    var wronglyDecoded = ""
    for (attackType in methodList) {
        var globalAttackRobustnes = 0


        val folder:String
        if (methodeFolder.contains("/")){
            folder = methodeFolder + "/Atack_${attackType}"
        }
        else{
            folder = methodeFolder + "\\Atack_${attackType}"
        }

        if (attackType =="change"){
            val t = 0
        }


        corectlyDecoded = ""
        wronglyDecoded = ""
        wronglyDecoded += "\nFormat: \"Attack Strength in % ' ' File name - (expected): Extracted watermark\"\n"
        val dicCorrectCharsInPercentBlock = mutableMapOf<String, Int>()
        val dicCorrectDecodingInPercentBlock = mutableMapOf<String, Int>()
        val dicFilesInPercentBlock = mutableMapOf<String, Int>()
        var sum =0
        var totalFiles = 0
        for (filePath in File(folder).listFiles() ?: emptyArray()) { //for one attack type look at all files
            if (filePath.isFile && filePath.extension == "csv") {
                val label = filePath.name.take(2)

                val csvPath = filePath.absolutePath
                val parts = filePath.path.split("_")
                //val fileName = parts[parts.lastIndex - 1]
                val fileName = if (methode == "LE" || methode == "DQC" || methode == "DSQC") parts[4] else parts[5]
                if (fileName.contains("simple")) continue
                if (fileName.contains("linebreaks")) continue


                val extractedBits = csvAutoDecode(csvPath)
                println()
                println("on $fileName:")
                println(extractedBits)
                println()
                println()
                if (fileName.contains("all")) corectlyDecoded+="\n"

                var found = false
                for (result in extractedBits){
                    if (result.first == methode){

                        found = true
                        totalFiles += 1
                        val correct = matchingWatermark(origWatermark, result.second)
                        dicCorrectCharsInPercentBlock[label] = (dicCorrectCharsInPercentBlock[label] ?: 0) + correct
                        dicFilesInPercentBlock[label] = (dicFilesInPercentBlock[label] ?: 0) + 1

                        if (methode=="LE"){
                            if (correct < leCapacityCSV[fileName]!!) {
                                wronglyDecoded += "$label $fileName - (${origWatermark.take(leCapacityCSV[fileName]?:0)}): ${result.second}\n"
                            }else{
                                globalAttackRobustnes++
                                corectlyDecoded += "$label $fileName, "
                                dicCorrectDecodingInPercentBlock[label] = (dicCorrectDecodingInPercentBlock[label] ?: 0) + 1
                            }
                            //sum += leCapacityCSV[fileName] ?: 0 //because if method did not detect watermark it will not count up
                            sum = leCapacityCSV.values.sum()
                        }
                        else if (methode== "DQC"){
                            if (correct < dqcCapacityCSV[fileName]!!) {
                                wronglyDecoded += "$label $fileName - (${origWatermark.take(dqcCapacityCSV[fileName]?:0)}): ${result.second}\n"
                            }else{
                                globalAttackRobustnes++
                                corectlyDecoded += "$label $fileName, "
                                dicCorrectDecodingInPercentBlock[label] = (dicCorrectDecodingInPercentBlock[label] ?: 0) + 1
                            }
                            sum = dqcCapacityCSV.values.sum()
                        }
                        else if (methode=="DSQC"){
                            if (correct < dsqcCapacityCSV[fileName]!!) {
                                wronglyDecoded += "$label $fileName - (${origWatermark.take(dsqcCapacityCSV[fileName]?:0)}): ${result.second}\n"
                            }else{
                                globalAttackRobustnes++
                                corectlyDecoded += "$label $fileName, "
                                dicCorrectDecodingInPercentBlock[label] = (dicCorrectDecodingInPercentBlock[label] ?: 0) + 1
                            }
                            sum = dsqcCapacityCSV.values.sum()
                        }
                        else if (methode=="Innamark"){
                            if (correct < innamarkCapacityCSV[fileName]!!) {
                                wronglyDecoded += "$label $fileName - (${origWatermark.take(innamarkCapacityCSV[fileName]?:0)}): ${result.second}\n"
                            }else{
                                globalAttackRobustnes++
                                corectlyDecoded += "$label $fileName, "
                                dicCorrectDecodingInPercentBlock[label] = (dicCorrectDecodingInPercentBlock[label] ?: 0) + 1
                            }
                            sum = innamarkCapacityCSV.values.sum()
                        }
                        else if (methode=="Snow"){
                            if (correct < snowCapacityCSV[fileName]!!) {
                                wronglyDecoded += "$label $fileName - (${origWatermark.take(snowCapacityCSV[fileName]?:0)}): ${result.second}\n"
                            }else{
                                globalAttackRobustnes++
                                corectlyDecoded += "$label $fileName, "
                                dicCorrectDecodingInPercentBlock[label] = (dicCorrectDecodingInPercentBlock[label] ?: 0) + 1
                            }
                            sum = snowCapacityCSV.values.sum()
                        }
                        else if (methode=="Unicode"){
                            if (correct < unicodeCapacityCSV[fileName]!!) {
                                wronglyDecoded += "$label $fileName - (${origWatermark.take(unicodeCapacityCSV[fileName]?:0)}): ${result.second}\n"
                            }else{
                                globalAttackRobustnes++
                                corectlyDecoded += "$label $fileName, "
                                dicCorrectDecodingInPercentBlock[label] = (dicCorrectDecodingInPercentBlock[label] ?: 0) + 1
                            }
                            sum = unicodeCapacityCSV.values.sum()
                        }
                        else if (methode=="Invisible"){
                            if (correct < tagsCapacityCSV[fileName]!!) {
                                wronglyDecoded += "$label $fileName - (${origWatermark.take(tagsCapacityCSV[fileName]?:0)}): ${result.second}\n"
                            }else{
                                globalAttackRobustnes++
                                corectlyDecoded += "$label $fileName, "
                                dicCorrectDecodingInPercentBlock[label] = (dicCorrectDecodingInPercentBlock[label] ?: 0) + 1
                            }
                            sum = tagsCapacityCSV.values.sum()
                        }
                    }
                }
                if (!found){
                    dicFilesInPercentBlock[label] = (dicFilesInPercentBlock[label] ?: 0) + 1
                    totalFiles += 1
                }

            }
        }
        //how much % has successfully decoded
        val normalized = dicCorrectCharsInPercentBlock.mapValues { (_, v) ->
            BigDecimal(v.toDouble() * 100 / sum.toDouble())
                .setScale(2, RoundingMode.HALF_UP)
                .toDouble()
        }


        logFile.appendText("For Mode: $attackType \n")
        logFile.appendText("$attackType: $globalAttackRobustnes / ${totalFiles} \n")
        for (key in dicCorrectDecodingInPercentBlock.keys) {
            val correct = dicCorrectDecodingInPercentBlock[key] ?: 0
            val total = dicFilesInPercentBlock[key] ?: 0
            logFile.appendText("$key%: $correct / $total\n")
        }

        logFile.appendText(corectlyDecoded)
        logFile.appendText(wronglyDecoded)
        logFile.appendText("\n dict:\n" +
                "$dicCorrectCharsInPercentBlock \n")
        logFile.appendText("$normalized\n")

        logFile.appendText("-----------------------------------------------------\n")
    }
    println("fertig")
}

fun main(){
    var csvFolder:String
    var logFolder:String
    val expectedWatermark = "Masterarbeit: Maximilia Muster 14.10.25"

    logFolder = "results_Attacked_Watermark_extraction.txt"
    //csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\snow"
    //decodeFolderForAttacks(csvFolder, logFolder, "Snow", expectedWatermark)
    //println("Snow - fertig")
    //"""
    logFolder = "results_Attacked_Watermark_extraction.txt"
    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\le"
    decodeFolderForAttacks(csvFolder, logFolder, "LE", expectedWatermark)
    println("LE - fertig")

    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\dqc"
    decodeFolderForAttacks(csvFolder, logFolder, "DQC", expectedWatermark)
    println("DQC - fertig")

    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\dsqc"
    decodeFolderForAttacks(csvFolder, logFolder, "DSQC", expectedWatermark)
    println("DSQC - fertig")

    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\snow"
    decodeFolderForAttacks(csvFolder, logFolder, "Snow", expectedWatermark)
    println("Snow - fertig")

    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\innamark"
    decodeFolderForAttacks(csvFolder, logFolder, "Innamark", expectedWatermark)
    println("Innamark - fertig")

    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\unicode"
    decodeFolderForAttacks(csvFolder, logFolder, "Unicode", expectedWatermark)
    println("Unicode - fertig")

    csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\tags"
    decodeFolderForAttacks(csvFolder, logFolder, "Invisible", expectedWatermark)
    //"""

    println("fertig")
}

