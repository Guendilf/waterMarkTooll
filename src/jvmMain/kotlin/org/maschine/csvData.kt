package org.maschine

import Cover
import WatermarkPropertys
import java.io.File
import java.io.FileReader
import java.io.Reader
import org.apache.commons.csv.CSVFormat
import org.apache.commons.csv.CSVRecord
import org.master.*
//import org.master.TestFunService.autoDecode
import kotlin.io.path.createTempFile
import kotlinx.io.files.FileNotFoundException
import org.master.TestFunService.autoDecode
import useSnow
import kotlin.random.Random

/**
 * Embeds the watermark into a CSV file by modifying line endings.
 * implementation of https://www.scitepress.org/Papers/2025/135596/135596.pdf
 * @param csvPath (String): Path to the CSV file.
 * @param watermark (List<Int>): Watermark as bits (0 or 1) in a list format.
 * @param repeat (Boolean): If true, the watermark will be repeated until the end of the CSV.
 * @param outputPath (String?): Optional path to save the watermarked CSV. default: same as [csvPath] with
 * "_WatermarkedZimmer" suffix.
 * @return (String): Path to the watermarked CSV file.
 */
fun csvZimmerWatermark(csvPath: String, watermark:List<Int>, repeat:Boolean=false, outputPath:String?=null): String {
    val wLength = watermark.size
    val file = File(csvPath)
    if (!file.exists()) {
        throw IllegalArgumentException("File not found: $csvPath")
    }

    val csvContent = file.readText()
    val lines = csvContent.split(Regex("(\r\n|\r|\n)")) // split on CRLF, CR und LF
    val originalEnding = when {
        csvContent.contains("\r\n") -> "\r\n" // CRLF
        csvContent.contains("\r") -> "\r" // CR
        csvContent.contains("\n") -> "\n" // LF
        else -> ""
    }

    val newContent = StringBuilder()
    for ((index, row) in lines.withIndex()){
        val newRow = when {
            index >= wLength && !repeat -> row + originalEnding // copy original
            watermark[index % wLength] == 0 -> row + "\r\n" // CRLF
            else -> row + "\n" // LF
        }
        newContent.append(newRow)
    }

    var output = csvPath.substringBeforeLast(".") + "_WatermarkedZimmer.csv"
    if (outputPath != null) {
        output = outputPath
    }

    File(output).writeText(newContent.toString())
    return output
}

/**
 * Decodes the Zimmer watermark from a CSV file by analyzing line endings.
 * implementation of https://www.scitepress.org/Papers/2025/135596/135596.pdf
 * @param csvPath (String): Path to the CSV file.
 * @return (List<Int>): List of integers representing the extracted watermark bits (0 or 1).
 */
fun decodeZimmerWatermark(csvPath: String): List<Int> {
    val file = File(csvPath)
    if (!file.exists()) {
        throw IllegalArgumentException("File not found: $csvPath")
    }

    val csvContent = file.readText()
    val separators = Regex("\r\n|\n|\r")
        .findAll(csvContent)
        .map { it.value }
        .toList()

    val extractedWatermarkBits = mutableListOf<Int>()

    var errorCount = 0
    for (ending in separators) {
        if (ending == "\r\n") {
            extractedWatermarkBits.add(0) // CRLF
        } else if (ending == "\n") {
            extractedWatermarkBits.add(1) // LF
        }
        else{
            errorCount++
            if (errorCount > 5) {
                throw IllegalArgumentException("Too many errors in watermark extraction")
            }
        }
    }
    return extractedWatermarkBits
}

/**
 * Calculate how many times the watermark can be embedded in the CSV file.
 * @param csvPath (String): Path to the CSV file.
 * @param watermark (List<Int>): List of integers representing the watermark bits (0 or 1).
 * @return How much % of the watermark can be embedded in the CSV file.
 */
fun checkEmbedingSizeZimmerCSV(csvPath: String, watermark:List<Int>): Double {
    val file = File(csvPath)
    if (!file.exists()) {
        throw IllegalArgumentException("File not found: $csvPath")
    }

    val csvContent = file.readText()
    val lines = csvContent.split(Regex("(\r\n|\r|\n)")) // split on CRLF, CR und LF
    return (lines.size).toDouble() / (watermark.size).toDouble()
}

//----------------------------------------------------------------

/** DSQC
 * Embeds the watermark into a CSV file by altering double and single quotes around values.
 * implementation of https://link.springer.com/content/pdf/10.1007/978-3-642-40099-5_12
 * An Efficient Fragile Web Pages Watermarking for Integrity Protection of XML Documents
 * @param csvPath (String): Path to the CSV file.
 * @param watermark (List<Int>): Watermark as bits (0 or 1) in a list format.
 * @param repeat (Boolean): If true, the watermark will be repeated until the end of the CSV. default: false.
 * @param outputPath (String?): Optional path to save the watermarked CSV. default: same as [csvPath] with
 * _WatermarkedDoubleSingleQuotes ending
 * @return (String): Path to the new watermarked CSV file.
 */
fun csvDSQuotesWatermark(csvPath: String, watermark:List<Int>, repeat:Boolean=false, outputPath:String?=null): String {
    val wLength = watermark.size
    val file = File(csvPath)
    if (!file.exists()) {
        throw IllegalArgumentException("File not found: $csvPath")
    }

    val originalDelimiter = detectDelimiter(csvPath)
    val csvReader: Reader = FileReader(csvPath)
    val records: Iterable<CSVRecord> = CSVFormat.DEFAULT.builder()
        //.setQuote(null) // disable quote parsing to treat quotes as normal characters
        .setDelimiter(originalDelimiter)
        .build()
        .parse(csvReader)

    var index = 0
    val newContent = StringBuilder()
    for ((rowIndex, row) in records.withIndex()) {
        if (rowIndex == 5){
            val t = 0
        }
        val newRow = StringBuilder()
        for ((colIndex, value) in row.withIndex()) {
            //val index = rowIndex * row.size() + colIndex // calculate the index in the watermark -> only possible if all rows have the same number of columns
            val rawValue: String
            if (istQuoted(value)) {
                rawValue = stripDS(value)
            }else {
                rawValue = value
            }


            val newValue = when {
                (!repeat && index >= wLength) -> "\"$rawValue\"" + originalDelimiter // so that it is not obvious
                watermark[index % wLength]==1 -> { // embeds watermark bit 1
                    index++
                    "\'$rawValue\'" + originalDelimiter
                }
                else -> { // embeds watermark bit 0
                    index++
                    "\"$rawValue\"" + originalDelimiter
                }
            }
            newRow.append(newValue)
        }
        if (newRow.isNotEmpty()) {
            newRow.deleteCharAt(newRow.length - 1)
        }
        newRow.append("\r\n") // CRLF
        newContent.append(newRow.toString())
    }

    var output = csvPath.substringBeforeLast(".") + "_WatermarkedDoubleSingleQuotes.csv"
    if (outputPath != null) {
        output = outputPath
    }

    File(output).writeText(newContent.toString())
    return output
}

/**
 * Decodes the quote watermark from a CSV file by analyzing double and single quotes.
 * implementation of https://link.springer.com/content/pdf/10.1007/978-3-642-40099-5_12
 * An Efficient Fragile Web Pages Watermarking for Integrity Protection of XML Documents
 * @param csvPath (String): Path to the CSV file.
 * @return (List<Int>): List of integers representing the extracted watermark bits (0 or 1).
 */
fun decodeDSQuotesWatermark(csvPath: String): List<Int> {
    val file = File(csvPath)
    if (!file.exists()) {
        throw IllegalArgumentException("File not found: $csvPath")
    }

    val originalDelimiter = detectDelimiter(csvPath)
    val csvReader: Reader = FileReader(csvPath)
    val records: Iterable<CSVRecord> = CSVFormat.DEFAULT.builder()
        .setQuote(null) // disable quote parsing to treat quotes as normal characters
        .setDelimiter(originalDelimiter)
        .build()
        .parse(csvReader)

    val extractedWatermarkBits: MutableList<Int> = mutableListOf()
    for (row in records) {
        if (row.size()!= 11){
            val t = 0
        }
        for (value in row) {

            if (value.startsWith('"')) {
                extractedWatermarkBits.add(0)
            } else if (value.startsWith('\'')) {
                extractedWatermarkBits.add(1) // watermark bit
            } else continue
        }
    }
    return extractedWatermarkBits
}

/**
 * Decodes the quote watermark from a CSV file by analyzing quotes.
 * used in dsqc.
 * @param value (String): value of one entry in csv file.
 * @return (Boolean) if the value is already in quotes
 */
private fun istQuoted(value: String): Boolean{
    return ( (value.startsWith('"') && value.endsWith('"')) ||
            (value.startsWith('\'') && value.endsWith('\'')) )
}

/**
 * if delimiter is in value, the value is surrounded by "" which are disgurded by the parser
private fun shouldBeQuoted(value: String): String{
    val specialChars = listOf(',', ';', '\n', '\r', '\t')
    if (specialChars.any { it in value }) {
        return "\"$value\""
    }
    return value
}
*/
/**
 * Strips single or double quotes from a value if it is enclosed in them. "x" becomes x.
 * used in dsqc.
 * @param value (String): value of one entry in csv file.
 * @return (String): value without enclosing quotes.
 */
private fun stripDS(value: String): String {
    if ( value.length >= 2 && ((value.startsWith('"') && value.endsWith('"')) ||
                (value.startsWith('\'') && value.endsWith('\''))) ) {
        return value.substring(1, value.length - 1)
    }
    return value
}


//----------------------------------------------------------------


/** DQC
 * Embeds the watermark into a CSV file by altering double or no quotes around values.
 * implementation of https://arxiv.org/pdf/2407.04959
 * @param csvPath (String): Path to the CSV file.
 * @param watermark (List<Int>): Watermark as bits (0 or 1) in a list format.
 * @param repeat (Boolean): If true, the watermark will be repeated until the end of the CSV. default: false.
 * @param outputPath (String?): Optional path to save the watermarked CSV. default: same as [csvPath] with
 * _WatermarkedQuotes ending
 * @return (String): Path to the new watermarked CSV file.
 */
fun csvDQuotesWatermark(csvPath: String, watermark:List<Int>, repeat:Boolean=false, outputPath:String?=null): String {
    val wLength = watermark.size
    val file = File(csvPath)
    if (!file.exists()) {
        throw IllegalArgumentException("File not found: $csvPath")
    }

    val originalDelimiter = detectDelimiter(csvPath)
    val csvReader: Reader = FileReader(csvPath)
    val records: Iterable<CSVRecord> = CSVFormat.DEFAULT.builder()
        //.setQuote(null) // disable quote parsing to treat quotes as normal characters
        .setDelimiter(originalDelimiter)
        .build()
        .parse(csvReader)

    val newContent = StringBuilder()
    var watermarkIndex = 0
    for (row in records) {
        var embeddedValues = mutableListOf<Int>()
        val newRow = StringBuilder()
        for (value in row) {


            val newValue = when {
                noesc(value) || (!repeat && watermarkIndex >= wLength) -> "\"$value\"" + originalDelimiter // cannot carry a watermark
                watermark[watermarkIndex % wLength]==1 -> { //can embedd watermark bit 1
                    watermarkIndex++
                    embeddedValues.add(1)
                    "\"$value\"" + originalDelimiter
                }
                else ->{ // embeds watermark bit 0
                    watermarkIndex++
                    embeddedValues.add(0)
                    value + originalDelimiter
                }
            }
            newRow.append(newValue)
        }
        if (newRow.isNotEmpty()) {
            newRow.deleteCharAt(newRow.length - 1)
        }
        newRow.append("\r\n") // CRLF
        newContent.append(newRow.toString())
    }

    var output = csvPath.substringBeforeLast(".") + "_WatermarkedQuotes.csv"
    if (outputPath != null) {
        output = outputPath
    }

    File(output).writeText(newContent.toString())
    return output
}

/**
 * Decodes the quote watermark from a CSV file by analyzing quotes.
 * implementation of https://arxiv.org/pdf/2407.04959
 * @param csvPath (String): Path to the CSV file.
 * @return (List<Int>): Extracted watermark as a list of bits (0 or 1).
 */
fun decodeDQuotesWatermark(csvPath: String): List<Int> {
    val file = File(csvPath)
    if (!file.exists()) {
        throw IllegalArgumentException("File not found: $csvPath")
    }

    val originalDelimiter = detectDelimiter(csvPath)
    val csvReader: Reader = FileReader(csvPath)
    val records: Iterable<CSVRecord> = CSVFormat.DEFAULT.builder()
        .setQuote(null) // disable quote parsing to treat quotes as normal characters
        .setDelimiter(originalDelimiter)
        .build()
        .parse(csvReader)

    val extractedWatermarkBits: MutableList<Int> = mutableListOf()
    for (row in records) {
        var extractedValues = mutableListOf<Int>()
        var continiousValue = false
        for (value in row) {
            val strippedValue = strip(value)

            //value is split up into multiple entries, skip all
            if (strip(value)==value && (
                        value.startsWith('"') || value.endsWith('"') ||
                                value.startsWith('\'') || value.endsWith('\'') )
            ) {
                continiousValue = !continiousValue
                continue // inside a continious value, skip
            }
            if (continiousValue) {
                continue // inside a continious value, skip
            }

            else if (noesc(strippedValue)) {
                continue // no watermark bit
            }
            else if (strippedValue == value) {
                extractedValues.add(0)
                extractedWatermarkBits.add(0) // watermark bit
            }
            else if (value.startsWith('"')) {
                extractedValues.add(1)
                extractedWatermarkBits.add(1)
            }

        }
    }
    return extractedWatermarkBits
}

/**
 * Decodes the quote watermark from a CSV file by analyzing quotes.
 * used in dqc.
 * @param value (String): value of one entry in csv file.
 * @return (Boolean): [true] if value contains an important char and can NOT carry a watermark,
 * [false] if value can be enclosed in quotes and carry a watermark bit.
 */
private fun noesc(value: String): Boolean{
    return (value.contains('"') ||
            value.contains('\'') ||
            value.contains(',') ||
            value.contains('\r') ||
            value.contains('\n'))
}

/**
 * Strips quotes from a value if it is enclosed in quotes. "x" becomes x.
 * used in dqc.
 * @param value (String): value of one entry in csv file.
 * @return (String): value without enclosing quotes.
 */
private fun strip(value: String): String {
    if (value.length >= 2 && value.startsWith('"') && value.endsWith('"')) {
        return value.substring(1, value.length - 1)
    }
    return value
}


//------------------------------txt methods----------------------------------

/**
 * Saves the csv file temporarly as txt and uses the text watermarking methods to embed the watermark.
 * @param csvPath (String): Path to the CSV file.
 * @param watermark (List<Int>): Watermark as bits (0 or 1) in a list format.
 * @param targetMethode (String): Methode to use for watermarking. Options:
 * "unicodeEmbedding", "unicodeTag", "snow", "innermark"
 * @param outputPath (String?): Optional path to save the watermarked CSV. default: same as [csvPath] with
 * _[targetMethode].csv
 * @return (String): Path to the watermarked CSV file. if error occurs
 * @throws IllegalArgumentException if [csvPath] not found or [targetMethode] not available.
 */
fun csvParseAssTxt(csvPath: String, watermark:List<Int>, targetMethode:String, outputPath:String?=null): String {
    //val tmpFile = createTempFile(suffix = ".txt").toFile()
    val tmpFile = File("csv2txt.txt")
    tmpFile.writeText("")
    var output: String =""
    try {
        val file = File(csvPath)
        if (!file.exists()) {
            throw IllegalArgumentException("File not found: $csvPath")
        }
        file.copyTo(tmpFile, true)

        val cover = Cover(FileType.Txt)
        cover.coverFile = tmpFile
        cover.coverString = tmpFile.readText()

        val watermarkProp = WatermarkPropertys(bitToString(watermark.joinToString("")))

        val methode = when (targetMethode) {
            "unicodeEmbedding" -> Methods(unicodeEmbedding = true)
            "unicodeTag" -> Methods(unicodeTag = true)
            "snow" -> Methods(snow = true)
            "innermark" -> Methods(innamark = true)
            else -> throw IllegalArgumentException("Methode not available: $targetMethode")
        }

        val tmpResult: Cover = startWatermarking(cover, watermarkProp, methode)

        output = csvPath.substringBeforeLast(".") + "_$targetMethode.csv"
        if (outputPath != null) {
            output = outputPath
        }

        val resultCsv = File(output)
        tmpResult.watermarkedCoverFile.copyTo(resultCsv, overwrite = true)
    }finally {
        tmpFile.delete()
    }
    return output
}

fun csvAutoDecode(csvPath: String?=null,): MutableList<Pair<String, String>> {
    var result = mutableListOf<Pair<String, String>>()

    var file: File?
    if (csvPath != null){
        file = File(csvPath)
    }else file = File("uploads/Watermarked").listFiles()?.firstOrNull{ it.isFile }

    if (file==null || !file.exists()){
        throw FileNotFoundException("Watermarked file was not uploaded or went missing!")
    }
    val fileType = identifyFiletype(file.path)
    if (fileType != FileType.Csv){
        throw IllegalArgumentException("File is not a CSV file!")
    }

    var le = decodeZimmerWatermark(file.path)
    var dsqc = decodeDSQuotesWatermark(file.path)
    var dqc = decodeDQuotesWatermark(file.path)

    le = cutoffAtUniformByte(le)
    dsqc = cutoffAtUniformByte(dsqc)
    dqc = cutoffAtUniformByte(dqc)

    if (le.isNotEmpty()) {
        result.add(Pair("LE", bitToString(le.joinToString(""))))
    }
    if (dsqc.isNotEmpty()) {
        result.add(Pair("DSQC", bitToString(dsqc.joinToString(""))))
    }
    if (dqc.isNotEmpty()){
        result.add(Pair("DQC", bitToString(dqc.joinToString(""))))
    }

    if (result.isNotEmpty()){
        return result
    }

    // test if txt method have something embedded
    val tmpFile = createTempFile(suffix = ".txt").toFile()
    val tmpFileSnow = deleteLastDelimiter(tmpFile)
    try {
        val file = File(csvPath)
        if (!file.exists()) {
            throw IllegalArgumentException("File not found: $csvPath")
        }
        file.copyTo(tmpFile, true)

        val textResults = autoDecode(tmpFile)
        result.addAll(textResults)

        //snow needs special file
        val (snow, snowError) = useSnow(coverFilePath=tmpFileSnow.path)
        if ( (snowError.isEmpty()||snowError.contains("Warning")) && snow.isNotEmpty()){
            result.removeIf { it.first == "Snow" } //remove old watermark of snow if found
            result.add(Pair("Snow", snow))
        }

    }finally {
        tmpFile.delete()
        tmpFileSnow.delete()
    }

    if (result.isEmpty()){
        result.add(Pair("error", "Nothing detected!"))
    }
    print("\nBackend hat ergebnis für CSV: \n $result\n")
    return result
}


fun startCSVWatermarking(
    cover: Cover,
    currentWatermark: WatermarkPropertys,
    options: MethodsMasch,
    preferences: UserPreferences
): Cover {
    val watermarkList:List<Int>
    if (currentWatermark.stringMessage != null && currentWatermark.stringMessage.isNotEmpty()) {
        val watermarkBitString = stringToBit(currentWatermark.stringMessage)
        watermarkList = watermarkBitString.map { it.digitToInt() }
    } else if(currentWatermark.watermarkFile.isFile && currentWatermark.watermarkFile.exists()){
        val textContent = currentWatermark.watermarkFile.readText()
        val watermarkBitString = stringToBit(textContent)
        watermarkList = watermarkBitString.map { it.digitToInt() }
    } else{
        throw IllegalArgumentException("No watermark provided!")

    }

    var allOptions: MethodsMasch
    //no selected methode
    if (!(options.le || options.dqc || options.dsqc || options.snow || options.unicode || options.unicodeTags || options.innermark)) {
        //automatic decision
        val invisible = preferences.invisibility
        val robust = preferences.robustness
        val capacity = preferences.capacity

        val maxValue = listOf(invisible, robust, capacity).maxOrNull()

        val methode:String
        if (maxValue == capacity) {
            if (robust > invisible) {
                methode = if (Random.nextBoolean()){
                    allOptions = options.copy(unicode=true)
                    "unicode"
                } else{
                    allOptions = options.copy(unicodeTags=true)
                    "unicodeTags"
                }
            }else{
                methode = if (Random.nextBoolean()){
                    allOptions = options.copy(dqc=true)
                    "dqc"
                } else{
                    allOptions = options.copy(dsqc=true)
                    "dsqc"
                }
            }
        }else if(maxValue == robust){
            if(capacity > invisible) {
                methode = if (Random.nextBoolean()){
                    allOptions = options.copy(unicode=true)
                    "unicode"
                } else{
                    allOptions = options.copy(unicodeTags=true)
                    "unicodeTags"
                }
            }else{
                allOptions = options.copy(snow=true)
                methode = "snow"
            }
        }else{ //maxValue == invisible
            if (capacity > robust) {
                allOptions = options.copy(le=true)
                methode="le"
            }else{
                allOptions = options.copy(le=true)
                methode="" //TODO: auswertung -> snow oder innamark
            }
        }
        println("Automatic decision for CSV Watermarking: $methode")
    }
    else{
        allOptions = options.copy()
    }


    val result:String
    when(allOptions){
        MethodsMasch(le=true) -> {
            result = csvZimmerWatermark(cover.coverFile.path, watermarkList)
        }
        MethodsMasch(dqc=true) -> {
            result = csvDQuotesWatermark(cover.coverFile.path, watermarkList)
        }
        MethodsMasch(dsqc=true) -> {
            result = csvDSQuotesWatermark(cover.coverFile.path, watermarkList)
        }
        MethodsMasch(snow=true) -> {
            result = csvParseAssTxt(cover.coverFile.path, watermarkList, "snow")
        }
        MethodsMasch(innermark=true) -> {
            result = csvParseAssTxt(cover.coverFile.path, watermarkList, "innermark")
        }
        MethodsMasch(unicode=true) -> {
            result = csvParseAssTxt(cover.coverFile.path, watermarkList, "unicode")
        }
        MethodsMasch(unicodeTags=true) -> {
            result = csvParseAssTxt(cover.coverFile.path, watermarkList, "unicodeTag")
        }
        else -> { result = "skip"}
    }
    if (result != "skip") {
        cover.watermarkedCoverFile = File(result)
        cover.watermarkedCoverFileType = FileType.Csv
    }

    return cover
}

fun main(){
    //val filepath="E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\libre_office\\snow_Note_4_Staff_costs_-_Average_number_of_persons_employed_13-14_Watermarked.txt"
    //val filepath="E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\snow\\Atack_add\\01_addRows_snow_all_Watermarked.csv"
    //val filepath="E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\snow\\snow_all_Watermarked.csv"
    var filepath="E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\excel\\unicodeEmbedding_erionite_Watermarked.csv"
    println(csvAutoDecode(filepath))
    filepath="E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv\\watermarked\\speichern\\windows\\libre_office\\unicodeEmbedding_erionite_Watermarked.csv"
    println(csvAutoDecode(filepath))
    //val t = csvAutoDecode(filepath)
//    val file = deleteLastDelimiter(File(filepath))
//    val (snow, snowError) = useSnow(coverFilePath=file.path)
    //println(t)
    println("fertig")
}
//fun main(){
//    val csvFolder = "E:\\Workspace_Kotlin\\maschinendaten\\src\\main\\resources\\csv"
//    val watermarkString = "Masterarbeit: Maximilia Muster 14.10.25"
//    val watermarkBitString = stringToBit(watermarkString)
//    val watermarkBit: List<Int> = watermarkBitString.map { it.digitToInt() }
//    val methodList = listOf("unicodeEmbedding", "unicodeTag", "snow", "innermark")
//    for (filePath in File(csvFolder).listFiles() ?: emptyArray()) {
//        if (filePath.isFile && filePath.extension == "csv") {
//            for (method in methodList) {
//
//
//                println("\n-------------------$method-------------------\n")
//                val csvPath = filePath.absolutePath
//                val fileName = filePath.name
//                val outputPath =
//                    "src/jvmMain/resources/benchmarking/csv/watermarked/${method}_" + fileName.substringBeforeLast(".") + "_Watermarked.csv"
//                val outputWatermarked = csvParseAssTxt(csvPath, watermarkBit, method, outputPath)
//                val extractedBits = csvAutoDecode(outputWatermarked)
//                println()
//                println("$method on $fileName:")
//                println(extractedBits)
//                println()
//            }
//        }
//    }
//    println("fertig")
//}