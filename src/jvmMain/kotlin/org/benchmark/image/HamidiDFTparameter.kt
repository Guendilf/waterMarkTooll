package org.benchmark.image

import Cover
import me.tongfei.progressbar.ProgressBar
import org.image.ColorSpace
import org.image.ImageChannels
import org.image.PSNRColor
import org.image.decodeHamidi
import org.image.genPsudoRandomSeq
import org.image.image2channel
import org.image.loadBinaryImage
import org.image.normalizedCorrelation
import org.image.pixelDifference
import org.image.saveColorImage
import org.image.ssimColor
import org.image.toBufferedImage
import org.image.toRGB
import java.awt.image.BufferedImage
import java.io.File
import java.util.Random
import javax.imageio.ImageIO
import kotlin.collections.List

fun main(){
    val strengths = (1..50 step 5) +
            (100..1000 step 100) +
            (1000..10000 step 1000)
    val testPositions: List<Pair<Int, Int>> = (0..7).flatMap { i ->
        (0..7).map { j -> Pair(i, j) }
    }
    val defaultPos: List<Pair<Int, Int>> = listOf(
        Pair(2,2), Pair(2,3), Pair(2,4),
        Pair(3,2), Pair(3,3), Pair(3,4),
        Pair(4,2), Pair(4,3), Pair(4,4)
    )



    val lenePath = "src/jvmMain/resources/benchmarking/image/Cover/lena_color256x256.png"
    val rocketWatermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/rocket32x32.png"//download
    val rocketWatermark = loadBinaryImage(File(rocketWatermarkPath))
    val flatRocketWatermark = rocketWatermark.flatMap { it.toList() }.toIntArray()

    var bufImage: BufferedImage = ImageIO.read(File(lenePath))
    var coverImg = image2channel(bufImage).toRGB()

    val outputFolder = "E:\\Workspace Java\\wasser\\src\\jvmMain\\resources\\benchmarking\\image\\DFT\\parameterTest"

    //kTest(strengths, lenePath, rocketWatermarkPath, outputFolder+"Strength")
    val positions = genPositions()
    positionTest(positions, lenePath, rocketWatermarkPath, outputFolder+"Position")


    println("fertig")
}

fun embeddHamidiColor2(coverImg: ImageChannels, watermark1: IntArray, outputFolder: String, name:String,
                               size:Int, strength:Int, positions:List<Pair<Int, Int>>, pn0:List<Int>, pn1:List<Int>): Pair<ImageChannels, Array<IntArray>> {

    val dumyCover = Cover(FileType.Png)
    var newArray = hamidiColorController(coverImg.channel2, watermark1, positions, pn0, pn1, strength)
    var watermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
    var outputPath = saveColorImage(watermarked, "$outputFolder\\${name}_rocket_watermarked.png")
    var loadedWatermarkedImage = ImageIO.read(File(outputPath))
    var watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
    var recWatermark = decodeHamidi(
        dumyCover,
        watermarkedImg.channel2,
        watermarkSize = size,
        outputPath = "$outputFolder\\${name}_rocket_extracted.png"
    )
    var recWatermarkImg = loadBinaryImage(File(recWatermark))
    return Pair(watermarked, recWatermarkImg)
}

private fun genPositions(): MutableList<List<Pair<Int, Int>>> {
    val allPos = mutableListOf<List<Pair<Int, Int>>>()
    // 1x1 Blocks -> 64
    for (i in 0 until 8) {
        for (j in 0 until 8) {
            allPos.add(listOf(Pair(i, j)))
        }
    }

    // 2x2 Blocks -> 52
    for (i in 0 until 7) { //the starting point of last block is at (6,6)
        for (j in 0 until 7) {
            val square = listOf(
                Pair(i, j),
                Pair(i, j + 1),
                Pair(i + 1, j),
                Pair(i + 1, j + 1)
            )
            allPos.add(square)
        }
    }

    // 3x3 Blocks -> 38
    for (i in 0 until 6) { //the starting point of last block is at (5,5)
        for (j in 0 until 6) {
            val square = listOf(
                Pair(i, j), Pair(i, j + 1), Pair(i, j + 2),
                Pair(i + 1, j), Pair(i + 1, j + 1), Pair(i + 1, j + 2),
                Pair(i + 2, j), Pair(i + 2, j + 1), Pair(i + 2, j + 2)
            )
            allPos.add(square)
        }
    }
    return allPos
}

private fun positionTest(positions: List<List<Pair<Int, Int>>>, coverImgPath: String, watermarkPath: String, outputFolder: String){
    var bufImage: BufferedImage = ImageIO.read(File(coverImgPath))
    var coverImg = image2channel(bufImage).toRGB()
    val rocketWatermarkPath = watermarkPath//download
    val rocketWatermark = loadBinaryImage(File(rocketWatermarkPath))
    val flatRocketWatermark = rocketWatermark.flatMap { it.toList() }.toIntArray()
    //val k = 9600
    val k = 6000

    val random = Random(key1)
    val sequenceLength = 9
    var pn0 = genPsudoRandomSeq(random, sequenceLength)
    var pn1 = genPsudoRandomSeq(random, sequenceLength)

    val psnrList = mutableListOf<Double>()
    val ssimList = mutableListOf<Double>()
    val ncList = mutableListOf<Double>()
    val diffList = mutableListOf<Int>()
    ProgressBar("Position-Test", positions.size.toLong()).use { pb ->
        for (pos in positions) {
            var fileId = ""
            if (pos.size == 1){
                fileId = "Level1_${pos[0]}"
            }else if (pos.size == 4) {
                fileId = "Level2_${pos[0]}"
            } else if (pos.size == 9) {
                fileId = "Level3_${pos[0]}"
            }else{
                fileId = "keine Ahnung ${pos.size}"
                println(fileId)
            }
            if (pn0.size<pos.size) {
                val sequenceLength = pos.size
                pn0 = genPsudoRandomSeq(random, sequenceLength)
                pn1 = genPsudoRandomSeq(random, sequenceLength)
                println("resize pn0 to ${pn0.size} at id: $fileId")
            }
            fileId = fileId.replace("(", "").replace(")", "").replace(",", "_")
            val (watermarked, extracted) = embeddHamidiColor2(
                coverImg,
                flatRocketWatermark,
                outputFolder,
                fileId,
                32,
                strength = k,
                positions = pos,
                pn0 = pn0,
                pn1 = pn1
            )
            val watermarkedImg = watermarked.toBufferedImage()
            var psnrValue = PSNRColor(bufImage, watermarkedImg)
            var ssimValue = ssimColor(bufImage, watermarkedImg)

            var ncValue = normalizedCorrelation(rocketWatermark, extracted)
            var difference = pixelDifference(rocketWatermark, extracted)
            psnrList.add(psnrValue)
            ssimList.add(ssimValue)
            ncList.add(ncValue)
            diffList.add(difference)
            pb.step()
        }
    }

    val groupedResults = mutableMapOf<Int, MutableList<String>>()
    for (i in psnrList.indices) {
        val level = when (positions[i].size) {
            1 -> 1
            4 -> 2
            9 -> 3
            else -> -1
        }
        val posString = positions[i].joinToString("_") { "(${it.first}_${it.second})" }
        val line = "$posString,${psnrList[i]},${ssimList[i]},${ncList[i]},${diffList[i]}"
        groupedResults.computeIfAbsent(level) { mutableListOf() }.add(line)
    }

    //every level in own csv
    for ((level, lines) in groupedResults) {
        val csvFile = File("$outputFolder/Level${level}_results.csv")
        csvFile.printWriter().use { out ->
            out.println("position,psnr,ssim,nc,difference")
            lines.forEach { out.println(it) }
        }
    }
}


private fun kTest(strengths: List<Int>, coverImgPath: String, watermarkPath: String, outputFolder: String) {
    var bufImage: BufferedImage = ImageIO.read(File(coverImgPath))
    var coverImg = image2channel(bufImage).toRGB()
    val rocketWatermarkPath = watermarkPath//download
    val rocketWatermark = loadBinaryImage(File(rocketWatermarkPath))
    val flatRocketWatermark = rocketWatermark.flatMap { it.toList() }.toIntArray()
    val defaultPos: List<Pair<Int, Int>> = listOf(
        Pair(2,2), Pair(2,3), Pair(2,4),
        Pair(3,2), Pair(3,3), Pair(3,4),
        Pair(4,2), Pair(4,3), Pair(4,4)
    )
    val sequenceLength = defaultPos.size
    val random = Random(key1)
    val pn0 = genPsudoRandomSeq(random, sequenceLength)
    val pn1 = genPsudoRandomSeq(random, sequenceLength)

    val psnrList = mutableListOf<Double>()
    val ssimList = mutableListOf<Double>()
    val ncList = mutableListOf<Double>()
    val diffList = mutableListOf<Int>()
    ProgressBar("Stärke-Test", strengths.size.toLong()).use { pb ->
        for (k in strengths) {
            val (watermarked, extracted) = embeddHamidiColor2(
                coverImg,
                flatRocketWatermark,
                outputFolder,
                "lena_${k}",
                32,
                strength = k,
                positions = defaultPos,
                pn0 = pn0,
                pn1 = pn1
            )
            val watermarkedImg = watermarked.toBufferedImage()
            var psnrValue = PSNRColor(bufImage, watermarkedImg)
            var ssimValue = ssimColor(bufImage, watermarkedImg)

            var ncValue = normalizedCorrelation(rocketWatermark, extracted)
            var difference = pixelDifference(rocketWatermark, extracted)
            psnrList.add(psnrValue)
            ssimList.add(ssimValue)
            ncList.add(ncValue)
            diffList.add(difference)
            pb.step()
        }
        bufImage = ImageIO.read(File(coverImgPath))
        coverImg = image2channel(bufImage)
        var newArray = hamidiColorController(coverImg.channel2, flatRocketWatermark, defaultPos, pn0, pn1, 9600)
        val yCbCrYWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
        var outputPath = saveColorImage(yCbCrYWatermarked, "$outputFolder/lena_9600_watermarked.png")

        var loadedWatermarkedImage = ImageIO.read(File(outputPath))
        var watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
        var recWatermark = decodeHamidi(dumyCover, watermarkedImg.channel2, outputPath="$outputFolder/lena_9600_Recovered.png")
    }
    //save values in csv
    print(ncList)
    val csvFile = File("$outputFolder/HadmidiStrengthParameterResults.csv")
    csvFile.printWriter().use { out ->
        out.println("strength,psnr,ssim,nc,difference")
        for (i in strengths.indices) {
            out.println("${strengths[i]},${psnrList[i]},${ssimList[i]},${ncList[i]},${diffList[i]}")
        }
    }
}