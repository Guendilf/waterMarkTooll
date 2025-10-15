package org.benchmark.image

import Cover
import org.image.ImageChannels
import org.image.decodeJia
import org.image.embbedJia
import org.image.genPsudoRandomSeq
import org.image.image2channel
import org.image.isGrayscaleImage
import org.image.loadBinaryImage
import org.image.toRGB
import org.image.toYCbCr
import java.awt.image.BufferedImage
import java.io.File
import java.util.Random
import javax.imageio.ImageIO


fun main(){
    val coverPathLena = "E:\\Workspace_Kotlin\\bilder\\src\\main\\resources\\lena_color256x256.bmp"
    val coverPathPlane = "src/jvmMain/resources/benchmarking/image/Cover/plane 512x512.png"
    val coverPathPepper = "src/jvmMain/resources/benchmarking/image/Cover/peppers512x512.tiff"
    val watermarkPath = "E:\\Workspace_Kotlin\\bilder\\src\\main\\resources\\simplePixelWatermark32x32.png"
    val outputFolder = "src/jvmMain/resources/benchmarking/image/DWT/testJiaBinary"

    var bufImage: BufferedImage = ImageIO.read(File(coverPathLena))
    val binaryWatermark = loadBinaryImage(File(watermarkPath))
    val flatBinaryWatermark = binaryWatermark.flatMap { it.asList() }.toIntArray()
    val width = binaryWatermark[0].size
    val height = binaryWatermark.size

    //------------------------- Lena
    var coverImgChanRGB:ImageChannels = image2channel(bufImage).toRGB()
    var watermarked = embbedJia(coverImgChanRGB, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedLenaOnRGB-R.png", channels = 1)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedLenaOnRGB-RRecovered.png", channel = 1)
    watermarked = embbedJia(coverImgChanRGB, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedLenaOnRGB-G.png", channels = 2)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedLenaOnRGB-GRecovered.png", channel = 2)
    watermarked = embbedJia(coverImgChanRGB, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedLenaOnRGB-B.png", channels = 3)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedLenaOnRGB-BRecovered.png", channel = 3)

    //----YCbCr
    var coverImgChanYCbCr:ImageChannels = image2channel(bufImage).toYCbCr()
    watermarked = embbedJia(coverImgChanYCbCr, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedLenaOnYCbCr-Y.png", channels = 1, yCbCr = true)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedLenaOnYCbCr-YRecovered.png", channel = 1, yCbCr = true)
    watermarked = embbedJia(coverImgChanYCbCr, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedLenaOnYCbCr-Cb.png", channels = 2, yCbCr = true)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedLenaOnYCbCr-CbRecovered.png", channel = 2, yCbCr = true)
    watermarked = embbedJia(coverImgChanYCbCr, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedLenaOnYCbCr-Cr.png", channels = 3, yCbCr = true)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedLenaOnYCbCr-CrRecovered.png", channel = 3, yCbCr = true)

    //------------------------- Plane
    bufImage = ImageIO.read(File(coverPathPlane))
    coverImgChanRGB = image2channel(bufImage).toRGB()
    watermarked = embbedJia(coverImgChanRGB, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedPlaneOnRGB-R.png", channels = 1)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedPlaneOnRGB-RRecovered.png", channel = 1)
    watermarked = embbedJia(coverImgChanRGB, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedPlaneOnRGB-G.png", channels = 2)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedPlaneOnRGB-GRecovered.png", channel = 2)
    watermarked = embbedJia(coverImgChanRGB, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedPlaneOnRGB-B.png", channels = 3)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedPlaneOnRGB-BRecovered.png", channel = 3)

    //------------------------- Pepper
    bufImage = ImageIO.read(File(coverPathPepper))
    coverImgChanRGB = image2channel(bufImage).toRGB()
    watermarked = embbedJia(coverImgChanRGB, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedPepperOnRGB-R.png", channels = 1)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedPepperOnRGB-RRecovered.png", channel = 1)
    watermarked = embbedJia(coverImgChanRGB, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedPepperOnRGB-G.png", channels = 2)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedPepperOnRGB-GRecovered.png", channel = 2)
    watermarked = embbedJia(coverImgChanRGB, null, flatBinaryWatermark, output = "${outputFolder}/watermarkedPepperOnRGB-B.png", channels = 3)
    decodeJia(watermarked, orig_width = width, orig_height = height, output = "${outputFolder}/watermarkedPepperOnRGB-BRecovered.png", channel = 3)

//    val psnrLena = testOnColorTypesHamidi(bufImage, flatBinaryWatermark, positions, pn0, pn1, strength, dumyCover, outputFolder, "Lena")
//    bufImage = ImageIO.read(File(coverPathPlane))
//    val psnrPlane = testOnColorTypesHamidi(bufImage, flatBinaryWatermark, positions, pn0, pn1, strength, dumyCover, outputFolder, "Plane")
//    bufImage = ImageIO.read(File(coverPathPepper))
//    val psnrPepper = testOnColorTypesHamidi(bufImage, flatBinaryWatermark, positions, pn0, pn1, strength, dumyCover, outputFolder, "Peper")

    println("fertig")
}


fun decode3(){


}