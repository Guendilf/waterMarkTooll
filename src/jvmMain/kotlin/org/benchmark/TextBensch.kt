package org.benchmark

import Cover
import PSNRGray
import WatermarkPropertys
import decodingSnowDocx
import org.image.compute_SSIM_Grey
import org.image.image2channel
import org.image.toGray
import org.jfree.chart.ChartFactory
import org.jfree.chart.JFreeChart
import org.jfree.chart.plot.CategoryPlot
import org.jfree.data.category.DefaultCategoryDataset
import org.master.embedSpecialVar
import org.master.embedUnicodeInMsWord
import org.master.word2pdf
import pdf2png
import snowEmbeddingDocx
import useSnow
import useTRENDDocx
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.jfree.chart.ChartPanel
import org.jfree.chart.ChartUtils
import org.jfree.chart.axis.CategoryLabelPositions
import org.jfree.chart.renderer.category.LineAndShapeRenderer
import org.master.decodeInvisibleTags
import org.master.decodeInvisibleTagsDocs
import org.master.decodeSpecialVar
import org.master.decodeUnicodeChars
import org.master.decodeUnicodeInMsWord
import org.master.embedInvisibleTagsDocx
import org.master.extractAllTextFromPDF
import useTRENDString
import javax.swing.JFrame

//=lorem(9,6)

fun subtractImages(img1: BufferedImage, img2: BufferedImage): BufferedImage {
    val width = img1.width
    val height = img1.height
    val result = BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel1 = img1.getRGB(x, y) and 0xFF
            val pixel2 = img2.getRGB(x, y) and 0xFF
            val diff = (pixel1 - pixel2).coerceIn(0, 255)
            val rgb = (diff shl 16) or (diff shl 8) or diff
            result.setRGB(x, y, rgb)
        }
    }
    return result
}

fun main() {
//    println("4:\u2004 8:\u2008 9:\u2009 2f:\u202F, 5f:\u205F") // Three-Per-Em Space
//    fontVisibility()
    fontVisibilityPSNR()

//    val screenshots = "src/jvmMain/resources/benchmarking/text"
//    var dir = File(screenshots+"/screenshots")
//    var originalImages = dir.listFiles { file -> file.extension == "png" } ?: arrayOf()
//    originalImages.forEach { println(it.name) }
//    println()
//
//    dir = File(screenshots+"/snow/screenshots")
//    var imgList = dir.listFiles { file -> file.extension == "png" } ?: arrayOf()
//    imgList.forEach { println(it.name) }
//    println()
//
//    dir = File(screenshots+"/specialVars/screenshots")
//    imgList = dir.listFiles { file -> file.extension == "png" } ?: arrayOf()
//    imgList.forEach { println(it.name) }
//    println()
//
//    dir = File(screenshots+"/trendline/screenshots")
//    imgList = dir.listFiles { file -> file.extension == "png" } ?: arrayOf()
//    imgList.forEach { println(it.name) }
//    println()
//
//    dir = File(screenshots+"/unicode/screenshots")
//    imgList = dir.listFiles { file -> file.extension == "png" } ?: arrayOf()
//    imgList.forEach { println(it.name) }
//    println()
//
//    val fonts = listOf("aptos", "arial", "book antiqua", "calibri", "cambria math", "computer modern", "garamond", "georgia", "helvetica",
//        "ms sans sarif", "open sans", "times new roman", "verdana")

    //from pdf
//    val watermarkFilepath = "src/jvmMain/resources/watermark.txt"
//    val watermarkText = File(watermarkFilepath).readText()
//    val pdfPath = "src/jvmMain/resources/benchmarking/text/trendline/aptosWatermarkedTrendline.pdf"
//    val text = extractAllTextFromPDF(pdfPath)
//    val (s, extract) = useTRENDString(text)
//    //from word
//    val coverRec = Cover(FileType.Docx)
//    coverRec.watermarkedCoverFile = File("src/jvmMain/resources/benchmarking/text/trendline/aptosWatermarkedTrendline.docx")
//    coverRec.watermarkedCoverFileType = FileType.Docx
//    val (result, textDoc) = useTRENDDocx(coverRec)
//    println("soll: $watermarkText")
//    println("ist aus PDF : $extract")
//    println("ist aus docx: $textDoc")
//
//
//    //extract from Unicode
//    val textUnicodeDocx = decodeUnicodeInMsWord("src/jvmMain/resources/benchmarking/text/unicode/aptosWatermarkedUnicode.docx")
//    val rawTextPDF = extractAllTextFromPDF("src/jvmMain/resources/benchmarking/text/unicode/aptosWatermarkedUnicode.pdf")
//    val textUnicodePDF = decodeUnicodeChars(rawTextPDF)
//    println()
//    println("ist aus Docx : ${File(textUnicodeDocx).readText()}")
//    println("ist aus PDF: $textUnicodePDF")

    println("fertig")
}

fun fontVisibility(){
    val coverFilepath = "src/jvmMain/resources/benchmarking/text/fonts/"
    val watermarkFilepath = "src/jvmMain/resources/watermark.txt"
    val screenshots = "src/jvmMain/resources/benchmarking/text"
    val watermarkText = File(watermarkFilepath).readText()

    // selection based on https://www.designyourway.net/de/schriftarten-fuer-professionelle-dokumente/
    //https://medium.com/design-bootcamp/top-10-best-fonts-to-use-in-microsoft-word-968defb3396e
    val fonts = listOf("aptos", "arial", "calibri", "cambria math", "computer modern", "garamond", "georgia", "helvetica",
        "ms sans sarif", "open sans", "times new roman", "verdana", "book antiqua")


    var docDir = coverFilepath
    var screenshotDir = docDir + "/screenshots/"
    for (font in fonts){
        break
        val embeddedPath = "$docDir$font.docx"
        if (File("$docDir$font.pdf").exists()) continue
        val pdfPath = word2pdf(embeddedPath)
        pdf2png(pdfPath, screenshotDir, "${font}_")
        println("$font fertig")
    }

    println("------------- originale PDFs fertig -------------")

    // --------------------------------Unicodes
    docDir = coverFilepath + "unicode/"
    screenshotDir = "$docDir/screenshots/"
    if (!File(docDir).exists()) {
        File(docDir).mkdirs()
    }
    var extractedFile = File(docDir+"extracted.txt")
    extractedFile.bufferedWriter().use { writer ->
        for (font in fonts) {
            val unicodePath = embedUnicodeInMsWord("$coverFilepath$font.docx", watermarkText, true) // ...Watermarked.
            val embeddedPath = docDir + unicodePath.substringAfterLast("/")
            File(embeddedPath)
            File(unicodePath).renameTo(File(embeddedPath))
            val pdfPath = word2pdf(embeddedPath)
            pdf2png(pdfPath, screenshotDir, "${font}_")
            val pdfExtracted = decodeUnicodeChars(extractAllTextFromPDF(pdfPath))
            val wordExtracted = decodeUnicodeInMsWord(embeddedPath)
            writer.write(font)
            writer.newLine()
            writer.write("pdf: $pdfExtracted\n")
            writer.write("word: ${File(wordExtracted).readText()}\n")
            writer.newLine()
            File(wordExtracted).delete()
            println("$font fertig")
        }
    }

    println("------------- Unicode PDFs fertig -------------")

    // --------------------------------special Vars
    docDir = coverFilepath + "specialVars/"
    screenshotDir = "$docDir/screenshots/"
    if (!File(docDir).exists()) {
        File(docDir).mkdirs()
    }
    extractedFile = File(docDir+"extracted.txt")
    extractedFile.bufferedWriter().use { writer ->
        for (font in fonts) {
            val specialPath =
                embedSpecialVar("$coverFilepath$font.docx", watermarkText, repeat = true) // ...Watermarked.
            val embeddedPath = docDir + specialPath.substringAfterLast("/")
            File(specialPath).renameTo(File(embeddedPath))
            val pdfPath = word2pdf(embeddedPath)
            pdf2png(pdfPath, screenshotDir, "${font}_")
            val pdfExtracted = "GEHT NICHT!"
            val wordExtracted = decodeSpecialVar(embeddedPath)
            writer.write(font)
            writer.newLine()
            writer.write("pdf: $pdfExtracted\n")
            writer.write("word: $wordExtracted\n")
            writer.newLine()
            println("$font fertig")
        }
    }

    println("------------- Special Vars PDFs fertig -------------")

    // --------------------------------invisible Tags

    docDir = coverFilepath + "unicodeTag/"
    screenshotDir = "$docDir/screenshots/"
    if (!File(docDir).exists()) {
        File(docDir).mkdirs()
    }
    extractedFile = File(docDir+"extracted.txt")
    extractedFile.bufferedWriter().use { writer ->
        for (font in fonts) {
            val wordWatermarkedPath = "$docDir$font.docx"
            val unicodeTagPath =
                embedInvisibleTagsDocx("$coverFilepath$font.docx", watermarkText, overwrite = wordWatermarkedPath)

            val pdfPath = word2pdf(wordWatermarkedPath)
            pdf2png(pdfPath, screenshotDir, "${font}_")

            val pdfExtracted = decodeInvisibleTags(extractAllTextFromPDF(pdfPath))
            val wordExtracted = decodeInvisibleTagsDocs(wordWatermarkedPath)
            writer.write(font)
            writer.newLine()
            writer.write("pdf: $pdfExtracted\n")
            writer.write("word: $wordExtracted\n")
            writer.newLine()
            println("$font fertig")
        }
    }
    println("------------- Unicode Tags PDFs fertig -------------")


    // --------------------------------Snow
    var snowTokenFilepath = "src/jvmMain/resources/benchmarking/"
    val tmpFile = File("src/jvmMain/resources/benchmarking/snowTmp.txt")
    tmpFile.createNewFile() //make new empty file
    snowTokenFilepath += "snowWatermarkContent.txt"

    useSnow(
        message = watermarkText,
        lineLength = 80,
        coverFilePath = tmpFile.path,
        destinationFilePath = snowTokenFilepath
    )

    docDir = coverFilepath + "snow/"
    screenshotDir = "$docDir/screenshots/"
    if (!File(docDir).exists()) {
        File(docDir).mkdirs()
    }
    extractedFile = File(docDir+"extracted.txt")
    extractedFile.bufferedWriter().use { writer ->
        for (font in fonts) {
            val tmpCover = Cover(FileType.Docx)
            tmpCover.coverFile = File("$coverFilepath$font.docx")
            val snowCover = snowEmbeddingDocx(snowTokenFilepath, tmpCover) //  watermarkedSnow.
            val embeddedPath = docDir + font + "WatermarkedSnow.docx"
            (snowCover.watermarkedCoverFile).renameTo(File(embeddedPath))
            val pdfPath = word2pdf(embeddedPath)
            pdf2png(pdfPath, screenshotDir, "${font}_")

            val snowTmpReceiveFile = docDir+font+"tmp.txt"
            val snowTmpSentFile = docDir+font+"tmp1.txt"
            File(snowTmpSentFile).writeText(extractAllTextFromPDF(pdfPath))
            val pdfExtracted = useSnow(
                coverFilePath = snowTmpSentFile,
                destinationFilePath = snowTmpReceiveFile,
            )
            try{
                File(snowTmpReceiveFile).delete()
                File(snowTmpSentFile).delete()
            }catch (e: Exception){}

            val wordExtracted = decodingSnowDocx(embeddedPath, docDir+font+"tmp.txt")
            try{
                File(snowTmpReceiveFile).delete()
            }catch (e: Exception){}
            writer.write(font)
            writer.newLine()
            writer.write("pdf: $pdfExtracted\n")
            writer.write("word: $wordExtracted\n")
            writer.newLine()
            println("$font fertig")
        }
    }

    tmpFile.delete()
    File(snowTokenFilepath).delete()

    println("------------- Snow PDFs fertig -------------")

    // --------------------------------Trendline
    docDir = coverFilepath + "trendline/"
    screenshotDir = "$docDir/screenshots/"
    if (!File(docDir).exists()) {
        File(docDir).mkdirs()
    }
    extractedFile = File(docDir+"extracted.txt")
    extractedFile.bufferedWriter().use { writer ->
        for (font in fonts) {
            val tmpCover = Cover(FileType.Docx)
            try {
                tmpCover.coverFile = File("$coverFilepath$font.docx")
                val tmpWatermarkProp = WatermarkPropertys(watermarkText)
                val trendlinePath = useTRENDDocx(tmpCover, tmpWatermarkProp) // ...Watermarked.
                val embeddedPath = docDir + font + "WatermarkedTrendline.docx"
                (trendlinePath.watermarkedCoverFile).renameTo(File(embeddedPath))
                val pdfPath = word2pdf(embeddedPath)
                pdf2png(pdfPath, screenshotDir, "${font}_")

                val (status1, pdfExtracted) = useTRENDString(extractAllTextFromPDF(pdfPath))
                val wordCover = Cover(FileType.Docx)
                wordCover.watermarkedCoverFileType = FileType.Docx
                wordCover.watermarkedCoverFile = File(embeddedPath)
                val (status2, wordExtracted) = useTRENDDocx(wordCover)
                writer.write(font)
                writer.newLine()
                writer.write("pdf: $pdfExtracted\n")
                writer.write("word: $wordExtracted\n")
                writer.newLine()
            } catch (e: Exception) {
                println()
                println(font)
                println(tmpCover.coverFile.path)
                println(docDir + font + "WatermarkedTrendline.docx")
                println(e.printStackTrace().toString())
            }
            println("$font fertig")
        }
    }

    println("------------- Trendline PDFs fertig -------------")

    println("fertig")
}

fun fontVisibilityPSNR(){
    val fonts = listOf("aptos", "arial", "book antiqua", "calibri", "cambria math", "computer modern", "garamond", "georgia", "helvetica",
        "ms sans sarif", "times new roman", "verdana")

    val originalScreenshots = "src/jvmMain/resources/benchmarking/text/fonts/screenshots"
    val snowImgsDir = "src/jvmMain/resources/benchmarking/text/fonts/snow/screenshots"
    val specialVarsImgsDir = "src/jvmMain/resources/benchmarking/text/fonts/specialVars/screenshots"
    val trendlineImgsDir = "src/jvmMain/resources/benchmarking/text/fonts/trendline/screenshots"
    val unicodeImgsDir = "src/jvmMain/resources/benchmarking/text/fonts/unicode/screenshots"
    val unicodeTagImgsDir = "src/jvmMain/resources/benchmarking/text/fonts/unicodeTag/screenshots"

    val dir = File(originalScreenshots)
    val originalImages = dir.listFiles { file -> file.extension == "png" } ?: arrayOf()

    val snowImages = File(snowImgsDir).listFiles { file -> file.extension == "png" } ?: arrayOf()
    val specialVarsImages = File(specialVarsImgsDir).listFiles { file -> file.extension == "png" } ?: arrayOf()
    val trendlineImages = File(trendlineImgsDir).listFiles { file -> file.extension == "png" } ?: arrayOf()
    val unicodeImages = File(unicodeImgsDir).listFiles { file -> file.extension == "png" } ?: arrayOf()
    val unicodeTagImages = File(unicodeTagImgsDir).listFiles { file -> file.extension == "png" } ?: arrayOf()


    if (!File(snowImgsDir.substringBeforeLast("/")+"/difference").exists()) { //"$outputDir"/pdfScreenshots"
        File(snowImgsDir.substringBeforeLast("/")+"/difference").mkdirs() // Erstellt den Ordner und alle übergeordneten Ordner, falls erforderlich
    }
    if (!File(specialVarsImgsDir.substringBeforeLast("/")+"/difference").exists()) {
        File(specialVarsImgsDir.substringBeforeLast("/")+"/difference").mkdirs()
    }
    if (!File(trendlineImgsDir.substringBeforeLast("/")+"/difference").exists()) {
        File(trendlineImgsDir.substringBeforeLast("/")+"/difference").mkdirs()
    }
    if (!File(unicodeImgsDir.substringBeforeLast("/")+"/difference").exists()) {
        File(unicodeImgsDir.substringBeforeLast("/")+"/difference").mkdirs()
    }
    if (!File(unicodeTagImgsDir.substringBeforeLast("/")+"/difference").exists()) {
        File(unicodeTagImgsDir.substringBeforeLast("/")+"/difference").mkdirs()
    }

    val PSNRUnicode = mutableListOf<Double>()
    val SSIMUnicode = mutableListOf<Double>()
    val pHashUnicode = mutableListOf<Double>()
    val dHashUnicode = mutableListOf<Double>()
    //val hashSim =

    val PSNRUnicodeTag = mutableListOf<Double>()
    val SSIMUnicodeTag = mutableListOf<Double>()
    val pHashUnicodeTag = mutableListOf<Double>()
    val dHashUnicodeTag = mutableListOf<Double>()

    val PSNRSpecial = mutableListOf<Double>()
    val SSIMSpecial = mutableListOf<Double>()
    val pHashSpecial = mutableListOf<Double>()
    val dHashSpecial = mutableListOf<Double>()

    val PSNRSnow = mutableListOf<Double>()
    val SSIMSnow = mutableListOf<Double>()
    val pHashSnow = mutableListOf<Double>()
    val dHashSnow = mutableListOf<Double>()

    val PSNRTrendline = mutableListOf<Double>()
    val SSIMTrendline = mutableListOf<Double>()
    val pHashTrendline = mutableListOf<Double>()
    val dHashTrendline = mutableListOf<Double>()

    var fontPosition = 0
    for (img in originalImages) {
        if (img.name.contains("open sans")) continue

        val snowImg = snowImages.find { it.name.contains(fonts[fontPosition]+"_page_01") }
        val specialImg = specialVarsImages.find { it.name.contains(fonts[fontPosition]+"_page_01") }
        val trendlineImg = trendlineImages.find { it.name.contains(fonts[fontPosition]+"_page_01") }
        val unicodeImg = unicodeImages.find { it.name.contains(fonts[fontPosition]+"_page_01") }
        val unicodeTagImg = unicodeTagImages.find { it.name.contains(fonts[fontPosition]+"_page_01") }

        val bufImage: BufferedImage = ImageIO.read(img)
        val originalImgPage = image2channel(bufImage).toGray()

        var bufWatermark = ImageIO.read(snowImg)
        var watermarkedImgPage = image2channel(bufWatermark).toGray()
        var diffBuf = subtractImages(bufImage, bufWatermark)
        ImageIO.write(diffBuf, "png", File("src/jvmMain/resources/benchmarking/text/fonts/snow/difference/${snowImg!!.name}"))
        var psnr = PSNRGray(originalImgPage.channel1, watermarkedImgPage.channel1)
        var ssim = compute_SSIM_Grey(originalImgPage.channel1, watermarkedImgPage.channel1)
        //var (pHash, dHash) = imageHashBenchmark(img.path, snowImg.path)
//        var kombi = ImageHash.compute(originalImgPage.channel1, watermarkedImgPage.channel1)
//        var pHash = kombi.first
//        var dHash = kombi.second
        //var hashAnalyse = ImageHash.analyze(originalImgPage.channel1, watermarkedImgPage.channel1)
        PSNRSnow.add(psnr)
        SSIMSnow.add(ssim)
//        pHashSnow.add(pHash)
//        dHashSnow.add(dHash)

        bufWatermark = ImageIO.read(specialImg)
        watermarkedImgPage = image2channel(bufWatermark).toGray()
        diffBuf = subtractImages(bufImage, bufWatermark)
        ImageIO.write(diffBuf, "png", File("src/jvmMain/resources/benchmarking/text/fonts/specialVars/difference/${specialImg!!.name}"))
        psnr = PSNRGray(originalImgPage.channel1, watermarkedImgPage.channel1)
        ssim = compute_SSIM_Grey(originalImgPage.channel1, watermarkedImgPage.channel1)
//        kombi = ImageHash.compute(originalImgPage.channel1, watermarkedImgPage.channel1)
//        pHash = kombi.first
//        dHash = kombi.second
        PSNRSpecial.add(psnr)
        SSIMSpecial.add(ssim)
//        pHashSpecial.add(pHash)
//        dHashSpecial.add(dHash)

        try {
            bufWatermark = ImageIO.read(trendlineImg)
            watermarkedImgPage = image2channel(bufWatermark).toGray()
            diffBuf = subtractImages(bufImage, bufWatermark)
            ImageIO.write(
                diffBuf,
                "png",
                File("src/jvmMain/resources/benchmarking/text/fonts/trendline/difference/${trendlineImg!!.name}")
            )
            psnr = PSNRGray(originalImgPage.channel1, watermarkedImgPage.channel1)
            ssim = compute_SSIM_Grey(originalImgPage.channel1, watermarkedImgPage.channel1)
//            kombi = ImageHash.compute(originalImgPage.channel1, watermarkedImgPage.channel1)
//            pHash = kombi.first
//            dHash = kombi.second
//            pHashTrendline.add(pHash)
//            dHashTrendline.add(dHash)
            PSNRTrendline.add(psnr)
            SSIMTrendline.add(ssim)
        }catch (e:Exception){
            println("Trendline Image not found for ${fonts[fontPosition]}: ${e.message}")
            PSNRTrendline.add(0.0)
            SSIMTrendline.add(0.0)
            pHashTrendline.add(0.0)
            dHashTrendline.add(0.0)
        }

        bufWatermark = ImageIO.read(unicodeImg)
        watermarkedImgPage = image2channel(bufWatermark).toGray()
        diffBuf = subtractImages(bufImage, bufWatermark)
        ImageIO.write(diffBuf, "png", File("src/jvmMain/resources/benchmarking/text/fonts/unicode/difference/${unicodeImg!!.name}"))
        psnr = PSNRGray(originalImgPage.channel1, watermarkedImgPage.channel1)
        ssim = compute_SSIM_Grey(originalImgPage.channel1, watermarkedImgPage.channel1)
//        kombi = ImageHash.compute(originalImgPage.channel1, watermarkedImgPage.channel1)
//        pHash = kombi.first
//        dHash = kombi.second
//        pHashUnicode.add(pHash)
//        dHashUnicode.add(dHash)
        PSNRUnicode.add(psnr)
        SSIMUnicode.add(ssim)


        bufWatermark = ImageIO.read(unicodeTagImg)
        watermarkedImgPage = image2channel(bufWatermark).toGray()
        diffBuf = subtractImages(bufImage, bufWatermark)
        ImageIO.write(diffBuf, "png", File("src/jvmMain/resources/benchmarking/text/fonts/unicodeTag/difference/${unicodeTagImg!!.name}"))
        psnr = PSNRGray(originalImgPage.channel1, watermarkedImgPage.channel1)
        ssim = compute_SSIM_Grey(originalImgPage.channel1, watermarkedImgPage.channel1)
//        kombi = ImageHash.compute(originalImgPage.channel1, watermarkedImgPage.channel1)
//        pHash = kombi.first
//        dHash = kombi.second
//        pHashUnicodeTag.add(pHash)
//        dHashUnicodeTag.add(dHash)
        PSNRUnicodeTag.add(psnr)
        SSIMUnicodeTag.add(ssim)

        fontPosition++

    }
    println("PSNR Unicode: $PSNRUnicode")
    println("PSNR UnicodeTag: $PSNRUnicodeTag")
    println("PSNR Special Vars: $PSNRSpecial")
    println("PSNR Snow: $PSNRSnow")
    println("PSNR Trendline: $PSNRTrendline")
    /**
     * PSNR Unicode: [11.16021612495423, 10.557608217337693, 11.469046052126474, 11.272720759308276, 11.355600376707216, 12.5746234251865, 13.117680149372381, 10.988368783836819, 9.62148113062862, 10.973292764796339, 11.848821579954233, 10.281986098955528]
     * PSNR UnicodeTag: [10.81797221034286, 10.344528215467243, 11.476050578006125, 10.803354291006249, 10.712193058350941, 11.744427108519401, 12.909698473566937, 10.152435184043915, 9.733574217572286, 10.456208095006929, 11.424504555829653, 9.478721503880141]
     * PSNR Special Vars: [14.24610144325909, 12.972686309041123, 63.12395075119039, 16.617373134916757, 18.862054194556876, 19.247991483927702, 40.69816743444777, 58.61264980315334, 12.88452178161817, 59.55767228186509, 22.757485434655493, 20.236001425703197]
     * PSNR Snow: [Infinity, Infinity, Infinity, 12.207921384979318, Infinity, Infinity, 13.930618512448568, Infinity, Infinity, Infinity, 12.54929250592971, 11.022220953009736]
     * PSNR Trendline: [11.329498490045548, 10.512232279526092, 12.475271236832796, 11.950420181677321, 11.815300850573987, 13.32354784619303, 12.968749913928736, 10.505979093555364, 10.4651131204072, 10.956841210173023, 12.765813600785677, 10.1926082006505]
     * PSNR erstellt
     * SSIM erstellt
     * pHash erstellt
     * dHash erstellt
     */

    // replace infinity values with max values of all PSNR values
    val allValues = PSNRUnicode + PSNRSpecial + PSNRSnow + PSNRTrendline
    val maxValue = allValues.filter { it.isFinite() }.maxOrNull() ?: 0.0
    for (i in PSNRUnicode.indices) {
        if (!PSNRUnicode[i].isFinite()) PSNRUnicode[i] = maxValue
        if (!PSNRUnicodeTag[i].isFinite()) PSNRUnicodeTag[i] = maxValue
        if (!PSNRSpecial[i].isFinite()) PSNRSpecial[i] = maxValue
        if (!PSNRSnow[i].isFinite()) PSNRSnow[i] = maxValue
        if (!PSNRTrendline[i].isFinite()) PSNRTrendline[i] = maxValue
    }

    plottingFonts(fonts, PSNRUnicode, PSNRUnicodeTag, PSNRSpecial, PSNRSnow, PSNRTrendline, "PSNR")
    plottingFonts(fonts, SSIMUnicode, SSIMUnicodeTag, SSIMSpecial, SSIMSnow, SSIMTrendline, "SSIM")
    plottingFonts(fonts, pHashUnicode, pHashUnicodeTag, pHashSpecial, pHashSnow, pHashTrendline, "pHash")
    plottingFonts(fonts, dHashUnicode, dHashUnicodeTag, dHashSpecial, dHashSnow, dHashTrendline, "dHash")

    val csvFile = File("src/jvmMain/resources/benchmarking/text/fonts/metrics_results.csv")
    csvFile.printWriter().use { out ->
        // Kopfzeile
        out.println("Font,Method,PSNR,SSIM,pHash,dHash")

        // Alle Methoden mit zugehörigen Listen bündeln
        val methods = listOf(
            "Unicode" to listOf(PSNRUnicode, SSIMUnicode, pHashUnicode, dHashUnicode),
            "UnicodeTag" to listOf(PSNRUnicodeTag, SSIMUnicodeTag, pHashUnicodeTag, dHashUnicodeTag),
            "SpecialVars" to listOf(PSNRSpecial, SSIMSpecial, pHashSpecial, dHashSpecial),
            "Snow" to listOf(PSNRSnow, SSIMSnow, pHashSnow, dHashSnow),
            "Trendline" to listOf(PSNRTrendline, SSIMTrendline, pHashTrendline, dHashTrendline)
        )

        // Für jedes Font alle Methodenwerte ausgeben
        for (i in fonts.indices) {
            val font = fonts[i]
            for ((methodName, values) in methods) {
                val psnr = values[0].getOrNull(i) ?: 0.0
                val ssim = values[1].getOrNull(i) ?: 0.0
                val pHash = values[2].getOrNull(i) ?: 0.0
                val dHash = values[3].getOrNull(i) ?: 0.0
                out.println("$font,$methodName,$psnr,$ssim,$pHash,$dHash")
            }
        }
    }

}

private fun plottingFonts(
    fonts: List<String>,
    unicode: MutableList<Double>,
    unicodeTag: MutableList<Double>,
    special: MutableList<Double>,
    snow: MutableList<Double>,
    trendline: MutableList<Double>,
    metric: String
) {
    // Plotting the PSNR values
    val dataset = DefaultCategoryDataset()
    for (i in fonts.indices) {
        val font = fonts[i]
        if (unicode[i].isFinite()) {
            dataset.addValue(unicode[i], "Unicode", font)
        }
        if (unicodeTag[i].isFinite()) {
            dataset.addValue(unicodeTag[i], "UnicodeTag", font)
        }
        if (special[i].isFinite()) {
            dataset.addValue(special[i], "Special Variable", font)
        }
        if (snow[i].isFinite()) {
            dataset.addValue(snow[i], "Snow", font)
        }
        if (trendline[i].isFinite()) {
            dataset.addValue(trendline[i], "Innermark", font)
        }
    }

    val chart: JFreeChart = ChartFactory.createLineChart(
        "$metric auf unterschiedlichen Schriftarten", "Schriftart", metric, dataset
    )

    val plot: CategoryPlot = chart.categoryPlot
    val renderer = LineAndShapeRenderer()
    renderer.setSeriesPaint(0, Color.RED)
    renderer.setSeriesPaint(1, Color.BLACK)
    renderer.setSeriesPaint(2, Color.BLUE)
    renderer.setSeriesPaint(3, Color(0, 128, 0)) // Dark Green
    renderer.setSeriesPaint(4, Color.ORANGE)
    plot.renderer = renderer

    plot.domainAxis.categoryLabelPositions =
        CategoryLabelPositions.createUpRotationLabelPositions(Math.PI / 4.0)

    val frame = JFrame("Chart")
    frame.defaultCloseOperation = JFrame.EXIT_ON_CLOSE
    frame.contentPane = ChartPanel(chart)
    frame.pack()
    frame.isVisible = true

    ChartUtils.saveChartAsPNG(
        File("src/jvmMain/resources/benchmarking/text/fonts/Font${metric}Perceptibility.png"),
        chart,
        800,
        600
    )
    println("$metric erstellt")
}