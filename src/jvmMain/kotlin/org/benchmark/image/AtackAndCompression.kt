package org.benchmark.image

import Cover
import decodeOpenStego
import me.tongfei.progressbar.ProgressBar
import org.image.ColorSpace
import org.image.ImageChannels
import org.image.PSNRColor
import org.image.ssimColor
import org.image.decodeArnold
import org.image.decodeDftJiaLike
import org.image.decodeHamidi
import org.image.decodeJia
import org.image.decodeLSB
import org.image.embbedJia
import org.image.embedLSB
import org.image.embeddDftJiaLike
import org.image.genPsudoRandomSeq
import org.image.image2channel
import org.image.loadBinaryImage
import org.image.normalizedCorrelation
import org.image.pixelDifference
import org.image.saveBinaryImage
import org.image.saveColorImage
import org.image.padBinary
import org.image.toRGB
import org.master.PythonController.getPythonExecutable
import useOpenstego
import java.awt.image.BufferedImage
import java.io.File
import java.util.Random
import javax.imageio.ImageIO
import kotlin.IntArray
//import org.opencv.core.*
//import org.opencv.imgproc.Imgproc
import java.util.Base64
import kotlin.math.round
import round as roundList


val positions: List<Pair<Int, Int>> = listOf(
    Pair(2,2), Pair(2,3), Pair(2,4),
    Pair(3,2), Pair(3,3), Pair(3,4),
    Pair(4,2), Pair(4,3), Pair(4,4)
)
val dctPositions = listOf(10)
val key1: Long = 4L
val key2: Int = 10
val strength: Int = 6000//9600
val sequenceLength = positions.size
val random = Random(key1)
val pn0 = genPsudoRandomSeq(random, sequenceLength)
val pn1 = genPsudoRandomSeq(random, sequenceLength)

val dumyCover = Cover(FileType.Png)

fun main(){
    val outputFolder = "src/jvmMain/resources2/benchmarking/image/Watermarked"
    val imgnetFolder = "src/jvmMain/resources2/benchmarking/image/imagenet/"

    //val planePath = "src/jvmMain/resources2/benchmarking/image/Cover/plane512x512.png"
    //val peppersPath = "src/jvmMain/resources2/benchmarking/image/Cover/peppers512x512.tiff"
    //val mandrillPath = "src/jvmMain/resources2/benchmarking/image/Cover/mandrill512x512.tiff"
    //val lenePath = "src/jvmMain/resources2/benchmarking/image/Cover/lena_color512x512.tiff"
    val planePath = "src/jvmMain/resources2/benchmarking/image/Cover/plane 256x256.png"
    val peppersPath = "src/jvmMain/resources2/benchmarking/image/Cover/peppers256x256.png"
    val mandrillPath = "src/jvmMain/resources2/benchmarking/image/Cover/mandrill256x256.png"
    val lenePath = "src/jvmMain/resources2/benchmarking/image/Cover/lena_color256x256.png"


    val rocketWatermarkPath = "src/jvmMain/resources2/benchmarking/image/Watermark/rocket32x32.png"
    val tuWatermarkPath = "src/jvmMain/resources2/benchmarking/image/Watermark/TUDO32x32.png"
    val rocketWatermark = loadBinaryImage(File(rocketWatermarkPath))
    val tuWatermark = loadBinaryImage(File(tuWatermarkPath))
    val flatRocketWatermark = rocketWatermark.flatMap { it.toList() }.toIntArray()
    val flatTuWatermark = tuWatermark.flatMap { it.toList() }.toIntArray()


    baselineBspImg(planePath, peppersPath, mandrillPath, lenePath, rocketWatermarkPath, rocketWatermark, flatRocketWatermark, tuWatermarkPath, tuWatermark, flatTuWatermark, outputFolder)
//    baselineImgNet(imgnetFolder, outputFolder, flatRocketWatermark, flatTuWatermark, rocketWatermark, tuWatermark, rocketWatermarkPath, tuWatermarkPath)



    //val methods = listOf("dctZhao", "dftHamidi", "dwtJia", "OpenStego", "LSB", "customDFT")
    val methods = listOf("customDFT")
    val attacks = listOf("gaus", "saltPepper",
        "butter-lowpass", "lowpass", "lowpass85",
        "highpass_clip10_add",
        "median", "wiener",
        "rotate", "enlarge", "shrink", "crop")

    attackAndEvaluate(methods, attacks, rocketWatermark, outputFolder)



    //Test Jia one image

//    val pythonExecutable = getPythonExecutable()
//    val process = ProcessBuilder(pythonExecutable, "src/jvmMain/kotlin/org/benchmark/image/imgAttackWorker.py")
//        .redirectError(ProcessBuilder.Redirect.INHERIT)
//        .start()
//    val writer = process.outputStream.bufferedWriter()
//    val reader = process.inputStream.bufferedReader()
//    var file = File("src/jvmMain/resources2/benchmarking/image/Watermarked/testJia.png")
//    val pathB64 = Base64.getEncoder().encodeToString(file.absolutePath.toByteArray(Charsets.UTF_8))
//    writer.write("butter-lowpass $pathB64\n")
//    writer.flush()
//    val response = reader.readLine()
//    if (response.contains("ERROR")) {
//        println("Error from Python script: $response")
//        println("Breaking file: ${file.absolutePath}")
//    }
//    val attackedFilePath = "src/jvmMain/resources2/imageInterim/attackedWatermark.png"
//    var bufImage: BufferedImage = ImageIO.read(File(attackedFilePath))
//    var watermarkedAttackedImg = image2channel(bufImage).toRGB()
//
//    var splitName = file.name.split("_")
//    saveColorImage(watermarkedAttackedImg,"src/jvmMain/resources2/benchmarking/image/Watermarked/testJiaAttacked.png")//------------löschen!!!
//
//    val tmpExtracted = "src/jvmMain/resources2/benchmarking/image/Watermarked/testJiaAttackedExtracted.png"
//    //var recWatermark = Array(32) { IntArray(32) { 0 } }
//    val result = decodeJia(
//        attackedFilePath,
//        orig_width = 32,
//        orig_height = 32,
//        output = tmpExtracted,
//        channel = 0
//    )
//    val recWatermark = ImageIO.read(File(result))
//
//    val rocketWatermarkPath2 = "src/jvmMain/resources2/benchmarking/image/Watermark/rocketRGB32x32.png"
//    val rocketWatermark2 = ImageIO.read(File(rocketWatermarkPath2))
//    //println(round(normalizedCorrelation(rocketWatermark, recWatermark) * 1000) / 1000.0)
//    println(PSNRColor(rocketWatermark2, recWatermark))




    println("-------------------ImageNet Bilder analysieren-------------------")
    /**
     * Method,Attack,NC,PixelDifference
     * dwtJia,gaus,0.68675,160.25
     * dwtJia,saltPepper,0.66725,141.75
     * clip     dwtJia,butter-lowpass,0.6435,148.0
     * clip     dwtJia,window-lowpass,0.38,219.0
     * clip     dwtJia,lowpass,0.21100000000000002,267.25
     * ??   dwtJia,highpass,0.15525,307.25
     * !!   dwtJia,median,0.35024999999999995,310.5
     * !!   dwtJia,wiener,0.16475,339.5
     * dwtJia,rotate,0.06050000000000001,289.0
     * nearest  dwtJia,enlarge,0.08075,266.5
     * dwtJia,shrink,0.04175,266.75
     * dwtJia,crop,0.77975,157.0
     */



    println("fertig")
}

fun attackAndEvaluate(methods:List<String>, attacks:List<String>, rocketWatermark:Array<IntArray>, outputFolder:String){
    //python setup
    val pythonExecutable = getPythonExecutable()
    val process = ProcessBuilder(pythonExecutable, "src/jvmMain/kotlin/org/benchmark/image/imgAttackWorker.py")
        .redirectError(ProcessBuilder.Redirect.INHERIT)
        .start()
    val writer = process.outputStream.bufferedWriter()
    val reader = process.inputStream.bufferedReader()

    val csvFile = File("src/jvmMain/resources2/benchmarking/image/attack/results.csv")
    csvFile.printWriter().use { pw ->
        pw.println("Method,Attack,NC,PixelDifference")
    }
    for (method in methods){
        var methodFolder = File("src/jvmMain/resources2/benchmarking/image/attack/${method}")
        if (!methodFolder.exists()) {
            methodFolder.mkdirs()
        }
        ProgressBar("Angriffe für $method", attacks.size.toLong()).use { pb ->
            for (attack in attacks) {
                if (attack=="shrink" && method=="dwtJia"){
                    val td = 0
                }
                var attackFolder = File("src/jvmMain/resources2/benchmarking/image/attack/${method}/${attack}")
                if (!attackFolder.exists()) {
                    attackFolder.mkdirs()
                }
                //val srcPath = "$outputFolder/${method}/imgNet"
                val srcPath = "$outputFolder/${method}"
                val dir = File(srcPath)
                var allNc = mutableListOf<Double>()
                var allPixelDiff = mutableListOf<Int>()
                for (file in dir.listFiles() ?: emptyArray()) {
                    if (!(file.name.endsWith(".png", ignoreCase = true))) {
                        continue
                    }
                    if (file.name.contains("rocket_watermarked")) {
                        //                    val imageMat: Mat = Imgcodecs.imread("pfad/zum/bild.jpg", Imgcodecs.IMREAD_COLOR)
                        val pathB64 = Base64.getEncoder().encodeToString(file.absolutePath.toByteArray(Charsets.UTF_8))
                        writer.write("$attack $pathB64\n")
                        writer.flush()
                        val response = reader.readLine()
                        if (response.contains("ERROR")) {
                            println("Error from Python script: $response")
                            println("Breaking file: ${file.absolutePath}")
                            break
                        }
                        val attackedFilePath = "src/jvmMain/resources2/imageInterim/attackedWatermark.png"
                        var bufImage: BufferedImage = ImageIO.read(File(attackedFilePath))
                        var watermarkedAttackedImg = image2channel(bufImage).toRGB()

                        var splitName = file.name.split("_")
                        saveColorImage(watermarkedAttackedImg,"$attackFolder/${splitName[0]}_${splitName[1]}_${attack}_attacked.png")//------------löschen!!!

                        val tmpExtracted = "src/jvmMain/resources2/imageInterim/attackedWatermarkExtracted.png"
                        var recWatermark = Array(32) { IntArray(32) { 0 } }
                        when (method) {
                            "dctZhao" -> {
                                recWatermark = decodeArnold(watermarkedAttackedImg.channel2, 8, 32, dctPositions)
                                //saveBinaryImage(recWatermark, "$outputFolder/dctZhao/plane_rocket_extracted.png")
                            }

                            "dftHamidi" -> {
                                val result = decodeHamidi(
                                    dumyCover,
                                    watermarkedAttackedImg.channel2,
                                    watermarkSize = 32,
                                    outputPath = tmpExtracted
                                )
                                recWatermark = loadBinaryImage(File(result))
                                File(tmpExtracted).delete()
                            }

                            "dwtJia" -> {
                                val result = decodeJia(
                                    attackedFilePath,
                                    orig_width = 32,
                                    orig_height = 32,
                                    output = tmpExtracted,
                                    channel = 2
                                )
                                recWatermark = loadBinaryImage(File(result))
                                if (attack=="shrink" || recWatermark.size != 32 || recWatermark[0].size != 32){
                                    recWatermark = padBinary(recWatermark, 32, 32)
                                }

                                File(tmpExtracted).delete()
                            }

                            "OpenStego" -> {
                                val result = decodeOpenStego(attackedFilePath, output = tmpExtracted)
                                if (result.contains("ERROR")) {
                                    println("OpenStego could not extract watermark from ${file.name}")
                                    allNc.add(0.toDouble())
                                    allPixelDiff.add(32*32)
                                    continue
                                }
                                recWatermark = loadBinaryImage(File(result))
                                File(tmpExtracted).delete()
                            }

                            "LSB" -> {
                                recWatermark = decodeLSB(watermarkedAttackedImg.channel2, 32, 32, 6, 32)
                                saveBinaryImage(recWatermark, "$outputFolder/LSB/plane_TUDO_extracted.png")
                            }

                            "customDFT" -> {
                                val result = decodeDftJiaLike(attackedFilePath, orig_width = 32, orig_height = 32, output = tmpExtracted, channel = 2)
                                recWatermark = loadBinaryImage(File(result))
                                File(tmpExtracted).delete()
                            }

                            else -> {
                                println("unknown method: $method")
                                return
                            }
                        }
                        splitName = file.name.split("_")
                        saveBinaryImage(recWatermark, "$attackFolder/${splitName[0]}_${splitName[1]}_${attack}_extracted.png")
                        try {
                            allNc.add(round(normalizedCorrelation(rocketWatermark, recWatermark) * 1000) / 1000.0)
                        }catch (e:Exception){
                            println("Error calculating NC for file: ${file.absolutePath}")
                            allNc.add(0.toDouble())
                        }
                        try {
                            allPixelDiff.add(pixelDifference(rocketWatermark, recWatermark))
                        }catch (e:Exception){
                            println("Error calculating PixelDifference for file: ${file.absolutePath}")
                            allPixelDiff.add(32*32)
                        }
                    }

                }
                csvFile.appendText("$method,$attack,${allNc.average()},${allPixelDiff.average()}\n")
                pb.step()
            }
        }
    }
    csvFile.forEachLine { println(it) }
    writer.write("exit\n")
    writer.flush()
    process.waitFor()
}

fun cropCenter(img: BufferedImage, cropW: Int, cropH: Int): BufferedImage {
    val x = (img.width - cropW) / 2
    val y = (img.height - cropH) / 2
    return img.getSubimage(x, y, cropW, cropH)
}
/**
fun matToBufferedImage(mat: Mat): BufferedImage {
    val type = when (mat.channels()) {
        1 -> BufferedImage.TYPE_BYTE_GRAY
        3 -> BufferedImage.TYPE_3BYTE_BGR
        else -> throw IllegalArgumentException("Unsupported Mat channel count: ${mat.channels()}")
    }

    val bufferSize = mat.channels() * mat.cols() * mat.rows()
    val buffer = ByteArray(bufferSize)
    mat.get(0, 0, buffer)

    val image = BufferedImage(mat.cols(), mat.rows(), type)
    val targetPixels = (image.raster.dataBuffer as DataBufferByte).data
    System.arraycopy(buffer, 0, targetPixels, 0, buffer.size)
    return image
}
fun addGaussianNoiseSNR(image: Mat, snrDb: Double): Mat {
    val signalPower = Core.mean(image).`val`[0].pow(2.0)
    val snrLinear = 10.0.pow(snrDb / 10.0)
    val noisePower = signalPower / snrLinear
    val noiseStd = sqrt(noisePower)

    val noise = Mat(image.size(), image.type())
    Core.randn(noise, 0.0, noiseStd * 255)
    val noisy = Mat()
    Core.add(image, noise, noisy)
    return noisy
}

// Salt & Pepper Noise
fun addSaltAndPepperNoise(image: Mat, saltProb: Double = 0.01, pepperProb: Double = 0.01): Mat {
    val noisy = image.clone()
    val total = image.rows() * image.cols()
    val numSalt = (saltProb * total).toInt()
    val numPepper = (pepperProb * total).toInt()

    val rand = Random.Default

    repeat(numSalt) {
        val x = rand.nextInt(image.cols())
        val y = rand.nextInt(image.rows())
        noisy.put(y, x, 255.0)
    }

    repeat(numPepper) {
        val x = rand.nextInt(image.cols())
        val y = rand.nextInt(image.rows())
        noisy.put(y, x, 0.0)
    }

    return noisy
}

// Lowpass (Blur)
fun lowpassFilter(image: Mat, kernelSize: Int = 3): Mat {
    val dst = Mat()
    Imgproc.blur(image, dst, Size(kernelSize.toDouble(), kernelSize.toDouble()))
    return dst
}

// Highpass (Original - Lowpass)
fun highpassFilter(image: Mat, kernelSize: Int = 3): Mat {
    val lowpass = lowpassFilter(image, kernelSize)
    val dst = Mat()
    Core.subtract(image, lowpass, dst)
    return dst
}

// Median Filter
fun medianFilter(image: Mat, kernelSize: Int = 3): Mat {
    val dst = Mat()
    Imgproc.medianBlur(image, dst, kernelSize)
    return dst
}

// Rotation
fun rotateImage(image: Mat, angle: Double): Mat {
    val center = Point(image.width() / 2.0, image.height() / 2.0)
    val rotMat = Imgproc.getRotationMatrix2D(center, angle, 1.0)
    val dst = Mat()
    Imgproc.warpAffine(image, dst, rotMat, image.size())
    return dst
}

// Resize
fun resizeImage(image: Mat, scale: Double): Mat {
    val dst = Mat()
    Imgproc.resize(image, dst, Size(image.width() * scale, image.height() * scale), 0.0, 0.0, Imgproc.INTER_CUBIC)
    return dst
}

// Crop (weiße Box)
fun crop(image: Mat, x1: Int, y1: Int, x2: Int, y2: Int): Mat {
    val cropped = image.clone()
    Imgproc.rectangle(cropped, Point(x1.toDouble(), y1.toDouble()), Point(x2.toDouble(), y2.toDouble()), Scalar(255.0, 255.0, 255.0), -1)
    return cropped
}
*/


internal fun embeddHamidiColor(coverImg: ImageChannels, watermark1: IntArray, watermark2: IntArray, outputFolder: String, name:String, size:Int) {
    var newArray = hamidiColorController(coverImg.channel2, watermark1, positions, pn0, pn1, strength)
    var watermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
    var outputPath = saveColorImage(watermarked, "$outputFolder/${name}_rocket_watermarked.png")
    var loadedWatermarkedImage = ImageIO.read(File(outputPath))
    var watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
    var recWatermark = decodeHamidi(
        dumyCover,
        watermarkedImg.channel2,
        watermarkSize = size,
        outputPath = "$outputFolder/${name}_rocket_extracted.png"
    )

    newArray = hamidiColorController(coverImg.channel2, watermark2, positions, pn0, pn1, strength)
    watermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
    outputPath = saveColorImage(watermarked, "$outputFolder/${name}_TUDO_watermarked.png")
    loadedWatermarkedImage = ImageIO.read(File(outputPath))
    watermarkedImg = image2channel(loadedWatermarkedImage).toRGB()
    recWatermark = decodeHamidi(
        dumyCover,
        watermarkedImg.channel2,
        watermarkSize = size,
        outputPath = "$outputFolder/${name}_TUDO_extracted.png"
    )
}

fun baselineBspImg(planePath:String, peppersPath:String, mandrillPath:String, lenePath:String, rocketWatermarkPath:String, rocketWatermark:Array<IntArray>, flatRocketWatermark:IntArray, tuWatermarkPath:String, tuWatermark:Array<IntArray>, flatTuWatermark:IntArray, outputFolder:String){
    //---------hamidi
    //plane
    var bufImage: BufferedImage = ImageIO.read(File(planePath))
    var coverImg = image2channel(bufImage).toRGB()
    embeddHamidiColor(coverImg, flatRocketWatermark, flatTuWatermark, "$outputFolder/dftHamidi", "plane", 32)

    //pepper
    bufImage = ImageIO.read(File(peppersPath))
    coverImg = image2channel(bufImage).toRGB()
    embeddHamidiColor(coverImg, flatRocketWatermark, flatTuWatermark, "$outputFolder/dftHamidi", "peppers", 32)

    //mandrill
    bufImage = ImageIO.read(File(mandrillPath))
    coverImg = image2channel(bufImage).toRGB()
    embeddHamidiColor(coverImg, flatRocketWatermark, flatTuWatermark, "$outputFolder/dftHamidi", "mandrill", 32)

    //lena
    bufImage = ImageIO.read(File(lenePath))
    coverImg = image2channel(bufImage).toRGB()
    embeddHamidiColor(coverImg, flatRocketWatermark, flatTuWatermark, "$outputFolder/dftHamidi", "lena", 32)

//    //-------Jia
    //plane
//    bufImage = ImageIO.read(File(planePath))
//    coverImg = image2channel(bufImage).toRGB()
//    var watermarked = embbedJia(coverImg, null, flatRocketWatermark, output = "$outputFolder/dwtJia/plane_rocket_watermarked.png", channels = 2)
//    decodeJia(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/dwtJia/plane_rocket_extracted.png", channel = 2)
//    watermarked = embbedJia(coverImg, null, flatTuWatermark, output = "$outputFolder/dwtJia/plane_TUDO_watermarked.png", channels = 2)
//    decodeJia(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/dwtJia/plane_TUDO_extracted.png", channel = 2)
//
//    //pepper
//    bufImage = ImageIO.read(File(peppersPath))
//    coverImg = image2channel(bufImage).toRGB()
//    watermarked = embbedJia(coverImg, null, flatRocketWatermark, output = "$outputFolder/dwtJia/peppers_rocket_watermarked.png", channels = 2)
//    decodeJia(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/dwtJia/peppers_rocket_extracted.png", channel = 2)
//    watermarked = embbedJia(coverImg, null, flatTuWatermark, output = "$outputFolder/dwtJia/peppers_TUDO_watermarked.png", channels = 2)
//    decodeJia(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/dwtJia/peppers_TUDO_extracted.png", channel = 2)
//
//    //mandrill
//    bufImage = ImageIO.read(File(mandrillPath))
//    coverImg = image2channel(bufImage).toRGB()
//    watermarked = embbedJia(coverImg, null, flatRocketWatermark, output = "$outputFolder/dwtJia/mandrill_rocket_watermarked.png", channels = 2)
//    decodeJia(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/dwtJia/mandrill_rocket_extracted.png", channel = 2)
//    watermarked = embbedJia(coverImg, null, flatTuWatermark, output = "$outputFolder/dwtJia/mandrill_TUDO_watermarked.png", channels = 2)
//    decodeJia(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/dwtJia/mandrill_TUDO_extracted.png", channel = 2)
//
//    //lena
//    bufImage = ImageIO.read(File(lenePath))
//    coverImg = image2channel(bufImage).toRGB()
//    watermarked = embbedJia(coverImg, null, flatRocketWatermark, output = "$outputFolder/dwtJia/lena_rocket_watermarked.png", channels = 2)
//    decodeJia(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/dwtJia/lena_rocket_extracted.png", channel = 2)
//    watermarked = embbedJia(coverImg, null, flatTuWatermark, output = "$outputFolder/dwtJia/lena_TUDO_watermarked.png", channels = 2)
//    decodeJia(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/dwtJia/lena_TUDO_extracted.png", channel = 2)
//
//    //----Zhao
//    //plane
//    coverImg = image2channel(ImageIO.read(File(planePath))).toRGB()
//    var newArray = embeddArnold(coverImg.channel2, rocketWatermark, 8, 10, dctPositions)
//    var rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/plane_rocket_watermarked.png")
//    var watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    var recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
//    saveBinaryImage(recWatermark, "$outputFolder/dctZhao/plane_rocket_extracted.png")
//    newArray = embeddArnold(coverImg.channel2, tuWatermark, 8, 10, dctPositions)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/plane_TUDO_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
//    saveBinaryImage(recWatermark, "$outputFolder/dctZhao/plane_TUDO_extracted.png")
//
//    //peppers
//    coverImg = image2channel(ImageIO.read(File(peppersPath))).toRGB()
//    newArray = embeddArnold(coverImg.channel2, rocketWatermark, 8, 10, dctPositions)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/peppers_rocket_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
//    saveBinaryImage(recWatermark, "$outputFolder/dctZhao/peppers_rocket_extracted.png")
//    newArray = embeddArnold(coverImg.channel2, tuWatermark, 8, 10, dctPositions)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/peppers_TUDO_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
//    saveBinaryImage(recWatermark, "$outputFolder/dctZhao/peppers_TUDO_extracted.png")
//
//    //mandrill
//    coverImg = image2channel(ImageIO.read(File(mandrillPath))).toRGB()
//    newArray = embeddArnold(coverImg.channel2, rocketWatermark, 8, 10, dctPositions)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/mandrill_rocket_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
//    saveBinaryImage(recWatermark, "$outputFolder/dctZhao/mandrill_rocket_extracted.png")
//    newArray = embeddArnold(coverImg.channel2, tuWatermark, 8, 10, dctPositions)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/mandrill_TUDO_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
//    saveBinaryImage(recWatermark, "$outputFolder/dctZhao/mandrill_TUDO_extracted.png")
//
//    //lena
//    coverImg = image2channel(ImageIO.read(File(lenePath))).toRGB()
//    newArray = embeddArnold(coverImg.channel2, rocketWatermark, 8, 10, dctPositions)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/lena_rocket_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
//    saveBinaryImage(recWatermark, "$outputFolder/dctZhao/lena_rocket_extracted.png")
//    newArray = embeddArnold(coverImg.channel2, tuWatermark, 8, 10, dctPositions)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/lena_TUDO_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeArnold(watermarkedImg.channel2,8,32,dctPositions)
//    saveBinaryImage(recWatermark, "$outputFolder/dctZhao/lena_TUDO_extracted.png")

    //-------OpenStego
    //plane
//    var watermarked = useOpenstego(planePath, rocketWatermarkPath, output = "$outputFolder/openStego/plane_rocket_watermarked.png")
//    decodeOpenStego("$outputFolder/openStego/plane_rocket_watermarked.png", output="$outputFolder/openStego/plane_rocket_extracted.png")
//    watermarked = useOpenstego(planePath, tuWatermarkPath, output = "$outputFolder/openStego/plane_TUDO_watermarked.png")
//    decodeOpenStego("$outputFolder/openStego/plane_TUDO_watermarked.png", output="$outputFolder/openStego/plane_TUDO_extracted.png")
//
//    //peppers
//    watermarked = useOpenstego(peppersPath, rocketWatermarkPath, output = "$outputFolder/openStego/peppers_rocket_watermarked.png")
//    decodeOpenStego("$outputFolder/openStego/peppers_rocket_watermarked.png", output="$outputFolder/openStego/peppers_rocket_extracted.png")
//    watermarked = useOpenstego(peppersPath, tuWatermarkPath, output = "$outputFolder/openStego/peppers_TUDO_watermarked.png")
//    decodeOpenStego("$outputFolder/openStego/peppers_TUDO_watermarked.png", output="$outputFolder/openStego/peppers_TUDO_extracted.png")
//
//    //mandrill
//    watermarked = useOpenstego(mandrillPath, rocketWatermarkPath, output = "$outputFolder/openStego/mandrill_rocket_watermarked.png")
//    decodeOpenStego("$outputFolder/openStego/mandrill_rocket_watermarked.png", output="$outputFolder/openStego/mandrill_rocket_extracted.png")
//    watermarked = useOpenstego(mandrillPath, tuWatermarkPath, output = "$outputFolder/openStego/mandrill_TUDO_watermarked.png")
//    decodeOpenStego("$outputFolder/openStego/mandrill_TUDO_watermarked.png", output="$outputFolder/openStego/mandrill_TUDO_extracted.png")
//
//    //lena
//    bufImage = ImageIO.read(File(lenePath))
//    coverImg = image2channel(bufImage).toRGB()
//    watermarked = useOpenstego(lenePath, rocketWatermarkPath, output = "$outputFolder/openStego/lena_rocket_watermarked.png")
//    decodeOpenStego("$outputFolder/openStego/lena_rocket_watermarked.png", output="$outputFolder/openStego/lena_rocket_extracted.png")
//    watermarked = useOpenstego(lenePath, tuWatermarkPath, output = "$outputFolder/openStego/lena_TUDO_watermarked.png")
//    decodeOpenStego("$outputFolder/openStego/lena_TUDO_watermarked.png", output="$outputFolder/openStego/lena_TUDO_extracted.png")
//
//    //----LSB
//    //plane
//    coverImg = image2channel(ImageIO.read(File(planePath))).toRGB()
//    var newArray = embedLSB(coverImg.channel2, rocketWatermark, 6, 32)
//    var rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/LSB/plane_rocket_watermarked.png")
//    var watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    var recWatermark = decodeLSB(watermarkedImg.channel2,32,32,6,32)
//    saveBinaryImage(recWatermark, "$outputFolder/LSB/plane_rocket_extracted.png")
//    newArray = embedLSB(coverImg.channel2, tuWatermark, 6, 32)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/LSB/plane_TUDO_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeLSB(watermarkedImg.channel2,32,32,6,32)
//    saveBinaryImage(recWatermark, "$outputFolder/LSB/plane_TUDO_extracted.png")
//
//    //peppers
//    coverImg = image2channel(ImageIO.read(File(peppersPath))).toRGB()
//    newArray = embedLSB(coverImg.channel2, rocketWatermark, 6, 32)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/LSB/peppers_rocket_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeLSB(watermarkedImg.channel2,32,32,6,32)
//    saveBinaryImage(recWatermark, "$outputFolder/LSB/peppers_rocket_extracted.png")
//    newArray = embedLSB(coverImg.channel2, tuWatermark, 6, 32)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/LSB/peppers_TUDO_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeLSB(watermarkedImg.channel2,32,32,6,32)
//    saveBinaryImage(recWatermark, "$outputFolder/LSB/peppers_TUDO_extracted.png")
//
//    //mandrill
//    coverImg = image2channel(ImageIO.read(File(mandrillPath))).toRGB()
//    newArray = embedLSB(coverImg.channel2, rocketWatermark, 6, 32)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/LSB/mandrill_rocket_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeLSB(watermarkedImg.channel2,32,32,6,32)
//    saveBinaryImage(recWatermark, "$outputFolder/LSB/mandrill_rocket_extracted.png")
//    newArray = embedLSB(coverImg.channel2, tuWatermark, 6, 32)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/LSB/mandrill_TUDO_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeLSB(watermarkedImg.channel2,32,32,6,32)
//    saveBinaryImage(recWatermark, "$outputFolder/LSB/mandrill_TUDO_extracted.png")
//
//    //lena
//    coverImg = image2channel(ImageIO.read(File(lenePath))).toRGB()
//    newArray = embedLSB(coverImg.channel2, rocketWatermark, 6, 32)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/LSB/lena_rocket_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeLSB(watermarkedImg.channel2,32,32,6,32)
//    saveBinaryImage(recWatermark, "$outputFolder/LSB/lena_rocket_extracted.png")
//    newArray = embedLSB(coverImg.channel2, tuWatermark, 6, 32)
//    rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//    watermarked = saveColorImage(rGBRWatermarked, "$outputFolder/LSB/lena_TUDO_watermarked.png")
//    watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//    recWatermark = decodeLSB(watermarkedImg.channel2,32,32,6,32)
//    saveBinaryImage(recWatermark, "$outputFolder/LSB/lena_TUDO_extracted.png")

    //customDFT
    val psnrlist = mutableListOf<Double>()
    val simlist = mutableListOf<Double>()
    val ncList = mutableListOf<Double>()
    val pixelList = mutableListOf<Int>()
    bufImage = ImageIO.read(File(planePath))
    coverImg = image2channel(bufImage).toRGB()
    var watermarked = embeddDftJiaLike(coverImg, rocketWatermark, output = "$outputFolder/customDFT/plane_rocket_watermarked.png", channels = 2)
    decodeDftJiaLike(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/customDFT/plane_rocket_extracted.png", channel = 2)
    psnrlist.add( PSNRColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/plane_rocket_watermarked.png"))) )
    simlist.add( ssimColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/plane_rocket_watermarked.png"))) )
    ncList.add( normalizedCorrelation(rocketWatermark, loadBinaryImage(File("$outputFolder/customDFT/plane_rocket_extracted.png"))) )
    pixelList.add( pixelDifference(rocketWatermark, loadBinaryImage(File("$outputFolder/customDFT/plane_rocket_extracted.png"))) )
    watermarked = embeddDftJiaLike(coverImg, tuWatermark, output = "$outputFolder/customDFT/plane_TUDO_watermarked.png", channels = 2)
    decodeDftJiaLike(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/customDFT/plane_TUDO_extracted.png", channel = 2)
    psnrlist.add( PSNRColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/plane_TUDO_watermarked.png"))) )
    simlist.add( ssimColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/plane_TUDO_watermarked.png"))) )
    ncList.add( normalizedCorrelation(tuWatermark, loadBinaryImage(File("$outputFolder/customDFT/plane_TUDO_extracted.png"))) )
    pixelList.add( pixelDifference(tuWatermark, loadBinaryImage(File("$outputFolder/customDFT/plane_TUDO_extracted.png"))) )

    //pepper
    bufImage = ImageIO.read(File(peppersPath))
    coverImg = image2channel(bufImage).toRGB()
    watermarked = embeddDftJiaLike(coverImg, rocketWatermark, output = "$outputFolder/customDFT/peppers_rocket_watermarked.png", channels = 2)
    decodeDftJiaLike(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/customDFT/peppers_rocket_extracted.png", channel = 2)
    psnrlist.add( PSNRColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/peppers_rocket_watermarked.png"))) )
    simlist.add( ssimColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/peppers_rocket_watermarked.png"))) )
    ncList.add( normalizedCorrelation(rocketWatermark, loadBinaryImage(File("$outputFolder/customDFT/peppers_rocket_extracted.png"))) )
    pixelList.add( pixelDifference(rocketWatermark, loadBinaryImage(File("$outputFolder/customDFT/peppers_rocket_extracted.png"))) )
    watermarked = embeddDftJiaLike(coverImg, tuWatermark, output = "$outputFolder/customDFT/peppers_TUDO_watermarked.png", channels = 2)
    decodeDftJiaLike(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/customDFT/peppers_TUDO_extracted.png", channel = 2)
    psnrlist.add( PSNRColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/peppers_TUDO_watermarked.png"))) )
    simlist.add( ssimColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/peppers_TUDO_watermarked.png"))) )
    ncList.add( normalizedCorrelation(tuWatermark, loadBinaryImage(File("$outputFolder/customDFT/peppers_TUDO_extracted.png"))) )
    pixelList.add( pixelDifference(tuWatermark, loadBinaryImage(File("$outputFolder/customDFT/peppers_TUDO_extracted.png"))) )

    //mandrill
    bufImage = ImageIO.read(File(mandrillPath))
    coverImg = image2channel(bufImage).toRGB()
    watermarked = embeddDftJiaLike(coverImg, rocketWatermark, output = "$outputFolder/customDFT/mandrill_rocket_watermarked.png", channels = 2)
    decodeDftJiaLike(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/customDFT/mandrill_rocket_extracted.png", channel = 2)
    psnrlist.add( PSNRColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/mandrill_rocket_watermarked.png"))) )
    simlist.add( ssimColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/mandrill_rocket_watermarked.png"))) )
    ncList.add( normalizedCorrelation(rocketWatermark, loadBinaryImage(File("$outputFolder/customDFT/mandrill_rocket_extracted.png"))) )
    pixelList.add( pixelDifference(rocketWatermark, loadBinaryImage(File("$outputFolder/customDFT/mandrill_rocket_extracted.png"))) )
    watermarked = embeddDftJiaLike(coverImg, tuWatermark, output = "$outputFolder/customDFT/mandrill_TUDO_watermarked.png", channels = 2)
    decodeDftJiaLike(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/customDFT/mandrill_TUDO_extracted.png", channel = 2)
    psnrlist.add( PSNRColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/mandrill_TUDO_watermarked.png"))) )
    simlist.add( ssimColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/mandrill_TUDO_watermarked.png"))) )
    ncList.add( normalizedCorrelation(tuWatermark, loadBinaryImage(File("$outputFolder/customDFT/mandrill_TUDO_extracted.png"))) )
    pixelList.add( pixelDifference(tuWatermark, loadBinaryImage(File("$outputFolder/customDFT/mandrill_TUDO_extracted.png"))) )

    //lena
    bufImage = ImageIO.read(File(lenePath))
    coverImg = image2channel(bufImage).toRGB()
    watermarked = embeddDftJiaLike(coverImg, rocketWatermark, output = "$outputFolder/customDFT/lena_rocket_watermarked.png", channels = 2)
    decodeDftJiaLike(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/customDFT/lena_rocket_extracted.png", channel = 2)
    psnrlist.add( PSNRColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/lena_rocket_watermarked.png"))) )
    simlist.add( ssimColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/lena_rocket_watermarked.png"))) )
    ncList.add( normalizedCorrelation(rocketWatermark, loadBinaryImage(File("$outputFolder/customDFT/lena_rocket_extracted.png"))) )
    pixelList.add( pixelDifference(rocketWatermark, loadBinaryImage(File("$outputFolder/customDFT/lena_rocket_extracted.png"))) )
    watermarked = embeddDftJiaLike(coverImg, tuWatermark, output = "$outputFolder/customDFT/lena_TUDO_watermarked.png", channels = 2)
    decodeDftJiaLike(watermarked, orig_width = 32, orig_height = 32, output = "$outputFolder/customDFT/lena_TUDO_extracted.png", channel = 2)
    psnrlist.add( PSNRColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/lena_TUDO_watermarked.png"))) )
    simlist.add( ssimColor(bufImage, ImageIO.read(File("$outputFolder/customDFT/lena_TUDO_watermarked.png"))) )
    ncList.add( normalizedCorrelation(tuWatermark, loadBinaryImage(File("$outputFolder/customDFT/lena_TUDO_extracted.png"))) )
    pixelList.add( pixelDifference(tuWatermark, loadBinaryImage(File("$outputFolder/customDFT/lena_TUDO_extracted.png"))) )
    println("psnr customDFT: ${roundList(psnrlist.average(),3)}")
    println("ssim customDFT: ${roundList(simlist.average(),3)}")
    println("nc customDFT: ${roundList(ncList.average(),3)}")
    println("pixel customDFT: ${roundList(pixelList.average(),2)}")
}
fun baselineImgNet(imgnetFolder:String, outputFolder:String, flatRocketWatermark: IntArray, flatTuWatermark: IntArray, rocketWatermark: Array<IntArray>, tuWatermark: Array<IntArray>, rocketWatermarkPath:String, tuWatermarkPath:String) {
    val inputDir = File(imgnetFolder)
    val files = inputDir.listFiles()?.filter { it.isFile && it.extension.equals("JPEG", ignoreCase = true) } ?: emptyList()

    var count = 0
    ProgressBar("Processing", files.size.toLong()).use { pb ->
        for (file in files) {
            if (file.isFile && file.extension.equals("JPEG", ignoreCase = true)) {

                var img: BufferedImage = ImageIO.read(file)

                try {
                    img = cropCenter(img, 256, 256)
                } catch (e: Exception) {
                    println("Could not crop image: ${file.name}, using original size ${img.width}x${img.height}")
                    val nesesery = 32*32
                    if (img.width/8  * img.height/8 < nesesery) {
                        println("Image to small, skipping")
                        pb.step()
                        continue
                    }
                }
                var coverImg = image2channel(img).toRGB()
                var fileName = file.nameWithoutExtension
                //hamidi
//                embeddHamidiColor(
//                    coverImg,
//                    flatRocketWatermark,
//                    flatTuWatermark,
//                    "${outputFolder}/dftHamidi/imgNet",
//                    fileName,
//                    32
//                )
//
//                //Jia
                var watermarked = embbedJia(
                    coverImg,
                    null,
                    flatRocketWatermark,
                    output = "$outputFolder/dwtJia/imgNet/${fileName}_rocket_watermarked.png",
                    channels = 2
                )
                decodeJia(
                    watermarked,
                    orig_width = 32,
                    orig_height = 32,
                    output = "$outputFolder/dwtJia/imgNet/${fileName}_rocket_extracted.png",
                    channel = 2
                )
                watermarked = embbedJia(
                    coverImg,
                    null,
                    flatTuWatermark,
                    output = "$outputFolder/dwtJia/imgNet/${fileName}_TUDO_watermarked.png",
                    channels = 2
                )
                decodeJia(
                    watermarked,
                    orig_width = 32,
                    orig_height = 32,
                    output = "$outputFolder/dwtJia/imgNet/${fileName}_TUDO_extracted.png",
                    channel = 2
                )
//
//                //Zhao
//                var newArray = embeddArnold(coverImg.channel2, rocketWatermark, 8, 10, dctPositions)
//                var rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//                watermarked =
//                    saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/imgNet/${fileName}_rocket_watermarked.png")
//                var watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//                var recWatermark = decodeArnold(watermarkedImg.channel2, 8, 32, dctPositions)
//                saveBinaryImage(recWatermark, "$outputFolder/dctZhao/imgNet/${fileName}_rocket_extracted.png")
//                newArray = embeddArnold(coverImg.channel2, tuWatermark, 8, 10, dctPositions)
//                rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//                watermarked =
//                    saveColorImage(rGBRWatermarked, "$outputFolder/dctZhao/imgNet/${fileName}_TUDO_watermarked.png")
//                watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//                recWatermark = decodeArnold(watermarkedImg.channel2, 8, 32, dctPositions)
//                saveBinaryImage(recWatermark, "$outputFolder/dctZhao/imgNet/${fileName}_TUDO_extracted.png")

                //OpenStego
//                val tmpFilePath = "src/jvmMain/resources2/imageInterim/tmpImageNet.png"
//                val tmpFile = saveColorImage(coverImg, tmpFilePath)
//                var watermarked = useOpenstego(tmpFilePath, rocketWatermarkPath, output = "$outputFolder/openStego/imgNet/${fileName}_rocket_watermarked.png")
//                decodeOpenStego("$outputFolder/openStego/imgNet/${fileName}_rocket_watermarked.png", output="$outputFolder/openStego/imgNet/${fileName}_rocket_extracted.png")
//                watermarked = useOpenstego(tmpFilePath, tuWatermarkPath, output = "$outputFolder/openStego/imgNet/${fileName}_TUDO_watermarked.png")
//                decodeOpenStego("$outputFolder/openStego/imgNet/${fileName}_TUDO_watermarked.png", output="$outputFolder/openStego/imgNet/${fileName}_TUDO_extracted.png")
//
//                //LSB
//                var newArray = embedLSB(coverImg.channel2, rocketWatermark, 6,32)
//                var rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//                watermarked =
//                    saveColorImage(rGBRWatermarked, "$outputFolder/LSB/imgNet/${fileName}_rocket_watermarked.png")
//                var watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//                var recWatermark = decodeLSB(watermarkedImg.channel2, 32, 32, 6, 32)
//                saveBinaryImage(recWatermark, "$outputFolder/LSB/imgNet/${fileName}_rocket_extracted.png")
//                newArray = embedLSB(coverImg.channel2, tuWatermark, 6,32)
//                rGBRWatermarked = ImageChannels(coverImg.channel1, newArray, coverImg.channel3, ColorSpace.RGB)
//                watermarked =
//                    saveColorImage(rGBRWatermarked, "$outputFolder/LSB/imgNet/${fileName}_TUDO_watermarked.png")
//                watermarkedImg = image2channel(ImageIO.read(File(watermarked))).toRGB()
//                recWatermark = decodeLSB(watermarkedImg.channel2, 32, 32, 6, 32)
//                saveBinaryImage(recWatermark, "$outputFolder/LSB/imgNet/${fileName}_TUDO_extracted.png")

            }
            pb.step()
        }
    }
}









































