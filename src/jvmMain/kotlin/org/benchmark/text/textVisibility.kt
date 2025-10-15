package org.benchmark.text

import Cover
import WatermarkPropertys
import decodingSnowDocx
import org.apache.commons.text.similarity.HammingDistance
import org.apache.commons.text.similarity.JaroWinklerSimilarity
import org.apache.commons.text.similarity.LevenshteinDistance
import org.benchmark.csv.matchingWatermark
import org.docx4j.openpackaging.packages.WordprocessingMLPackage
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart
import org.docx4j.wml.ObjectFactory
import org.image.PSNRColor
import org.image.padImage
import org.image.ssimColor
import org.master.PythonController.getPythonExecutable
import org.master.decodeInvisibleTags
import org.master.decodeInvisibleTagsDocs
import org.master.decodeSpecialVar
import org.master.decodeUnicodeChars
import org.master.decodeUnicodeInMsWord
import org.master.embedInvisibleTags
import org.master.embedInvisibleTagsDocx
import org.master.embedSpecialVar
import org.master.embedUnicodeInMsWord
import org.master.extractTextFromDocx
import org.master.replaceUnicodeChars
import org.master.stringToBit
import org.master.txt2docx
import org.master.word2pdf
import pdf2png
import round
import snowEmbeddingDocx
import useSnow
import useTRENDDocx
import useTRENDString
import java.io.File
import java.util.Base64
import javax.imageio.ImageIO


fun main() {
    val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 ,.!?"
    val stdWatermark = "Masterarbeit: Maximilia Muster 14.10.25"
    var methods = listOf("snow", "innamark", "unicode", "tags")//, "dsqc")

    val wikiFolder = "src/jvmMain/resources/benchmarking/text"



    //similarityAndExtractionText(wikiFolder, stdWatermark, methods)
    methods = listOf("unicode", "tags", "specialVar","snow","innamark")//, "dsqc")
    similarityAndExtractionWord(wikiFolder, stdWatermark, methods)


}


fun similarityAndExtractionText(folder: String, stdWatermark: String, methods: List<String>) {
    //python setup
    val pythonExecutable = getPythonExecutable()
    val process = ProcessBuilder(pythonExecutable, "src/jvmMain/kotlin/org/benchmark/text/textImagery.py")
        .redirectError(ProcessBuilder.Redirect.INHERIT)
        .start()
    val writer = process.outputStream.bufferedWriter()
    val reader = process.inputStream.bufferedReader()

    val csvFile = File("$folder/txtVisibility/results_text_sim.csv")
    csvFile.writeText("methode,psnr,ssim,charDiff,jaro,leven,hamming\n")

    for (methode in methods) {
        val psnrs = mutableListOf<Double>()
        val ssims = mutableListOf<Double>()
        val charDifferences = mutableListOf<Double>()
        val jaros = mutableListOf<Double>()
        val leven = mutableListOf<Double>()
        val hammings = mutableListOf<Int>()
        var count = 0

        for (file in File(folder).listFiles() ?: emptyArray()) {
            if (file.name.endsWith(".txt", ignoreCase = true)) {
                count++
                val text = file.readText()
                val watermarkedFilePathTxt = "$folder/txtVisibility/${methode}_${file.name.split(".")[0]}_watermarked.txt"
                val watermarkedFilePathPng = "$folder/txtVisibility/${methode}_${file.name.split(".")[0]}_watermarked.png"
                val originalPngPath = "$folder/txtVisibility/${methode}_${file.name.split(".")[0]}_original.png"

                //watermarking
                var result = when (methode) {
                    "snow" -> {
                        val (outputSnow, errorSnow) = useSnow(coverFilePath=file.absolutePath, message=stdWatermark, destinationFilePath=watermarkedFilePathTxt)
                        File(watermarkedFilePathTxt).readText()
                    }
                    "innamark" -> {
                        val innamarkFeedback = useTRENDString(text, stdWatermark)
                        if (innamarkFeedback.status.isWarning){
                            System.err.println("\u001B[31mInnermark Warning: ${innamarkFeedback.getMessage()}\u001B[0m")
                        }
                        innamarkFeedback.value.toString()
                    }
                    "unicode" -> {
                        val tmpRes = replaceUnicodeChars(text, stringToBit(stdWatermark))
                        tmpRes.first
                    }
                    "tags" -> {
                        embedInvisibleTags(text, stdWatermark)
                    }
                    //"dsqc" -> watermarkDSQC(text, stdWatermark, alphabet)
                    else -> text
                }

                // make watermark png
                File(watermarkedFilePathTxt).writeText(result)
                val pathB64_input = Base64.getEncoder().encodeToString(File(watermarkedFilePathTxt).absolutePath.toByteArray(Charsets.UTF_8))
                val pathB64_output = Base64.getEncoder().encodeToString(File(watermarkedFilePathPng).absolutePath.toByteArray(Charsets.UTF_8))
                writer.write("$pathB64_input $pathB64_output\n")
                writer.flush()

                val response = reader.readLine()
                if (response.contains("ERROR")) {
                    println("Error from Python script: $response")
                    println("Breaking file: ${watermarkedFilePathTxt}")
                    break
                }

                //make origianl png
                File(watermarkedFilePathTxt).writeText(result)
                val pathB64_orig_input = Base64.getEncoder().encodeToString(file.absolutePath.toByteArray(Charsets.UTF_8))
                val pathB64_orig_output = Base64.getEncoder().encodeToString(File(originalPngPath).absolutePath.toByteArray(Charsets.UTF_8))
                writer.write("$pathB64_orig_input $pathB64_orig_output\n")
                writer.flush()

                val response2 = reader.readLine()
                if (response2.contains("ERROR")) {
                    println("Error from Python script: $response2")
                    println("Breaking file: ${file.path}")
                    break
                }


                //extraction
                val extractedWatermark = File(watermarkedFilePathTxt).readText()
                val tmpFilePath = "$folder/txtVisibility/${methode}_${file.name.split(".")[0]}_extracted.txt"
                val reconWatermark = when (methode) {
                    "snow" -> {
                        useSnow(coverFilePath=watermarkedFilePathTxt, destinationFilePath=tmpFilePath)
                        File(tmpFilePath).readText()
                    }
                    "innamark" -> {
                        val feedback = useTRENDString(extractedWatermark)
                        feedback.second
                    }
                    "unicode" -> {
                        decodeUnicodeChars(extractedWatermark)
                    }
                    "tags" -> {
                        decodeInvisibleTags(extractedWatermark)
                    }
                    //"dsqc" -> watermarkDSQC(text, stdWatermark, alphabet)
                    else -> text
                }
                if (reconWatermark == "No detection") {
                    println("Trendline hat nix gefunden")
                }
                File(tmpFilePath).delete()
                println("$methode: $reconWatermark")

                //evaluation
                //cover similarity
                var origBuf = ImageIO.read(File(originalPngPath))
                var watermarkedBuf = ImageIO.read(File(watermarkedFilePathPng))
                val width = maxOf(origBuf.width, watermarkedBuf.width)
                val height = maxOf(origBuf.height, watermarkedBuf.height)
                origBuf = padImage(origBuf, width, height)
                watermarkedBuf = padImage(watermarkedBuf, width, height)
                val psnr = PSNRColor(origBuf, watermarkedBuf)
                val ssim = ssimColor(origBuf, watermarkedBuf)
                //watermark similarity
                val sameChars = matchingWatermark(stdWatermark, reconWatermark)/stdWatermark.length.toDouble()
                val jaro = JaroWinklerSimilarity().apply(stdWatermark, reconWatermark)
                var hamming = stdWatermark.length
                try {
                    hamming = HammingDistance().apply(stdWatermark, reconWatermark) //same string len
                } catch (e: Exception) { //ignore
                }
                val levenshteinDistance = LevenshteinDistance().apply(stdWatermark, reconWatermark)
                val levenshteinSimilarity = 1.0 - levenshteinDistance.toDouble() / maxOf(stdWatermark.length, reconWatermark.length)

                psnrs.add(psnr)
                ssims.add(ssim)
                charDifferences.add(sameChars)
                jaros.add(jaro)
                hammings.add(hamming)
                leven.add(levenshteinSimilarity)
            }
        }
        val line = "$methode,${round(psnrs.average(),3)},${round(ssims.average(),3)}," +
                "${round(charDifferences.average(),3)},${round(jaros.average(),3)},${round(leven.average(),3)}," +
                "${hammings.average()}\n"
        csvFile.appendText(line)
    }
    writer.write("exit\n")
    writer.flush()
    process.waitFor()
}

fun txt2docx2(content: String, output: String): String {
    // Neues Word-Dokument erzeugen
    val wordMLPackage = WordprocessingMLPackage.createPackage()
    val mainDocumentPart: MainDocumentPart = wordMLPackage.mainDocumentPart
    val factory = ObjectFactory()

    // Content in Absätze aufteilen (Zeilenumbrüche berücksichtigen)
    val paragraphs = content.split("\n")

    for (line in paragraphs) {
        val p = factory.createP()
        val r = factory.createR()
        val t = factory.createText()
        t.value = line
        r.content.add(t)
        p.content.add(r)
        mainDocumentPart.content.add(p)
    }

    // Datei speichern
    val file = File(output)
    wordMLPackage.save(file)

    return file.absolutePath
}

fun similarityAndExtractionWord(folder: String, stdWatermark: String, methods: List<String>) {
    val csvFile = File("$folder/wordVisibility/results_text_sim.csv")
    csvFile.writeText("methode,psnr,ssim,charDiff,jaro,leven,hamming\n")

    for (methode in methods) {
        val psnrs = mutableListOf<Double>()
        val ssims = mutableListOf<Double>()
        val charDifferences = mutableListOf<Double>()
        val jaros = mutableListOf<Double>()
        val leven = mutableListOf<Double>()
        val hammings = mutableListOf<Int>()
        println(methode)

        for (file in File(folder).listFiles() ?: emptyArray()) {
            if (file.name.endsWith(".txt", ignoreCase = true)) {
                val text = file.readText()
                val originalFilePathDocx = "$folder/wordVisibility/${file.name.split(".")[0]}_original.docx"
                val watermarkedFilePathDocx = "$folder/wordVisibility/${methode}_${file.name.split(".")[0]}_watermarked.docx"
                val watermarkedFilePathTmp = "$folder/wordVisibility/${methode}_${file.name.split(".")[0]}_watermarked.pdf"
                val originalPngPath = "$folder/wordVisibility/${methode}_${file.name.split(".")[0]}_original.png"
                txt2docx2(text, originalFilePathDocx) //make word file with cover text
                val dummyCover = Cover(FileType.Docx)
                dummyCover.coverFile = File(originalFilePathDocx)
                dummyCover.coverString = text
                val dummyWatermark = WatermarkPropertys(stdWatermark)

                //watermarking
                var result = when (methode) {
                    "snow" -> {
                        File("$folder/wordVisibility/snowEmpty.txt").createNewFile()
                        File("$folder/wordVisibility/snowtmp.txt").createNewFile()
                        useSnow(
                            watermarkFilePath = null,
                            //password = ,
                            message = stdWatermark,
                            //compression = ,
                            lineLength = 80,
                            coverFilePath = "$folder/wordVisibility/snowEmpty.txt",
                            destinationFilePath = "$folder/wordVisibility/snowtmp.txt"
                        )
                        val snowCover = snowEmbeddingDocx(File("$folder/wordVisibility/snowtmp.txt").absolutePath, dummyCover,30, output = watermarkedFilePathDocx)
                        snowCover.watermarkedCoverString = extractTextFromDocx(snowCover.watermarkedCoverFile.absolutePath)
                        snowCover.watermarkedCoverString
                    }
                    "innamark" -> {
                        val innamarkFeedback = useTRENDDocx(dummyCover, dummyWatermark, skip = 3, output = watermarkedFilePathDocx)
                        innamarkFeedback.watermarkedCoverString
                    }
                    "unicode" -> {
                        val tmpRes = embedUnicodeInMsWord(originalFilePathDocx, stdWatermark, true, output = watermarkedFilePathDocx)

                    }
                    "tags" -> {
                        embedInvisibleTagsDocx(originalFilePathDocx, stdWatermark, overwrite =watermarkedFilePathDocx)
                    }
                    "specialVar" -> {
                        embedSpecialVar(originalFilePathDocx, stdWatermark, output=watermarkedFilePathDocx)
                    }
                    //"dsqc" -> watermarkDSQC(text, stdWatermark, alphabet)
                    else -> text
                }
                println("encoding fertig")
                //extraction
                val extractedWatermark = extractTextFromDocx(watermarkedFilePathDocx)
                dummyCover.watermarkedCoverFile = File(watermarkedFilePathDocx)
                dummyCover.watermarkedCoverString = extractedWatermark
                dummyCover.watermarkedCoverFileType = FileType.Docx
                val tmpFilePath = "$folder/wordVisibility/${methode}_${file.name.split(".")[0]}_extracted.txt"
                val reconWatermark = when (methode) {
                    "snow" -> {
                        decodingSnowDocx(watermarkedFilePathDocx, tmpFilePath)
                        File(tmpFilePath).readText()
                    }
                    "innamark" -> {
                        val feedback = useTRENDDocx(dummyCover)
                        feedback.second
                    }
                    "unicode" -> {
                        val tmp = decodeUnicodeInMsWord(watermarkedFilePathDocx)
                        File(tmp).readText()
                    }
                    "tags" -> {
                        decodeInvisibleTagsDocs(watermarkedFilePathDocx)
                    }
                    "specialVar" -> {
                        decodeSpecialVar(watermarkedFilePathDocx)
                    }
                    //"dsqc" -> watermarkDSQC(text, stdWatermark, alphabet)
                    else -> text
                }
                if (reconWatermark == "No detection") {
                    println("Trendline hat nix gefunden")
                }
                File(tmpFilePath).delete()
                println("$methode: $reconWatermark")
                //evaluation
                //cover similarity
                var tmpPDF = word2pdf(watermarkedFilePathDocx, watermarkedFilePathTmp)
                val origTmpPDF = word2pdf(originalFilePathDocx, originalFilePathDocx.replace("docx", "pdf"))
                val tmpPNG = pdf2png(watermarkedFilePathTmp, "$folder/wordVisibility/watermarkedPngs")
                val originalTmpPNG = pdf2png(originalFilePathDocx.replace("docx", "pdf"), "$folder/wordVisibility/originalPngs")
                var origBuf = ImageIO.read(File("$folder/wordVisibility/originalPngs/page_01.png"))
                var watermarkedBuf = ImageIO.read(File("$folder/wordVisibility/watermarkedPngs/page_01.png"))

                val width = maxOf(origBuf.width, watermarkedBuf.width)
                val height = maxOf(origBuf.height, watermarkedBuf.height)
                origBuf = padImage(origBuf, width, height)
                watermarkedBuf = padImage(watermarkedBuf, width, height)

                val psnr = PSNRColor(origBuf, watermarkedBuf)
                val ssim = ssimColor(origBuf, watermarkedBuf)
                //watermark similarity
                val sameChars = matchingWatermark(stdWatermark, reconWatermark)/stdWatermark.length.toDouble()
                val jaro = JaroWinklerSimilarity().apply(stdWatermark, reconWatermark)
                var hamming = stdWatermark.length
                try {
                    hamming = HammingDistance().apply(stdWatermark, reconWatermark) //same string len
                } catch (e: Exception) { //ignore
                }
                val levenshteinDistance = LevenshteinDistance().apply(stdWatermark, reconWatermark)
                val levenshteinSimilarity = 1.0 - levenshteinDistance.toDouble() / maxOf(stdWatermark.length, reconWatermark.length)

                psnrs.add(psnr)
                ssims.add(ssim)
                charDifferences.add(sameChars)
                jaros.add(jaro)
                hammings.add(hamming)
                leven.add(levenshteinSimilarity)
            }
        }
        val line = "$methode,${round(psnrs.average(),3)},${round(ssims.average(),3)}," +
                "${round(charDifferences.average(),3)},${round(jaros.average(),3)},${round(leven.average(),3)}," +
                "${hammings.average()}\n"
        csvFile.appendText(line)
    }
}
