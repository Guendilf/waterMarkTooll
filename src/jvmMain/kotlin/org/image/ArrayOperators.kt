operator fun Array<DoubleArray>.plus(other: Array<DoubleArray>): Array<DoubleArray> {
    require(this.size == other.size && this[0].size == other[0].size) {
        "Arrays must have same size (${this.size}x${this[0].size}) and (${other.size}x${other[0].size})"
    }

    return Array(this.size) { i ->
        DoubleArray(this[i].size) { j ->
            this[i][j] + other[i][j]
        }
    }
}

// 2D Double Array + Double
operator fun Array<DoubleArray>.plus(other: Double): Array<DoubleArray> {
    return Array(this.size) { i ->
        DoubleArray(this[i].size) { j ->
            this[i][j] + other
        }
    }
}


// Extension function für Skalierung
fun Array<DoubleArray>.scale(factor: Double): Array<DoubleArray> {
    return Array(this.size) { i ->
        DoubleArray(this[0].size) { j ->
            this[i][j] * factor
        }
    }
}

// 2D Double Array -
operator fun Array<DoubleArray>.minus(other: Array<DoubleArray>): Array<DoubleArray> {
    require(this.size == other.size && this[0].size == other[0].size) {
        "Arrays must have same size (${this.size}x${this[0].size}) and (${other.size}x${other[0].size})"
    }

    return Array(this.size) { i ->
        DoubleArray(this[i].size) { j ->
            this[i][j] - other[i][j]
        }
    }
}

// 2D Int Array -
operator fun Array<IntArray>.minus(other: Array<IntArray>): Array<IntArray> {
    require(this.size == other.size && this[0].size == other[0].size) {
        "Arrays must have same size (${this.size}x${this[0].size}) and (${other.size}x${other[0].size})"
    }

    return Array(this.size) { i ->
        IntArray(this[i].size) { j ->
            this[i][j] - other[i][j]
        }
    }
}

// 2D Double Array - Double
operator fun Array<DoubleArray>.minus(other: Double): Array<DoubleArray> {
    return Array(this.size) { i ->
        DoubleArray(this[i].size) { j ->
            this[i][j] - other
        }
    }
}

// 2D Int Array - Int
operator fun Array<IntArray>.minus(other: Int): Array<IntArray> {
    return Array(this.size) { i ->
        IntArray(this[i].size) { j ->
            this[i][j] - other
        }
    }
}



// Operator overloading für Skalierung: Array<DoubleArray> * Double
operator fun Array<DoubleArray>.times(factor: Double): Array<DoubleArray> {
    return this.scale(factor)
}

// Operator overloading für Skalierung: Double * Array<DoubleArray>
operator fun Double.times(matrix: Array<DoubleArray>): Array<DoubleArray> {
    return matrix.scale(this)
}

// Operator overloading für Matrixmultiplikation: Array<DoubleArray> * Array<DoubleArray>
operator fun Array<DoubleArray>.times(other: Array<DoubleArray>): Array<DoubleArray> {
    require(this[0].size == other.size) {
        "Both matrices must have same colum count (${this[0].size}) and (${other.size})!"
    }

    val rows = this.size
    val cols = other[0].size
    val commonDim = this[0].size

    return Array(rows) { i ->
        DoubleArray(cols) { j ->
            var sum = 0.0
            for (k in 0 until commonDim) {
                sum += this[i][k] * other[k][j]
            }
            sum
        }
    }
}

fun Array<DoubleArray>.max(): Double {
    return this.flatten().maxOrNull() ?: Double.NEGATIVE_INFINITY
}

fun Array<DoubleArray>.min(): Double {
    return this.flatten().minOrNull() ?: Double.NEGATIVE_INFINITY
}

fun Array<DoubleArray>.flatten(): DoubleArray {
    return this.flatMap { it.toList() }.toDoubleArray()
}

fun Array<IntArray>.flatten(): IntArray {
    return this.flatMap { it.toList() }.toIntArray()
}