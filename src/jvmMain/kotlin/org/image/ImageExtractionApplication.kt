package org.image

import Cover
import decodeOpenStego
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.graphics.PDXObject
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject
import org.benchmark.image.dctPositions
import org.benchmark.image.dumyCover
import org.benchmark.image.hamidiColorController
import useOpenstego
import java.awt.BasicStroke
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.Random
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.imageio.ImageIO

fun main(){
    var filePath = "src/jvmMain/resources/CoverTextFullFormated.docx"
    changeImageInWord(filePath, mode="Jia", outputPath = "src/jvmMain/resources/CoverTextFullFormated_WORDImageWatermarked.docx")
    filePath = "src/jvmMain/resources/CoverTextFullFormated.pdf"
    changeImageInPdf(filePath, mode="Jia", outputPath = "src/jvmMain/resources/CoverTextFullFormated_PDFImageWatermarked.pdf")
    println("Fertig")

}


fun watermarkImg(img: BufferedImage): BufferedImage {
    val g2d = img.createGraphics()
    g2d.color = Color.RED
    g2d.stroke = BasicStroke(5f)
    val y = img.height / 2
    g2d.drawLine(0, y, img.width, y)
    g2d.dispose()
    return img

}

/**
 * Change all images in a word docx file
 * @param filePath (String): path to the word docx file
 * @param watermark (String?): Watermark to be embedded in the image. If null extraction will be performed
 * @param mode (String): Watermarking algorithm to use.
 *      "Jia"
 *      "Hamidi"
 *      "DCT"
 *      "LSB"
 * @param arguments (List<Pair<String,String>>): Arguments for corresponding watermarking algorithm [mode] <argument name, argument value>
 * @param count (Int): optional parameter for number of images to be watermarked. Default = null -> all images.
 * @param outputPath (String): optional path to save the modified docx file; Deafault = same folder as input file with suffix "_WordImageWatermarked"
 * @return (String): path to the watermarked word docx file
 */
fun changeImageInWord(filePath: String, watermarkPath: String?=null, mode:String="Jia", arguments:List<Pair<String,String>>?=null, count:Int?=null, outputPath: String?=null): String {

    var outputPathWatermarked = ""
    if (filePath.contains("/")) outputPathWatermarked = filePath.substringBeforeLast('/') + "/"
    else outputPathWatermarked = filePath.substringBeforeLast('\\') + "\\"
    if (outputPath != null) {
        outputPathWatermarked = outputPath
    }
    else{
        if (watermarkPath != null){
            outputPathWatermarked += "WordImageWatermarked_${mode}.docx"
        }else{
            outputPathWatermarked += "WordWatermark_"
        }
    }

    val newZip = File.createTempFile("docxTemp", ".zip")

    val zipFile = ZipFile(filePath)
    val zos = ZipOutputStream(FileOutputStream(newZip))

    val elements = zipFile.entries()
    var imgCounter = 0
    while (elements.hasMoreElements()) { // go through all elements of zip
        val entry = elements.nextElement()
        val inputStream = zipFile.getInputStream(entry)
        var bytes = inputStream.readBytes()



        // folder where images are stored in word docx
        if (entry.name.startsWith("word/media/")) {

            val fileType = entry.name.substringAfterLast('.')

            val original = ImageIO.read(ByteArrayInputStream(bytes))
            if (original== null) continue

            if (watermarkPath!= null){
                val watermark = loadBinaryImage(File(watermarkPath))
                var newImg: BufferedImage = makeWatermarkedImage(mode, arguments, original, watermark)


                // BufferdImage to ByteArray
                val baos = ByteArrayOutputStream()
                ImageIO.write(newImg, fileType, baos)
                bytes = baos.toByteArray()
            }
            else{
                val extractedWatermark = decodeWatermarkFromImage(original, mode, arguments)
                saveBinaryImage(extractedWatermark, outputPathWatermarked+"extracted_$imgCounter.png")
                imgCounter++
                continue
            }
        }

        val newEntry = ZipEntry(entry.name)
        zos.putNextEntry(newEntry)
        zos.write(bytes)
        zos.closeEntry()


    }

    zos.close()
    zipFile.close()
    // make docx from zip
    if (watermarkPath!= null) {
        Files.move(newZip.toPath(), Paths.get(outputPathWatermarked), StandardCopyOption.REPLACE_EXISTING)
    }

    return outputPathWatermarked
}


/**
 * Change all images in a pdf file
 * @param filePath (String): path to the pdf file
 * @param watermark (String?): Watermark to be embedded in the image. If null extraction will be performed
 * @param mode (String): Watermarking algorithm to use.
 *      "Jia"
 *      "Hamidi"
 *      "DCT"
 *      "LSB"
 * @param arguments (List<Pair<String,String>>): Arguments for corresponding watermarking algorithm [mode] <argument name, argument value>
 * @param count (Int): optional parameter for number of images to be watermarked. Default = null -> all images.
 * @param outputPath (String): optional path to save the modified docx file; Deafault = same folder as input file with suffix "_WordImageWatermarked"
 * @return (String): path to the watermarked pdf file
 */
fun changeImageInPdf(filePath: String, watermarkPath: String?=null, mode:String="Jia", arguments:List<Pair<String,String>>?=null, count:Int?=null, outputPath: String?=null): String {
    var outputPathWatermarked = ""
    if (filePath.contains("/")) outputPathWatermarked = filePath.substringBeforeLast('/') + "/"
    else outputPathWatermarked = filePath.substringBeforeLast('\\') + "\\"
    if (outputPath != null) {
        outputPathWatermarked = outputPath
    }
    else{
        if (watermarkPath != null){
            outputPathWatermarked += "PdfImageWatermarked_${mode}.pdf"
        }else{
            outputPathWatermarked += "PdfWatermark_"
        }
    }

    val document = Loader.loadPDF(File(filePath))


    var imgCount = 0
    for (page in document.pages) {
        val resources = page.resources
        val xObjects = resources.xObjectNames

        for (name in xObjects) {
            val xObject: PDXObject = resources.getXObject(name)

            //is image
            if (xObject is PDImageXObject) {
                val original: BufferedImage = xObject.image
                val fileType = when (xObject.suffix?.lowercase()) {
                    "jpg", "jpeg" -> "jpg"
                    "png" -> "png"
                    else -> "png" //possible tiff, bmp
                }

                if (watermarkPath == null){
                    //println("PDF extracted Image size: ${original.width}x${original.height}")
                    val extractedWatermark = decodeWatermarkFromImage(original, mode, arguments)
                    saveBinaryImage(extractedWatermark, outputPathWatermarked+"extracted_$imgCount.png")
                    imgCount++
                }
                else{
                    val watermark = loadBinaryImage(File(watermarkPath))
                    //TODO: in imgChannels transverieren
                    var newImg: BufferedImage = makeWatermarkedImage(mode, arguments, original, watermark)

                    //BufferdImage to ByteArray
                    val baos = ByteArrayOutputStream()
                    ImageIO.write(newImg, fileType, baos)
                    val bytesImg = baos.toByteArray()

                    //replace image in pdf
                    val newXObject = PDImageXObject.createFromByteArray(
                        document,
                        bytesImg,
                        "img_${imgCount}"
                    )
                    resources.put(name, newXObject)
                    imgCount++
                }

            }
        }
    }

    if(watermarkPath!= null) {
        document.save(outputPathWatermarked)
    }
    document.close()
    return outputPathWatermarked
}

fun makeWatermarkedImage(
    mode: String,
    arguments: List<Pair<String,String>>?,
    img: BufferedImage,
    watermark: Array<IntArray>
): BufferedImage {
    var newImg = BufferedImage(img.width, img.height, BufferedImage.TYPE_INT_RGB)
    var coverImg = image2channel(img).toRGB()
    val tmpFilePath = "src/jvmMain/resources/imageInterim/tmp.png"
    val flatWatermark = watermark.flatMap { it.toList() }.toIntArray()

    val positions: List<Pair<Int, Int>> = listOf( //dftHamidi
        Pair(2,2), Pair(2,3), Pair(2,4),
        Pair(3,2), Pair(3,3), Pair(3,4),
        Pair(4,2), Pair(4,3), Pair(4,4)
    )
    val key1: Long = 4L //dftHamidi
    val key2: Int = 10 //dftHamidi
    val strength: Int = 6000//9600 //dftHamidi
    val sequenceLength = flatWatermark.size //dftHamidi
    val random = Random(key1) //dftHamidi
    val pn0 = genPsudoRandomSeq(random, sequenceLength) //dftHamidi
    val pn1 = genPsudoRandomSeq(random, sequenceLength) //dftHamidi
    val dctPositions = listOf(10) //dctZhao

    when(mode) {
        "dftHamidi" -> {
            var newArray = hamidiColorController(coverImg.channel2, flatWatermark, positions, pn0, pn1, strength)
            var watermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
            newImg = watermarked.toBufferedImage()
        }

        "dwtJia" -> {
            var watermarked = embbedJia(
                coverImg,
                null,
                flatWatermark,
                output = tmpFilePath,
                channels = 2
            )
            newImg = ImageIO.read(File(watermarked))
            File(watermarked).delete()
        }

        "dctZhao" -> {
            var newArray = embeddArnold(coverImg.channel2, watermark, 8, 10, dctPositions)
            var rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
            newImg = rGBRWatermarked.toBufferedImage()
        }

        "OpenStego" -> {
            val tmpOrigFilePath = "src/jvmMain/resources/imageInterim/tmpWordPdf.png"
            val tmpWaterFilePath = "src/jvmMain/resources/imageInterim/tmpWaterWordPdf.png"
            ImageIO.write(img, "png", File(tmpOrigFilePath))
            saveBinaryImage(watermark, tmpWaterFilePath)
            var watermarked = useOpenstego(
                tmpOrigFilePath,
                tmpWaterFilePath,
                output = tmpFilePath
            )
            newImg = ImageIO.read(File(watermarked))
            File(watermarked).delete()
            File(tmpOrigFilePath).delete()
            File(tmpWaterFilePath).delete()
        }

        "LSB" -> {
            var newArray = embedLSB(coverImg.channel2, watermark, 6, 32)
            var rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
            newImg = rGBRWatermarked.toBufferedImage()

        }
        else -> {
            println("Unknown method: $mode")
            return img
        }
    }
    return newImg

}

fun decodeWatermarkFromImage(img: BufferedImage, mode:String, arguments:List<Pair<String,String>>?=null): Array<IntArray> {
    var extractedWatermark = Array(32) { IntArray(32) { 0 } }
    var watermarkedImg = image2channel(img).toRGB()
    var tmpFilePath = "src/jvmMain/resources/imageInterim/tmp.png"
    val dumyCover = Cover(FileType.Docx)
    when (mode) {
        "dctZhao" -> {
            extractedWatermark = decodeArnold(watermarkedImg.channel2, 8, 32, dctPositions)
        }

        "dftHamidi" -> {
            val result = decodeHamidi(
                dumyCover,
                watermarkedImg.channel2,
                watermarkSize = 32,
                outputPath = tmpFilePath
            )
            extractedWatermark = loadBinaryImage(File(result))
            File(result).delete()
        }

        "dwtJia" -> {
            val tmpWaterFilePath = "src/jvmMain/resources/imageInterim/tmpWaterWordPdf.png"
            ImageIO.write(img, "png", File(tmpWaterFilePath))
            val result = decodeJia(
                tmpWaterFilePath,
                orig_width = 32,
                orig_height = 32,
                output = tmpFilePath,
                channel = 2
            )
            extractedWatermark = loadBinaryImage(File(result))
            File(tmpWaterFilePath).delete()
            File(result).delete()

        }

        "OpenStego" -> {
            val tmpWaterFilePath = "src/jvmMain/resources/imageInterim/tmpWaterWordPdf.png"
            ImageIO.write(img, "png", File(tmpWaterFilePath))
            val result = decodeOpenStego(tmpWaterFilePath, output = tmpFilePath)
            if (result.contains("ERROR")) {
                println("OpenStego could not extract watermark")
                File(tmpWaterFilePath).delete()
                File(result).delete()
                return extractedWatermark
            }
            extractedWatermark = loadBinaryImage(File(result))
            File(tmpWaterFilePath).delete()
            File(result).delete()
        }

        "LSB" -> {
            extractedWatermark = decodeLSB(watermarkedImg.channel2, 32, 32, 6, 32)
        }

        else -> {
            println("unknown mode: $mode")
        }
    }
    return extractedWatermark
}


