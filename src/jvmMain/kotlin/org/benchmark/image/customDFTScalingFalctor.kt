package org.benchmark.image

import me.tongfei.progressbar.ProgressBar
import org.image.ImageChannels
import org.image.PSNRColor
import org.image.decodeDftJiaLike
import org.image.embeddDftJiaLike
import org.image.image2channel
import org.image.loadBinaryImage
import org.image.normalizedCorrelation
import org.image.pixelDifference
import org.image.toRGB
import org.jfree.chart.ChartFactory
import org.jfree.chart.ChartUtils
import org.jfree.data.xy.XYSeries
import org.jfree.data.xy.XYSeriesCollection
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.round

fun main(){
    val scalings = generateSequence(0.0) { it + 20.0 }
        .takeWhile { it <= 1000.0 }
        .toList()
    val folder = "src/jvmMain/resources/benchmarking/image/customDFT"
    //val coverPath = "src/jvmMain/resources/benchmarking/image/Cover/plane 512x512.png"
    val coverPath = "src/jvmMain/resources/benchmarking/image/Cover/lena_color256x256.png"

    val coverFile = File(coverPath)
    val coverBufImgRGB: BufferedImage = ImageIO.read(coverFile)
    val coverImgChanRGB:ImageChannels = image2channel(coverBufImgRGB).toRGB()


    val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/rocket32x32.png"
    //val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/rocketRGB32x32.png"
    //val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/Watermark.png" //RGB 64x64
    val watermarkFile = File(watermarkPath)
    val waterBufImgRGB: BufferedImage = ImageIO.read(watermarkFile)
    val waterImgChanRGB:ImageChannels = image2channel(waterBufImgRGB).toRGB()

    val watermarkBin = loadBinaryImage(watermarkFile)


    var psnrs = mutableListOf<Double>()
    var allNc = mutableListOf<Double>()
    var diffPixels = mutableListOf<Int>()
    ProgressBar("Scaling", scalings.size.toLong()).use { pb ->
        for (scaling in scalings) {
            val customDft = embeddDftJiaLike(
                coverImgChanRGB,
                watermarkBin,
                scale = scaling,
                channels = 2,
                output = "$folder/testScaling_watermarked.png"
            )
            val recCustomDft = decodeDftJiaLike(
                customDft,
                orig_width = waterImgChanRGB.width,
                orig_height = waterImgChanRGB.height,
                scale = scaling,
                channel = 2,
                output = "$folder/testScaling_extracted.png"
            )
            val recWatermark = loadBinaryImage(File("$folder/testScaling_extracted.png"))
            val watermarkedBuf = ImageIO.read(File(customDft))

            var psnrValue = PSNRColor(coverBufImgRGB, watermarkedBuf)
            psnrs.add(round(psnrValue))
            allNc.add(round(normalizedCorrelation(watermarkBin, recWatermark) * 1000) / 1000.0)
            diffPixels.add(pixelDifference(watermarkBin, recWatermark))
            pb.step()
        }
    }
    val seriesPsnr = XYSeries("PSNR vs Scaling")
    val seriesNc = XYSeries("Nc vs Scaling")
    val seriesPixel = XYSeries("PixelDiff vs Scaling")
    for (i in scalings.indices) {
        seriesPsnr.add(scalings[i], psnrs[i])
        seriesNc.add(scalings[i], allNc[i])
        seriesPixel.add(scalings[i], diffPixels[i])
    }
    val datasetPsnr = XYSeriesCollection(seriesPsnr)
    val datasetNc = XYSeriesCollection(seriesNc)
    val datasetPixel = XYSeriesCollection(seriesPixel)
    val chart1 = ChartFactory.createXYLineChart(
        "PSNR vs Scaling",
        "Scaling",
        "PSNR",
        datasetPsnr
    )
    val chart2 = ChartFactory.createXYLineChart(
        "Nc vs Scaling",
        "Scaling",
        "Nc",
        datasetNc
    )
    val chart3 = ChartFactory.createXYLineChart(
        "PixelDiff vs Scaling",
        "Scaling",
        "PixelDiff",
        datasetPixel
    )
    ChartUtils.saveChartAsPNG(File("$folder/3psnr_scaling_plot.png"), chart1, 800, 600)
    ChartUtils.saveChartAsPNG(File("$folder/3nc_scaling_plot.png"), chart2, 800, 600)
    ChartUtils.saveChartAsPNG(File("$folder/3pixel_scaling_plot.png"), chart3, 800, 600)
}