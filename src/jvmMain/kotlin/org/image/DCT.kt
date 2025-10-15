package org.image

/**
 * Splits the [image] channel into smaller blocks of size [blockSize] to calculate the DCT more efficient.
 * @param image (Array<DoubleArray>): Image channel to be split up into smaller chunks
 * @param blockSize (Int): dimension of smaller block ([blockSize]x[blockSize])
 * @return list with all blocks from top right to bottom left
 */
fun splitIntoBlocks(image: Array<DoubleArray>, blockSize: Int): List<Array<DoubleArray>> {
    val blocks = mutableListOf<Array<DoubleArray>>()
    val height = image.size
    val width = image[0].size

    for (i in 0 until height step blockSize) {
        for (j in 0 until width step blockSize) {
            val block = Array(blockSize) { DoubleArray(blockSize) }
            for (bi in 0 until blockSize) {
                for (bj in 0 until blockSize) {
                    if (i + bi < height && j + bj < width) {
                        block[bi][bj] = image[i + bi][j + bj]
                    } else {
                        // Wenn der Block am Ende des Bildes nicht vollständig ist, setze den Rest auf Null
                        block[bi][bj] = 0.0
                    }
                }
            }
            blocks.add(block)
        }
    }
    return blocks
}

/**
 * opposite of splitIntoBlocks. Usecase: You want to manipulate the 8x8 fields after DCT -> get a list of all blocks
 * and iterate them + make manipulations -> use this to get an array back (used for qim)
 * @param blocks (List<Array<DoubleArray>>): List of all blocks
 * @param height (Int): height  dimensions of image
 * @param width (Int): width dimensions of image
 * @param blockSize (Int): how many values are should be in one row? (expects the image to be quadratic)
 * @return (Array<DoubleArray>): merged list of blocks into one array to be used as an image
 */
fun mergeBlocks(blocks: List<Array<DoubleArray>>, height: Int, width: Int, blockSize: Int): Array<DoubleArray> {
    val result = Array(height) { DoubleArray(width) }
    var index = 0
    for (i in 0 until height step blockSize) {
        for (j in 0 until width step blockSize) {
            val block = blocks[index++]
            for (bi in 0 until blockSize) {
                for (bj in 0 until blockSize) {
                    if (i + bi < height && j + bj < width) {
                        result[i + bi][j + bj] = block[bi][bj]
                    }
                }
            }
        }
    }
    return result
}

/**
 * Splits the image data into smaller blocks (blockSize x blockSize) and calls dct2d on each small block. After which
 * the returned data is combined to match the original size of image
 * Args:
 * @param image (Array<DoubleArray>): one channel of an 2D image
 * @param blockSize (Int): size of smaller image block to be translated into the frequency domain with DCT
 * Returns:
 * @return frequencies (Array<DoubleArray>): frequency domain of the image
 */
fun dct2d(image: Array<DoubleArray>, blockSize: Int, compression: Boolean=true): Array<DoubleArray> {
    val height = image.size
    val width = image[0].size
    val dctImage = Array(height) { DoubleArray(width) }

    // split into image into blocks and save in a list
    val blocks = splitIntoBlocks(image, blockSize)

    var index = 0
    for (i in 0 until height step blockSize) {
        for (j in 0 until width step blockSize) {
            // DCT on every block
            if (index < blocks.size) {
                val dctBlock = dct2d(blocks[index], compression)
                // write block values in the corresponding positions of image
                for (bi in 0 until blockSize) {
                    for (bj in 0 until blockSize) {
                        if ((i + bi < height) && (j + bj < width)) {
                            dctImage[i + bi][j + bj] = dctBlock[bi][bj]
                        }
                    }
                }
                index++
            }
        }
    }

    return dctImage
}

/**
 * Calculate DCT on entire data. Supposed to give a small block of size 8x8 or 16x16 for calculation.
 * @param block (Array<DoubleArray>): the smaller block to be transformed into the frequency domain
 * @param compression (Boolean): use JPG compression? multiply with mask to get rid of small frequencies. default = true
 * @return transformed [block]
 */
fun dct2d(block: Array<DoubleArray>, compression: Boolean=true): Array<DoubleArray> {
    val size = block.size

    val dctBlock = Array(size) { DoubleArray(size) }

    for (u in 0 until size) {
        for (v in 0 until size) {
            var sum = 0.0

            for (x in 0 until size) {
                for (y in 0 until size) {
                    sum += block[x][y] *
                            Math.cos(((2 * x + 1).toDouble() * u * Math.PI ) / (2 * size)) *
                            Math.cos(((2 * y + 1).toDouble() * v * Math.PI ) / (2 * size))
                }
            }
            val cu = if (u == 0) Math.sqrt(1.0 / size.toDouble()) else Math.sqrt(2.0 / size.toDouble())
            val cv = if (v == 0) Math.sqrt(1.0 / size.toDouble()) else Math.sqrt(2.0 / size.toDouble())
            if (compression) {
                //TODO: embedding watermark in a block
                /** multiply with
                mask = [ 1 1 1 1 0 0 0 0
                1 1 1 0 0 0 0 0
                1 1 0 0 0 0 0 0
                1 0 0 0 0 0 0 0
                0 0 0 0 0 0 0 0
                0 0 0 0 0 0 0 0
                0 0 0 0 0 0 0 0
                0 0 0 0 0 0 0 0
                ]*/
                if (u == 0) {
                    if (v > 3) dctBlock[u][v] = 0.0 else dctBlock[u][v] = cu * cv * sum
                } else if (u == 1) {
                    if (v > 2) dctBlock[u][v] = 0.0 else dctBlock[u][v] = cu * cv * sum
                } else if (u == 2) {
                    if (v > 1) dctBlock[u][v] = 0.0 else dctBlock[u][v] = cu * cv * sum
                } else if (u == 3) {
                    if (v == 0) dctBlock[u][v] = cu * cv * sum else dctBlock[u][v] = 0.0
                } else {
                    dctBlock[u][v] = 0.0
                }
            }else {
                //no compression
                dctBlock[u][v] = cu * cv * sum
            }
        }
    }
    return dctBlock
}

/**
 * Inverse of [dct2d]. Transforming the frequencies back into spacial domain.
 * @param dctImage (Array<DoubleArray>): whole image as frequencies
 * @param blockSize (Int): how many values are should be in one row? (expects the image to be quadratic)
 * @return [dctImage] in spacial domain
 */
fun idct2d(dctImage: Array<DoubleArray>, blockSize: Int): Array<DoubleArray> {
    val height = dctImage.size
    val width = dctImage[0].size
    val idctImage = Array(height) { DoubleArray(width) }

    // Teile das DCT-Bild in Blöcke auf und wende IDCT auf jeden Block an
    val blocks = splitIntoBlocks(dctImage, blockSize)

    var index = 0
    for (i in 0 until height step blockSize) {
        for (j in 0 until width step blockSize) {
            // Wende IDCT nur auf vollständige Blöcke an
            if (index < blocks.size) {
                val idctBlock = idct2d(blocks[index])
                // Setze den IDCT-Wert zurück ins Gesamtbild
                for (bi in 0 until blockSize) {
                    for (bj in 0 until blockSize) {
                        if ((i + bi < height) && (j + bj < width)) {
                            idctImage[i + bi][j + bj] = idctBlock[bi][bj]
                        }
                    }
                }
                index++
            }
        }
    }

    return idctImage
}

/**
 * Hilfsmethode für die IDCT eines einzelnen Blocks
 */
private fun idct2d(dctBlock: Array<DoubleArray>): Array<DoubleArray> {
    val size = dctBlock.size // Annahme: Der Block ist quadratisch.

    val imageBlock = Array(size) { DoubleArray(size) }

    for (x in 0 until size) {
        for (y in 0 until size) {
            var sum = 0.0

            for (u in 0 until size) {
                for (v in 0 until size) {
                    val cu = if (u == 0) Math.sqrt(1.0 / size.toDouble()) else Math.sqrt(2.0 / size.toDouble())
                    val cv = if (v == 0) Math.sqrt(1.0 / size.toDouble()) else Math.sqrt(2.0 / size.toDouble())

                    sum += cu * cv * dctBlock[u][v] *
                            Math.cos(((2 * x + 1).toDouble() * u * Math.PI ) / (2 * size)) *
                            Math.cos(((2 * y + 1).toDouble() * v * Math.PI ) / (2 * size))
                }
            }

            imageBlock[x][y] = sum
        }
    }

    return imageBlock
}