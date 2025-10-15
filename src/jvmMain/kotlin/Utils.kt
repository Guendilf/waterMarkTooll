import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDResources
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject
import org.apache.pdfbox.rendering.PDFRenderer
import dev.brachtendorf.jimagehash.hashAlgorithms.DifferenceHash
import dev.brachtendorf.jimagehash.hashAlgorithms.PerceptiveHash
import java.math.BigDecimal
import java.math.RoundingMode
import javax.imageio.IIOImage
import javax.imageio.ImageWriteParam
import javax.imageio.stream.ImageOutputStream
import kotlin.math.log10
import kotlin.math.pow

/**
 * screenshot of rendered PDF page using pdfbox
 * @param filePath (String): absolute path to cover file
 * @param outputDir (String): Directory to save every page as png
 */
fun pdf2png(filePath: String, outputDir: String, name:String? = null) {
    if (!File(outputDir).exists()) { //"$outputDir"/pdfScreenshots"
        File(outputDir).mkdirs() // Erstellt den Ordner und alle übergeordneten Ordner, falls erforderlich
    }
    Loader.loadPDF(File(filePath)).use { document ->
        val renderer = PDFRenderer(document)
        for (pageIndex in 0 until document.numberOfPages) {
            val image: BufferedImage = renderer.renderImageWithDPI(pageIndex, 300f)
            val outputFile = File("$outputDir/${name?:""}page_%02d.png".format(pageIndex + 1))
            ImageIO.write(image, "png", outputFile)
        }
    }
}

/**
* Calculate the Peak Signal-to-Noise Ratio (PSNR) for two grayscale images.
* @param img1 First image as a 2D array of pixel values.
* @param img2 Second image as a 2D array of pixel values.
* @return PSNR value in decibels (dB).
*/
fun PSNRGray(img1: Array<DoubleArray>, img2: Array<DoubleArray>): Double {
    require(img1.size == img2.size && img1[0].size == img2[0].size) {
        "Images must have the same dimensions."
    }

    val height = img1.size
    val width = img1[0].size

    var mse = 0.0

    for (y in 0 until height) {
        for (x in 0 until width) {
            val diff = img1[y][x] - img2[y][x]
            mse += diff * diff
        }
    }

    mse /= (width * height)

    if (mse == 0.0) {
        return Double.POSITIVE_INFINITY
    }

    val maxPixel = 255.0
    val psnr = 20 * log10(maxPixel / kotlin.math.sqrt(mse))
    if (psnr.isNaN() || psnr.isInfinite()) {
        return 0.0 // Return 0 if PSNR is not defined
    }else return psnr
}

fun imageHashBenchmark(img1Path:String, img2Path:String): Pair<Double, Double> {
    val img1 = ImageIO.read(File(img1Path))
    val img2 = ImageIO.read(File(img2Path))

    val pHash = PerceptiveHash(64)
    val dHash = DifferenceHash(64, DifferenceHash.Precision.Simple)

    val hash1_p = pHash.hash(img1)
    val hash2_p = pHash.hash(img2)
    val similarityP = 1.0 - hash1_p.normalizedHammingDistance(hash2_p)

    val hash1_d = dHash.hash(img1)
    val hash2_d = dHash.hash(img2)
    val similarityD = 1.0 - hash1_d.normalizedHammingDistance(hash2_d)

    return Pair(similarityP, similarityD)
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

/**
 * Extracts all images from a PDF file and saves them as PNG files in [outputDir] folder.
 * @param pdfPath (String): Absolute path to the PDF file.
 * @param outputDir (String): Directory to save the extracted images.
 */
fun extractEmbeddedImagesFromPDF(pdfPath: String, outputDir: String) {
    if (!File("$outputDir/pdfImages").exists()) {
        File("$outputDir/pdfImages").mkdirs() // Erstellt den Ordner und alle übergeordneten Ordner, falls erforderlich
    }
    Loader.loadPDF(File(pdfPath)).use { document ->
        val pages = document.pages
        for ((pageIndex, page) in pages.withIndex()) {
            val resources: PDResources = page.resources
            var imageIndex = 0

            for (xObjectName in resources.xObjectNames) {
                val xObject = resources.getXObject(xObjectName)
                if (xObject is PDImageXObject) {
                    val outputFile = File("$outputDir/pdfImages/page_${pageIndex}_img_${imageIndex}.png")
                    ImageIO.write(xObject.image, "png", outputFile)
                    imageIndex++
                }
            }
        }
    }
}

fun round(number: Double, decimal: Int): Double {
    return BigDecimal(number).setScale(decimal, RoundingMode.DOWN).toDouble()
}
