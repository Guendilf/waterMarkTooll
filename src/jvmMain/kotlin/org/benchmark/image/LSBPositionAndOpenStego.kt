package org.benchmark.image

import dev.brachtendorf.mutable.Mutable
import org.image.ColorSpace
import org.image.ImageChannels
import org.image.PSNRColor
import org.image.decodeLSB
import org.image.embedLSB
import org.image.image2channel
import org.image.loadBinaryImage
import org.image.saveBinaryImage
import org.image.saveColorImage
import org.image.ssimColor
import org.image.toRGB
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

fun main(){
    val coverPathLena = "src/jvmMain/resources/benchmarking/image/Cover/lena_color256x256.png"
    val coverPathPlane = "src/jvmMain/resources/benchmarking/image/Cover/plane 256x256.png"
    val coverPathPepper = "src/jvmMain/resources/benchmarking/image/Cover/peppers256x256.png"
    val coverPathMandrill = "src/jvmMain/resources/benchmarking/image/Cover/mandrill256x256.png"
    val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/rocket32x32.png"
    var outputFolder = "src/jvmMain/resources/benchmarking/image/LSB/testChannels/"

    var bufImage: BufferedImage = ImageIO.read(File(coverPathLena))
    var coverImg = image2channel(bufImage).toRGB()
    val binaryWatermark = loadBinaryImage(File(watermarkPath))
    //val flatBinaryWatermark = binaryWatermark.flatMap { it.asList() }.toIntArray()
    val width = binaryWatermark[0].size
    val height = binaryWatermark.size

    testLSBChanells(coverPathLena, coverPathPlane, coverPathPepper, coverPathMandrill, binaryWatermark, outputFolder)

    outputFolder = "src/jvmMain/resources/benchmarking/image/LSB/testPositions/"
    var psnrs = mutableListOf<Double>()
    var ssims = mutableListOf<Double>()
    var t = testLSBPositions(coverPathLena, binaryWatermark, outputFolder, "Lena")
    psnrs.addAll(t.first)
    ssims.addAll(t.second)
    t = testLSBPositions(coverPathPlane, binaryWatermark, outputFolder, "Plane")
    psnrs.addAll(t.first)
    ssims.addAll(t.second)
    t = testLSBPositions(coverPathPepper, binaryWatermark, outputFolder, "Peppers")
    psnrs.addAll(t.first)
    ssims.addAll(t.second)
    t = testLSBPositions(coverPathMandrill, binaryWatermark, outputFolder, "Mandrill")
    psnrs.addAll(t.first)
    ssims.addAll(t.second)
    for (i in 0 until 8) {
        println("PNSR Position ${i}: %.2f".format( (psnrs[i]+psnrs[i+8]+psnrs[i+16]+psnrs[i+24])/4 ))
        println("SSIM Position ${i}: %.2f\n".format( (ssims[i]+ssims[i+8]+ssims[i+16]+ssims[i+24])/4 ))
    }
//    PNSR Position 1: 34,26
//    PNSR Position 2: 41,19
//    PNSR Position 3: 46,94
//    PNSR Position 4: 52,91
//    PNSR Position 5: 59,00
//    PNSR Position 6: 64,96
//    PNSR Position 7: 71,10
}

fun testLSBPositions(coverPath:String, binaryWatermark: Array<IntArray>, outputFolder:String, name:String): Pair<MutableList<Double>,MutableList<Double>> {
    var bufImage: BufferedImage = ImageIO.read(File(coverPath))
    var coverImg = image2channel(bufImage).toRGB()
    val width = binaryWatermark[0].size
    val height = binaryWatermark.size

    var psnrs = mutableListOf<Double>()
    var ssims = mutableListOf<Double>()
    for (i in 0 until 8) {
        val lsbCover = embedLSB(coverImg.channel1, binaryWatermark, position = i, skip = 32)
        saveColorImage(ImageChannels(lsbCover, coverImg.channel2, coverImg.channel3, ColorSpace.RGB), "${outputFolder}_${name}_${i}_watermarked.png")
        val recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = i, skip =32)
        saveBinaryImage(recLsb, "${outputFolder}_${name}_${i}_extracted.png")
        val psnr = PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_${name}_${i}_watermarked.png")))
        val ssim = ssimColor(bufImage, ImageIO.read(File("${outputFolder}_${name}_${i}_watermarked.png")))
        psnrs.add(psnr)
        ssims.add(ssim)
    }
    return Pair(psnrs, ssims)
}

fun testLSBChanells(coverPathLena:String, coverPathPlane:String, coverPathPepper:String, coverPathMandrill:String, binaryWatermark: Array<IntArray>, outputFolder:String){
    val psnr1 = mutableListOf<Double>()
    val psnr2 = mutableListOf<Double>()
    val psnr3 = mutableListOf<Double>()
    var bufImage: BufferedImage = ImageIO.read(File(coverPathLena))
    var coverImg = image2channel(bufImage).toRGB()
    val width = binaryWatermark[0].size
    val height = binaryWatermark.size

    var lsbCover = embedLSB(coverImg.channel1, binaryWatermark, position = 6, skip = 64)
    saveColorImage(ImageChannels(lsbCover, coverImg.channel2, coverImg.channel3, ColorSpace.RGB), "${outputFolder}_Lena_ch1_watermarked.png")
    var recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Lena_ch1_extracted.png")
    lsbCover = embedLSB(coverImg.channel2, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(coverImg.channel1, lsbCover, coverImg.channel3, ColorSpace.RGB), "${outputFolder}_Lena_ch2_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Lena_ch2_extracted.png")
    lsbCover = embedLSB(coverImg.channel3, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(coverImg.channel1, coverImg.channel2, lsbCover, ColorSpace.RGB), "${outputFolder}_Lena_ch3_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Lena_ch3_extracted.png")
    psnr1.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Lena_ch1_watermarked.png"))))
    psnr2.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Lena_ch2_watermarked.png"))))
    psnr3.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Lena_ch3_watermarked.png"))))

    //Plane
    bufImage = ImageIO.read(File(coverPathPlane))
    coverImg = image2channel(bufImage).toRGB()
    lsbCover = embedLSB(coverImg.channel1, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(lsbCover, coverImg.channel2, coverImg.channel3, ColorSpace.RGB), "${outputFolder}_Plane_ch1_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Plane_ch1_extracted.png")
    lsbCover = embedLSB(coverImg.channel2, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(coverImg.channel1, lsbCover, coverImg.channel3, ColorSpace.RGB), "${outputFolder}_Plane_ch2_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Plane_ch2_extracted.png")
    lsbCover = embedLSB(coverImg.channel3, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(coverImg.channel1, coverImg.channel2, lsbCover, ColorSpace.RGB), "${outputFolder}_Plane_ch3_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Plane_ch3_extracted.png")
    psnr1.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Plane_ch1_watermarked.png"))))
    psnr2.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Plane_ch2_watermarked.png"))))
    psnr3.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Plane_ch3_watermarked.png"))))

    //Peppers
    bufImage = ImageIO.read(File(coverPathPepper))
    coverImg = image2channel(bufImage).toRGB()
    lsbCover = embedLSB(coverImg.channel1, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(lsbCover, coverImg.channel2, coverImg.channel3, ColorSpace.RGB), "${outputFolder}_Peppers_ch1_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Peppers_ch1_extracted.png")
    lsbCover = embedLSB(coverImg.channel2, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(coverImg.channel1, lsbCover, coverImg.channel3, ColorSpace.RGB), "${outputFolder}_Peppers_ch2_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Peppers_ch2_extracted.png")
    lsbCover = embedLSB(coverImg.channel3, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(coverImg.channel1, coverImg.channel2, lsbCover, ColorSpace.RGB), "${outputFolder}_Peppers_ch3_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Peppers_ch3_extracted.png")
    psnr1.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Peppers_ch1_watermarked.png"))))
    psnr2.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Peppers_ch2_watermarked.png"))))
    psnr3.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Peppers_ch3_watermarked.png"))))

    //Mandrill
    bufImage = ImageIO.read(File(coverPathMandrill))
    coverImg = image2channel(bufImage).toRGB()
    lsbCover = embedLSB(coverImg.channel1, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(lsbCover, coverImg.channel2, coverImg.channel3, ColorSpace.RGB), "${outputFolder}_Mandrill_ch1_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Mandrill_ch1_extracted.png")
    lsbCover = embedLSB(coverImg.channel2, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(coverImg.channel1, lsbCover, coverImg.channel3, ColorSpace.RGB), "${outputFolder}_Mandrill_ch2_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Mandrill_ch2_extracted.png")
    lsbCover = embedLSB(coverImg.channel3, binaryWatermark, position = 6, skip = 32)
    saveColorImage(ImageChannels(coverImg.channel1, coverImg.channel2, lsbCover, ColorSpace.RGB), "${outputFolder}_Mandrill_ch3_watermarked.png")
    recLsb = decodeLSB(lsbCover, orig_width = width, orig_height = height, position = 6, skip = 32)
    saveBinaryImage(recLsb, "${outputFolder}_Mandrill_ch3_extracted.png")
    psnr1.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Mandrill_ch1_watermarked.png"))))
    psnr2.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Mandrill_ch2_watermarked.png"))))
    psnr3.add(PSNRColor(bufImage, ImageIO.read(File("${outputFolder}_Mandrill_ch3_watermarked.png"))))

    println("PNSR Channel 1: %.2f".format(psnr1.average()))
    println("PNSR Channel 2: %.2f".format(psnr2.average()))
    println("PNSR Channel 3: %.2f".format(psnr3.average()))
//    output:
//    PNSR Channel 1: 65,70
//    PNSR Channel 2: 64,89
//    PNSR Channel 3: 64,97

}