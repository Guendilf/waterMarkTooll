package org.benchmark.image

import PSNRGray
import max
import min
import org.image.ColorSpace
import org.image.ImageChannels
import org.image.compute_SSIM_Grey
import org.image.decodeArnold
import org.image.embeddArnold
import org.image.image2channel
import org.image.loadBinaryImage
import org.image.saveBinaryImage
import org.image.toGray
import org.image.toRGB
import org.image.toYCbCr
import org.image.isGrayscaleImage
import org.image.saveColorImage
import org.image.PSNRColor
import org.image.toHSV
import saveGrayscaleImage
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO



fun main(){
    val coverPathLena = "E:\\Workspace_Kotlin\\bilder\\src\\main\\resources\\lena_color256x256.bmp"
    val coverPathPlane = "src/jvmMain/resources/benchmarking/image/Cover/plane 512x512.png"
    val coverPathPepper = "src/jvmMain/resources/benchmarking/image/Cover/peppers512x512.tiff"
    val watermarkPath = "E:\\Workspace_Kotlin\\bilder\\src\\main\\resources\\simplePixelWatermark32x32.png"
    val outputFolder = "src/jvmMain/resources/benchmarking/image/DCT/testArnlodColorDCT"
    if(isGrayscaleImage(File(coverPathLena))){
        println("Cover image is grayscale!")
    }
    var bufImage: BufferedImage = ImageIO.read(File(coverPathLena))
    val binaryWatermark = loadBinaryImage(File(watermarkPath))
    val dctPositions = listOf(10)
    val psnrLena = testOnColorTypesArnold(bufImage, binaryWatermark, dctPositions, outputFolder, "Lena")
    bufImage = ImageIO.read(File(coverPathPlane))
    val psnrPlane = testOnColorTypesArnold(bufImage, binaryWatermark, dctPositions, outputFolder, "Plane")
    bufImage = ImageIO.read(File(coverPathPepper))
    val psnrPepper = testOnColorTypesArnold(bufImage, binaryWatermark, dctPositions, outputFolder, "Pepper")

    val headers = listOf("YCbCr-Y", "YCbCr-Cb", "YCbCr-Cr", "RGB-R", "RGB-G", "RGB-B", "Gray", "GrayGray", "HSV-H", "HSV-S", "HSV-V")

    // Tabellenkopf
    println(headers.joinToString(separator = "\t", prefix = "\t"))

    // Jede Zeile mit Bildnamen + Werten
    println("Lena\t" + psnrLena.joinToString("\t") { "%.2f".format(it) })
    println("Plane\t" + psnrPlane.joinToString("\t") { "%.2f".format(it) })
    println("Pepper\t" + psnrPepper.joinToString("\t") { "%.2f".format(it) })

    //richtige Tabelle wird in coulorSim.py erstellt
}


fun testOnColorTypesArnold(bufImage: BufferedImage, binaryWatermark: Array<IntArray>,  dctPositions: List<Int>, outputFolder: String, outputName: String): List<Double>{
    val psnrs = mutableListOf<Double>()
    //------------------------- YCbCr

    var coverImg = image2channel(bufImage).toYCbCr()
    var newArray = embeddArnold(coverImg.channel1, binaryWatermark, 8, 10, dctPositions)
    val yCbCrYWatermarked = ImageChannels(newArray, coverImg.channel2, coverImg.channel3, ColorSpace.YCbCr).toRGB()
    var outputPath = saveColorImage(yCbCrYWatermarked, "$outputFolder/watermarked${outputName}OnYCbCr-Y.png")

    var loadedWatermarkedImage = ImageIO.read(File(outputPath))
    var watermarkedImg = image2channel(loadedWatermarkedImage).toYCbCr()
    var recWatermark = decodeArnold(watermarkedImg.channel1,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnYCbCr-YRecovered.png")
    var psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    psnrs.add(psnr)
    println("PSNR on YCbCr-Y: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    newArray = embeddArnold(coverImg.channel2, binaryWatermark, 8, 10, dctPositions)
    val yCbCrCBWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.YCbCr).toRGB()
    outputPath = saveColorImage(yCbCrCBWatermarked, "$outputFolder/watermarked${outputName}OnYCbCr-CB.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toYCbCr()
    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnYCbCr-CBRecovered.png")
    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    psnrs.add(psnr)
    println("PSNR on YCbCr-CB: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    newArray = embeddArnold(coverImg.channel3, binaryWatermark, 8, 10, dctPositions)
    val yCbCrCRWatermarked = ImageChannels(coverImg.channel1, coverImg.channel2, newArray, ColorSpace.YCbCr).toRGB()
    outputPath = saveColorImage(yCbCrCRWatermarked, "$outputFolder/watermarked${outputName}OnYCbCr-CR.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toYCbCr()
    recWatermark = decodeArnold(watermarkedImg.channel3,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnYCbCr-CRRecovered.png")
    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    psnrs.add(psnr)
    println("PSNR on YCbCr-CR: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //-------------------------RGB

    coverImg = image2channel(bufImage).toRGB()
    newArray = embeddArnold(coverImg.channel1, binaryWatermark, 8, 10, dctPositions)
    val rGBRWatermarked = ImageChannels(newArray, coverImg.channel2, coverImg.channel3, ColorSpace.RGB).toRGB()
    outputPath = saveColorImage(rGBRWatermarked, "$outputFolder/watermarked${outputName}OnRGB-R.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
    recWatermark = decodeArnold(watermarkedImg.channel1,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnRGB-RRecovered.png")
    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    psnrs.add(psnr)
    println("PSNR on RGB-R: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    coverImg = image2channel(bufImage).toRGB()
    newArray = embeddArnold(coverImg.channel2, binaryWatermark, 8, 10, dctPositions)
    val rGBGWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB).toRGB()
    outputPath = saveColorImage(rGBGWatermarked, "$outputFolder/watermarked${outputName}OnRGB-G.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnRGB-GRecovered.png")
    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    psnrs.add(psnr)
    println("PSNR on RGB-G: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    coverImg = image2channel(bufImage).toRGB()
    newArray = embeddArnold(coverImg.channel3, binaryWatermark, 8, 10, dctPositions)
    val rGBBWatermarked = ImageChannels(coverImg.channel1, coverImg.channel2, newArray, ColorSpace.RGB).toRGB()
    outputPath = saveColorImage(rGBBWatermarked, "$outputFolder/watermarked${outputName}OnRGB-B.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
    recWatermark = decodeArnold(watermarkedImg.channel3,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnRGB-BRecovered.png")
    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    psnrs.add(psnr)
    println("PSNR on RGB-B: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //------------Gray-------------

    coverImg = image2channel(bufImage).toGray()
    saveGrayscaleImage(coverImg.channel1, "$outputFolder/coverGray.png")
    newArray = embeddArnold(coverImg.channel1, binaryWatermark, 8, 10, dctPositions)

    saveGrayscaleImage(newArray, "$outputFolder/watermarked${outputName}OnGray.png")
    outputPath = "$outputFolder/watermarked${outputName}OnGray.png"

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toGray()
    recWatermark = decodeArnold(watermarkedImg.channel1,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnGrayRecovered.png")
    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    println("PSNR on Gray: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))
    psnr = PSNRGray(coverImg.channel1, newArray)
    psnrs.add(psnr)
    var sim = compute_SSIM_Grey(coverImg.channel1, newArray)
    println("PSNR on GrayGray: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))
    println("SIM on GrayGray: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(sim))

    //-------------------------HSV

    coverImg = image2channel(bufImage).toHSV()
    newArray = embeddArnold(coverImg.channel1, binaryWatermark, 8, 10, dctPositions)
//    newArray = newArray.map { row ->
//        row.map { it.coerceIn(0.0, 360.0) }.toDoubleArray()
//    }.toTypedArray()
    var hSVWatermarked = ImageChannels(newArray, coverImg.channel2, coverImg.channel3, ColorSpace.HSV).toRGB()
    outputPath = saveColorImage(hSVWatermarked, "$outputFolder/watermarked${outputName}OnHSV-H.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toHSV()
    recWatermark = decodeArnold(watermarkedImg.channel1,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnHSV-HRecovered.png")
    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    psnrs.add(psnr)
    println("PSNR on HSV-H: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    coverImg = image2channel(bufImage).toHSV()
    newArray = embeddArnold(coverImg.channel2, binaryWatermark, 8, 10, dctPositions)
//    newArray = newArray.map { row ->
//        row.map { it.coerceIn(0.0, 1.0) }.toDoubleArray()
//    }.toTypedArray()
    hSVWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.HSV).toRGB()
    outputPath = saveColorImage(hSVWatermarked, "$outputFolder/watermarked${outputName}OnHSV-S.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toHSV()
    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnHSV-SRecovered.png")
    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    psnrs.add(psnr)
    println("PSNR on HSV-S: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    //---
    coverImg = image2channel(bufImage).toHSV()
    newArray = embeddArnold(coverImg.channel3, binaryWatermark, 8, 10, dctPositions)
//    newArray = newArray.map { row ->
//        row.map { it.coerceIn(0.0, 1.0) }.toDoubleArray()
//    }.toTypedArray()
    hSVWatermarked = ImageChannels(coverImg.channel1, coverImg.channel2, newArray, ColorSpace.HSV).toRGB()
    outputPath = saveColorImage(hSVWatermarked, "$outputFolder/watermarked${outputName}OnHSV-V.png")

    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toHSV()
    recWatermark = decodeArnold(watermarkedImg.channel3,8,32,dctPositions)
    saveBinaryImage(recWatermark, "$outputFolder/watermarked${outputName}OnHSV-VRecovered.png")
    psnr = PSNRColor(bufImage, ImageIO.read(File(outputPath)))
    psnrs.add(psnr)
    println("PSNR on HSV-V: %.2f, watermark damaged ${recWatermark!=binaryWatermark}".format(psnr))

    return psnrs
}

