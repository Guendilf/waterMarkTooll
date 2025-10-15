package org.maschine

import java.io.File
import kotlin.io.path.createTempFile

fun detectDelimiter(csvPath: String): Char {
    val sample = File(csvPath).bufferedReader().use { it.readLine() } ?: return ',' //if no empty file return ','
    val candidates = listOf(';', ',', '\t', '|')
    return candidates.maxByOrNull { c -> sample.count { it == c } } ?: ','
}

fun cutoffAtUniformByte(bits: List<Int>): List<Int> {
    val result = mutableListOf<Int>()
    for (i in bits.indices step 8) {
        if (i + 8 > bits.size) break
        val group = bits.subList(i, i + 8)
        if (group.all { it == 0 } || group.all { it == 1 }) break
        result.addAll(group)
    }
    return result
}

fun deleteLastDelimiter(file: File): File {
    val delimiter = detectDelimiter(file.path)
    val tmpFile = createTempFile(suffix = ".txt").toFile()
    tmpFile.printWriter().use { writer ->
        file.forEachLine { line ->
            if (line.isNotEmpty() && (line.last() == delimiter || line.last() == '"')) {
                writer.println(line.dropLast(1))
            } else {
                writer.println(line)
            }
        }
    }
    return file
}