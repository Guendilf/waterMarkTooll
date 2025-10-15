import org.docx4j.jaxb.Context
import org.docx4j.openpackaging.packages.WordprocessingMLPackage
import org.jfree.chart.ChartFactory
import org.jfree.chart.ChartUtils
import org.jfree.data.category.DefaultCategoryDataset
import java.io.File
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import kotlin.math.log10
import kotlin.math.pow
import kotlin.random.Random
import com.opencsv.CSVWriter

fun main(){
    val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"//!@#\$%^&*()_+-=[]{}|;':,.<>/?"
    val randomPasswortExample = 1000
    val maxPasswortLength = 128
    val coverFilePath = "src/main/resources/CoverTextFullFormated.docx" //emample doc
    val originalWordMLPackage = WordprocessingMLPackage.load(File(coverFilePath))

//    val t1 = changeMargins(originalWordMLPackage, "Maximilia muster hat keine ahnung was er macht")
//    val t2 = decodeMargin(t1)
//    print("Maxi -> $t2")
//    println()
//    println()



    val a = "045612457954321135678235"
    val split = a.length / 4
    if (split % 4 != 0){
        //print("falsch - padding nötig\n")
    }

    //TODO: problem with leading 0 in substring
    val t1 = a.substring(0, split).toDouble()
    val t = log10(t1) * 100
    val b1 = a.substring(split, split * 2).toDouble()
    val b = log10(b1) * 100
    val r1 = a.substring(split * 2, split * 3).toDouble()
    val r = log10(r1) * 100
    val l1 = a.substring(split * 3, split * 4).toDouble()
    val l = log10(l1) * 100

    var topString = t.toString().substring(0,3)
    var bottomString = b.toString().substring(0,3)
    var leftString = l.toString().substring(0,3)
    var rightString = r.toString().substring(0,3)


    var top = BigDecimal((10.0.pow(topString.toLong() / 100.0)))
    var bottom = BigDecimal((10.0.pow(bottomString.toLong() / 100.0)))
    var right = BigDecimal((10.0.pow(rightString.toLong() / 100.0)))
    var left = BigDecimal((10.0.pow(leftString.toLong() / 100.0)))

    val rounding = 0
    top = top.setScale(rounding, RoundingMode.DOWN)
    bottom = bottom.setScale(rounding, RoundingMode.DOWN)
    right = right.setScale(rounding, RoundingMode.DOWN)
    left = left.setScale(rounding, RoundingMode.DOWN)

    val numMessage = ( top.toString() + bottom.toString() + right.toString() + left.toString() ).replace(".","")
    var bitMessage = BigInteger(numMessage).toString(2)
    val bitWidth = 8
    if (bitMessage.length % bitWidth != 0) {
        bitMessage = bitMessage.padStart(bitMessage.length + (bitWidth - bitMessage.length % bitWidth), '0')
    }

    val extractedMessage = bitToString(bitMessage)

    println("$a -> $extractedMessage")

    val ergebnisse = Array(maxPasswortLength) { mutableListOf<Double>() }

    for (passwortLength in 1..maxPasswortLength) {
        if (passwortLength == 10){
            print("hi")
        }
        repeat(randomPasswortExample) {
            val original = generierePasswort(passwortLength, alphabet)
            val encoded = changeMargins(originalWordMLPackage, original)
            val decoded = decodeMargin(encoded)
            val genauigkeit = berechneGenauigkeit(original, decoded)
            //println("$original -> $decoded")

            ergebnisse[passwortLength - 1].add(genauigkeit)
        }
    }

    //save plot
    // "src/main/plots/passwort_genauigkeit.png"
    val writer = CSVWriter(File("src/main/plots/margin_benchmark_ergebnisse.csv").bufferedWriter())
    writer.writeNext(arrayOf("Länge", "Genauigkeit (%)"))

    for (i in ergebnisse.indices) {
        ergebnisse[i].forEach { genauigkeit ->
            writer.writeNext(arrayOf((i + 1).toString(), "%.2f".format(genauigkeit)))
        }
    }

    writer.close()

    //plot diagramm
    val dataset = DefaultCategoryDataset()

    for (i in ergebnisse.indices) {
        val mittelwert = ergebnisse[i].average()
        dataset.addValue(mittelwert, "Genauigkeit", (i + 1).toString())
    }

    val chart = ChartFactory.createLineChart(
        "Rekonstruktionsgenauigkeit pro Passwortlänge",
        "Passwortlänge",
        "Durchschnittliche Genauigkeit (%)",
        dataset
    )

    val file = File("src/main/plots/margin_genauigkeit.png")
    file.parentFile.mkdirs()
    ChartUtils.saveChartAsPNG(file, chart, 800, 600)


}

fun stringToBit(input:String, bits:Int = 8):String{
    return input.map {
        it.code.toString(2).padStart(bits, '0')
    }.joinToString("")
}

fun bitToString(bitString: String, bits:Int = 8): String {
    return bitString.chunked(bits) // Teile den String in 8-Bit-Blöcke
        .map { it.toInt(2).toChar() } // Konvertiere jeden 8-Bit-Block in eine Zahl und dann in ein Zeichen
        .joinToString("") // Füge die Zeichen zu einem String zusammen
}

fun generierePasswort(length: Int, zeichen: String): String =
    (1..length).map { zeichen[Random.nextInt(zeichen.length)] }.joinToString("")

fun berechneGenauigkeit(original: String, rekonstruiert: String): Double {
    val minLen = minOf(original.length, rekonstruiert.length)
    val korrekt = (0 until minLen).count { original[it] == rekonstruiert[it] }
    return (korrekt.toDouble() / original.length) * 100.0
}

fun printMargin(wordMLPackage: WordprocessingMLPackage): List<Double> {
    val body = wordMLPackage.mainDocumentPart.jaxbElement.body
    val sectPr = body.sectPr
    if (sectPr != null && sectPr.pgMar != null) {
        val margins = sectPr.pgMar
        //println(margins)

        // Seitenränder auslesen (TWIP -> cm)
        val top = (margins.top as BigInteger).toDouble()
        val bottom = (margins.bottom as BigInteger).toDouble()
        val left = (margins.left as BigInteger).toDouble()
        val right = (margins.right as BigInteger).toDouble()
//        println("Seitenränder (in cm):")
//        println("Links: ${left.div(567)} cm   - ${left} twips")
//        println("Rechts: ${right.div(567)} cm - ${right} twips")
//        println("Oben: ${top.div(567)} cm   - ${top} twips")
//        println("Unten: ${bottom.div(567)} cm  - ${bottom} twips")
        return listOf(top, bottom, left, right)
    } else {
        println("Keine Seitenränder gefunden oder nicht gesetzt.")
        return listOf(0.0,0.0,0.0,0.0)
    }
}
/**
 * Args:
 * filePath (String): absolute path to cover file
 * secretMessageOrig (String): Watermark text as plain text
 * Output: A new file will be created under the same path with the name "output.docx"
 */
fun changeMargins(wordMLPackage: WordprocessingMLPackage, secretMessageOrig: String): WordprocessingMLPackage {

    val mainDocumentPart = wordMLPackage.mainDocumentPart

    val bitMes = stringToBit(secretMessageOrig, 8)
    var numMes = BigInteger(bitMes, 2).toString()

    if (numMes.length % 4 != 0){
        numMes = numMes.padStart(
            (numMes.length + 3) / 4 * 4, // nächsthöhere durch 4 teilbare Zahl
            '0')
        //println("padded")
    }
    val split = numMes.length / 4
    if (split % 4 != 0){
        //print("falsch - padding nötig\n")
    }

    //TODO: problem with leading 0 in substring
    val t1 = numMes.substring(0, split).toDouble()
    val t = log10(t1) * 100
    val b1 = numMes.substring(split, split * 2).toDouble()
    val b = log10(b1) * 100
    val r1 = numMes.substring(split * 2, split * 3).toDouble()
    val r = log10(r1) * 100
    val l1 = numMes.substring(split * 3, split * 4).toDouble()
    val l = log10(l1) * 100
    //println("${t1 == 10.0.pow(t)}, ${b1 == 10.0.pow(b)}, ${r1 == 10.0.pow(r)}, ${l1 == 10.0.pow(l)}")
    //println("$t, $b, $r, $l")

    val factory = Context.getWmlObjectFactory()
    val body = mainDocumentPart.jaxbElement.body
    val sectPr = body.sectPr ?: factory.createSectPr().also {
        body.sectPr = it
    }

    sectPr.pgMar.top = BigInteger.valueOf(t.toLong())      // 1440 = 1 inch = 2.54 cm
    sectPr.pgMar.bottom = BigInteger.valueOf(b.toLong())
    sectPr.pgMar.left = BigInteger.valueOf(l.toLong())
    sectPr.pgMar.right = BigInteger.valueOf(r.toLong())

    //without rounding in margins
    val top = BigDecimal(10.0.pow(t / 100)).setScale(0, RoundingMode.HALF_UP).toPlainString()
    val bottom = BigDecimal(10.0.pow(b / 100)).setScale(0, RoundingMode.HALF_UP).toPlainString()
    val left = BigDecimal(10.0.pow(l / 100)).setScale(0, RoundingMode.HALF_UP).toPlainString()
    val right = BigDecimal(10.0.pow(r / 100)).setScale(0, RoundingMode.HALF_UP).toPlainString()
    val theNumber = (top + bottom + right + left)
    var theoBit = BigInteger(theNumber).toString(2)
    //val theoBit = BigInteger(theNumber).toString(2)
    val bitWidth = 8
    if (theoBit.length % bitWidth != 0) {
        theoBit = theoBit.padStart(theoBit.length + (bitWidth - theoBit.length % bitWidth), '0')
    }
    val theoMess = bitToString(theoBit)

    return wordMLPackage
}

fun decodeMargin(wordMLPackage: WordprocessingMLPackage, origMargin: List<Double>? = null):String{ //Pair<String,String>
    val mainDocumentPart = wordMLPackage.mainDocumentPart
    val sectPr = mainDocumentPart.jaxbElement.body.sectPr

    val logTop = sectPr.pgMar.top.toLong() / 100.0  // 1440 = 1 inch = 2.54 cm
    val logBottom = sectPr.pgMar.bottom.toLong() / 100.0
    val logLeft = sectPr.pgMar.left.toLong() / 100.0
    val logRight = sectPr.pgMar.right.toLong() / 100.0
    if (origMargin != null) println("original Margins: top ${origMargin[0]} bottom ${origMargin[1]} right ${origMargin[2]} left ${origMargin[3]}")
    //println("extracted Margins: top ${top * 100} bottom ${bottom * 100} right ${right * 100} left ${left * 100} ")

    var top = BigDecimal((10.0.pow(logTop)))
    var bottom = BigDecimal((10.0.pow(logBottom)))
    var right = BigDecimal((10.0.pow(logRight)))
    var left = BigDecimal((10.0.pow(logLeft)))

    val rounding = 5
    top = top.setScale(rounding, RoundingMode.DOWN)
    bottom = bottom.setScale(rounding, RoundingMode.DOWN)
    right = right.setScale(rounding, RoundingMode.DOWN)
    left = left.setScale(rounding, RoundingMode.DOWN)

    val margins = printMargin(wordMLPackage)

    val numMessage = ( top.toString() + bottom.toString() + right.toString() + left.toString() ).replace(".","")
    var bitMessage = BigInteger(numMessage).toString(2)
    val bitWidth = 8
    if (bitMessage.length % bitWidth != 0) {
        bitMessage = bitMessage.padStart(bitMessage.length + (bitWidth - bitMessage.length % bitWidth), '0')
    }

    val extractedMessage = bitToString(bitMessage)

    //return Pair(extractedMessage, numMessage)
    return extractedMessage
}