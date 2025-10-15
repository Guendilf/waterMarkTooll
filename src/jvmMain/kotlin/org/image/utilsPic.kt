package org.image

import minus
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.graphics.PDXObject
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject
import plus
import times
import java.awt.Color
import java.awt.Graphics2D
import java.awt.image.BufferedImage
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.*
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import javax.imageio.stream.ImageOutputStream
import kotlin.collections.plusAssign
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

fun saveDctImage(matrix: Array<DoubleArray>, filename: String) {
    val height = matrix.size
    val width = matrix[0].size

    // Finde den Maximalwert zur Normalisierung
    var maxVal = Double.NEGATIVE_INFINITY
    for (row in matrix) {
        for (value in row) {
            if (value > maxVal) maxVal = value
        }
    }

    val dctImage = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)

    for (y in 0 until height) {
        for (x in 0 until width) {
            // Normalisiere den Wert auf [0-255]
            val normalizedValue = ((matrix[y][x] / maxVal) * 255).toInt()
            val clampedValue = normalizedValue.coerceIn(0, 255)
            dctImage.setRGB(x, y, (clampedValue shl 16) or (clampedValue shl 8) or clampedValue)
        }
    }

    ImageIO.write(dctImage,"png", File(filename))
}

fun saveJPG (image: BufferedImage, filePath: String, quality: Float){
    val writers = ImageIO.getImageWritersByFormatName("jpg")
    if (!writers.hasNext()) throw IllegalArgumentException("No writer found for jpg format")

    val writer = writers.next()
    val output = File(filePath)

    val ios: ImageOutputStream = ImageIO.createImageOutputStream(output)
    writer.output = ios

    val param: ImageWriteParam = writer.defaultWriteParam.apply {
        compressionMode = ImageWriteParam.MODE_EXPLICIT
        this.compressionQuality = quality // Wert zwischen 0 und 1 (1=beste Qualität)
    }

    writer.write(null, IIOImage(image, null, null), param)

    ios.close()
}

fun saveBinaryImage(binImage: Array<IntArray>, path: String) {
    val height = binImage.size
    val width = binImage[0].size
    //val image = BufferedImage(width, height, BufferedImage.TYPE_BYTE_BINARY)
    val image = BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val t = binImage[y][x]
            val value = if (binImage[y][x] == 1) 0x000000 else 0xFFFFFF
            image.setRGB(x, y, value)
        }
    }
    ImageIO.write(image, "png", File(path))
}
fun saveGrayscaleImage(gray: Array<DoubleArray>, path: String) {
    val height = gray.size
    val width = gray[0].size
    val image = BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY)
    // Optional: Normalisierung auf 0–255
    val flat = gray.flatMap { it.toList() }
    val min = flat.minOrNull() ?: 0.0
    val max = flat.maxOrNull() ?: 1.0
    val range = if (max - min == 0.0) 1.0 else (max - min)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val value = ((gray[y][x] - min) / range * 255).toInt().coerceIn(0, 255)
            val rgb = (value shl 16) or (value shl 8) or value
            image.setRGB(x, y, rgb)
        }
    }
    ImageIO.write(image, "png", File(path))
}
//funktioniert, wenn transparent und schwarz
fun loadBinaryImage(file: File): Array<IntArray> {
    val img: BufferedImage = ImageIO.read(file)
    val binary = Array(img.height) { IntArray(img.width) }

    for (y in 0 until img.height) {
        for (x in 0 until img.width) {
            val rgb = img.getRGB(x, y)
            if (img.type==6) { //transparent parts are white
                binary[y][x] = if (rgb != 0) 1 else 0
            }
            else if (img.type==12 || img.type==10){ //only black and white are present
                val r = (rgb shr 16) and 0xFF
                val g = (rgb shr 8) and 0xFF
                val b = rgb and 0xFF
                binary[y][x] = if (r == 255) 0 else 1
            }
            else {
                print("Image type not supported for binary conversion: ${img.type}")
                return binary
            }
        }
    }
    return binary
}
fun main(){
    val originalWatermark = "E:\\Workspace Java\\wasser\\src\\jvmMain\\resources\\benchmarking\\image\\Watermark\\rocket32x32download.png"//
    val originalImg = loadBinaryImage(File(originalWatermark))
    val originalWatermark2 = "E:\\Workspace Java\\wasser\\src\\jvmMain\\resources\\benchmarking\\image\\Watermark\\rocket32x32.png"//download
    val originalImg2 = loadBinaryImage(File(originalWatermark))
    val hamidiWatermark = loadBinaryImage(File("E:\\Workspace Java\\wasser\\src\\jvmMain\\resources\\benchmarking\\image\\attack\\dftHamidi\\saltPepper\\mandrill_rocket_saltPepper_extracted.png"))
    println(normalizedCorrelation(originalImg2, hamidiWatermark))

    val t = 0
}

/**
 * Used in Hamidi
 * @param data (IntArray): array consisting of {0,1} to be interpreted as binary image
 * @param width (Int): the width of the image
 * @param height (Int): the height of the image
 * @return black and white image as Array<IntArray>
 */
fun bits2binaryImg(data:IntArray, width:Int, height:Int):Array<IntArray>{
    val img = Array(height) { IntArray(width) }
    for (i in 0 until height){
        for (j in 0 until width){
            img[i][j] = data[i*width + j]
        }
    }
    return img
}


/**
 * Used in Hamidi
 */
fun genPsudoRandomSeq(random: Random, count:Int):List<Int>{
    return List(count){
        val t = random.nextGaussian()
        if (t<0)-1 else 1
    }
}

/**
 * Used in Hamidi
 */
fun genPsudoRandomSeq(key:Long, count:Int, decimal:Int):List<Double>{
    val random = Random(key)
    return List(count){
        val t = random.nextGaussian()
        val clip = t.coerceIn(-1.0,1.0)
        BigDecimal(clip).setScale(decimal, RoundingMode.UP).toDouble()
    }
}

/**
 * Used in Hamidi
 */
fun corr(l1:List<Double>, l2Int:List<Int>):Double{
    val l2 = l2Int.map { it.toDouble() }
    val mean1 = l1.average()
    val mean2 = l2.average()

    var num = 0.0
    var sumSquare1 = 0.0
    var sumSquare2 = 0.0

    for (i in 0 until l1.size){
        val diff1 = l1[i] - mean1
        val diff2 = l2[i] - mean2

        num += diff1 * diff2
        sumSquare1 += diff1 * diff1
        sumSquare2 += diff2 * diff2
    }
    val dom = sqrt(sumSquare1 * sumSquare2)
    return if (dom!= 0.0) num / dom else 0.0
}
/**
 * converts 8 bits into an integer value
 */
fun bitsToByte(bits: List<Int>): Int {
    return bits.fold(0) { acc, bit -> (acc shl 1) or bit }
}

fun gramSchmidtQR(block: Array<DoubleArray>): Pair<Array<DoubleArray>, Array<DoubleArray>> {
    val n = block.size
    val m = block[0].size
    val A = Array(n) { i -> DoubleArray(m) { j -> block[i][j] } }
    val Q = Array(n) { DoubleArray(m) }
    val R = Array(m) { DoubleArray(m) }

    for (k in 0 until m) {
        var norm = 0.0
        for (i in 0 until n) {
            Q[i][k] = A[i][k]
            norm += Q[i][k] * Q[i][k]
        }
        norm = kotlin.math.sqrt(norm)
        //if norm = 0, then the column is linearly dependent, skip it
        if (norm < 1e-12) {
            R[k][k] = 0.0
            for (i in 0 until n) {
                Q[i][k] = 0.0
            }
            continue
        }

        for (i in 0 until n) {
            Q[i][k] /= norm
        }
        R[k][k] = norm
        for (j in k + 1 until m) {
            var dot = 0.0
            for (i in 0 until n) {
                dot += Q[i][k] * A[i][j]
            }
            R[k][j] = dot
            for (i in 0 until n) {
                A[i][j] -= Q[i][k] * dot
            }
        }
    }

    return Pair(Q, R)
}

fun isGrayscaleImage(file: File): Boolean {
    val img: BufferedImage = ImageIO.read(file)
    val colorModel = img.colorModel
    // Prüft, ob das Bild nur einen Farbkanal (Graustufen) hat
    return colorModel.numColorComponents == 1
}
fun saveColorImage(img: ImageChannels, outputPath:String):String{
    val newImage = BufferedImage(img.width, img.height, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until img.height) {
        for (x in 0 until img.width) {
            val r = img.channel1[y][x].toInt().coerceIn(0, 255)
            val g = img.channel2[y][x].toInt().coerceIn(0, 255)
            val b = img.channel3[y][x].toInt().coerceIn(0, 255)
            val rgb = (r shl 16) or (g shl 8) or b
            newImage.setRGB(x, y, rgb)
        }
    }
    ImageIO.write(newImage, "png", File(outputPath))
    return outputPath
}
fun PSNRColor(img1: BufferedImage, img2: BufferedImage): Double {
    require(img1.width == img2.width && img1.height == img2.height) { "Bilder müssen gleich groß sein." }
    val width = img1.width
    val height = img1.height
    var mse = 0.0

    for (y in 0 until height) {
        for (x in 0 until width) {
            val rgb1 = img1.getRGB(x, y)
            val rgb2 = img2.getRGB(x, y)
            val r1 = (rgb1 shr 16) and 0xFF
            val g1 = (rgb1 shr 8) and 0xFF
            val b1 = rgb1 and 0xFF
            val r2 = (rgb2 shr 16) and 0xFF
            val g2 = (rgb2 shr 8) and 0xFF
            val b2 = rgb2 and 0xFF
            mse += ((r1 - r2).toDouble().pow(2) + (g1 - g2).toDouble().pow(2) + (b1 - b2).toDouble().pow(2))
        }
    }
    mse /= (width * height * 3)
    if (mse == 0.0) return Double.POSITIVE_INFINITY
    val maxPixel = 255.0
    return 10 * log10(maxPixel.pow(2) / mse)
}

fun ssimColor(img1: BufferedImage, img2: BufferedImage): Double {
    require(img1.width == img2.width && img1.height == img2.height)
    val channels = 3
    val ssimR = ssimChannel(img1, img2) { rgb -> (rgb shr 16) and 0xFF }
    val ssimG = ssimChannel(img1, img2) { rgb -> (rgb shr 8) and 0xFF }
    val ssimB = ssimChannel(img1, img2) { rgb -> rgb and 0xFF }
    return (ssimR + ssimG + ssimB) / channels
}

fun ssimChannel(img1: BufferedImage, img2: BufferedImage, channel: (Int) -> Int): Double {
    val width = img1.width
    val height = img1.height
    val c1 = 6.5025
    val c2 = 58.5225
    var muX = 0.0
    var muY = 0.0
    for (y in 0 until height) for (x in 0 until width) {
        muX += channel(img1.getRGB(x, y))
        muY += channel(img2.getRGB(x, y))
    }
    val n = width * height
    muX /= n
    muY /= n
    var sigmaX = 0.0
    var sigmaY = 0.0
    var sigmaXY = 0.0
    for (y in 0 until height) for (x in 0 until width) {
        val v1 = channel(img1.getRGB(x, y)).toDouble()
        val v2 = channel(img2.getRGB(x, y)).toDouble()
        sigmaX += (v1 - muX).pow(2)
        sigmaY += (v2 - muY).pow(2)
        sigmaXY += (v1 - muX) * (v2 - muY)
    }
    sigmaX /= n - 1
    sigmaY /= n - 1
    sigmaXY /= n - 1
    val numerator = (2 * muX * muY + c1) * (2 * sigmaXY + c2)
    val denominator = (muX.pow(2) + muY.pow(2) + c1) * (sigmaX + sigmaY + c2)
    return numerator / denominator
}

fun normalizedCorrelation(img1: Array<IntArray>, img2: Array<IntArray>): Double {
    require(img1.size == img2.size && img1[0].size == img2[0].size) { "Arrays müssen gleich groß sein." }
    var num = 0.0
    var sum1 = 0.0
    var sum2 = 0.0
    for (y in img1.indices) {
        for (x in img1[0].indices) {
            val v1 = img1[y][x].toDouble()
            val v2 = img2[y][x].toDouble()
            num += (v1 * v2)
            sum1 += v1 * v1
            sum2 += v2 * v2
        }
    }
    val mul = sqrt(sum1) * sqrt(sum2)
    return if (mul != 0.0) num / mul else 0.0
}

fun pixelDifference(img1: Array<IntArray>, img2: Array<IntArray>): Int {
    require(img1.size == img2.size && img1[0].size == img2[0].size) { "Arrays müssen gleich groß sein." }
    var diff = 0
    for (y in img1.indices) {
        for (x in img1[0].indices) {
            if (img1[y][x] != img2[y][x]) diff++
        }
    }
    return diff
}

fun padBinary(input: Array<IntArray>, w: Int = 32, h: Int = 32): Array<IntArray> {
    return Array(w) { row ->
        if (row < input.size) {
            val origRow = input[row]
            if (origRow.size >= h) origRow.copyOf(h)
            else origRow + IntArray(h - origRow.size) { 0 }
        } else {
            IntArray(h) { 0 }
        }
    }
}

fun padImage(img: BufferedImage, targetWidth: Int, targetHeight: Int): BufferedImage {
    val padded = BufferedImage(targetWidth, targetHeight, img.type)
    val g: Graphics2D = padded.createGraphics()
    g.color = Color.WHITE
    g.fillRect(0, 0, targetWidth, targetHeight)
    g.drawImage(img, 0, 0, null)
    g.dispose()
    return padded
}


fun extractImgFromPDF(filePath: String, outputPath: String?=null): String {
    var outputPathWatermarked = ""
    if (filePath.contains("/")) outputPathWatermarked = filePath.substringBeforeLast('/') + "/"
    else outputPathWatermarked = filePath.substringBeforeLast('\\') + "\\"
    if (outputPath != null) {
        outputPathWatermarked = outputPath
    } else {
        outputPathWatermarked += "PdfImage_"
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
                ImageIO.write(original, fileType, File("$outputPathWatermarked$imgCount.$fileType"))

                imgCount++
            }
        }
    }
    return outputPathWatermarked
}