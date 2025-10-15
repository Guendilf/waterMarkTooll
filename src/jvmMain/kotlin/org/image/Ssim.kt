package org.image

import kotlin.math.*

private const val C1 = 0.01 * 0.01
private const val C2 = 0.03 * 0.03

fun compute_SSIM_Grey(img1: Array<DoubleArray>, img2: Array<DoubleArray>): Double {
    require(img1.size == img2.size && img1[0].size == img2[0].size) {
        "Images must have the same dimensions"
    }

    val mu1 = mean(img1)
    val mu2 = mean(img2)

    val sigma1Sq = variance(img1, mu1)
    val sigma2Sq = variance(img2, mu2)
    val sigma12 = covariance(img1, img2, mu1, mu2)

    // SSIM
    val numerator = (2 * mu1 * mu2 + C1) * (2 * sigma12 + C2)
    val denominator = (mu1 * mu1 + mu2 * mu2 + C1) * (sigma1Sq + sigma2Sq + C2)

    return numerator / denominator
}

private fun mean(img: Array<DoubleArray>): Double {
    val sum = img.sumOf { row -> row.sum() }
    return sum / (img.size * img[0].size)
}

private fun variance(img: Array<DoubleArray>, mean: Double): Double {
    var sum = 0.0
    for (row in img) {
        for (v in row) {
            sum += (v - mean).pow(2)
        }
    }
    return sum / (img.size * img[0].size)
}

private fun covariance(
    img1: Array<DoubleArray>,
    img2: Array<DoubleArray>,
    mean1: Double,
    mean2: Double
): Double {
    var sum = 0.0
    for (i in img1.indices) {
        for (j in img1[0].indices) {
            sum += (img1[i][j] - mean1) * (img2[i][j] - mean2)
        }
    }
    return sum / (img1.size * img1[0].size)
}

