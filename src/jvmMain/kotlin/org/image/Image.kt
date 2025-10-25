package org.image

import Cover
import FileType
import WatermarkPropertys
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import flatten
import org.benchmark.image.embeddHamidiColor
import org.benchmark.image.hamidiColorController
import org.master.MethodsImg
import org.master.UserPreferences
import saveGrayscaleImage
import useOpenstego
import times
import java.awt.image.BufferedImage
import java.io.File
import java.io.InputStreamReader
import java.util.*
import javax.imageio.ImageIO
import kotlin.collections.chunked
import kotlin.collections.getOrNull
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

val zigZag8x8 = mapOf(
    1 to 0,
    2 to 1,
    3 to 8,
    4 to 16,
    5 to 9,
    6 to 2,
    7 to 3,
    8 to 10,
    9 to 17,
    10 to 24,
    11 to 32,
    12 to 25,
    13 to 18,
    14 to 11,
    15 to 4,
    16 to 5,
    17 to 12,
    18 to 19,
    19 to 26,
    20 to 33,
    21 to 40
)

/**
 * Makes the Arnold transformation. Swaps the order of rows and columns.
 * Arnold stuff (S.3): https://www.researchgate.net/publication/328932411_Double_Quantum_Image_Encryption_Based_on_Arnold_Transform_and_Qubit_Random_Rotation#pf3
 * @param watermarkImage (Array<IntArray>): one channel of image with Int values
 * @param iterations (Int): how often to swap the order
 * @return (Array<IntArray>): swapped channel of image
 */
fun arnoldTransform(watermarkImage: Array<IntArray>, iterations: Int): Array<IntArray> {
    //return watermarkImage
    val N = watermarkImage.size

    var temp = watermarkImage.map { it.copyOf() }.toTypedArray()

    repeat(iterations) {
        val transformed = Array(N) { IntArray(N) }
        for (y in 0 until N) {
            for (x in 0 until N) {
                val xNew = (x + y) % N
                val yNew = (x + 2 * y) % N
                transformed[yNew][xNew] = temp[y][x]
            }
        }
        temp = transformed
    }
    return temp
}

/**
 * Inverse of Arnold transform. Swaps the rows and columns back
 * @param image (Array<IntArray>): one channel of image with Int values
 * @param iterations (Int): how often to swap the order (the same amount as used in [arnoldTransform]
 * @return (Array<IntArray>): corrected image cahnnel
 */
fun inverseArnoldTransform(image: Array<IntArray>, iterations: Int): Array<IntArray> {
    //return image
    val N = image.size
    var temp = image.map { it.copyOf() }.toTypedArray()

    repeat(iterations) {
        val transformed = Array(N) { IntArray(N) }
        for (y in 0 until N) {
            for (x in 0 until N) {
                val xNew = (2 * x - y).mod(N) //.mod() ensures positiv numbers
                val yNew = (-x + y).mod(N)
                transformed[yNew][xNew] = temp[y][x]
            }
        }
        temp = transformed
    }

    return temp
}





//-----------------------------------functions

/**
 * based on https://ieeexplore.ieee.org/stamp/stamp.jsp?tp=&arnumber=4740111
 * A Blind Watermarking Algorithm Based on DCT
 * ZHAO Rui-mei, LIAN Hua ,PANG Hua-wei ,HU Bo-ning
 * FOR use with RGB embedd watermark in blue Channel of RGB format
 * @param img (Array<DoubleArray>): The image channel that should carry the watermark
 * @param watermark (Array<IntArray>): binaray image data to be embedded in [img]
 * @param blockSize (Int): Blocksize to divide [img] for efficient DCT
 * @param delta (Int): Embedding strength
 * @param position (Int?): where to embedd the watermark. Positions are calculated with the ZigZag pattern. Default=all positions
 * @return Array<DoubleArray> after idct2d on img channel
 */
fun embeddArnold(coverImg: Array<DoubleArray>, watermark: Array<IntArray>, blockSize:Int = 8, delta:Int = 10, positions:List<Int>?=null): Array<DoubleArray> {
    val img = dct2d(coverImg, blockSize, compression=false)

    val blockList = splitIntoBlocks(img, blockSize)
    val watermark1D = watermark.flatMap { it.toList() }.toIntArray()
    val watermarkCycle = generateSequence { watermark1D.asSequence() }.flatten().iterator()
    val watermarkedCoverList = mutableListOf<Array<DoubleArray>>()
    var count = 0

    for (block in blockList) {
        val sum = block.sumOf { row -> row.sumOf { (it) } } //original: abs(it)
        val av = sum / (blockSize*blockSize)

        val bit = watermarkCycle.next() //repeated embedding
        var newBlock = Array(blockSize) { DoubleArray(blockSize) }
        if (positions==null) { //embedd in all positions
            for (y in 0 until block.size) {
                for (x in 0 until block[0].size) {
                    if (block[y][x] == 0.0) {
                        continue
                    }
                    embedBit(bit, block, y, x, av, newBlock, delta)
                }
            }
        }else{
            newBlock = block.map { it.copyOf() }.toTypedArray()
            for (position in positions) {
                val yPos = zigZag8x8[position]!! / 8
                val xPos = zigZag8x8[position]!!.mod(8)
                embedBit(bit, block, yPos, xPos, av, newBlock, delta)
            }
        }
        if(bit == 1 && positions==null) {
            if(newBlock.sumOf { row -> row.sumOf { it } } < 0) {println("decoding Summe stimmt nicht für 1!")}
        }else if(bit == 0 && positions==null){
            if(newBlock.sumOf { row -> row.sumOf { it } } >= 0) {println("decoding Summe stimmt nicht für 0!")}
        }else if(positions!=null) {
            for (position in positions) {
                val yPos = zigZag8x8[position]!! / 8
                val xPos = zigZag8x8[position]!!.mod(8)
                val value = newBlock[yPos][xPos]
//                if (bit == 1) {
//                    if (value < 0) {
//                        println("decoding Summe stimmt nicht für 1!")
//                    }
//                } else {
//                    if (value >= 0) {
//                        println("decoding Summe stimmt nicht für 0!")
//                    }
//                }
            }
            //println("${block[yPos][xPos] - value}: old: ${block[yPos][xPos]} new: ${value}")
        }
        count++

        watermarkedCoverList.add(newBlock)
    }
    val merged = mergeBlocks(watermarkedCoverList, img.size, img[0].size, blockSize)

    return idct2d(merged, blockSize)
}

private fun embedBit(
    bit: Int,
    block: Array<DoubleArray>,
    y: Int,
    x: Int,
    av: Double,
    newBlock: Array<DoubleArray>,
    delta: Int
) {

    if (bit == 0 && block[y][x] > -av) {
        newBlock[y][x] = -(av + delta)
    } else if (bit == 0 && block[y][x] <= -av) {
        newBlock[y][x] = block[y][x]
    } else if (bit == 1 && block[y][x] < av) {
        newBlock[y][x] = av + delta
    } else if (bit == 1 && block[y][x] >= av) {
        newBlock[y][x] = block[y][x]
    }
    /**
    if(bit == 0){
    if (block[y][x] < 0){
    newBlock[y][x] = block[y][x]
    }else{
    newBlock[y][x] = -0.1
    }
    }else{
    if (block[y][x] >= 0){
    newBlock[y][x] = block[y][x]
    }else{
    newBlock[y][x] = 0.1
    }
    }
     */
}

/**
 * Decoding of [embeddArnold]
 * @param img (Array<DoubleArray>): The image channel that carries the watermark
 * @param blockSize (Int): Blocksize to divide [img] for efficient DCT
 * @param watermarkWidth (Int): Size of the watermark to be extracted [watermarkWidth] x [watermarkWidth]]
 * @param position (Int?): which position to extract in block. If null, all positions are used to calculate the average value
 * @return Array<IntArray> the extracted watermark bits
 */
fun decodeArnold(watermarkedCover: Array<DoubleArray>, blockSize:Int=8, watermarkWidth:Int, position:List<Int>?=null, watermarkOrigHeight:Int?=null): Array<IntArray> {
    val img = dct2d(watermarkedCover, blockSize, compression=false)
    //decode all watermark bits
    val blockList = splitIntoBlocks(img, blockSize)
    val extractedBits = mutableListOf<Int>()
    var count = 0
    for (block in blockList) {

        var value = -1.0
        if (position==null) { //make avg over all positions in block
            val sum = block.sumOf { row -> row.sumOf { it } }
            value = sum / (blockSize * blockSize)
        }else{ //only look at position
            for (position in position) {
                val yPos = zigZag8x8[position]!!/8
                val xPos = zigZag8x8[position]!!.mod(8)
                value = block[yPos][xPos]
            }
            value = value/position.size
        }
        if (value >= 0) {
            extractedBits.add(1)
        } else {
            extractedBits.add(0)
        }
        count++
    }

    val watermarkHeight: Int = if (watermarkOrigHeight == null) watermarkWidth else watermarkOrigHeight
    val watermarkBitCount = watermarkHeight * watermarkWidth //size of watermark
    val buckets = List(watermarkBitCount) { mutableListOf<Int>() }

    //if watermark was embedded multiple times calculate the avg value
    for ((i, bit) in extractedBits.withIndex()) {
        val pos = i % watermarkBitCount
        buckets[pos].add(bit)
    }

    val resultBits = IntArray(watermarkBitCount) { i ->
        val average = buckets[i].average()
        if (average >= 0.5) 1 else 0
    }

    //transform the flatten 1D array to 2D
    val watermark = Array(watermarkHeight) { IntArray(watermarkWidth) }
    for (y in 0 until watermarkHeight) {
        for (x in 0 until watermarkWidth) {
            val index = y * watermarkWidth + x
            watermark[y][x] = resultBits[index]
        }
    }
    return watermark
}

/**
 * paper??: https://arxiv.org/abs/1910.11185
 * DFT and DCT embedding
 * color should be embedded in grenn chanel
 * @param coverData (Cover): the cover image transformed to grayscale and chanel 1 (gray) is used for embedding. Adds watermarked file into [coverData]
 * @param coverChanelArray (Array<DoubleArray>?): optional embedd in this chanel instead of loading the image from [coverData] and use chanel 1 (gray)
 * @param watermarkData (WatermarkPropertys):
 * @param positions (List<Pair<Int, Int>>): which Positions should be marked inside (8x8) image block (from DCT)
 * @param key1 (Long): used for gen pseudo random sequences {-1,1}. default=4L
 * @param key2 (Int): NOT IN USE - How often use Arnold transform for watermark default=10
 * @param strength (Int): strength of watermark in picture. Corresponds to k in paper. default=9600
 * @param outputPath (String?): name of watermarked image
 * @return null if something went wrong, else add watermarked file into [coverData]
 */
fun embedHamidiController(
    coverData: Cover,
    coverChanelArray: Array<DoubleArray>? = null,
    watermarkData: WatermarkPropertys,
    positions: List<Pair<Int, Int>> = listOf(
        Pair(2,2), Pair(2,3), Pair(2,4),
        Pair(3,2), Pair(3,3), Pair(3,4),
        Pair(4,2), Pair(4,3), Pair(4,4)
    ),
    key1: Long = 4L,
    key2: Int = 10,
    strength: Int = 9600,
    outputPath: String?=null): Cover?
{
    var outputPathWatermarked = "src/jvmMain/output/HamidiWatermarked.png"
    if (outputPath != null) {
        outputPathWatermarked = outputPath
    }

    //check if picture
    if (coverData.coverFileType!=FileType.Jpg && coverData.coverFileType!=FileType.Png) {
        return null
    }
    if (watermarkData.fileType!=FileType.Png && watermarkData.fileType!=FileType.Jpg){
        return null
    }

    val coverChanel: Array<DoubleArray>
    if (coverChanelArray != null) {
        coverChanel = coverChanelArray
    }
    else{
        val imgRGB: BufferedImage = ImageIO.read(coverData.coverFile)
        val cover:ImageChannels = image2channel(imgRGB).toGray()
        coverChanel = cover.channel1
    }

    val watermarkBinary = loadBinaryImage(watermarkData.watermarkFile)
    //TODO optional make Arnold

    val watermark1d = watermarkBinary.flatMap { it.toList() }.toIntArray()
    val random = Random(key1)
    val sequenceLength = positions.size
    val pn0 = genPsudoRandomSeq(random, sequenceLength)
    val pn1 = genPsudoRandomSeq(random, sequenceLength)

    //DFT
    val width = coverChanel[0].size
    val height = coverChanel.size
    val (data, fft2D) = dft2d(coverChanel)
    val (magnitude, phase) = extractMagnitudePhase(data)
    //  save it as image
    val logCenteredMag = visualizeDFTComponent(magnitude)
    saveGrayscaleImage(logCenteredMag, "src/jvmMain/resources/imageInterim/HamidiMagnitude.png")
    val centeredPhase = visualizeDFTComponent(phase, center = true, logScale = false)
    saveGrayscaleImage(centeredPhase, "src/jvmMain/resources/imageInterim/HamidiPhase.png")


    //DCT
    val dctMagnitude = dct2d(magnitude,8, false)

    //embedding
    val embedded = embedHamidi(dctMagnitude, watermark1d, positions, pn0, pn1, strength)

    //IDCT
    val newMag = idct2d(embedded, 8)

    val logCenteredMag2 = visualizeDFTComponent(newMag)
    saveGrayscaleImage(logCenteredMag2, "src/jvmMain/resources/imageInterim/HamidiEmbeddedMagnitude.png")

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
    saveGrayscaleImage(watermarkedImage, outputPathWatermarked)

    coverData.watermarkedCoverFile = File(outputPathWatermarked)
    coverData.watermarkedCoverFileType = FileType.Png
    coverData.watermarkedCoverString = outputPathWatermarked

    return coverData
}

/**
 * should be private but because of benchmarking not possible
 */
fun embedHamidi(cover:Array<DoubleArray>, watermarkBits:IntArray, positions:List<Pair<Int, Int>> ,pn0:List<Int>, pn1:List<Int>, k:Int):Array<DoubleArray>{
    val blocks = splitIntoBlocks(cover, 8)
    var globalIndex = 0
    var blockIndex = 0
    blocks.forEach { block ->
        val checkCorrelation =  mutableListOf<Double>()
        val encodedWatermarkBit = watermarkBits[globalIndex%watermarkBits.size]
        for (i in 0 until block.size){
            for (j in 0 until block[0].size){
                if (Pair(i,j) in positions){
                    if (encodedWatermarkBit == 1){
                        val newValue = block[i][j] + k * pn1[blockIndex]
                        checkCorrelation.add(newValue)
                        block[i][j] = newValue
                        blockIndex++
                    }else if (encodedWatermarkBit == 0){
                        val newValue = block[i][j] + k * pn0[blockIndex]
                        checkCorrelation.add(newValue)
                        block[i][j] = newValue
                        blockIndex++
                    }
                }
            }
        }
        globalIndex++
        blockIndex = 0
        //for debugging correlation in encoding
        /**
        val cor0 = corr(checkCorrelation.toList(), pn0)
        val cor1 = corr(checkCorrelation.toList(), pn1)
        if(encodedWatermarkBit==0) {
            if (cor0 < cor1) {
                print("\nsoll: cor0: $cor0 > cor1: $cor1")
            }
        }else{
            if (cor1 < cor0) {
                println("\nsoll: cor1: $cor1 > cor0: $cor0")
            }
        }
        */

    }
    if (globalIndex < watermarkBits.size){
        println("Watermark not entirely embedded. Only $globalIndex bits are!")
    }
    return mergeBlocks(blocks, cover.size, cover[0].size, 8)
}

fun decodeHamidi(
    watermarked: Cover,
    coverChanelArray: Array<DoubleArray>? = null,
    positions: List<Pair<Int, Int>> = listOf(
        Pair(2,2), Pair(2,3), Pair(2,4),
        Pair(3,2), Pair(3,3), Pair(3,4),
        Pair(4,2), Pair(4,3), Pair(4,4)
    ),
    key1: Long = 4L,
    watermarkSize: Int = 32,
    outputPath: String?=null): String
{
    val randomRec = Random(key1)
    val sequenceLength = positions.size
    val pn0 = genPsudoRandomSeq(randomRec, sequenceLength)
    val pn1 = genPsudoRandomSeq(randomRec, sequenceLength)

    val coverChanel: Array<DoubleArray>
    if (coverChanelArray != null) {
        coverChanel = coverChanelArray
    }
    else{
        val imgRGBDec: BufferedImage = ImageIO.read(watermarked.watermarkedCoverFile)
        val coverDec:ImageChannels = image2channel(imgRGBDec).toGray()
        coverChanel = coverDec.channel1
    }

    //DFT
    val (dataRec,_) = dft2d(coverChanel)
    val (magRec, phaseRec) = extractMagnitudePhase(dataRec)

    //DCT
    val decRec = dct2d(magRec, 8, false)

    //recover bits
    val tmp = List(pn0.size) { 0.0 }.toMutableList()
    val extractedBits = mutableListOf<Int>()
    val blocks = splitIntoBlocks(decRec, 8)
    var blockIndex = 0
    blocks.forEach { block ->
        for (i in 0 until block.size){
            for (j in 0 until block[0].size){
                if (Pair(i,j) in positions){
                    tmp[blockIndex] = block[i][j]
                    blockIndex++
                }
            }
        }
        blockIndex = 0
        val cor0 = corr(tmp, pn0)
        val cor1 = corr(tmp, pn1)
        if (cor0 > cor1){
            extractedBits.add(0)
        }else if (cor1 >= cor0){
            extractedBits.add(1)
        }else{
            println("was komisches!")
        }
    }
    //alt
//    val allWatermarkBits = extractedBits.toIntArray()
//    val watermarkBits = allWatermarkBits.copyOfRange(0, watermarkSize*watermarkSize)

    val repeatedWatermarks = extractedBits.chunked(watermarkSize*watermarkSize)
    //average if repetition - if no majority -> take first list entry
    val watermarkBits = (0 until watermarkSize*watermarkSize).map { idx ->
        val valuesAtIdx = repeatedWatermarks.mapNotNull { it.getOrNull(idx) }
        valuesAtIdx.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: 0
    }.toIntArray()



    //make img
    val watermarkRec = bits2binaryImg(watermarkBits, watermarkSize, watermarkSize)

    var outputPathWatermark = "src/jvmMain/output/HamidiExtractedWatermarked.png"
    if (outputPath != null) {
        outputPathWatermark = outputPath
    }
    saveBinaryImage(watermarkRec, outputPathWatermark)

    return outputPathWatermark
}


/**
 * http://jase.tku.edu.tw/articles/jase-201706-20-2-07.pdf
 * A Novel Color Image Watermarking Scheme Based on DWT and QR Decomposition
 * Shaoli Jia*, Qingpo Zhou and Hong Zhou
 * @param cover (ImageChannels): cover image
 * @param watermarkRGB (ImageChannels?): watermark RGB image [channels] should be 0. [watermark] should be null
 * @param watermark (IntArray?): binary watermark to be embedded. free choice of [channels]. [watermarkRGB] should be null.
 * @param scale (Double): is referenced as quantisation step in paper
 * @param output (String?): path to save watermarked image
 * @param repetition (Boolean): if true, the watermark is embedded multiple times. Else only
 * @param channels (Int): which channels to use for embedding; 0=all, 1=R, 2=G, 3=B
 * @param yCbCr (Boolean): Colorspace of [cover] is YCbCr, which needs transformation before saving as image. default=false
 * the first bits that fit are embedded. Default=true
 * @return (String): path of watermarked image
 */
fun embbedJia(cover:ImageChannels, watermarkRGB:ImageChannels?, watermark:IntArray?, scale: Double=32.0, output:String?=null, repetition: Boolean=true, channels:Int=0, bitsPerBlock:Int=4, yCbCr: Boolean=false): String {
    //extract watermark bits
    var watermarkBitsR: IntArray
    var watermarkBitsG: IntArray
    var watermarkBitsB: IntArray
    if (watermarkRGB!=null){ //RGB watermark flatten -> 8 bit representation -> Int Values -> to be embedded in coresponding channels
        var watermarkByteR: DoubleArray
        var watermarkByteG: DoubleArray
        var watermarkByteB: DoubleArray
        val watermarkPixel = watermarkRGB.width * watermarkRGB.height*8
        if (watermarkPixel > maxSizeJia(cover)) {
            val maxSize = sqrt( maxSizeJia(cover)/8.0 ).toInt()
            println("Can not embed hole watermark of size ${watermarkRGB.width} x ${watermarkRGB.height} . max watermark size " +
                    "is: ${maxSize} x ${maxSize}. Proceed  as far as possible.")
            //take only the first maxSize x maxSize values
            watermarkByteR = watermarkRGB.channel1.take(maxSize)
                .map { it.take(maxSize).toDoubleArray() }
                .toTypedArray()
                .flatten()
            watermarkByteG = watermarkRGB.channel2.take(maxSize)
                .map { it.take(maxSize).toDoubleArray() }
                .toTypedArray()
                .flatten()
            watermarkByteB = watermarkRGB.channel3.take(maxSize)
                .map { it.take(maxSize).toDoubleArray() }
                .toTypedArray()
                .flatten()
        }else{
            watermarkByteR = watermarkRGB.channel1.flatten()
            watermarkByteG = watermarkRGB.channel2.flatten()
            watermarkByteB = watermarkRGB.channel3.flatten()
        }
        //transform pixel values (0...255) to 8 bits
        watermarkBitsR = watermarkByteR.flatMap { value ->
            val byteValue = value.toInt()
            (7 downTo 0).map { bit -> (byteValue shr bit) and 1 }
        }.toIntArray()
        watermarkBitsG = watermarkByteG.flatMap { value ->
            val byteValue = value.toInt()
            (7 downTo 0).map { bit -> (byteValue shr bit) and 1 }
        }.toIntArray()
        watermarkBitsB = watermarkByteB.flatMap { value ->
            val byteValue = value.toInt()
            (7 downTo 0).map { bit -> (byteValue shr bit) and 1 }
        }.toIntArray()
    }

    else if (watermark!=null){          //binary watermark
        val embeddingPositions = maxSizeJia(cover)
        if (watermark.size > embeddingPositions) {
            val maxSize = sqrt( embeddingPositions.toDouble() ).toInt()
            println(
                "Can not embed hole watermark with ${watermark.size} Bits. Max watermark size " +
                        "is: ${maxSize}. Proceed  as far as possible."
            )
            //take only the first maxSize x maxSize values
            watermarkBitsR = watermark.take(maxSize).toIntArray()
            watermarkBitsG = watermark.take(maxSize).toIntArray()
            watermarkBitsB = watermark.take(maxSize).toIntArray()
        } else {
            watermarkBitsR = watermark
            watermarkBitsG = watermark
            watermarkBitsB = watermark
        }
    }else {
        throw IllegalArgumentException("Either watermarkRGB or watermark must be provided")
    }


    var newR = cover.channel1
    var newG = cover.channel2
    var newB = cover.channel3
    if (channels == 0 || channels == 1){
        newR = embedJiaInChannel(cover.channel1, watermarkBitsR, repetition, scale, bitsPerBlock)
    }
    if(channels == 0 || channels == 2){
        newG = embedJiaInChannel(cover.channel2, watermarkBitsG, repetition, scale, bitsPerBlock)
    }
    if(channels == 0 || channels == 3){
        newB = embedJiaInChannel(cover.channel3, watermarkBitsB, repetition, scale, bitsPerBlock)
    }
    if(!(channels==0 || channels==1 || channels==2 || channels==3)){
        throw IllegalArgumentException("Channel must be 0 (all), 1 (R), 2 (G) or 3 (B)")
    }

    val newRInt = newR.map { row -> row.map { it.toInt() }.toIntArray() }
    val newGInt = newG.map { row -> row.map { it.toInt() }.toIntArray() }
    val newBInt = newB.map { row -> row.map { it.toInt() }.toIntArray() }

    val height = newR.size
    val width = newR[0].size
    val newImage = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)

    for (y in 0 until height) {
        for (x in 0 until width) {
            val c1 = newRInt[y][x].coerceIn(0, 255)
            val c2 = newGInt[y][x].coerceIn(0, 255)
            val c3 = newBInt[y][x].coerceIn(0, 255)
            val red: Int
            val green: Int
            val blue: Int
            if (yCbCr){
                red = (c1 + 1.402 * (c3 - 128)).toInt().coerceIn(0, 255)
                green = (c1 - 0.344136 * (c2 - 128) - 0.714136 * (c3 - 128)).toInt().coerceIn(0, 255)
                blue = (c1 + 1.772 * (c2 - 128)).toInt().coerceIn(0, 255)
            }else{
                red = c1
                green = c2
                blue = c3
            }
            val rgb = (red shl 16) or (green shl 8) or blue
            newImage.setRGB(x, y, rgb)
        }
    }

    val outputPath: String
    if (output!=null){
        outputPath = output
    }else outputPath = "src/main/resources/DWT/jia/combined.png"
    ImageIO.write(newImage, "png", File(outputPath))

    return outputPath
}

private fun embedJiaInChannel(imgChannel:Array<DoubleArray>, watermark: IntArray, repetition: Boolean=true, scale: Double=32.0, bitsPerBlock:Int): Array<DoubleArray> {
    var coverRCoefficients = pythonDWT(listOf(imgChannel), "dwt") as List<Array<DoubleArray>>

    coverRCoefficients = coverRCoefficients.toMutableList()

    val LL1_R = coverRCoefficients[0]
    val LL1_R_split = splitIntoBlocks(LL1_R, 4)

    val new_LL1_R_split = mutableListOf<Array<DoubleArray>>()

    var watermarkPos = 0
    for ( block in LL1_R_split) {
        if (watermarkPos >= watermark.size && !repetition) { // alle Bits eingebettet
            new_LL1_R_split.add(block)
            break
        }

        val (Q, R) = gramSchmidtQR(block)
        var bitList = mutableListOf<Int>()
        val bit = watermark[watermarkPos % watermark.size] // range of 0..255 always with decimal .0 values
        for (j in 0 until bitsPerBlock){
            bitList.add(watermark[(watermarkPos+j) % watermark.size])

        }
        watermarkPos+=4
        val modifiedR = embedBitInR(R, bitList.toList(), scale)
        val reconstructedBlock = Q * modifiedR

        new_LL1_R_split.add(reconstructedBlock)
    }


    val new_LL1_R_merged = mergeBlocks(new_LL1_R_split, LL1_R.size, LL1_R[0].size, 4)
    coverRCoefficients[0] = new_LL1_R_merged
    val newR = pythonDWT(coverRCoefficients, "idwt") as Array<DoubleArray>

    return newR
}

/**
 * Interface to transfer image data to python to make dwt. It has better functionality then kotlin.
 * @param img (): the desired data to be transfered. For dwt one channel should be given. it will be unpacked imiaditly.
 *      for idwt give list(LL, LH, HL, HH)
 * @param method (String): dwt | idwt
 * @param variant (String): witch wavelet transform should be used. Look up wavelet argument under python pywt.dwt2
 * @return List<List<List<Double>>> with (LL, LH, HL, HH) in case of dwt, else the desired image as Array<DoubleArray>
 */
fun pythonDWT(img: List<Array<DoubleArray>>, method: String = "dwt", variant: String = "haar"): Any {
    fun getPythonExecutable(): String {
        val os = System.getProperty("os.name")
        return if (os.startsWith("Windows")) {
            ".gradle\\python\\Scripts\\python.exe"
        } else {
            ".gradle/python/bin/python"
        }
    }
    val pythonScriptPath = File("scripts/dwt.py").absolutePath

    val gson = Gson()
    var tempInput: File
    if (method == "dwt") {
        tempInput = File.createTempFile("img", ".json").apply { writeText(gson.toJson(img[0])) }
    }
    else {
        tempInput = File.createTempFile("img", ".json").apply { writeText(gson.toJson(img)) }
    }

    val process = ProcessBuilder(getPythonExecutable(), pythonScriptPath, method, tempInput.absolutePath, variant)
        .redirectErrorStream(true)
        .start()

    val outputJson = InputStreamReader(process.inputStream).readText()
    process.waitFor()

    val isJsonString = try {
        gson.fromJson(outputJson, String::class.java)
        true
    } catch (e: Exception) {
        false
    }
    if (isJsonString) {
        println(gson.fromJson(outputJson, String::class.java))
        return ""
    }
    return if (method == "dwt") {
        // 4 Arrays zurückgeben als List<Array<DoubleArray>>
        val rawData: List<List<List<Double>>> = gson.fromJson(outputJson, object : TypeToken<List<List<List<Double>>>>() {}.type)
        rawData.map { outer ->
            outer.map { inner -> inner.toDoubleArray() }.toTypedArray()
        }.toList()
    } else {
        // 1 Array zurückgeben
        gson.fromJson(outputJson, Array<DoubleArray>::class.java)
    }
}
/**
 * Takes a [bit] and embeds it in the [r] component (of QR decomposition after Gram-Schmidt) of a 4x4 sized block.
 * Should be called for every smaller block of a channel.
 * @return new modified block [r]
 */
private fun embedBitInR(r: Array<DoubleArray>, bit: List<Int>, s: Double): Array<DoubleArray> {

    val bits = when (bit.size) {
        1 -> listOf(bit[0], bit[0], bit[0], bit[0])
        2 -> listOf(bit[0], bit[0], bit[1], bit[1])
        4 -> bit
        else -> throw IllegalArgumentException("Bit list must have size 1,2 or 4")
    }
    val modifiedR = r.map { it.copyOf() }.toTypedArray()
    for (i in r[0].indices) {
        val t = if (bits[i] == 1) 0.75 * s else 0.25 * s
        val r1i = modifiedR[0][i]
        val newVal = r1i - (r1i % s) + t
        modifiedR[0][i] = newVal
        //debug
        val threshold = s/2 // (0.75 * s + 0.25 * s )/2
        val value = newVal % s
        var extractedBit = 0
        if (value >= threshold) {
            extractedBit = 1
        }
//        if (bit[i] != extractedBit) {
//            print("soll: ${bit[i]} ist: $extractedBit  ")
//        }

    }
    return modifiedR
}

/**
 *
 */
fun decodeJia(watermarkedPath: String, scale: Double=32.0, orig_width: Int, orig_height: Int, repetition: Boolean=true, output: String?=null, channel:Int=0, bitsPerBlock:Int=4, yCbCr: Boolean=false): String {
    var file = File(watermarkedPath)
    val imgRGB: BufferedImage = ImageIO.read(file)
    val watermarked:ImageChannels = image2channel(imgRGB).toRGB()
    if (yCbCr){
        watermarked.toYCbCr()
    }

    var height = orig_height
    var width = orig_width
    val embeddingPositions = orig_width * orig_height*8
    val maxSizeBin = orig_width * orig_height
    if ( embeddingPositions > maxSizeJia(watermarked) && channel == 0 ){
        val maxSize = sqrt( maxSizeJia(watermarked)/8.0 ).toInt()
        height = maxSize
        width = maxSize
        println("Can not extract the wished watermark of size ${orig_width} x ${orig_height} . max watermark size " +
        "in given file is: ${maxSize} x ${maxSize}. Proceed  as far as possible.")
    }
    else if(maxSizeBin > embeddingPositions && channel != 0){
        height = sqrt(maxSizeBin.toDouble()).toInt()
        width = sqrt(maxSizeBin.toDouble()).toInt()
        println("Can not extract the wished watermark of size ${orig_width} x ${orig_height} . max watermark size " +
                "in given file is: ${maxSizeBin} x ${maxSizeBin}. Proceed  as far as possible.")
    }


    var watermarkedRCoefficients = pythonDWT(listOf(watermarked.channel1), "dwt") as List<Array<DoubleArray>>
    var watermarkedGCoefficients = pythonDWT(listOf(watermarked.channel2), "dwt") as List<Array<DoubleArray>>
    var watermarkedBCoefficients = pythonDWT(listOf(watermarked.channel3), "dwt") as List<Array<DoubleArray>>

    watermarkedRCoefficients = watermarkedRCoefficients.toMutableList()
    watermarkedGCoefficients = watermarkedGCoefficients.toMutableList()
    watermarkedBCoefficients = watermarkedBCoefficients.toMutableList()

    val LL1_R = watermarkedRCoefficients[0]
    val LL1_R_split = splitIntoBlocks(LL1_R, 4)
    val LL1_G = watermarkedGCoefficients[0]
    val LL1_G_split = splitIntoBlocks(LL1_G, 4)
    val LL1_B = watermarkedBCoefficients[0]
    val LL1_B_split = splitIntoBlocks(LL1_B, 4)

    //decomposition
    val watermarkBitsR = decodeJiaChannel(LL1_R_split, scale, bitsPerBlock)
    val watermarkBitsG = decodeJiaChannel(LL1_G_split, scale, bitsPerBlock)
    val watermarkBitsB = decodeJiaChannel(LL1_B_split, scale, bitsPerBlock)
    /**
    //decomposition
    val watermarkBitsR = mutableListOf<Int>()
    val watermarkBitsG = mutableListOf<Int>()
    val watermarkBitsB = mutableListOf<Int>()
    var differentExtraction = 0
    //extract from R
    val threshold = (0.75 * scale + 0.25 * scale )/2
    for ((i, block) in LL1_R_split.withIndex()) {
        val (Q, R) = gramSchmidtQR(block)
        var sum = 0
        //inside of one block is 1 bit embedded
        for (j in block[0].indices) {
            val r1j = R[0][j]
            val value = r1j % scale
            if (value >= threshold){
                sum++
                watermarkBitsR.add(1)
                //print("1 ")
            }else {
//                print("0 ")
                watermarkBitsR.add(0)
            }

        }
        //averge value in one block
//        if (sum/block[0].size < 0.5 ) watermarkBitsR.add(0)
//        else watermarkBitsR.add(1)
//        //print("  save: ${if (sum/block[0].size < 0.5)"0" else "1"}\n")
//        if(sum%4!=0) differentExtraction++
    }
//    println("in R different extractions: $differentExtraction")
//    differentExtraction = 0

    //extract from G
    for ((i, block) in LL1_G_split.withIndex()) {
        val (Q, R) = gramSchmidtQR(block)
        var sum = 0
        for (j in block[0].indices) {
            val r1j = R[0][j]
            val value = r1j % scale
            if (value >= threshold) watermarkBitsG.add(1)//sum++
            else watermarkBitsG.add(0)
        }
//        if (sum/block[0].size < 0.5 ) watermarkBitsG.add(0)
//        else watermarkBitsG.add(1)
//        if(sum%4!=0) differentExtraction++
    }
//    println("in G different extractions: $differentExtraction")
//    differentExtraction = 0

    //extract from B
    for ((i, block) in LL1_B_split.withIndex()) {
        val (Q, R) = gramSchmidtQR(block)
        var sum = 0
        for (j in block[0].indices) {
            val r1j = R[0][j]
            val value = r1j % scale
            if (value >= threshold) watermarkBitsB.add(1)//sum++
            else watermarkBitsB.add(0)
        }
//        if (sum/block[0].size < 0.5 ) watermarkBitsB.add(0)
//        else watermarkBitsB.add(1)
//        if(sum%4!=0) differentExtraction++
    }
//    println("in B different extractions: $differentExtraction")

    //redundency in block R embedding
    if (bitsPerBlock==1 || bitsPerBlock==2) {
        val rEmbeddedBits = if (bitsPerBlock==1) 4 else 2
        var averageExtractedBits = watermarkBitsR.chunked(rEmbeddedBits).map { it.average() }
        watermarkBitsR.clear()
        watermarkBitsR.addAll(averageExtractedBits.map { it.toInt() })
        averageExtractedBits = watermarkBitsG.chunked(rEmbeddedBits).map { it.average() }
        watermarkBitsG.clear()
        watermarkBitsG.addAll(averageExtractedBits.map { it.toInt() })
        averageExtractedBits = watermarkBitsB.chunked(rEmbeddedBits).map { it.average() }
        watermarkBitsB.clear()
        watermarkBitsB.addAll(averageExtractedBits.map { it.toInt() })
    }else if (bitsPerBlock!=4){
        throw IllegalArgumentException("bitsPerBlock must be 1, 2 or 4")
    }
    */
    //reconstrukt image
    //can one image be embedded into the file?
    var pixelCount = width * height
    val bitsPerChannel = if (channel==0) pixelCount * 8 else pixelCount
    var repetitions = minOf(
        watermarkBitsR.size / bitsPerChannel,
        watermarkBitsG.size / bitsPerChannel,
        watermarkBitsB.size / bitsPerChannel
    )
    if (repetitions < 1) {
        //println("Nicht genug Bits für eine vollständige Wiederherstellung! Es können nur ${repetitions*100}%hergestellt werden.")
        repetitions = 1
    }else{
        //println("Es sind $repetitions Wiederholungen vorhanden")
    }

    var outputPath = "src/main/resources/DWT/jia/extracted.png"
    if (output != null) {
        outputPath = output
    }

    if (channel==0) {
        val sumR = IntArray(pixelCount)
        val sumG = IntArray(pixelCount)
        val sumB = IntArray(pixelCount)

        val maxPixelCount = minOf(
            watermarkBitsR.size / 8,
            watermarkBitsG.size / 8,
            watermarkBitsB.size / 8
        )
        val imgSize = minOf(maxPixelCount, pixelCount)

        // convert Bit values to pixel values for every possible repetition
        for (rep in 0 until repetitions) {
            for (i in 0 until imgSize) {

                val startR = rep * bitsPerChannel + i * 8
                val byteR = bitsToByte(watermarkBitsR.subList(startR, startR + 8))

                val startG = rep * bitsPerChannel + i * 8
                val byteG = bitsToByte(watermarkBitsG.subList(startG, startG + 8))

                val startB = rep * bitsPerChannel + i * 8
                val byteB = bitsToByte(watermarkBitsB.subList(startB, startB + 8))

                sumR[i] += byteR
                sumG[i] += byteG
                sumB[i] += byteB
            }
            if (!repetition) break
        }

        //calculate averge pixel values if repetition and make image
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        for (i in 0 until pixelCount) {
            val x = i % width
            val y = i / width

            val r = sumR[i] / repetitions
            val g = sumG[i] / repetitions
            val b = sumB[i] / repetitions

            val rgb = (r shl 16) or (g shl 8) or b
            image.setRGB(x, y, rgb)
        }
        ImageIO.write(image, "png", File(outputPath))
    }
    else{
        val result = Array(height) { IntArray(width) }
        val allReps = mutableListOf<Array<IntArray>>()
        for (rep in 0 until repetitions) {
            val recon = Array(height) { IntArray(width) }
            for (i in 0 until pixelCount) {
                val start = rep * bitsPerChannel + i
                val bit = when (channel) {
                    1 -> watermarkBitsR[start]
                    2 -> watermarkBitsG[start]
                    3 -> watermarkBitsB[start]
                    else -> throw IllegalArgumentException("Channel must be 1, 2, or 3")
                }
                recon[i / width][i % width] = bit
            }
            allReps.add(recon)
        }
        //average if repetition
        for (i in 0 until height) {
            for (j in 0 until width) {
                val allValues = allReps.map { it[i][j] }
                result[i][j] = if (allValues.sum().toDouble() / repetitions < 0.5) 0 else 1
//                if (allValues.sum().toDouble() / repetitions !=0.0 || allValues.sum().toDouble() / repetitions != repetitions.toDouble()) {
//                    println("($i,$j) = ${allValues.sum().toDouble() / repetitions}")
//                }
            }
        }
        saveBinaryImage(result, outputPath)

    }
    return outputPath
}

/**
 * return the max size of RGB-watermark on one axis (x or y) for a given image
 */
private fun maxSizeJia(img: ImageChannels, blocksize: Int=4): Int {
    val pixelAfterDWT = (img.width*img.height)/(2*2)
    val blocks = pixelAfterDWT/(blocksize*blocksize)
    return blocks
}

///**
// * return the max bits that can be embedded in the image
// */
//private fun maxSizeJiaBinary(img: ImageChannels, blocksize: Int=4): Int {
//    return  ((img.width/2)/blocksize)*8
//}

private fun decodeJiaChannel(LL_split: List<Array<DoubleArray>>, scale:Double, bitsPerBlock:Int): List<Int> {
    val watermarkBits = mutableListOf<Int>()
    var differentExtraction = 0
    //extract from R
    val threshold = (0.75 * scale + 0.25 * scale )/2
    for ((i, block) in LL_split.withIndex()) {
        val (Q, R) = gramSchmidtQR(block)
        var sum = 0
        //inside of one block is 1 bit embedded
        for (j in block[0].indices) {
            val r1j = R[0][j]
            val value = r1j % scale
            if (value >= threshold){
                sum++
                watermarkBits.add(1)
            }else {
                watermarkBits.add(0)
            }

        }
    }
    //redundency in block R embedding
    if (bitsPerBlock==1 || bitsPerBlock==2) {
        val rEmbeddedBits = if (bitsPerBlock == 1) 4 else 2
        var averageExtractedBits = watermarkBits.chunked(rEmbeddedBits).map { it.average() }
        watermarkBits.clear()
    }
    return watermarkBits.toList()
}


fun embedLSB(cover: Array<DoubleArray>, watermark: Array<IntArray>, position:Int=6, skip:Int=0): Array<DoubleArray> {
    val pixelCount = cover.size * cover[0].size
    val watermark1D = watermark.flatMap { it.toList() }.toIntArray()
    val bitsToEmbed = minOf(watermark1D.size, pixelCount)

    var newChanel = Array(cover.size) { DoubleArray(cover[0].size) }
    var watermarkPos = 0
    for ((i, row) in cover.withIndex()) {
        for (j in row.indices) {
            if ((i * row.size + j) % skip == 0) {
                val watermarkBit = watermark1D[watermarkPos % bitsToEmbed]
                val pixelValue = cover[i][j].toInt()
                var bitValue = pixelValue.toString(2).padStart(8, '0')

                var chars = bitValue.toCharArray()
                chars[position] = if (watermarkBit == 1) '1' else '0'
                val newPixelValue = String(chars).toInt(2)

                newChanel[i][j] = newPixelValue.toDouble()
                watermarkPos++
            }else{
                newChanel[i][j] = cover[i][j]
            }
        }
    }
    if (watermarkPos < bitsToEmbed) {
        println("Only $watermarkPos out of ${watermark1D.size} watermark bits have been embedded.")
    }
    return newChanel
}

fun decodeLSB(watermarked: Array<DoubleArray>, orig_width: Int, orig_height: Int, position:Int=6, skip:Int=0): Array<IntArray> {
    var height = orig_height
    var width = orig_width
    val maxSize = sqrt(( (watermarked.size * watermarked[0].size)/(skip+1) ).toDouble()).toInt()
    if ( orig_width > maxSize ){
        height = maxSize
        width = maxSize
        println("Can not extract the wished watermark of size ${orig_width} x ${orig_height} . max watermark size " +
            "is: ${maxSize} x ${maxSize}. Proceed  as far as possible.")
    }

    val watermarkBits = mutableListOf<Int>()
    for ((i, row) in watermarked.withIndex()) {
        for (j in row.indices) {
            if ((i * row.size + j) % skip == 0) {
                val pixelValue = watermarked[i][j].toInt()
                var bitValue = pixelValue.toString(2).padStart(8, '0')

                var chars = bitValue.toCharArray()
                val extractedBit = chars[position]

                watermarkBits.add(extractedBit.toString().toInt())
            }
        }
    }
    val repeatedWatermarks = watermarkBits.chunked(width*height)
    //println("There are ${repeatedWatermarks.size} repetitions of the watermark.")


    //average if repetition - if no majority -> take first list entry
    val result1D = (0 until width*height).map { idx ->
        val valuesAtIdx = repeatedWatermarks.mapNotNull { it.getOrNull(idx) }
        valuesAtIdx.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: 0
    }.toIntArray()

    val result = Array(height) { y ->
        IntArray(width) { x ->
            result1D[y * width + x]
        }
    }

    return result
}

fun embeddDftJiaLike(cover: ImageChannels, watermark: Array<IntArray>, scale: Double=28000.0, repetition: Boolean=true, channels:Int=2, bitsPerBlock:Int=4, output:String?=null): String {
    val watermark1D = watermark.flatten()
    //DFT
    val width = cover.width
    val height = cover.height
    val (data, fft2D) = dft2d(cover.channel2)
    val (magnitude, phase) = extractMagnitudePhase(data)
    //  save it as image
//    val logCenteredMag = visualizeDFTComponent(magnitude)
//    saveGrayscaleImage(logCenteredMag, "src/jvmMain/resources/imageInterim/HamidiMagnitude.png")
//    val centeredPhase = visualizeDFTComponent(phase, center = true, logScale = false)
//    saveGrayscaleImage(centeredPhase, "src/jvmMain/resources/imageInterim/HamidiPhase.png")


    val dftMagnitudeBlocks = splitIntoBlocks(magnitude, 4)

    //embedding in [channels]
    val new_Magnitude_Blocks = mutableListOf<Array<DoubleArray>>()
    var watermarkPos = 0
    for ( block in dftMagnitudeBlocks) {
        if (watermarkPos >= watermark1D.size && !repetition) { // alle Bits eingebettet
            new_Magnitude_Blocks.add(block)
            break
        }

        val (Q, R) = gramSchmidtQR(block)
        var bitList = mutableListOf<Int>()
        for (j in 0 until bitsPerBlock){
            bitList.add(watermark1D[(watermarkPos+j) % watermark1D.size])
        }
        watermarkPos+=4
        val modifiedR = embedBitInR(R, bitList.toList(), scale)
        val reconstructedBlock = Q * modifiedR

        new_Magnitude_Blocks.add(reconstructedBlock)
    }

    // make new magnitude
    val newMag = mergeBlocks(new_Magnitude_Blocks, width, height, 4)

//    val logCenteredMag2 = visualizeDFTComponent(newMag)
//    saveGrayscaleImage(logCenteredMag2, "src/jvmMain/resources/imageInterim/HamidiEmbeddedMagnitude.png")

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

    val newImgChannels = ImageChannels(cover.channel1, watermarkedImage, cover.channel3, ColorSpace.RGB)

    val outputPath: String
    if (output!=null){
        outputPath = output
    }else outputPath = "src/jvmMain/resources/custoomDFTMethode_watermarked.png"
    ImageIO.write(newImgChannels.toBufferedImage(), "png", File(outputPath))

    return outputPath
}

fun decodeDftJiaLike(coverPath: String, orig_width:Int, orig_height:Int, scale: Double=28000.0, repetition: Boolean=true, channel:Int=2, bitsPerBlock:Int=4, output:String?=null): String {
    val coverFile = File(coverPath)
    val coverBuf: BufferedImage = ImageIO.read(coverFile)
    val cover:ImageChannels = image2channel(coverBuf).toRGB()

    var width = orig_width
    var height = orig_height
    val outputPath: String
    if (output != null) {
        outputPath = output
    } else outputPath = "src/main/resources/DWT/jia/extracted.png"

    val (dataR, fft2DR) = dft2d(cover.channel2)
    val (magnitudeR, phaseR) = extractMagnitudePhase(dataR)
    val (dataG, fft2DG) = dft2d(cover.channel2)
    val (magnitudeG, phaseG) = extractMagnitudePhase(dataG)
    val (dataB, fft2DB) = dft2d(cover.channel2)
    val (magnitudeB, phaseB) = extractMagnitudePhase(dataB)

    val Magnitude_R_split = splitIntoBlocks(magnitudeR, 4)
    val Magnitude_G_split = splitIntoBlocks(magnitudeG, 4)
    val Magnitude_B_split = splitIntoBlocks(magnitudeB, 4)

    //decomposition
    val watermarkBitsR = decodeJiaChannel(Magnitude_R_split, scale, bitsPerBlock)
    val watermarkBitsG = decodeJiaChannel(Magnitude_G_split, scale, bitsPerBlock)
    val watermarkBitsB = decodeJiaChannel(Magnitude_B_split, scale, bitsPerBlock)

    //reconstrukt image
    //can one image be embedded into the file?
    var pixelCount = width * height
    val bitsPerChannel = if (channel==0) pixelCount * 8 else pixelCount
    var repetitions = minOf(
        watermarkBitsR.size / bitsPerChannel,
        watermarkBitsG.size / bitsPerChannel,
        watermarkBitsB.size / bitsPerChannel
    )
    if (repetitions < 1) {
        //println("Nicht genug Bits für eine vollständige Wiederherstellung! Es können nur ${repetitions*100}%hergestellt werden.")
        repetitions = 1
    }else{
        //println("Es sind $repetitions Wiederholungen vorhanden")
    }

    if (channel==0) {
        val sumR = IntArray(pixelCount)
        val sumG = IntArray(pixelCount)
        val sumB = IntArray(pixelCount)

        val maxPixelCount = minOf(
            watermarkBitsR.size / 8,
            watermarkBitsG.size / 8,
            watermarkBitsB.size / 8
        )
        val imgSize = minOf(maxPixelCount, pixelCount)

        // convert Bit values to pixel values for every possible repetition
        for (rep in 0 until repetitions) {
            for (i in 0 until imgSize) {

                val startR = rep * bitsPerChannel + i * 8
                val byteR = bitsToByte(watermarkBitsR.subList(startR, startR + 8))

                val startG = rep * bitsPerChannel + i * 8
                val byteG = bitsToByte(watermarkBitsG.subList(startG, startG + 8))

                val startB = rep * bitsPerChannel + i * 8
                val byteB = bitsToByte(watermarkBitsB.subList(startB, startB + 8))

                sumR[i] += byteR
                sumG[i] += byteG
                sumB[i] += byteB
            }
            if (!repetition) break
        }

        //calculate averge pixel values if repetition and make image
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        for (i in 0 until pixelCount) {
            val x = i % width
            val y = i / width

            val r = sumR[i] / repetitions
            val g = sumG[i] / repetitions
            val b = sumB[i] / repetitions

            val rgb = (r shl 16) or (g shl 8) or b
            image.setRGB(x, y, rgb)
        }
        ImageIO.write(image, "png", File(outputPath))
    }
    else{
        val result = Array(height) { IntArray(width) }
        val allReps = mutableListOf<Array<IntArray>>()
        for (rep in 0 until repetitions) {
            val recon = Array(height) { IntArray(width) }
            for (i in 0 until pixelCount) {
                val start = rep * bitsPerChannel + i
                val bit = when (channel) {
                    1 -> watermarkBitsR[start]
                    2 -> watermarkBitsG[start]
                    3 -> watermarkBitsB[start]
                    else -> throw IllegalArgumentException("Channel must be 1, 2, or 3")
                }
                recon[i / width][i % width] = bit
            }
            allReps.add(recon)
        }
        //average if repetition
        for (i in 0 until height) {
            for (j in 0 until width) {
                val allValues = allReps.map { it[i][j] }
                result[i][j] = if (allValues.sum().toDouble() / repetitions < 0.5) 0 else 1
//                if (allValues.sum().toDouble() / repetitions !=0.0 || allValues.sum().toDouble() / repetitions != repetitions.toDouble()) {
//                    println("($i,$j) = ${allValues.sum().toDouble() / repetitions}")
//                }
            }
        }
        saveBinaryImage(result, outputPath)
    }
    return outputPath
}


fun startImageWatermarking(
    cover: Cover,
    currentWatermark: WatermarkPropertys,
    options: MethodsImg,
    preferences: UserPreferences
): Cover {
//    if (cover.coverFileType == FileType.Docx || cover.coverFileType == FileType.Pdf) {
//        println("Watermarking for Docx and Pdf is not implemented yet.")
//        return cover
//    }


    var allOptions: MethodsImg
    //no selected methode -> automatic decision TODO
    if (!(options.lsb || options.openStego || options.dct || options.hamidi || options.jia)) {
        //automatic decision
        val invisible = preferences.invisibility
        val robust = preferences.robustness
        val capacity = preferences.capacity //convert to JPG

        val maxValue = listOf(invisible, robust, capacity).maxOrNull()

        val methode:String
        if (maxValue == capacity) {
//            if (robust > invisible) {
//                methode = if (kotlin.random.Random.nextBoolean()){
//                    allOptions = options.copy(dct=true)
//                    "dct"
//                } else{
//                    allOptions = options.copy(dct=true)
//                    "dct"
//                }
//            }else{
//                methode = if (kotlin.random.Random.nextBoolean()){
//                    allOptions = options.copy(dct=true)
//                    "dct"
//                } else{
//                    allOptions = options.copy(dct=true)
//                    "dct"
//                }
//            }
            //best option for JPG
            allOptions = options.copy(dct=true)
            methode= "dct"
        }else if(maxValue == robust){ //TODO
//            if(capacity > invisible) {
//                methode = if (kotlin.random.Random.nextBoolean()){
//                    allOptions = options.copy(dct=true)
//                    "dct"
//                } else{
//                    allOptions = options.copy(dct=true)
//                    "dct"
//                }
//            }else{
//                allOptions = options.copy(dct=true)
//                methode = "dct"
//            }
            //ranking for robustnes written in paper -> best option is DCT
            //Ranking points DCT=14,5 dft=26, dwt=27,5
            allOptions = options.copy(dct=true)
            methode = "dct"
        }else{ //maxValue == invisible
            if (capacity > robust) {
                allOptions = options.copy(openStego=true)
                methode="openStego"
            }else{
                allOptions = options.copy(hamidi=true)
                methode="hamidi"
            }
        }
        println("Automatic decision for Image Watermarking: $methode")
    }
    else{
        allOptions = options.copy()
    }

    val watermark2D = loadBinaryImage(currentWatermark.watermarkFile)
    var bufImage: BufferedImage = ImageIO.read(cover.coverFile)
    var coverImg = image2channel(bufImage).toRGB()
    val fileName = cover.coverFile.name.substringBeforeLast(".")
    val outputPath = "src/jvmMain/resources/tmp/${fileName}_auto_watermarked.png"
    var result:String=""
    when(allOptions){
        MethodsImg(lsb=true) -> {
            val newChannel = embedLSB(coverImg.channel2, watermark2D, skip = 32)
            var watermarkedImage = ImageChannels(coverImg.channel1, newChannel, coverImg.channel3, ColorSpace.RGB)
            saveColorImage(watermarkedImage, outputPath)
        }
        MethodsImg(openStego =true) -> {
            result = useOpenstego(cover.coverFile.absolutePath, currentWatermark.watermarkFile.absolutePath, output = outputPath)
        }
        MethodsImg(dct=true) -> {
            val newChannel = embeddArnold(coverImg.channel2, watermark2D, positions = listOf(10))
            var watermarkedImage = ImageChannels(coverImg.channel1, newChannel, coverImg.channel3, ColorSpace.RGB)
            saveColorImage(watermarkedImage, outputPath)
        }
        MethodsImg(hamidi=true) -> {
            val dftPositions: List<Pair<Int, Int>> = listOf(
                Pair(2,2), Pair(2,3), Pair(2,4),
                Pair(3,2), Pair(3,3), Pair(3,4),
                Pair(4,2), Pair(4,3), Pair(4,4)
            )
            val newChannel = hamidiColorController(coverImg.channel2, watermark2D.flatten(),
                dftPositions,
                pn0=genPsudoRandomSeq(Random(4L), dftPositions.size),
                pn1=genPsudoRandomSeq(Random(4L), dftPositions.size) ,
                strength=6000
            )
            var watermarkedImage = ImageChannels(coverImg.channel1, newChannel, coverImg.channel3, ColorSpace.RGB)
            saveColorImage(watermarkedImage, outputPath)

        }
        MethodsImg(jia=true) -> {
            result = embbedJia(coverImg, null, watermark2D.flatten(), channels = 2, output = outputPath)
        }
        else -> { result = "skip"}
    }
    if (result == "skip") {
        return cover
    }
    cover.watermarkedCoverFile = File(outputPath)
    cover.watermarkedCoverFileType = FileType.Png

    return cover
}


fun main(){
    //val coverPath = "src/jvmMain/resources/benchmarking/image/Cover/plane 256x256.png"
    //val coverPath = "src/jvmMain/resources/benchmarking/image/Cover/lena_color256x256.bmp"
    val coverPath = "src/jvmMain/resources/benchmarking/image/Cover/lena_color256x256.png"
    //val coverPath = "src/jvmMain/resources/benchmarking/image/Cover/lena_gray512x512.bmp"
    //val coverPath = "src/jvmMain/resources/benchmarking/image/Cover/plane 512x512.png"
    //val coverPath = "src/jvmMain/resources/imageInterim/gimp_scaled2_Jia_lena_rocket_watermarked.png"

    val coverFile = File(coverPath)
    val coverBufImgRGB: BufferedImage = ImageIO.read(coverFile)
    val coverImgChanRGB:ImageChannels = image2channel(coverBufImgRGB).toRGB()
    val coverImgChanGray:ImageChannels = coverImgChanRGB.copy().toGray()
    val cover = Cover(FileType.Png)
    cover.coverFile = coverFile

    //val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/simplePixelWatermark32x32.png" //DCT
    //val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/WatermarkSimple8x8.png" //Jia
    val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/rocket32x32.png"
    //val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/rocketRGB32x32.png"
    //val watermarkPath = "src/jvmMain/resources/benchmarking/image/Watermark/Watermark.png" //RGB 64x64
    val watermarkFile = File(watermarkPath)
    val waterBufImgRGB: BufferedImage = ImageIO.read(watermarkFile)
    val waterImgChanRGB:ImageChannels = image2channel(waterBufImgRGB).toRGB()
    val waterImgChanGray:ImageChannels = waterImgChanRGB.copy().toGray()
    val watermarkBin = loadBinaryImage(watermarkFile)
    val waterProp = WatermarkPropertys("")
    waterProp.watermarkFile = watermarkFile
    waterProp.fileType = FileType.Png

    val dctPositions = listOf(10)
    val dftPositions: List<Pair<Int, Int>> = listOf(
        Pair(2,2), Pair(2,3), Pair(2,4),
        Pair(3,2), Pair(3,3), Pair(3,4),
        Pair(4,2), Pair(4,3), Pair(4,4)
    )
//    val recDwt = decodeJia(coverPath, orig_width = waterImgChanRGB.width, orig_height = waterImgChanRGB.height, output = "src/jvmMain/resources/imageInterim/gimp_scaled2_Jia_lena_rocket_extracted.png", channel = 2)

//    val dctCover = embeddArnold(coverImgChanGray.channel1, watermarkBin, positions = dctPositions)
//    saveGrayscaleImage(dctCover, "src/jvmMain/resources/benchmarking/image/Watermarked/testDct.png")
//    val dftCover = embedHamidiController(cover, null, waterProp, strength=6000, outputPath = "src/jvmMain/resources/benchmarking/image/Watermarked/testHamidi.png")
    val dftCover2 = hamidiColorController(coverImgChanRGB.channel2, watermarkBin.flatten(), dftPositions, pn0=genPsudoRandomSeq(Random(4L), dftPositions.size), pn1=genPsudoRandomSeq(Random(4L), dftPositions.size) , strength=6000)
    //val dwtCover = embbedJia(coverImgChanRGB, waterImgChanRGB, null, output = "src/jvmMain/resources/benchmarking/image/Watermarked/testJia.png", channels = 0)
//    val dwtCover = embbedJia(coverImgChanRGB, null, watermarkBin.flatten(), output = "src/jvmMain/resources/benchmarking/image/Watermarked/testJia.png", channels = 1)
//    val lsbCover = embedLSB(coverImgChanRGB.channel1, watermarkBin, position = 6, skip = 64)
//    saveColorImage(ImageChannels(lsbCover, coverImgChanRGB.channel2, coverImgChanRGB.channel3, ColorSpace.RGB), "src/jvmMain/resources/benchmarking/image/Watermarked/testJia.png")
//    val customDft = embeddDftJiaLike(coverImgChanRGB, watermarkBin, scale=550.0, channels = 2, output = "src/jvmMain/resources/benchmarking/image/Watermarked/testCustomDft.png")

//    val recDct = decodeArnold(dctCover, 8, waterImgChanRGB.width, position = dctPositions)
//    saveBinaryImage(recDct, "src/jvmMain/resources/benchmarking/image/Watermarked/testDctExtracted.png")
//    val recDft = decodeHamidi(dftCover!!, outputPath = "src/jvmMain/resources/benchmarking/image/Watermarked/testHamidiExtracted.png")
//    val recDwt = decodeJia(dwtCover, orig_width = waterImgChanRGB.width, orig_height = waterImgChanRGB.height, output = "src/jvmMain/resources/benchmarking/image/Watermarked/testJiaExtracted.png", channel = 1)
//    val recLsb = decodeLSB(lsbCover, orig_width = watermarkBin[0].size, orig_height = watermarkBin.size, position = 6, skip =64)
//    saveBinaryImage(recLsb, "src/jvmMain/resources/benchmarking/image/Watermarked/testLSBExtracted.png")
//    val recCustomDft = decodeDftJiaLike(customDft, orig_width = waterImgChanRGB.width, orig_height = waterImgChanRGB.height, scale=550.0, channel =2, output = "src/jvmMain/resources/benchmarking/image/Watermarked/testCustomDftExtracted.png")

    print("fertig")
}

