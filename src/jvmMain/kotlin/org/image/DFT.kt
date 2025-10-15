package org.image

import org.jtransforms.fft.DoubleFFT_2D
import kotlin.math.atan2
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

fun dft2d(img:Array<DoubleArray>): Pair<Array<DoubleArray>, DoubleFFT_2D> {
    val width = img[0].size
    val height = img.size

    val data = Array(height) { DoubleArray(2 * width) }
    for (i in 0 until height) {
        for (j in 0 until width) {
            data[i][2 * j] = img[i][j]   // re
            data[i][2 * j + 1] = 0.0       // im
        }
    }

    val fft2D = DoubleFFT_2D(height.toLong(), width.toLong())
    fft2D.complexForward(data)
    return Pair(data, fft2D) //TODO: fft2D muss nicht zurückgegeben werden -> ich kann immer neues Object machen
}
fun extractMagnitudePhase(fft:Array<DoubleArray>): Pair<Array<DoubleArray>, Array<DoubleArray>> {
    val width = fft[0].size
    val height = fft.size
    val magnitude = Array(height) { DoubleArray(width/2) }
    val phase = Array(height) { DoubleArray(width/2) }
    for (i in 0 until height) {
        for (j in 0 until width/2) {
            val re = fft[i][2 * j]
            val im = fft[i][2 * j + 1]
            magnitude[i][j] = sqrt(re.pow(2.0) + im.pow(2.0))
            phase[i][j] = atan2(im, re) //Bogenmaß TODO: sollte nicht tan^-1(i/r) sein?
        }
    }
    return Pair(magnitude, phase)
}

fun visualizeDFTComponent(
    data: Array<DoubleArray>,
    center: Boolean = true,
    logScale: Boolean = true
): Array<DoubleArray> {
    val height = data.size
    val width = data[0].size
    var result = Array(height) { DoubleArray(width) }

    // Optional: Logarithmisch skalieren
    if (logScale) {
        for (i in 0 until height) {
            for (j in 0 until width) {
                result[i][j] = ln(1.0 + data[i][j])
            }
        }
    }
    else result = data

    // Optional: Zentrieren (Quadranten tauschen)
    return if (center) shiftDFT(result) else result
}
fun shiftDFT(input: Array<DoubleArray>): Array<DoubleArray> {
    val h = input.size
    val w = input[0].size
    val output = Array(h) { DoubleArray(w) }
    val halfH = h / 2
    val halfW = w / 2

    for (i in 0 until h) {
        for (j in 0 until w) {
            val newI = (i + halfH) % h
            val newJ = (j + halfW) % w
            output[i][j] = input[newI][newJ]
        }
    }
    return output
}