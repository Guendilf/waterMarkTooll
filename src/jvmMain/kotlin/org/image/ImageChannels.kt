package org.image

import java.awt.image.BufferedImage
import kotlin.and

enum class ColorSpace { RGB, HSV, YCbCr, Gray, YIQ }

data class ImageChannels(
    var channel1: Array<DoubleArray>,
    val channel2: Array<DoubleArray>,
    val channel3: Array<DoubleArray>,
    val colorSpace: ColorSpace
) {
    val width: Int
        get() = channel1[0].size
    val height: Int
        get() = channel1.size
    override fun toString(): String {
        // Erstelle einen StringBuilder für die Ausgabe
        val stringBuilder = StringBuilder()

        // Füge den Header für jeden Kanal hinzu
        stringBuilder.append("[")
        var line = 0
        for (row in channel1) {
            stringBuilder.append("\t[ ")
            stringBuilder.append(row.joinToString(separator = "\t") { String.format("%.2f", it) })
            if (line == height-1) {
                stringBuilder.append(" ]")
            }else stringBuilder.append("]\n")
            line++
        }
        stringBuilder.append(" ]\n")
        line=0

        stringBuilder.append("[")
        for (row in channel2) {
            stringBuilder.append("\t[ ")
            stringBuilder.append(row.joinToString(separator = "\t") { String.format("%.2f", it) })
            if (line == height-1) {
                stringBuilder.append(" ]")
            }else stringBuilder.append("]\n")
            line++
        }
        stringBuilder.append(" ]\n")
        line=0

        stringBuilder.append("[")
        for (row in channel3) {
            stringBuilder.append("\t[ ")
            stringBuilder.append(row.joinToString(separator = "\t") { String.format("%.2f", it) })
            if (line == height-1) {
                stringBuilder.append(" ]")
            }else stringBuilder.append("]\n")
            line++
        }
        stringBuilder.append(" ]\n")

        return stringBuilder.toString()
    }
}





fun image2channel(image: BufferedImage): ImageChannels {
    val width = image.width
    val height = image.height

    val redChannel = Array(height) { DoubleArray(width) }
    val greenChannel = Array(height) { DoubleArray(width) }
    val blueChannel = Array(height) { DoubleArray(width) }

    //TYPE_4BYTE_ABGR
    if (image.type == 6){
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (y==4){
                    val t1=0
                }
                val color = image.getRGB(x, y)
                val alpha = (color ushr 24) and 0xFF

                redChannel[y][x] = ((color shr 16) and 0xFF).toDouble()
                greenChannel[y][x] = ((color shr 8) and 0xFF).toDouble()
                blueChannel[y][x] = (color and 0xFF).toDouble()

                if (alpha == 0 && redChannel[y][x] == 0.0 && greenChannel[y][x] == 0.0 && blueChannel[y][x] == 0.0) {
                    redChannel[y][x] = 255.0
                    greenChannel[y][x] = 255.0
                    blueChannel[y][x] = 255.0
                }
            }
        }
    }else{ //normal RGB
        for (y in 0 until height) {
            for (x in 0 until width) {
                val color = image.getRGB(x, y)
                redChannel[y][x] = ((color shr 16) and 0xFF).toDouble()
                greenChannel[y][x] = ((color shr 8) and 0xFF).toDouble()
                blueChannel[y][x] = (color and 0xFF).toDouble()
            }
        }
    }

    return ImageChannels(redChannel, greenChannel, blueChannel, ColorSpace.RGB)
}

fun ImageChannels.toBufferedImage(): BufferedImage {
    val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    var rgbImg = this
    if (this.colorSpace != ColorSpace.RGB) {
        rgbImg = this.toRGB()
    }

    for (y in 0 until height) {
        for (x in 0 until width) {
            val r = rgbImg.channel1[y][x].toInt().coerceIn(0, 255)
            val g = rgbImg.channel2[y][x].toInt().coerceIn(0, 255)
            val b = rgbImg.channel3[y][x].toInt().coerceIn(0, 255)

            val rgb = (r shl 16) or (g shl 8) or b
            image.setRGB(x, y, rgb)
        }
    }
    return image
}

fun ImageChannels.toYCbCr(): ImageChannels {
    var y = Array(height) { DoubleArray(width) }
    var cb = Array(height) { DoubleArray(width) }
    var cr = Array(height) { DoubleArray(width) }

    when (colorSpace) {
        ColorSpace.RGB -> {
            for (yPos in 0 until height) {
                for (xPos in 0 until width) {
                    val (yy, cbb, crr) = rgbToYCbCr(channel1[yPos][xPos], channel2[yPos][xPos], channel3[yPos][xPos])
                    y[yPos][xPos] = yy
                    cb[yPos][xPos] = cbb
                    cr[yPos][xPos] = crr
                }
            }
        }
        ColorSpace.HSV -> {
            // HSV -> RGB -> YCbCr
            for (yPos in 0 until height) {
                for (xPos in 0 until width) {
                    val (r, g, b) = hsvToRGB(channel1[yPos][xPos], channel2[yPos][xPos], channel3[yPos][xPos])
                    val (yy, cbb, crr) = rgbToYCbCr(r, g, b)
                    y[yPos][xPos] = yy
                    cb[yPos][xPos] = cbb
                    cr[yPos][xPos] = crr
                }
            }
        }
        ColorSpace.Gray -> {
            y = Array(height) { yPos -> DoubleArray(width) { x -> channel1[yPos][x] } }
            cb = Array(height) { DoubleArray(width) { 128.0 } }
            cr = Array(height) { DoubleArray(width) { 128.0 } }
        }
        ColorSpace.YIQ ->{
            //TODO
        }
        ColorSpace.YCbCr -> return this // Already YCbCr
    }
    return ImageChannels(y, cb, cr, ColorSpace.YCbCr)
}




fun ImageChannels.toHSV(): ImageChannels {
    var h = Array(height) { DoubleArray(width) }
    var s = Array(height) { DoubleArray(width) }
    var v = Array(height) { DoubleArray(width) }

    when (colorSpace) {
        ColorSpace.RGB -> {
            for (yPos in 0 until height) {
                for (xPos in 0 until width) {
                    val (hh, ss, vv) = rgbToHSV(channel1[yPos][xPos], channel2[yPos][xPos], channel3[yPos][xPos])
                    h[yPos][xPos] = hh
                    s[yPos][xPos] = ss
                    v[yPos][xPos] = vv
                }
            }
        }
        ColorSpace.YCbCr -> {
            // YCbCr -> RGB -> HSV
            for (yPos in 0 until height) {
                for (xPos in 0 until width) {
                    val (r, g, b) = yCbCrToRGB(channel1[yPos][xPos], channel2[yPos][xPos], channel3[yPos][xPos])
                    val (hh, ss, vv) = rgbToHSV(r, g, b)
                    h[yPos][xPos] = hh
                    s[yPos][xPos] = ss
                    v[yPos][xPos] = vv
                }
            }
        }
        ColorSpace.Gray -> {
            h = Array(height) { DoubleArray(width) { 0.0 } }
            s = Array(height) { DoubleArray(width) { 0.0 } }
            v = Array(height) { y -> DoubleArray(width) { x -> channel1[y][x] / 255.0 } }
        }
        ColorSpace.YIQ ->{
            //TODO
        }
        ColorSpace.HSV -> return this // Already HSV
    }
    return ImageChannels(h, s, v, ColorSpace.HSV)
}

fun ImageChannels.toRGB(): ImageChannels {
    var r = Array(height) { DoubleArray(width) }
    var g = Array(height) { DoubleArray(width) }
    var b = Array(height) { DoubleArray(width) }

    when (colorSpace) {
        ColorSpace.HSV -> {
            // HSV -> RGB
            for (yPos in 0 until height) {
                for (xPos in 0 until width) {
                    val (rr, gg, bb) = hsvToRGB(channel1[yPos][xPos], channel2[yPos][xPos], channel3[yPos][xPos])
                    r[yPos][xPos] = rr
                    g[yPos][xPos] = gg
                    b[yPos][xPos] = bb
                }
            }
        }
        ColorSpace.YCbCr -> {
            // YCbCr -> RGB
            for (yPos in 0 until height) {
                for (xPos in 0 until width) {
                    val (rr, gg, bb) = yCbCrToRGB(channel1[yPos][xPos], channel2[yPos][xPos], channel3[yPos][xPos])
                    r[yPos][xPos] = rr
                    g[yPos][xPos] = gg
                    b[yPos][xPos] = bb
                }
            }
        }
        ColorSpace.Gray -> {
            r = Array(height) { y -> DoubleArray(width) { x -> channel1[y][x] } }
            g = Array(height) { y -> DoubleArray(width) { x -> channel1[y][x] } }
            b = Array(height) { y -> DoubleArray(width) { x -> channel1[y][x] } }
        }
        ColorSpace.YIQ -> {
            for (yPos in 0 until height) {
                for (xPos in 0 until width) {
                    val (rr, gg, bb) = yiqToRGB(channel1[yPos][xPos], channel2[yPos][xPos], channel3[yPos][xPos])
                    r[yPos][xPos] = rr
                    g[yPos][xPos] = gg
                    b[yPos][xPos] = bb
                }
            }
        }
        ColorSpace.RGB -> return this // Already RGB
    }
    return ImageChannels(r, g, b, ColorSpace.RGB)
}

fun ImageChannels.toGray(): ImageChannels {
    var img = this
    if (this.colorSpace != ColorSpace.RGB) {
        img = this.toRGB()
    }

    val gray = Array(img.height) { DoubleArray(img.width) }
    val empty = Array(img.height) { DoubleArray(img.width) }

    for (y in 0 until img.height) {
        for (x in 0 until img.width) {
            val r = img.channel1[y][x]
            val g = img.channel2[y][x]
            val b = img.channel3[y][x]
            // Luminanz-Berechnung (Rec. 601)
            gray[y][x] = 0.299 * r + 0.587 * g + 0.114 * b
        }
    }
    return ImageChannels(gray, empty, empty, ColorSpace.Gray)
}

//TODO: ergänze restliches
fun ImageChannels.toYIQ(): ImageChannels {
    var r = Array(height) { DoubleArray(width) }
    var g = Array(height) { DoubleArray(width) }
    var b = Array(height) { DoubleArray(width) }

    for (yPos in 0 until height) {
        for (xPos in 0 until width) {
            val (rr, gg, bb) = rgbToYIQ(channel1[yPos][xPos], channel2[yPos][xPos], channel3[yPos][xPos])
            r[yPos][xPos] = rr
            g[yPos][xPos] = gg
            b[yPos][xPos] = bb
        }
    }

    return ImageChannels(r, g, b, ColorSpace.YIQ)
}

//-----------------------------------------------------------


// RGB -> YCbCr
fun rgbToYCbCr(r: Double, g: Double, b: Double): Triple<Double, Double, Double> {
    val y = 0.299 * r + 0.587 * g + 0.114 * b
    val cb = 128.0 - 0.168736 * r - 0.331264 * g + 0.5 * b
    val cr = 128.0 + 0.5 * r - 0.418688 * g - 0.081312 * b
    return Triple(y, cb, cr)
}

// YCbCr -> RGB
fun yCbCrToRGB(y: Double, cb: Double, cr: Double): Triple<Double, Double, Double> {
    val r = y + 1.402 * (cr - 128.0)
    val g = y - 0.344136 * (cb - 128.0) - 0.714136 * (cr - 128.0)
    val b = y + 1.772 * (cb - 128.0)
    return Triple(r.coerceIn(0.0, 255.0), g.coerceIn(0.0, 255.0), b.coerceIn(0.0, 255.0))
}

// RGB -> HSV
fun rgbToHSV(r: Double, g: Double, b: Double): Triple<Double, Double, Double> {
    val rNorm = r / 255.0
    val gNorm = g / 255.0
    val bNorm = b / 255.0

    val max = maxOf(rNorm, gNorm, bNorm)
    val min = minOf(rNorm, gNorm, bNorm)
    val delta = max - min

    val h = when {
        delta == 0.0 -> 0.0
        max == rNorm -> 60.0 * (((gNorm - bNorm) / delta) % 6)
        max == gNorm -> 60.0 * (((bNorm - rNorm) / delta) + 2)
        else -> 60.0 * (((rNorm - gNorm) / delta) + 4)
    }.let { if (it < 0) it + 360.0 else it }

    val s = if (max == 0.0) 0.0 else delta / max
    val v = max

    return Triple(h, s, v)
}

// HSV -> RGB
fun hsvToRGB(h: Double, s: Double, v: Double): Triple<Double, Double, Double> {
    val c = v * s
    val x = c * (1.0 - kotlin.math.abs((h / 60.0) % 2 - 1.0))
    val m = v - c

    val (r1, g1, b1) = when {
        h < 60.0 -> Triple(c, x, 0.0)
        h < 120.0 -> Triple(x, c, 0.0)
        h < 180.0 -> Triple(0.0, c, x)
        h < 240.0 -> Triple(0.0, x, c)
        h < 300.0 -> Triple(x, 0.0, c)
        else -> Triple(c, 0.0, x)
    }

    val r = (r1 + m) * 255.0
    val g = (g1 + m) * 255.0
    val b = (b1 + m) * 255.0

    return Triple(r.coerceIn(0.0, 255.0), g.coerceIn(0.0, 255.0), b.coerceIn(0.0, 255.0))
}

// RGB -> YIQ
fun rgbToYIQ(r: Double, g: Double, b: Double): Triple<Double, Double, Double>{
    val y = 0.299 * r + 0.587 * g + 0.114 * b
    val i = 0.596 * r - 0.274 * g - 0.322 * b
    val q = 0.211 * r - 0.523 * g + 0.312 * b
    return Triple(y,i,q)
}

fun yiqToRGB(y: Double, i: Double, q: Double): Triple<Double, Double, Double> {
    val r = y + 0.956 * i + 0.621 * q
    val g = y - 0.272 * i - 0.647 * q
    val b = y - 1.106 * i + 1.703 * q
    return Triple(r, g, b)
}

