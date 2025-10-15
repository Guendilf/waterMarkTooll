import org.master.stringToBit
import java.io.File

enum class FileType {
    PlainTetxt,
    PDF,
    Docx,
    Txt,
    Png,
    Jpg,
    XML,
    Csv
}
enum class Encryption{
    cyclic //in pdf kerning paper
}

class WatermarkPropertys (var stringMessage: String){
    var secretMessage = stringMessage
    var bitMessage: String = stringToBit(stringMessage)
    var charBitSize: Int = 8 //How many bits for one char
    var key: String? = null
    var encryptionType: Encryption? = null
    var fileType: FileType = FileType.PlainTetxt
    var watermarkFile: File = File("")
    var recoveredBitMessage: String = ""
    var recoveredStringMessage: String = org.master.bitToString(recoveredBitMessage, charBitSize)

    constructor(stringMessage: String, bitMessage: String) : this(stringMessage) {
        this.secretMessage = stringMessage
        this.bitMessage = bitMessage
    }

    constructor(stringMessage: String, bitMessage: String, charBitSize: Int) : this(stringMessage) {
        this.secretMessage = stringMessage
        this.bitMessage = bitMessage
        this.charBitSize = charBitSize
    }

    constructor(stringMessage: String, bitMessage: String, charBitSize: Int, key: String, encryption: Encryption) : this(stringMessage) {
        this.secretMessage = stringMessage
        this.bitMessage = bitMessage
        this.charBitSize = charBitSize
        this.key = key
        this.encryptionType = encryption
    }
}

fun main(){
    //compare words
    val string1 = "hallo meine welt ist krass"
    val string2 = "hallo meine weld ist krass"
    val list1: List<String> = string1.split(" ")
    val list2: List<String> = string2.split(" ")

    var sameCount = 0
    var differentCount = 0

    // Bestimme die maximale Länge der beiden Listen für den Vergleich
    val maxLength = maxOf(list1.size, list2.size)
    val minLength = minOf(list1.size, list2.size)

    for (i in 0 until minLength) {

        if (list1[i] == list2[i]) {
            sameCount++
        } else {
            differentCount++
        }
    }
    val notIdentified = (maxLength - minLength)
    differentCount = differentCount + notIdentified

    println("Anzahl der gleichen Wörter: $sameCount")
    println("Anzahl der unterschiedlichen Wörter: $differentCount")
    println("Anzahl der nicht erkannten Wörter: $notIdentified")


    //compare bits
    val t = "101010"
    val z = "1010110001"
    val charList: List<Int> = t.map { it.toString().toInt() }
    val charList2: List<Int> = z.map { it.toString().toInt() }

    var absoluteSum = 0
    if (charList.size == charList2.size) {
        val result = charList.zip(charList2) { a, b -> a - b }
        absoluteSum = result.map { Math.abs(it) }.sum()
    }
    else{
        val minLength = minOf(charList.size, charList2.size)
        val result = charList.take(minLength).zip(charList2.take(minLength)) { a, b -> a - b }
        absoluteSum = result.map { Math.abs(it) }.sum()
        val sizediffrence = Math.abs(charList.size - charList2.size)
        absoluteSum += sizediffrence
        print("Es wurden zu viele/wenige Bits erkannt: $sizediffrence")
    }
    print("Anzahl an falsch detektierten Bits $absoluteSum")
}