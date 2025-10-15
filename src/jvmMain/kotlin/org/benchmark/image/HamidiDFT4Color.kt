package org.benchmark.image

import Cover
import PSNRGray
import WatermarkPropertys
import org.image.ColorSpace
import org.image.ImageChannels
import org.image.compute_SSIM_Grey
import org.image.image2channel
import org.image.loadBinaryImage
import org.image.saveBinaryImage
import org.image.toGray
import org.image.toRGB
import org.image.toYCbCr
import org.image.isGrayscaleImage
import org.image.saveColorImage
import org.image.PSNRColor
import org.image.dct2d
import org.image.decodeHamidi
import org.image.dft2d
import org.image.embedHamidi
import org.image.embedHamidiController
import org.image.embeddArnold
import org.image.extractMagnitudePhase
import org.image.genPsudoRandomSeq
import org.image.idct2d
import org.image.visualizeDFTComponent
import saveGrayscaleImage
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import java.util.*
import kotlin.math.cos
import kotlin.math.sin


fun main(){
    val coverPathLena = "E:\\Workspace_Kotlin\\bilder\\src\\main\\resources\\lena_color256x256.bmp"
    val coverPathPlane = "src/jvmMain/resources/benchmarking/image/Cover/plane 512x512.png"
    val coverPathPepper = "src/jvmMain/resources/benchmarking/image/Cover/peppers512x512.tiff"
    val watermarkPath = "E:\\Workspace_Kotlin\\bilder\\src\\main\\resources\\simplePixelWatermark32x32.png"
    val outputFolder = "src/jvmMain/resources/benchmarking/image/DFT/testHamidiColorDFT"
    if(isGrayscaleImage(File(coverPathLena))){
        println("Cover image is grayscale!")
    }
    var bufImage: BufferedImage = ImageIO.read(File(coverPathLena))
    val binaryWatermark = loadBinaryImage(File(watermarkPath))

    val positions: List<Pair<Int, Int>> = listOf(
        Pair(2,2), Pair(2,3), Pair(2,4),
        Pair(3,2), Pair(3,3), Pair(3,4),
        Pair(4,2), Pair(4,3), Pair(4,4)
    )
    val key1: Long = 4L
    val key2: Int = 10
    val strength: Int = 6000 //9600
    val sequenceLength = positions.size
    val random = Random(key1)
    val pn0 = genPsudoRandomSeq(random, sequenceLength)
    val pn1 = genPsudoRandomSeq(random, sequenceLength)
    val flatBinaryWatermark = binaryWatermark.flatMap { it.toList() }.toIntArray()
    val dumyCover = Cover(FileType.Png)




    val psnrLena = testOnColorTypesHamidi(bufImage, flatBinaryWatermark, positions, pn0, pn1, strength, dumyCover, outputFolder, "Lena")
    bufImage = ImageIO.read(File(coverPathPlane))
    val psnrPlane = testOnColorTypesHamidi(bufImage, flatBinaryWatermark, positions, pn0, pn1, strength, dumyCover, outputFolder, "Plane")
    bufImage = ImageIO.read(File(coverPathPepper))
    val psnrPepper = testOnColorTypesHamidi(bufImage, flatBinaryWatermark, positions, pn0, pn1, strength, dumyCover, outputFolder, "Pepper")

    val headers = listOf("YCbCr-Y", "YCbCr-Cb", "YCbCr-Cr", "RGB-R", "RGB-G", "RGB-B", "Gray", "GrayGray")

    // Tabellenkopf
    println(headers.joinToString(separator = "\t", prefix = "\t"))

    // Jede Zeile mit Bildnamen + Werten
    println("Lena\t" + psnrLena.joinToString("\t") { "%.2f".format(it) })
    println("Plane\t" + psnrPlane.joinToString("\t") { "%.2f".format(it) })
    println("Pepper\t" + psnrPepper.joinToString("\t") { "%.2f".format(it) })

    //richtige Tabelle wird in coulorSim.py erstellt
    print("fertig")
}


fun testOnColorTypesHamidi(bufImage: BufferedImage, flatBinaryWatermark: IntArray, positions: List<Pair<Int, Int>>, pn0: List<Int>, pn1: List<Int>, strength: Int, dumyCover: Cover, outputFolder: String, outputName: String): List<Double>{
    val psnrs = mutableListOf<Double>()

    //------------------------- YCbCr

    var coverImg = image2channel(bufImage).toYCbCr()
    var newArray = hamidiColorController(coverImg.channel1, flatBinaryWatermark, positions, pn0, pn1, strength)
    val yCbCrYWatermarked = ImageChannels(newArray, coverImg.channel2, coverImg.channel3, ColorSpace.YCbCr).toRGB()
    var outputPath = saveColorImage(yCbCrYWatermarked, "$outputFolder/watermarked${outputName}OnYCbCr-Y.png")

    var loadedWatermarkedImage = ImageIO.read(File(outputPath))
    var watermarkedImg = image2channel(loadedWatermarkedImage).toYCbCr()
    var recWatermark = decodeHamidi(dumyCover, watermarkedImg.channel1, outputPath="$outputFolder/watermarked${outputName}OnYCbCr-YRecovered.png")
//    var psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
//    psnrs.add(psnr)
//    println("PSNR on YCbCr-Y: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    newArray = hamidiColorController(coverImg.channel2, flatBinaryWatermark, positions, pn0, pn1, strength)
    val yCbCrCBWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.YCbCr).toRGB()
    outputPath = saveColorImage(yCbCrCBWatermarked, "$outputFolder/watermarked${outputName}OnYCbCr-CB.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toYCbCr()
    recWatermark = decodeHamidi(dumyCover, watermarkedImg.channel2,outputPath="$outputFolder/watermarked${outputName}OnYCbCr-CBRecovered.png")
//    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
//    psnrs.add(psnr)
//    println("PSNR on YCbCr-CB: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    newArray = hamidiColorController(coverImg.channel3, flatBinaryWatermark, positions, pn0, pn1, strength)
    val yCbCrCRWatermarked = ImageChannels(coverImg.channel1, coverImg.channel2, newArray, ColorSpace.YCbCr).toRGB()
    outputPath = saveColorImage(yCbCrCRWatermarked, "$outputFolder/watermarked${outputName}OnYCbCr-CR.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toYCbCr()
    recWatermark = decodeHamidi(dumyCover, watermarkedImg.channel3,outputPath="$outputFolder/watermarked${outputName}OnYCbCr-CRRecovered.png")
//    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
//    psnrs.add(psnr)
//    println("PSNR on YCbCr-CR: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //-------------------------RGB

    coverImg = image2channel(bufImage).toRGB()
    newArray = hamidiColorController(coverImg.channel1, flatBinaryWatermark, positions, pn0, pn1, strength)
    val rGBRWatermarked = ImageChannels(newArray, coverImg.channel2, coverImg.channel3, ColorSpace.RGB).toRGB()
    outputPath = saveColorImage(rGBRWatermarked, "$outputFolder/watermarked${outputName}OnRGB-R.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
    recWatermark = decodeHamidi(dumyCover, watermarkedImg.channel1,outputPath="$outputFolder/watermarked${outputName}OnRGB-RRecovered.png")
//    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnRGB-RRecovered.png")
//    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
//    psnrs.add(psnr)
//    println("PSNR on RGB-R: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    coverImg = image2channel(bufImage).toRGB()
    newArray = hamidiColorController(coverImg.channel2, flatBinaryWatermark, positions, pn0, pn1, strength)
    val rGBGWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB).toRGB()
    outputPath = saveColorImage(rGBGWatermarked, "$outputFolder/watermarked${outputName}OnRGB-G.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
    recWatermark = decodeHamidi(dumyCover, watermarkedImg.channel2,outputPath="$outputFolder/watermarked${outputName}OnRGB-GRecovered.png")
//    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
//    psnrs.add(psnr)
//    println("PSNR on RGB-G: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    coverImg = image2channel(bufImage).toRGB()
    newArray = hamidiColorController(coverImg.channel3, flatBinaryWatermark, positions, pn0, pn1, strength)
    val rGBBWatermarked = ImageChannels(coverImg.channel1, coverImg.channel2, newArray, ColorSpace.RGB).toRGB()
    outputPath = saveColorImage(rGBBWatermarked, "$outputFolder/watermarked${outputName}OnRGB-B.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
    recWatermark = decodeHamidi(dumyCover, watermarkedImg.channel3,outputPath="$outputFolder/watermarked${outputName}OnRGB-BRecovered.png")
//    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
//    psnrs.add(psnr)
//    println("PSNR on RGB-B: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))


    //---------------original Gray

    val coverImgChanRGB:ImageChannels = image2channel(bufImage).toRGB()
    val coverImgChanGray:ImageChannels = coverImgChanRGB.copy().toGray()
    val cover = Cover(FileType.Png)
    if (outputName=="Lena"){
        val coverPathLena = "src/jvmMain/resources/benchmarking/image/DFT/testHamidiColorDFT/coverLenaGray.png"
        cover.coverFile = File(coverPathLena)
    }
    else if (outputName=="Plane"){
        val coverPathPlane = "src/jvmMain/resources/benchmarking/image/DFT/testHamidiColorDFT/coverPlaneGray.png"
        cover.coverFile = File(coverPathPlane)
    }
    else if (outputName=="Pepper"){
        val coverPathPepper = "src/jvmMain/resources/benchmarking/image/DFT/testHamidiColorDFT/coverPeperGray.png"
        cover.coverFile = File(coverPathPepper)
    }
    else{
        print("ERROR")
    }
    val watermarkPath = "E:\\Workspace_Kotlin\\bilder\\src\\main\\resources\\simplePixelWatermark32x32.png"
    val watermarkFile = File(watermarkPath)
    val waterProp = WatermarkPropertys("")
    waterProp.watermarkFile = watermarkFile
    waterProp.fileType = FileType.Png

    val dftCover = embedHamidiController(cover, null, waterProp, outputPath = "$outputFolder/watermarked${outputName}OnOrigGray.png")
    val recDft = decodeHamidi(dftCover!!, outputPath = "$outputFolder/watermarked${outputName}OnOrigGrayRecovered.png")

    //------------Gray-------------

    coverImg = image2channel(bufImage).toGray()
    saveGrayscaleImage(coverImg.channel1, "$outputFolder/cover${outputName}Gray.png")
    newArray = hamidiColorController(coverImg.channel1, flatBinaryWatermark, positions, pn0, pn1, strength)

    saveGrayscaleImage(newArray, "$outputFolder/watermarked${outputName}OnGray.png")
    outputPath = "$outputFolder/watermarked${outputName}OnGray.png"

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toGray()
    recWatermark = decodeHamidi(dumyCover, watermarkedImg.channel1,outputPath="$outputFolder/watermarked${outputName}OnGrayRecovered.png")
//    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
//    println("PSNR on Gray: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))
//    psnr = PSNRGray(coverImg.channel1, newArray)
//    psnrs.add(psnr)
//    var sim = compute_SSIM_Grey(coverImg.channel1, newArray)
//    println("PSNR on GrayGray: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))
//    println("SIM on GrayGray: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(sim))

    return psnrs
}

internal fun hamidiColorController(chanel: Array<DoubleArray>, watermark1d: IntArray, positions: List<Pair<Int, Int>>, pn0: List<Int>, pn1: List<Int>, strength: Int,): Array<DoubleArray> {
    //DFT
    val width = chanel[0].size
    val height = chanel.size
    val (data, fft2D) = dft2d(chanel)
    val (magnitude, phase) = extractMagnitudePhase(data)

//    //  save it as image
//    val logCenteredMag = visualizeDFTComponent(magnitude)
//    saveGrayscaleImage(logCenteredMag, "src/jvmMain/resources/imageInterim/HamidiMagnitude.png")
//    val centeredPhase = visualizeDFTComponent(phase, center = true, logScale = false)
//    saveGrayscaleImage(centeredPhase, "src/jvmMain/resources/imageInterim/HamidiPhase.png")


    //DCT
    val dctMagnitude = dct2d(magnitude,8, false)

    //embedding
    val embedded = embedHamidi(dctMagnitude, watermark1d, positions, pn0, pn1, strength)

    //IDCT
    val newMag = idct2d(embedded, 8)

    //make real and imagenary values
    val dataBackwards = Array(height) { DoubleArray(2 * width) }
    for (i in 0 until height) {
        for (j in 0 until width) {
            dataBackwards[i][2 * j] = newMag[i][j] * cos(phase[i][j])   // re
            dataBackwards[i][2 * j + 1] = newMag[i][j] * sin(phase[i][j])   // im
        }
    }

    //IDFT
    fft2D.complexInverse(dataBackwards, true)

    //make normal pic (only real part)
    val watermarkedImage = Array(height) { DoubleArray(width) }
    for (i in 0 until height) {
        for (j in 0 until width) {
            val realpart = dataBackwards[i][2*j]
            //normalise is in saveGrayscaleImage()
            watermarkedImage[i][j] = realpart
        }
    }
    return watermarkedImage
}

