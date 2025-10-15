package org.benchmark.text

import Cover
import WatermarkPropertys
import generierePasswort
import me.tongfei.progressbar.ProgressBar
import org.apache.commons.text.similarity.HammingDistance
import org.apache.commons.text.similarity.JaroWinklerSimilarity
import org.apache.commons.text.similarity.LevenshteinDistance
import org.benchmark.csv.matchingWatermark
import org.master.Methods
import org.master.decodeInvisibleTags
import org.master.decodeUnicodeChars
import org.master.startWatermarking
import round
import stringToBit
import useSnow
import useTRENDString
import java.io.File
import kotlin.random.Random


fun main(){
    val stdWatermark = "Masterarbeit: Maximilia Muster 14.10.25"
    var methods = listOf<Methods>(Methods(innamark = true), Methods(snow=true), Methods(unicodeTag=true),
        Methods(unicodeEmbedding=true)
    )
    var attacks = listOf("baseline", "removeWords", "addWords", "removeChars", "removeBlock", "removeLines", "addLines", "typos")// , "changeCase")
    //val wikiFolder = "src/jvmMain/resources/benchmarking/text"
    val folder = "src/jvmMain/resources/wikipedia_artikel"
    //test attacks
//    val content = File("src/jvmMain/resources/benchmarking/text/cover_lorem_6_6.txt").readText()
//    for (attack in attacks){
//        val attackedText = attackText(content, attack)
//        File("src/jvmMain/resources/benchmarking/text/cover_lorem_6_6$attack.txt").writeText(attackedText)
//        if (attackedText == content) {
//            println("Error: Attack not successful! $attack")
//        }
//    }
//    return

    val csvFile = File("src/jvmMain/resources/benchmarking/text/attackedWiki/wikipediaAttackTextResults.csv")
    val header = "Methode,Angriff,Zeichen Differenz,Jaro,Hamming,Levenshtein\n"
    csvFile.writeText(header)

    for (attack in attacks) {
        var attackResult = attackTextController(folder, stdWatermark, methods, attack)
        for ((method, metrics) in attackResult) {
            val charDiff = metrics["charDiff"] ?: 0.0
            val jaro = metrics["jaro"] ?: 0.0
            val hamming = metrics["hamming"] ?: 0.0
            val levenshtein = metrics["levenshtein"] ?: 0.0
            val line = "$method,$attack,$charDiff,$jaro,$hamming,$levenshtein\n"
            csvFile.appendText(line)
        }
    }
    println(csvFile.readText())


    println("fertig")

}

fun attackTextController(folder: String, watermark: String, methods: List<Methods>, attack:String): Map<String, Map<String, Double>> {

    val results = mutableMapOf<String, MutableMap<String, MutableList<Double>>>()
    val attackWikiFolder = "src/jvmMain/resources/benchmarking/text/attackedWiki"
    var fileCount = 0
    val files = File(folder).listFiles() ?.filter { it.name.endsWith(".txt", ignoreCase = true) } ?: emptyList()
    ProgressBar("WikiDatein", files.size.toLong()).use { pb ->
        for (file in files){
            val fileName = file.name.substringBeforeLast(".")
            val cover = Cover(FileType.Txt)
            cover.coverFile = file
            cover.coverString = file.readText()
            val watermarkProp = WatermarkPropertys(watermark)
            watermarkProp.bitMessage = stringToBit(watermark)
            watermarkProp.fileType = FileType.PlainTetxt
            for (method in methods) {


                startWatermarking(cover, watermarkProp, method)
                val methodeName = when {
                    method.snow -> "snow"
                    method.unicodeTag -> "unicodeTag"
                    method.innamark -> "innamark"
                    method.unicodeEmbedding -> "unicode"
                    method.wordSpecialVar -> "specialVar"
                    method.sideMargin -> "sideMargin"
                    method.pdfKerning -> "pdfKerning"
                    else -> "unknownMethod"
                }

                var watermarkedText = ""
                if (method.snow){
                    watermarkedText = cover.watermarkedCoverFile.readText()
                    cover.watermarkedCoverFile.delete()
                }
                else if (method.unicodeTag){
                    watermarkedText = cover.watermarkedCoverString
                    cover.watermarkedCoverFile.delete()
                }
                else if (method.innamark){
                    watermarkedText = cover.watermarkedCoverFile.readText()
                    cover.watermarkedCoverFile.delete()
                }
                else if (method.unicodeEmbedding){
                    watermarkedText = cover.watermarkedCoverString
                    cover.watermarkedCoverFile.delete()
                }

                if (watermarkedText=="" || watermarkedText.isEmpty()){
                    println("Error: No watermarked text created! $methodeName")
                    val methodResults = results.getOrPut(methodeName) { mutableMapOf() }
                    methodResults.getOrPut("charDiff") { mutableListOf() }.add(0.0)
                    methodResults.getOrPut("jaro") { mutableListOf() }.add(0.0)
                    methodResults.getOrPut("hamming") { mutableListOf() }.add(watermark.length.toDouble())
                    methodResults.getOrPut("levenshtein") { mutableListOf() }.add(0.0)
                    continue
                }

                //attack
                var attackedString = attackText(watermarkedText, attack)
//                if(attackedString == watermarkedText){
//                    println("Attack not successful1! $attack - $methodeName")
//                }
                if (attack.contains("removeWords") && (methodeName.contains("innamark") || methodeName.contains("unicode"))){
                    attackedString = attackText(watermarkedText, "removeWordInnamark")
                    File("$attackWikiFolder/tmpInnamarkAttacked.txt").writeText(attackedString)
                }
                if(attackedString == watermarkedText){
                    println("Attack not successful2! $attack - $methodeName")
                }




                var reconWatermark = ""

                val tmpAttackedWatermarkExtractPath = "$attackWikiFolder/tmpAttackedExtracted.txt"


//                if (method.snow) {
//                    decodingSnowDocx(watermarkedFilePathDocx, tmpFilePath)
//                    reconWatermark = File(tmpFilePath).readText()
//                }
//                else if (method.innamark) {
//                    val feedback = useTRENDDocx(dummyCover)
//                    reconWatermark = feedback.second
//                }
//                else if (method.unicodeEmbedding) {
//                    val tmp = decodeUnicodeInMsWord(watermarkedFilePathDocx)
//                    reconWatermark = File(tmp).readText()
//                }
//                else if (method.unicodeTag) {
//                    reconWatermark = decodeInvisibleTagsDocs(watermarkedFilePathDocx)
//                }
//                else if (method.wordSpecialVar) {
//                    reconWatermark = decodeSpecialVar(watermarkedFilePathDocx)
//                }
//                    //"dsqc" -> watermarkDSQC(text, stdWatermark, alphabet)
//                else {
//                    println("No decoding method found!")
//                    reconWatermark = ""
//                }
                if (method.snow) {
                    val tmpAttackedWatermarkPath = "$attackWikiFolder/tmpAttacked.txt"
                    File(tmpAttackedWatermarkPath).writeText(attackedString)
                    useSnow(coverFilePath = tmpAttackedWatermarkPath, destinationFilePath = tmpAttackedWatermarkExtractPath)
                    reconWatermark = File(tmpAttackedWatermarkExtractPath).readText()
                    File(tmpAttackedWatermarkExtractPath).delete()
                    File(tmpAttackedWatermarkPath).delete()
                }
                else if (method.innamark) {
                    val feedback = useTRENDString(attackedString)
                    reconWatermark = feedback.second
                }
                else if (method.unicodeEmbedding) {
                    reconWatermark = decodeUnicodeChars(attackedString)
                }
                else if (method.unicodeTag) {
                    reconWatermark = decodeInvisibleTags(attackedString)
                }
//                else if (method.wordSpecialVar) {
//                    reconWatermark = decodeSpecialVar(watermarkedFilePathDocx)
//                }
// "dsqc" -> watermarkDSQC(text, stdWatermark, alphabet)
                else {
                    println("No decoding method found!")
                    reconWatermark = ""
                }


                //save first 10 files
                if (fileCount < 10 && (methodeName=="snow" || methodeName=="innamark" || methodeName=="unicode" || methodeName=="unicodeTag")){
                    File("$attackWikiFolder/$methodeName/${fileName}_original_watermarked.txt").writeText(watermarkedText)
                    File("$attackWikiFolder/$methodeName/${fileName}_${attack}_watermarked.txt").writeText(attackedString)
                    File("$attackWikiFolder/$methodeName/${fileName}_${attack}_extracted.txt").writeText(reconWatermark)
                }




                //watermark similarity
                val sameChars = matchingWatermark(watermark, reconWatermark)/watermark.length.toDouble()
                val jaro = JaroWinklerSimilarity().apply(watermark, reconWatermark)
                val levenshteinDistance = LevenshteinDistance().apply(watermark, reconWatermark)
                val levenshteinSimilarity = 1.0 - levenshteinDistance.toDouble() / maxOf(watermark.length, reconWatermark.length)
                var hamming = watermark.length
                if (reconWatermark.length > watermark.length) reconWatermark = watermark.substring(watermark.length)
                else if (reconWatermark.length < watermark.length){
                    while (reconWatermark.length != watermark.length){
                        reconWatermark += "X"
                    }
                }
                try {
                    hamming = HammingDistance().apply(watermark, reconWatermark) //same string len
                } catch (e: Exception) { //ignore
                }


                val methodResults = results.getOrPut(methodeName) { mutableMapOf() }
                methodResults.getOrPut("charDiff") { mutableListOf() }.add(sameChars)
                methodResults.getOrPut("hamming") { mutableListOf() }.add(hamming.toDouble())
                methodResults.getOrPut("jaro") { mutableListOf() }.add(jaro)
                methodResults.getOrPut("levenshtein") { mutableListOf() }.add(levenshteinSimilarity)
            }
            fileCount++
//            if (fileCount>10){
//                return results.mapValues { (_, metrics) ->
//                    metrics.mapValues { (_, values) -> round(values.average(), 3) }
//                }
//            }
            pb.step()
        }
    }
    return results.mapValues { (_, metrics) ->
        metrics.mapValues { (_, values) -> round(values.average(),3) }
    }
}


fun attackText(watermarkedText: String, attack: String, percent:Double=0.1): String{
    var attackedText = watermarkedText
    when(attack){
        "baseline" -> attackedText = watermarkedText
        "removeWords" -> {
            val words = watermarkedText.split(" ").toMutableList()
//            for (i in words.indices step 10) { //every 10th word
//                if (i < words.size) {
//                    words[i] = "" //remove word
//                }
//            }
//            attackedT            attackedText = filteredWords.joinToString(" ")ext = words.filter { it.isNotEmpty() }.joinToString(" ")
            attackedText = words.filter { Random.nextDouble() > percent }.joinToString(" ")
        }
        "removeWordInnamark" -> {
            //                          innamark                            unicode
            val regex = Regex("[ \\u2004\\u2008\\u2009\\u202F\\u205F\\u2000\\u2005]+")
            //identify words especially in innamark
            val wordRanges = mutableListOf<IntRange>()
            var lastEnd = 0
            for (m in regex.findAll(watermarkedText)) {
                if (m.range.first > lastEnd) {
                    // Wort zwischen lastEnd und Beginn des Separators
                    //wordRanges.add(lastEnd until m.range.first) //without space
                    wordRanges.add(lastEnd .. m.range.last) //with space
                }
                lastEnd = m.range.last + 1
            }
            if (lastEnd < watermarkedText.length) {
                wordRanges.add(lastEnd until watermarkedText.length)
            }

            val wordCount = wordRanges.size
            val numToRemove = (wordCount * percent).toInt().coerceAtLeast(1)
            val indicesToRemove = wordRanges.indices.shuffled(Random).take(numToRemove).toSet()
            val removeMask = BooleanArray(watermarkedText.length)
            for (idx in indicesToRemove) {
                val r = wordRanges[idx]
                for (i in r) removeMask[i] = true
            }
            //recon attacked text
            val sb = StringBuilder(watermarkedText.length)
            for (i in watermarkedText.indices) {
                if (!removeMask[i]) sb.append(watermarkedText[i])
            }
            attackedText = sb.toString()
        }
        "addWords" -> {
            val words = watermarkedText.split(" ").toMutableList()
//            val regex = Regex("[ \\u2004\\u2008\\u2009\\u202F\\u205F]+")
//            val words = regex.splitToSequence(watermarkedText, 0).filter { it.isNotEmpty() }.toMutableList()
            val numToAdd = (words.size * 0.1).toInt().coerceAtLeast(1)
            val positions = (0..words.size-1).shuffled().take(numToAdd).sortedDescending()
//            val additionalWords = listOf("lorem", "ipsum", "dolor", "sit", "amet")
//            for (i in words.indices step 10) { //every 10th word
//                if (i < words.size) {
//                    val randomWord = newWord
//                    words.add(i, randomWord) //add random word
//                }
//            }
            for (pos in positions) {
                var offset = 0
//                if ((pos + offset) < words.size && words[pos + offset].matches(regex)) {
//                    offset++
//                }
//                if ((pos + offset) >= words.size){
//                    continue
//                }
                var newWord = generierePasswort(Random.nextInt(3, 11), "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZüöäß")
                words.add(pos+offset, newWord) //add random word
            }
            attackedText = words.joinToString(" ")
        }
        "removeChars" -> {
            val charList = watermarkedText.toCharArray().toMutableList()
            val numToRemove = (charList.size * percent).toInt().coerceAtLeast(1)
            for (i in 0 until numToRemove) {
                val pos = Random.nextInt(0, charList.size)
                charList.removeAt(pos) //delete char
            }
            attackedText = charList.joinToString("")
        }
        "removeBlock" -> {
            val words = watermarkedText.toCharArray().toMutableList()
            val numToRemove = (words.size * percent).toInt().coerceAtLeast(1)
            val start = Random.nextInt(0, (words.size - numToRemove).coerceAtLeast(1))
            val end = (start + numToRemove).coerceAtMost(words.size)
            words.subList(start, end).clear()
            words.add(start, 'X')
            attackedText = words.joinToString("")

        }
        "removeLines" -> {
            val lines = watermarkedText.lines()
            val numToRemove = (lines.size * percent).coerceAtLeast(1.0).toInt() // mindestens 1 Zeile
            val indicesToRemove = lines.indices.shuffled().take(numToRemove)

            attackedText = lines.filterIndexed { i, _ -> i !in indicesToRemove }
                .joinToString("\n")
        }
        "addLines" -> {
//            attackedText = watermarkedText.replace("\n", "\n\n")
            val countNewLines = (watermarkedText.count { it == '\n' } * percent).toInt().coerceAtLeast(1)
            val lines = watermarkedText.split("\n").toMutableList()
            for (i in 0 until countNewLines) {
                val position = Random.nextInt(0, lines.size + 1) //+1 to allow adding at the end
                lines.add(position, "") //add empty line
            }
            attackedText = lines.joinToString("\n")
        }
        "typos" -> { //change chars
            //introduce random typos
//            val regex = Regex("[ \\u2004\\u2008\\u2009\\u202F\\u205F]+")
            val words = watermarkedText.split(" ").toMutableList()
//            val words = regex.splitToSequence(watermarkedText, 0).filter { it.isNotEmpty() }.toMutableList()
            val numToAdd = (words.size * 0.1).toInt().coerceAtLeast(1)
            val positions = (0..words.size-1).shuffled().take(numToAdd).sortedDescending()
//            for (i in words.indices step 10) { //every 10th word
//                if (words[i].length > 1) {
//                    val charArray = words[i].toCharArray()
//                    val pos = (1 until charArray.size - 1).random() //avoid first and last char
//                    val temp = charArray[pos]
//                    charArray[pos] = charArray[pos - 1]
//                    charArray[pos - 1] = temp
//                    words[i] = String(charArray)
//                }
//            }
            for (pos in positions) {
                //mit RGEEX
                var offset = 0
//                while ((pos + offset) < words.size && words[pos + offset].matches(regex)) {
//                    offset++
//                    println("skip space")
//                }
//                println()
//                if ((pos + offset) >= words.size){
//                    continue
//                }
                if (words[pos+offset].length > 2) {
                    val charArray = words[pos+offset].toCharArray()
                    val wordPos = (1 until charArray.size - 1).random() //avoid first and last char
                    val temp = charArray[wordPos]
                    charArray[wordPos] = charArray[wordPos - 1]
                    charArray[wordPos - 1] = temp
                    words[pos+offset] = String(charArray)
                }
            }
            attackedText = words.joinToString(" ")
        }
//        "changeCase" -> {
//            attackedText = if (watermarkedText == watermarkedText.lowercase()) {
//                watermarkedText.uppercase()
//            } else {
//                watermarkedText.lowercase()
//            }
//        }
        else -> {
            println("Unknown attack type: $attack")
        }
    }
    return attackedText
}