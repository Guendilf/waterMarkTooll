package org.master

import com.documents4j.api.IConverter
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.docx4j.Docx4J
import org.docx4j.XmlUtils
import org.docx4j.convert.out.common.Exporter
import org.docx4j.docProps.core.CoreProperties
import org.docx4j.jaxb.Context
import org.docx4j.openpackaging.packages.WordprocessingMLPackage
import org.docx4j.openpackaging.parts.DocPropsExtendedPart
import org.docx4j.wml.*
import java.io.*
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import java.util.*
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.pow
import kotlin.system.exitProcess

import org.docx4j.documents4j.local.Documents4jLocalServices;
import kotlin.math.max


private val languageEastMap = mapOf(
    "00" to "ko-KR",
    "01" to "th-CH",
    "10" to "vi-VN",
    "11" to "th-TH"
)
private val languageEastMapInverse = languageEastMap.entries.associate { (key, value) -> value to key }
private val languageValMap = mapOf(
    "00" to "fr-FR",
    "01" to "da-DK",
    "10" to "pl-PL",
    "11" to "nl-NL",
) //"de-DE" makes problems (gets deleted)
private val languageValMapInverse = languageValMap.entries.associate { (key, value) -> value to key }
private val languageBidMap = mapOf(
    "00" to "ur-PK", //urdu pakistan
    "01" to "he-IL", //hebräisch israel
    "10" to "fa-IR", //fasi iran
    "11" to "ps-AF",
) //"ar-SA" makes problems (gets deleted)
private val languageBidMapInverse = languageBidMap.entries.associate { (key, value) -> value to key }

//Liste von doppelter Asci codierung von https://dl.acm.org/doi/epdf/10.1145/2938503.2938510
private val unicodeSingleBitMapping = mapOf(
    0x002d to 0x2010, //-
    0x003b to 0x037e, //;
    0x0043 to 0x216d, //C
    0x0044 to 0x216e, //D
    0x004b to 0x212a, //K
    0x004c to 0x216c, //L
    0x004d to 0x216f, //M
    0x0056 to 0x2164, //V
    0x0058 to 0x2169, //X
    0x0063 to 0x217d, //c
    0x0064 to 0x217e, //d
    0x0069 to 0x2170, //i
    0x006a to 0x0458, //j
    0x006c to 0x217c, //l
    0x0076 to 0x2174, //v
    0x0078 to 0x2179 //x
)
private val unicodeSingleBitMappingInverse = unicodeSingleBitMapping.entries.associate { (key, value) -> value to key }

private val unicodeTripleBitMapping = mapOf(
    "000" to 0x0020, //Normal space
    "001" to 0x2000, //En Quad
    "010" to 0x2004, //Three-per-em Space
    "011" to 0x2005, //Four-per-em Space
    "100" to 0x2008, //Punctuation Space
    "101" to 0x2009, //Thin Space
    "110" to 0x202f, //Narrow No-break Space
    "111" to 0x205f //Medium Mathematical Space
)
private val unicodeTripleBitMappingInverse = unicodeTripleBitMapping.entries.associate { (key, value) -> value to key }

fun openDocx(filePath: String): WordprocessingMLPackage? {
    return try {
        WordprocessingMLPackage.load(File(filePath))
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun saveDoc(wordMLPackage: WordprocessingMLPackage, outputPath:String, pdf:Boolean=false){
    wordMLPackage.save(File(outputPath))
    println("Dokument gespeichert unter: $outputPath")
    if (pdf) word2pdf(outputPath)
}

//TODO: The application was started without any registered or class-path discovered converters.
/**
 * Taken from official doc4j example file: https://github.com/plutext/docx4j/blob/master/docx4j-samples-documents4j-local/src/main/java/org/docx4j/samples/documents4j/local/ImportAsDocx.java
 * requieres MS-Word to be installed! gradle: org.docx4j:docx4j-documents4j-local:11.5.3
 * Args:
 * @param filePath (String): absolute path to cover file
 * @param outputPath (String?): absolute path with new file name .pdf otherwise will take same path + name as input
 */
fun word2pdf(filePath: String, outputPath: String?=null): String{
    var outPath = ""
    val exporter = Documents4jLocalServices()
    try {
        val pkg = Docx4J.load(File(filePath))

        outPath = outputPath ?: (filePath.substringBeforeLast('.') + ".pdf")

        val output = File(outPath)
        val fos = FileOutputStream(output)

        exporter.export(pkg, fos)

        fos.close()
        shutDownDocuments4j(exporter)
        println("pdf saved as: $outPath")
    }catch (e: Exception) {
        e.printStackTrace()
        println("word could not be converted to pdf!")
        shutDownDocuments4j(exporter)
    }
    return outPath
}


/**
 * Helping methode to shutdown the bridge to ms office for pdf conversion
 */
fun shutDownDocuments4j(exporter: Exporter<*>) {
    try {
        val field = exporter.javaClass.getDeclaredField("converter")
        field.isAccessible = true
        val converter = field.get(exporter) as? IConverter
        converter?.shutDown()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

/**
 * Extract the main text from docx
 * Args:
 *  path (String): path to docx file
 * Returns (String) whole text from docx except for tables/footers/descriptions/headings/Formated text
 */
fun extractTextFromDocx(path:String):String{
    val wordml = openDocx(path)
    if (wordml == null){
        println("Can't open docx file!")
        return ""
    }
    val doc = wordml.mainDocumentPart
    val paragraphs = doc.content
    val factory = Context.getWmlObjectFactory()

    var completeText: String = ""
    for (para in paragraphs) {
        if (para is P) {
            //skip every formated paragraph (heading/description/table...) only accept standard/default/normal format
            val style = para.pPr?.pStyle
            if (style?.`val` != null) {
                continue
            }
            for (run in para.content) {
                if (run is R) {

                    for (inner in run.content) {
                        val runContent = XmlUtils.unwrap(inner) //text

                        if (runContent is Text) {
                            completeText += runContent.value
                            completeText += "\n"
                        }
                    }
                }
            }
        }
    }
    return completeText
}

/**
 *
 * @param wordFile (String): FilePath of word-document where to swap the text with
 * @param newText (String): new Text to be insert into [wordFile]
 */
fun swapTextOfWord(wordFile: String, newText:String, overwrite:String?=null): Boolean{
    val wordml = openDocx(wordFile)
    if (wordml == null){
        println("Can't open docx file!")
        return false
    }
    val doc = wordml.mainDocumentPart
    val paragraphs = doc.content
    val factory = Context.getWmlObjectFactory()
    val newTextList = newText.split("\n")
    var embeddingIndex =0

    for (para in paragraphs) {
        if (para is P) {
            //skip every formated paragraph (heading/description/table...) only accept standard/default/normal format
            val style = para.pPr?.pStyle
            if (style?.`val` != null) {
                continue
            }
            for (run in para.content) {
                if (run is R) {

                    for (inner in run.content) {
                        val runContent = XmlUtils.unwrap(inner) //text

                        if (runContent is Text) {
                            val newText = factory.createText()
                            val oldText = runContent.value
                            /**
                            if(!checkWords(oldText, trendCodedList.get(embeddingIndex))){
                                println("Something went wrong in traversing the docx file. Current Text does not match expected Text!")
                                return false
                            }
                             */
                            newText.value = newTextList[embeddingIndex]
                            embeddingIndex++
                            newText.space = "preserve"
                            val index = run.content.indexOf(inner) // replace text and keep breakpoints
                            if (index != -1) {
                                run.content[index] = newText
                            }
                        }
                    }
                }
            }
        }
    }
    if (overwrite!=null){
        saveDoc(wordml, overwrite)
    }else saveDoc(wordml, wordFile)
    return true
}

/**
 * Extracts all text from a PDF file as one String.
 * @param filePath The absolute path to the PDF file.
 * @return A String containing all the text extracted from the PDF.
 */
fun extractAllTextFromPDF(filePath: String): String {
    Loader.loadPDF(File(filePath)).use { document ->
        val stripper = PDFTextStripper()
        stripper.sortByPosition = true
        return stripper.getText(document)
    }
}

/**
 * Extracts text from each page of a PDF file as a sequence of Strings.
 * @param filePath The absolute path to the PDF file.
 * @return A Sequence of Strings, each containing the text from a single page of the PDF.
 */
fun extractTextFromPDFPages(filePath: String): Sequence<String> = sequence {
    Loader.loadPDF(File(filePath)).use { document ->
        val stripper = PDFTextStripper()
        for (page in 1..document.numberOfPages) {
            stripper.startPage = page
            stripper.endPage = page
            yield(stripper.getText(document))
        }
    }
}

/**
 * Extracts text from each line of a PDF file as a sequence of Strings.
 * @param filePath The absolute path to the PDF file.
 * @return A Sequence of Strings, each containing a line of text from the PDF.
 */
fun extractTextFromPDFLines(filePath: String): Sequence<String> = sequence {
    Loader.loadPDF(File(filePath)).use { document ->
        val stripper = PDFTextStripper()
        for (page in 1..document.numberOfPages) {
            stripper.startPage = page
            stripper.endPage = page
            val pageText = stripper.getText(document)
            val lines = pageText.lines()
            for (line in lines) {
                yield(line)
            }
        }
    }
}



/**
fun updateOrCreateCustomProperties(docxPath: String, outputPath: String, propertiesMap: Map<String, String>) {
val wordMLPackage = WordprocessingMLPackage.load(File(docxPath))
val factory = ObjectFactory()

// Lade vorhandene Custom Properties oder erstelle neue
val customPart = wordMLPackage.docPropsCustomPart ?: DocPropsCustomPart().apply {
jaxbElement = factory.createProperties()
wordMLPackage.packageParts.add(this)
}

val customProps = customPart.jaxbElement as Properties
val existingProps = mutableMapOf<String, Properties.Property>()
var maxPid = 1

// Bestehende Properties sammeln
for (prop in customProps.property) {
existingProps[prop.name] = prop
if (prop.pid > maxPid) maxPid = prop.pid
}

// Properties aktualisieren oder neu hinzufügen
for ((key, value) in propertiesMap) {
if (existingProps.containsKey(key)) {
existingProps[key]?.lpwstr = value
} else {
val newProp = factory.createPropertiesProperty().apply {
fmtid = "{D5CDD505-2E9C-101B-9397-08002B2CF9AE}"
pid = ++maxPid
name = key
lpwstr = value
}
customProps.property.add(newProp)
}
}

wordMLPackage.save(File(outputPath))
}
 */



/**
 * implementation after: https://www.scientific.net/AMM.614.347
 * Adding the secret message char after char as vanished text properties into the document. Only for Ms-Word
 * Manually recreate it in MS-Word with making the desired text and pressing "stg + shift + H" deactivate or activate
 * the "show punctuation" option to see the effect.
 * Args:
 *      filePath (String): absolute path to cover file
 *      secretMessageOrig (String): Watermark text as plain text
 *      mode (String): see default arguments for makeDocumentRuns
 * Returns: absolute file path to watermarked document
 */
fun vanishText(filePath:String, secretMessage: String, mode: String): String{
    val wordMLPackage = WordprocessingMLPackage.load(File(filePath))

    val selectedMode = mode + "_Vanish_" + secretMessage

    makeDocumentRuns(wordMLPackage, selectedMode)

    val outputPath = filePath.substringBeforeLast('/') + "/output.docx"
    wordMLPackage.save(File(outputPath))
    println("Dokument gespeichert unter: $outputPath")

    return outputPath
}

/**
 * Decodes the given file for watermark with the vanished property.
 * @param filePath (String): absolute path to cover file
 * @return String of detected watermark
 */
fun decodeVanishText(filePath:String):String{
    val wordMLPackage = WordprocessingMLPackage.load(File(filePath))
    val mainDocumentPart = wordMLPackage.mainDocumentPart
    val paragraphs = mainDocumentPart.content
    val decodedMessageBit = StringBuilder()

    for (para in paragraphs) {
        var previousTextLength = 999999999
        if (para is P) {
            for (run in para.content) {

                if (run is R) {
                    val isVanish = run.rPr?.vanish != null
                    if (!isVanish) continue

                    val textObj = run.content
                        .mapNotNull { XmlUtils.unwrap(it) }
                        .filterIsInstance<Text>()
                        .firstOrNull()

                    if (textObj != null) {
                        decodedMessageBit.append(textObj.value)
                    }
                }
            }
        }
    }
    return decodedMessageBit.toString()
}

/**
 * Implementation of https://dl.acm.org/doi/epdf/10.1145/2938503.2938510
 * replace Chars with similar looking ones in a word document
 */
fun embedUnicodeInMsWord(filePath:String, secretMessage: String, repeat:Boolean=false, output:String?=null): String {
    val startSequence = "00000000"
    var bitMessage = startSequence + stringToBit(secretMessage)
    val restoreBitMessage = bitMessage
    //println("Original bit message: $bitMessage")

    val mainDocument = openDocx(filePath) ?: exitProcess(0) //if == null then exit
    val document = mainDocument.mainDocumentPart
    val factory = Context.getWmlObjectFactory()

    for (i in document.content.indices) {
        val paraObj = XmlUtils.unwrap(document.content[i])
        if (paraObj !is P) continue // check if it is actually a paragraph


        for (content in paraObj.content) {
            val run = XmlUtils.unwrap(content) //bookmark, R, CTMarkupRanger

            if (run is R) {

                for (inner in run.content) {
                    val cover = XmlUtils.unwrap(inner) //text,

                    if (cover is Text){
                        val newText = factory.createText()
                        val (result, newBitMessage) = replaceUnicodeChars(cover.value, bitMessage)
                        bitMessage = newBitMessage
                        if (repeat && bitMessage.isEmpty()) {
                            bitMessage = restoreBitMessage
                        }
                        newText.value = encodeUnicodesForDocx(result)
                        //newText.value = "das ist ein test mit normalen buchstaben"
                        newText.space = "preserve"
                        val index = run.content.indexOf(inner) // Text ersetzen, aber Breaks erhalten
                        if (index != -1) {
                            run.content[index] = newText
                        }

                    }
                }
            }else{
                println(run)
            }
        }
    }

    //save as new document
    var outputPath = filePath.substringBeforeLast('.') + "WatermarkedUnicode." + filePath.substringAfter('.')
    if (output!=null) outputPath = output
    saveDoc(mainDocument, outputPath)
    return outputPath
}
fun encodeUnicodesForDocx(text: String): String {
    return text.map { ch ->
        if (ch.code in 0x20..0xD7FF || ch.code in 0xE000..0xFFFD || ch.code in 0x10000..0x10FFFF) {
            // normale Zeichen können direkt rein
            ch.toString()
        } else {
            // sicherheitshalber escapen
            "&#x${ch.code.toString(16)};"
        }
    }.joinToString("")
}

/**
 * Implementation of https://dl.acm.org/doi/epdf/10.1145/2938503.2938510
 * replace Chars with similar looking ones in ASCI in strings
 */
fun replaceUnicodeChars(cover: String, origBitMessage: String, repeatGoal:Int=10): Pair<String, String> {
    val result = StringBuilder()
    //val startSequence = "00000000"
    val startSequence = ""
    var bitMessage = startSequence+origBitMessage
    var repeat = 0
    for (char in cover) {
        if (bitMessage.isEmpty()) {
            repeat++
            if (repeat >= repeatGoal) {
                result.append(char)
                continue
            }
            bitMessage = startSequence+origBitMessage
        }

        val unicodeValue = char.code
        if (unicodeValue in unicodeSingleBitMapping) {
            if (bitMessage.take(1) == "1") {
                result.append(unicodeSingleBitMapping[unicodeValue]?.toChar())
            }
            else result.append(char)
            bitMessage = bitMessage.substring(1)//delete first bit from message
        } else if (char == ' ' && bitMessage.length >= 3) {
            val subStringMessage: String = bitMessage.substring(0, 3) //look at first 3 bits in message
            if (subStringMessage in unicodeTripleBitMapping) {
                result.append(unicodeTripleBitMapping[subStringMessage]?.toChar())
                bitMessage = bitMessage.substring(3) //delete first 3 bits from message
            }
            else result.append(char)  //in theory, it should never be true
        }
        else {
            result.append(char)
        }
    }
    return Pair(result.toString(), bitMessage)
}

/**
 * inverse of embedUnicodeInMsWord
 * Args:
 * @param filePath (String): absolute path to cover file
 * Returns:
 * @return String of absolute filepath (.txt) of decoded watermark
 */
fun decodeUnicodeInMsWord(filePath: String): String {
    val mainDocument = openDocx(filePath) ?: exitProcess(0) //if == null then exit
    val paragraphs = mainDocument.mainDocumentPart.content
    val bitExtraction = StringBuilder()

    for (para in paragraphs.mapNotNull { XmlUtils.unwrap(it) as? P }) {
        for (run in para.content.mapNotNull { XmlUtils.unwrap(it) as? R }) {
            for (element in run.content.mapNotNull { XmlUtils.unwrap(it) as? Text }) {
                for (char in element.value) {
                    if (bitExtraction.length > 8 && !bitExtraction.takeLast(8).contains("1")) {
                        //println("Message complete")
                        break
                    }
                    when (char.code) {
                        in unicodeSingleBitMapping -> bitExtraction.append(0)
                        in unicodeSingleBitMappingInverse -> bitExtraction.append(1)
                        in unicodeTripleBitMappingInverse -> bitExtraction.append(
                            unicodeTripleBitMappingInverse[char.code]
                        )
                    }
                }
            }
        }
    }

    if (bitExtraction.length > 8) {
        bitExtraction.delete(bitExtraction.length - 8, bitExtraction.length)
    }
    //println("reconvert Bit Message: $bitExtraction")
    val result = bitToString(bitExtraction.toString())
    //println("reconvert Message: $result")

    val newFilePath = if (filePath.contains("/")) filePath.substringBeforeLast('/') + "/extractedWatermarkFromUnicode.txt" else filePath.substringBeforeLast('\\') + "\\extractedWatermarkFromUnicode.txt"

    File(newFilePath).writeText(result)
    return newFilePath
}

/**
 * inverse of embedUnicodeChars
 * Args:
 * @param watermarked (String): watermarked text as plain text
 * Returns:
 * @return decoded String
 *  old: String of absolute filepath (.txt) of decoded watermark
 */
fun decodeUnicodeChars(watermarked: String, maxRepeat:Int=10): String{

    //val startSequence = "00000000"
    val startSequence = ""
    val bitExtraction = StringBuilder()
    var messages = mutableListOf<String>()
    var repeat = 0
    var tmp = StringBuilder()
    for (char in watermarked) {
        if (bitExtraction.length > 8 && bitExtraction.takeLast(8)==startSequence) {
            repeat++
            messages.add(bitExtraction.toString().dropLast(8)) //ohne startsequenz
            bitExtraction.clear()
            if (repeat >= maxRepeat) {
                break
            }

        }

        when (char.code) {
            in unicodeSingleBitMapping -> bitExtraction.append(0)
            in unicodeSingleBitMappingInverse -> bitExtraction.append(1)
            in unicodeTripleBitMappingInverse -> bitExtraction.append(
                unicodeTripleBitMappingInverse[char.code]
            )
        }


    }
    println(tmp.toString())
    if (bitExtraction.isNotEmpty()) {
        messages.add(bitExtraction.toString())
    }

//    if (bitExtraction.length > 8) {
//        bitExtraction.delete(bitExtraction.length - 8, bitExtraction.length)
//    }
    //println("reconvert Bit Message: $bitExtraction")
//    val result = bitToString(bitExtraction.toString())
    //println("reconvert Message: $result")

//    val newFilePath = "src/resources/extractedWatermarkFromUnicode.txt"
//    File(newFilePath).writeText(result)
//    return result

    //mehrfachentscheid
    if (messages.isEmpty()) return ""

    // calculate avg length of messages (if 0 gets lost)
    val lengthCounts = messages.groupingBy { it.length }.eachCount()
    val targetLength = lengthCounts.maxByOrNull { it.value }!!.key

    //only acept messages with target length
    val filtered = messages.filter { it.length == targetLength }

    // calculate most common char at each position -> makes robust
    val result = StringBuilder()
    for (pos in 0 until targetLength) {
        val charsAtPos = filtered.map { it[pos] }
        val mostCommon = charsAtPos.groupingBy { it }.eachCount().maxByOrNull { it.value }!!.key
        result.append(mostCommon)
    }
    return bitToString(result.toString())

}


fun msWordInformation(filePath: String) {
    // Word-Dokument laden
    val wordMLPackage = WordprocessingMLPackage.load(File(filePath))

    var coreProps: CoreProperties = wordMLPackage.docPropsCorePart.jaxbElement
    val extProps: DocPropsExtendedPart = wordMLPackage.docPropsExtendedPart

    // read
    //val t = coreProps.jaxbElement
    println("Title: ${coreProps.title.value.content.joinToString()}")
    println("Subject (Betreff): ${coreProps.subject.content.joinToString()}")
    println("Creator (Author): ${coreProps.creator.content.joinToString()}") //print all from list
    println("Last (Author): ${coreProps.lastModifiedBy}")
    println("Description/Kommentar: ${coreProps.description.value.content.joinToString()}")
    println("Keywords/Tags: ${coreProps.keywords}")
    println("Category: ${coreProps.category}")
    println("Status: ${coreProps.contentStatus}")
    println("Revision: ${coreProps.revision}")

    // overwrite
    coreProps.title.value.content.add("neuer Titel")
    coreProps.subject.content.add("Neues Thema")
    coreProps.creator.content.add("Neuer Autor")    //wird einfach im namen dazugeschrieben
    coreProps.description.value.content.add("Neue Beschreibung")
    coreProps.keywords = "Keyword1, Keyword2"
    coreProps.category = "Neue Kategorie"
    coreProps.contentStatus = "Neuer Status"
    coreProps.revision = "5"

    coreProps = wordMLPackage.docPropsCorePart.jaxbElement

    // read
    println("\n -------Überschrieben-------- \n")
    println("Title: ${coreProps.title.value.content.joinToString()}")
    println("Subject (Betreff): ${coreProps.subject.content.joinToString()}")
    println("Creator (Author): ${coreProps.creator.content.joinToString()}")
    println("Last (Author): ${coreProps.lastModifiedBy}")
    println("Description/Kommentar: ${coreProps.description.value.content.joinToString()}")
    println("Keywords/Tags: ${coreProps.keywords}")
    println("Category: ${coreProps.category}")
    println("Status: ${coreProps.contentStatus}")
    println("Revision: ${coreProps.revision}")

    /**
    // === Custom Properties ===
    val customFactory = ObjectFactory()

    // Existierende Custom Properties oder neue erstellen
    val customPart = wordMLPackage.docPropsCustomPart ?: DocPropsCustomPart()
    val customProps = customPart.jaxbElement ?: customFactory.createProperties()

    // CTProperty erzeugen und konfigurieren
    val newProp = customFactory.createCTProperty().apply {
    fmtid = "{D5CDD505-2E9C-101B-9397-08002B2CF9AE}" // Standard-GUID für benutzerdefinierte Felder
    pid = 2 // muss eindeutig sein pro Property
    name = "MyVariable"
    vlpwstr = "MyValue Seecret" // Typ LPWSTR = String
    }

    // Falls Property mit gleichem Namen schon existiert, ersetzen
    customProps.property.removeIf { it.name == "MyVariable" }
    customProps.property.add(newProp)

    // Properties wieder zuweisen
    customPart.jaxbElement = customProps
    wordMLPackage.docPropsCustomPart = customPart
     */

    // saving
    val outputPath = filePath.substringBeforeLast('/') + "/output.docx"
    wordMLPackage.save(File(outputPath))
    println("Dokument gespeichert unter: $outputPath")
}

fun countSpecialVarEmbedding(wordMLPackage: WordprocessingMLPackage): Int {
    val mainDocumentPart = wordMLPackage.mainDocumentPart
    val paragraphs = mainDocumentPart.content
    var embeddingLevels = 0
    var emptyEmeddings = 0
    var rPrs = 0

    for (i in paragraphs.indices) {
        val para = paragraphs[i]
        if (para is P) {
            //println(para.toString())

            val runs = para.content
            for (run in runs) {
                if (run is R) {
                    embeddingLevels += 1

                    if (run.rPr != null) {
                        rPrs++
                        if (run.rPr.lang == null && run.rPr.noProof == null && run.rPr.kern == null){
                            emptyEmeddings += 1
                        }
                    }
                }
            }
        }
    }

    println("Embeding Levels: $embeddingLevels")
    println("$rPrs fields ready with $embeddingLevels empty ones")
    return rPrs
}

/**
 * Methode should be used before any manipulation occures. If you want to use a vanished message the combine a mode
 * followed by "_Vanish_Message"
 * Args:
 * wordMLPackage: preloaded word document
 * mainMode (String): "SingleChar" makes every char a standalone run object -
 *      "Word" makes every word followed by a space a standalone run object -
 *      "Sentence" makes every sentence with  beginning space a standalone run object -
 *      "Subset_length" divides the document in order to embed length at least with the lowest common multiple.
 *          If no runs are available mode is changed to "Word" -
 * (special) .."_Vanish_Message" embeds the Message as vanished Chars after every 3 parts of the preselected mode
 */
fun makeDocumentRuns(wordMLPackage: WordprocessingMLPackage, mainMode: String = "SingleChar") {

    var mode = mainMode
    val mainDocumentPart = wordMLPackage.mainDocumentPart
    val paragraphs = mainDocumentPart.content
    val factory = Context.getWmlObjectFactory()

    val punctuation = listOf('.',',','!','?')

    var runSplit = 1
    //need format "Subset_lengthOfWatermark" or "Subset_CountWatermarkBits" TODO: Test
    if (mode.contains("Subset")){
        val availableRuns = countSpecialVarEmbedding(wordMLPackage)
        if (availableRuns == 0){
            mode = "Word"
        }else {
            val watermarkLength = mode.substringAfter("_").toInt()
            //kgV
            val max = Math.max(availableRuns, watermarkLength)
            var multiple = max
            while (multiple % availableRuns != 0 || multiple % watermarkLength != 0) {
                multiple += max
            }
            runSplit = multiple / availableRuns //how often do i split a run
        }

    }
    var secretMess =""
    var charCount = -1
    var messageIndex = -1
    if (mode.contains("Vanish")){
        secretMess = mode.split("_").last()
        charCount = 0
        messageIndex = 0
    }

    for (i in paragraphs.indices) {
        val paraObj = XmlUtils.unwrap(paragraphs[i])
        if (paraObj !is P) continue // check if it is actually a paragraph

        val originalParagraph = paraObj
        val newParagraph = factory.createP()
        newParagraph.pPr = originalParagraph.pPr

        for (content in originalParagraph.content) {
            val run = XmlUtils.unwrap(content) //bookmark, R

            if (run is R) {
                val rPr = run.rPr

                for (inner in run.content) {
                    val innerUnwrapped = XmlUtils.unwrap(inner) //text,

                    when (innerUnwrapped) {
                        is Text -> {
                            val text = innerUnwrapped.value
                            val word = StringBuilder()

                            val runLength = max(3, ceil(text.length.toDouble() / runSplit.toDouble()).toInt()) //min 3 chars per run
                            var runCount = 0
                            for (char in text) {
                                val newRun = factory.createR()
                                if (rPr != null) newRun.rPr = rPr //take existing rPr
                                else newRun.rPr = factory.createRPr() //make new empty rPr for hiding

                                var newText: Text? = null
                                if (mode.contains("SingleChar")) { //make a new run for every char
                                    newText = factory.createText()
                                    newText.value = char.toString()
                                    if (char == ' ') newText.space = "preserve"
                                }
                                else if (mode.contains( "Word")){ //make a new run for every word
                                    word.append(char)
                                    if (char == ' '){
                                        newText = factory.createText()
                                        newText.value = word.toString()
                                        newText.space = "preserve"
                                        word.setLength(0)
                                    }
                                }else if (mode.contains("Sentence")){
                                    word.append(char)
                                    if (char in punctuation){
                                        newText = factory.createText()
                                        newText.value = word.toString()
                                        newText.space = "preserve"
                                        word.setLength(0)
                                    }
                                }else if (mode.contains("Subset")){ //divide document in given amount of runs
                                    word.append(char)
                                    runCount++
                                    if (runCount % runLength == 0 || runCount == text.length){
                                        newText = factory.createText()
                                        newText.value = word.toString()
                                        newText.space = "preserve"
                                        word.setLength(0)
                                    }
                                }

                                if (newText != null) {
                                    newRun.content.add(newText)
                                    newParagraph.content.add(newRun)

                                    // adding hidden message after 3 read chars
                                    if (mode.contains("Vanish")) {
                                        charCount++
                                        if (charCount % 3 == 0 && messageIndex < secretMess.length) {
                                            val vanishRun = makeHiddenRun(secretMess[messageIndex].toString())
                                            newParagraph.content.add(vanishRun)
                                            messageIndex++
                                        }
                                    }

                                }
                            }
                        }

                        else -> { //page break and drawings TODO: wird nicht ausgeführt?
                            val preservedRun = factory.createR()
                            if (rPr != null) preservedRun.rPr = rPr
                            preservedRun.content.add(innerUnwrapped)
                            newParagraph.content.add(preservedRun)
                        }
                    }
                }
            } else {
                newParagraph.content.add(content)
            }
        }
        paragraphs[i] = newParagraph

    }
    /**
    for (paragraph in paragraphs) {
    if (paragraph is P) {
    val text = paragraph.toString()
    val origPPr = paragraph.pPr
    paragraph.content.clear()
    paragraph.pPr = origPPr
    var lookahead: Char? = null
    for (char in text) {
    if (!(char in smallChars || char in capitalChars || char in sonderzeichen)) {
    println("leerzeichen") //.toint()  ' '32
    }
    if (char == ' '){
    lookahead = ' '
    continue
    }
    val newRun = factory.createR()
    val newText = factory.createText()
    if (lookahead != null){
    newText.value = lookahead.toString() + char.toString()
    newText.space = "preserve"
    lookahead = null
    }else {
    newText.value = char.toString()
    }
    val rPr = factory.createRPr()

    newRun.content.add(newText)
    newRun.rPr = rPr

    paragraph.content.add(newRun)
    }
    println()
    }else{
    println("ist nicht P")
    }
    }
     */
}

private fun makeHiddenRun(secretMess: String): R? {
    val factory = Context.getWmlObjectFactory()
    val vanishRun = factory.createR()
    val vanishRpr = factory.createRPr()
    vanishRpr.vanish = BooleanDefaultTrue()
    vanishRun.rPr = vanishRpr

    val vanishText = factory.createText()
    vanishText.value = secretMess
    vanishText.space = "preserve"
    vanishRun.content.add(vanishText)
    return vanishRun
}

/**
 * Prints the margins in cm and twips in console
 * Returns: List of Margins (top, bottom, left, right) as double format
 */
fun printMargin(wordMLPackage: WordprocessingMLPackage): List<Double> {
    val body = wordMLPackage.mainDocumentPart.jaxbElement.body
    val sectPr = body.sectPr
    if (sectPr != null && sectPr.pgMar != null) {
        val margins = sectPr.pgMar
        println(margins)

        // Seitenränder auslesen (TWIP -> cm)
        val top = (margins.top as BigInteger).toDouble()
        val bottom = (margins.bottom as BigInteger).toDouble()
        val left = (margins.left as BigInteger).toDouble()
        val right = (margins.right as BigInteger).toDouble()
        println("Seitenränder (in cm):")
        println("Links: ${left.div(567)} cm   - ${left} twips")
        println("Rechts: ${right.div(567)} cm - ${right} twips")
        println("Oben: ${top.div(567)} cm   - ${top} twips")
        println("Unten: ${bottom.div(567)} cm  - ${bottom} twips")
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
fun changeMargins(filePath: String, secretMessageOrig: String){
    val wordMLPackage = WordprocessingMLPackage.load(File(filePath))
    val mainDocumentPart = wordMLPackage.mainDocumentPart

    val bitMes = stringToBit(secretMessageOrig, 8)
    var numMes = BigInteger(bitMes, 2).toString()

    if (numMes.length % 4 != 0){
        numMes = numMes.padStart(
            (numMes.length + 3) / 4 * 4, // nächsthöhere durch 4 teilbare Zahl
            '0')
        println("padded")
    }
    val split = numMes.length / 4
    if (split % 4 != 0){
        print("falsch - padding nötig\n")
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
    println("$t, $b, $r, $l")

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

    printMargin(wordMLPackage)

    val (decodedMess, decodedNum) = decodeMargin(wordMLPackage, listOf(t,b,r,l))
    println("Original secrete message: $secretMessageOrig")
    println("Without rounding in margin: $theoMess")
    println("Extracted from dokument: $decodedMess")
    println()
    println("Original secrete number: $numMes")
    println("Without rounding in margin: $theNumber")
    println("Extracted from dokument: $decodedNum")
    println()

    val outputPath = filePath.substringBeforeLast('/') + "/output2.docx"
    wordMLPackage.save(File(outputPath))
    println("Dokument gespeichert unter: $outputPath")
}

fun decodeMargin(wordMLPackage: WordprocessingMLPackage, origMargin: List<Double>? = null):Pair<String,String>{
    val mainDocumentPart = wordMLPackage.mainDocumentPart
    val sectPr = mainDocumentPart.jaxbElement.body.sectPr

    val top = sectPr.pgMar.top.toLong() / 100.0  // 1440 = 1 inch = 2.54 cm
    val bottom = sectPr.pgMar.bottom.toLong() / 100.0
    val left = sectPr.pgMar.left.toLong() / 100.0
    val right = sectPr.pgMar.right.toLong() / 100.0
    if (origMargin != null) println("original Margins: top ${origMargin[0]} bottom ${origMargin[1]} right ${origMargin[2]} left ${origMargin[3]}")
    println("extracted Margins: top ${top * 100} bottom ${bottom * 100} right ${right * 100} left ${left * 100} ")


    val margins = printMargin(wordMLPackage)

    val numMessage = ( BigDecimal((10.0.pow(top))).toString() + BigDecimal((10.0.pow(bottom))).toString() + BigDecimal((10.0.pow(right))).toString() + BigDecimal((10.0.pow(left))).toString() ).replace(".","")
    var bitMessage = BigInteger(numMessage).toString(2)
    val bitWidth = 8
    if (bitMessage.length % bitWidth != 0) {
        bitMessage = bitMessage.padStart(bitMessage.length + (bitWidth - bitMessage.length % bitWidth), '0')
    }

    val extractedMessage = bitToString(bitMessage)

    return Pair(extractedMessage, numMessage)
}

/**
 * Embeds the secret message in 4 predefined special variables in the XML-format in MS-Word. An important note is
 * that the globally defined language should not be used in the language mapping defined in the beginning of this file.
 * Args:
 * @param filePath (String): The absolute file path to the docx cover file
 * @param secretMessageOrig (String): The secret Message to embed in the file in any format TODO: preferred bit format
 * @param obvious (Boolean): enbeds the secret message in number format directly into the special variables
 * @param repeat (Boolean): repeat the [secretMessageOrig] over and over again until end of document is reached
 *
 * @return String: The absolute file path to the watermarked document
 */
fun embedSpecialVar (filePath: String, secretMessageOrig: String, obvious:Boolean = false, repeat: Boolean = false, output:String?=null):String {
    var secretMessage = secretMessageOrig
    if (secretMessage.any {
            it.isLetter() || (!it.isWhitespace() && !it.isDigit()) }){
        secretMessage = stringToBit(secretMessage)
    }
    if (obvious){
        if (!secretMessage.matches(Regex("[01]*"))){ //change to one big number if bit is input
            secretMessage = BigInteger(secretMessage, 2).toString()
        }
    }else{
        if (!isBitOnly(secretMessage)) {
            secretMessage = stringToBit(secretMessageOrig)
        }
    }

    if (repeat){
        secretMessage = "11111111"+secretMessage
    }
    val wordMLPackage = WordprocessingMLPackage.load(File(filePath))
    makeDocumentRuns(wordMLPackage, mainMode = "Subset_${secretMessage.length/8}")
    //makeDocumentRuns(wordMLPackage, mainMode = "Word")
    val mainDocumentPart = wordMLPackage.mainDocumentPart
    val paragraphs = mainDocumentPart.content


    //Grouping
    if (secretMessage.length % 4 != 0){
        secretMessage = secretMessage.padStart(
            (secretMessage.length + 3) / 4 * 4, // nächsthöhere durch 4 teilbare Zahl
            '0')
        println("padded")
    }
    val restoreSecretMessage = secretMessage
    val split = secretMessage.length / 4
    val g1 = secretMessage.substring(0, split).toDouble()
    val g2 = secretMessage.substring(split, split * 2).toDouble()
    val g3 = secretMessage.substring(split * 2, split * 3).toDouble()
    val g4 = secretMessage.substring(split * 3, split * 4).toDouble()




    //DisableCharacterSpaceGrid
    /**
    val sectPr = mainDocumentPart.jaxbElement.body.sectPr
    val disableGrid = sectPr?.disableCharacterSpaceGrid
    // Lesen
    val isDisabled = disableGrid != null
    // Setzen (true)
    sectPr?.disableCharacterSpaceGrid = CTOnOff()
     */



    //true -> flase         false -> true
    assert(isBitOnly(secretMessage) != obvious) {
        "The obvious mode requires a number while the stealth mode requires bits!"
    }
    assert (true) {"true assert"}

    var isRepeated = false
    var extract = "-1"
    var countProof = 0
    for (para in paragraphs) {
        if (secretMessage.length == 0){
            break
        }
        if (para is P) {
            for (run in para.content) {
                if (run is R) {
                    val rPr = run.rPr ?: RPr().also { run.rPr = it }

//                    if (secretMessage.take(8).equals("01100001")){
//                        val t = 10
//                    }

                    //encode Number in kern objective
                    if (obvious){
                        extract = secretMessage.take(3)
                        if (extract.toInt() > 722) {
                            extract = secretMessage.take(2)
                            secretMessage = secretMessage.drop(2)
                        }else{ secretMessage = secretMessage.drop(3) }

                        val kern = HpsMeasure()
                        kern.`val` = BigInteger.valueOf(extract.toLong())
                        rPr.kern = kern

                        continue
                    }

                    if(secretMessage.length % 8 != 0) {
                        "The message was not transformed with 8 bits"
                        break
                    }

                    //encode bits in all fields

                    // NoProofing
                    val noProof = rPr.noProof
                    if (secretMessage.first() == '1') {
                        rPr.noProof = BooleanDefaultTrue()
                    }else rPr.noProof = null

                    // Embed in language - could be hole string TODO: check if bidi changes read direction
                    val lang = Context.getWmlObjectFactory().createCTLanguage()
                    extract = secretMessage.substring(1,8)
                    lang.`val` =  languageValMap[extract.take(2)] //"en-USR" // LanguageIDOther
                    extract = extract.drop(2)
                    lang.eastAsia = languageEastMap[extract.take(2)] //"ja-JP" // LanguageIDFarEast
                    extract = extract.drop(2)
                    lang.bidi = languageBidMap[extract.take(2)]
                    extract = extract.drop(2)

                    rPr.lang = lang


                    //Font kerning
                    val kern = HpsMeasure()
                    kern.`val` =
                        BigInteger.valueOf(extract.toLong()) // entspricht 1 Punkt #max 722 weil word rundet - Repräsentiert Kerning-Größe in halben Punkten – „half-points“
                    rPr.kern = kern

                    secretMessage = secretMessage.drop(8)

                    if (secretMessage.length == 0 && repeat){
                        secretMessage = restoreSecretMessage
                        isRepeated = true
                    }else if (secretMessage.length == 0 && !repeat) break
                }
            }
        }
    }

    if (secretMessage.length != 0) {
        if (!repeat && !isRepeated) {
            println("Message was not embedded. \"${secretMessage.length/8}\" Chars are not embedded!")
        }
    }

    var outputPath = ""
//    if (filePath.contains("/")) outputPath = filePath.substringBeforeLast("/") + "/watermarkedTags.docx"
//    else outputPath = filePath.substringBeforeLast('\\') + "\\watermarkedTags.docx"
    outputPath = filePath.substringBeforeLast('.') + "WatermarkedSpecial.docx"// + filePath.substringAfter('.')
    if (output != null){
        outputPath = output
    }


    wordMLPackage.save(File(outputPath))
    println("Dokument gespeichert unter: $outputPath")
    //saveAsPdf(outputPath)
    //println("PDF gespeichert")


    // Custom Variables
    /**
    val customPropsPart = wordMLPackage.docPropsCustomPart
    val props = customPropsPart?.jaxbElement?.property ?: listOf()
    for (prop in props) {
    println("CustomProp: ${prop.name} = ${prop.lpwstr?.value}")
    if (prop.name == "DeinFeld") {
    prop.lpwstr.value = "Neuer Wert"
    }
    }


    // SimpleField (MERGEFIELD)
    for (obj in mainDocumentPart.content) {
    val realObj = if (obj is JAXBElement<*>) obj.value else obj
    if (realObj is CTSimpleField) {
    println("MergeField: ${realObj.instr}")
    }
    }
     */

    return outputPath

}

/**
 * Decodes the given .docx file and extracts the embedded watermark in special variables.
 * @param filePath (String): absolute file path
 * @param mode (String): not in use
 * @return Sting of detected watermark
 */
fun decodeSpecialVar(filePath: String, mode: String = "SingleChar"): String {
    var wordMLPackage = WordprocessingMLPackage.load(File(filePath))
    val mainDocumentPart = wordMLPackage.mainDocumentPart
    val paragraphs = mainDocumentPart.content
    var decodedMessageBit = StringBuilder()
    for (para in paragraphs) {
        var previousTextLength = 999999999
        if (para is P) {
            var tmp =-1
            for (run in para.content) {
                tmp++
                if (tmp==4){ //TODO: Was ist das? habe ich das zum debuggen benutzt?
                    print("")
                }
                if (run is R) {
                    val textObj = run.content
                        .mapNotNull { XmlUtils.unwrap(it) }
                        .filterIsInstance<Text>()
                        .firstOrNull()

                    if (textObj != null) {
                        if (textObj.value.length<previousTextLength)
                            previousTextLength = textObj.value.length
                    }

                    val rPr = run.rPr ?: continue
                    val extract = StringBuilder()


                    if (rPr.noProof == null) {
                        extract.append("0")
                    } else extract.append("1")

                    //analyse languages
                    val lang = rPr.lang ?: continue

                    //decodedMessageBit.append(languageValMapInverse[lang.`val`].toString())
                    languageValMapInverse[lang.`val`]?.let {
                        extract.append(it.toString())
                    }

                    //decodedMessageBit.append(languageEastMapInverse[lang.eastAsia].toString())
                    languageEastMapInverse[lang.eastAsia]?.let {
                        extract.append(it.toString())
                    }

                    //decodedMessageBit.append(languageBidMapInverse[lang.bidi].toString())
                    languageBidMapInverse[lang.bidi]?.let {
                        extract.append(it.toString())
                    }

                    if (extract.contains("null")) {
                        println("dfwe")
                    }

                    //Font kerning
                    rPr.kern?.`val`?.let {
                        extract.append(it.toString())
                    } //if not null -> append
                    if (extract.length == 8) decodedMessageBit.append(extract)
                    else decodedMessageBit.append("00111111") //?

                    //double letters in watermark will be merged in word (the same encoding is used)
                    //TODO: still problems when mode "Subset"
//                    if (previousTextLength == 1) {
//                        for (part in run.content) {
//                            val content = XmlUtils.unwrap(part)
//                            if (content is Text) {
//                                for (i in 1 until content.value.length) {
//                                    if (extract.length == 8) decodedMessageBit.append(extract)
//                                    else decodedMessageBit.append("00111111") //?
//                                }
//                            }
//                        }
//                    }

//                    if (bitToString(decodedMessageBit.toString()).equals("Masterarbeit: Maxi")){
//                        val t = 10
//                    }


                }
            }
        }
    }

//    val startSymbol = "11111111"
//    val messages = mutableListOf<String>()
//    val parts = decodedMessageBit.split(startSymbol)
//    println("decoding special var found ${parts.size-1} messages")
//    if (parts.size>1) {
//        for (i in 1 until parts.size) {
//            val candidate = parts[i].trim()
//            if (candidate.isNotEmpty()) {
//                messages.add(candidate)
//            }
//        }
//        // calculate avg length of messages
//        val lengthCounts = messages.groupingBy { it.length }.eachCount()
//        val targetLength = lengthCounts.maxByOrNull { it.value }!!.key
//        //only acept messages with target length
//        val filtered = messages.filter { it.length == targetLength }
//        // calculate most common char at each position -> makes robust
//        val resultBits = StringBuilder()
//        for (pos in 0 until targetLength) {
//            val bitsAtPos = filtered.map { it[pos] }
//            val mostCommon = bitsAtPos.groupingBy { it }.eachCount().maxByOrNull { it.value }!!.key
//            resultBits.append(mostCommon)
//        }
//        decodedMessageBit = resultBits
//    }
    val decodedMessage = bitToString(decodedMessageBit.toString())

    return decodedMessage
}

/**
 * p4rs3ltongv3 implementation of https://github.com/elder-plinius/P4RS3LT0NGV3/tree/main used to attack Grok over X
 * [watermark] will be repeated until the end of [cover] is reached.
 * @param cover (String): Plain text of the covermedium
 * @param watermark (String): The desired hidden message as String
 * @param mode (String): How to embedd the [watermark] in [cover]. Following combinations are allowed
 *  (default: whitespace_single):
 * - `whitespace`: add watermark before every whitespace in [cover]
 * - `sentence`: dd watermark before every whitespace in [cover] (.)
 * - `row`: add watermark before every whitespace in [cover] (\n)
 * - `single`: add one char of [watermark] after each separator
 * - `all`: add the whole [watermark] after each separator
 * - `replace`: replace the separator with [watermark] instead of adding it beforehand
 * @param embedingRounds (Int): how often the [watermark] should be repeated in [cover]. default = 20
 * @return modified [cover] with the hidden [watermark]
 */
fun embedInvisibleTags(cover: String, watermark: String, mode:String="whitespace_single", embedingRounds:Int=30):String{
    val bytes = watermark.toByteArray()
    val startSymbole = String(Character.toChars(0xE0000))
    var invisibleText = listOf(startSymbole) + bytes.map { byte ->
        val unsigned = byte.toInt() and 0xFF
        val codePoint = 0xE0000 + unsigned
        String(Character.toChars(codePoint)) //0xE0000 starts Tags section under UTF8
    }

    //split cover where to inject invisible text
    val tokens: List<String> = when {
        mode.contains("whitespace") -> cover.split(" ")
        mode.contains("sentence") -> cover.split(".")
        mode.contains("row") -> cover.split("\n")
        else -> listOf(cover)
    }

    var newCover = ""
    when {
        mode.contains("single") -> {
            var index = 0
            val maxInsertions = invisibleText.size * embedingRounds
            for (token in tokens) {
                newCover += token + invisibleText[index % invisibleText.size]
                if (!mode.contains("replace")) {
                    if (mode.contains("whitespace")) newCover += " "
                    else if (mode.contains("sentence")) newCover += "."
                    else if (mode.contains("row")) newCover += "\n"
                    else {
                        println("ERROR: Unknown operator for replacement")
                        return newCover
                    }
                }
                index++
                if (index >= maxInsertions) break
            }
            if (index >= maxInsertions) {
                val separator = when {
                    mode.contains("whitespace") -> " "
                    mode.contains("sentence") -> "."
                    mode.contains("row") -> "\n"
                    else -> ""
                }
                newCover += tokens.drop(index).joinToString(separator)
            }

        }
        mode.contains("all") -> {
            //invisibleText = invisibleText.joinToString("")
            for (token in tokens) {
                newCover += token + invisibleText
                if (!mode.contains("replace")) {
                    if (mode.contains("whitespace")) newCover += " "
                    else if (mode.contains("sentence")) newCover += "."
                    else if (mode.contains("row")) newCover += "\n"
                    else{
                        println("ERROR: Unknown operator for replacement")
                        return newCover
                    }
                }
            }
        }
        else -> "ERROR"
    }
    //delete last " "
    return newCover.trimEnd()
}

/**
 *
 * @param coverFilePath (String): Path to cover file in docx format
 * @param watermark (String): The desired hidden message as String
 * @param mode (String): look in [embedInvisibleTags]
 * @param overwrite (String?): if null a new file will be created with the name "watermarkedTags.docx" in the same folder
 * else the given path will be overwritten
 * @return "ok" if successful
 */
fun embedInvisibleTagsDocx(coverFilePath: String, watermark: String, mode:String="whitespace_single", overwrite:String?=null):String{
    val coverText = extractTextFromDocx(coverFilePath)
    val watermarkedCoverText = embedInvisibleTags(coverText, watermark, mode)

    val status = swapTextOfWord(coverFilePath, watermarkedCoverText, overwrite)
    return "ok"
}

fun main(){
    //val folderPath = "src/jvmMain/resources/benchmarking/text/fonts/unicode"
    val folderPath = "src/jvmMain/resources/benchmarking/text/fonts/unicodeTag"
    //var extractedFile = File("src/jvmMain/resources/benchmarking/text/fonts/unicode/extracted2.txt")
    var extractedFile = File("src/jvmMain/resources/benchmarking/text/fonts/unicodeTag/extracted2.txt")
    val folder = File(folderPath)

    for (file in folder.listFiles() ?: emptyArray()) {
        if (file.isFile && file.extension.lowercase() == "docx") {
            //var reconDoc = decodeUnicodeInMsWord(file.absolutePath)
            //reconDoc = File(reconDoc).readText()
            var reconDoc = decodeInvisibleTagsDocs(file.absolutePath)

            val fileName = file.name
            extractedFile.appendText(fileName + "\nword: " + reconDoc + "\n" )
        }
        else if (file.isFile && file.extension.lowercase() == "pdf") {
            val content = extractAllTextFromPDF(file.absolutePath)
            println(file.name)
            //val reconPdf = decodeUnicodeChars(extractAllTextFromPDF(file.absolutePath),1)
            val reconPdf = decodeInvisibleTags(content)
            extractedFile.appendText("pdf: " + reconPdf + "\n\n" )
        }
    }

}

/**
 * goes through the [text] and extracts all chars above 0xE0000. Then transforms it back to plaintext.
 * @param text (String): the Plain Text that should contain the hidden watermark
 * @return the extracted watermark of [text]
 */
fun decodeInvisibleTags(text: String): String {
    val bytes = mutableListOf<Byte>()
    val messages = mutableListOf<String>()

    var i = 0
    //extract embedded bytes
    while (i < text.length) {

        val codePoint = text.codePointAt(i)
        if (codePoint >= 0xE0000) {
            val unsigned = codePoint - 0xE0000
            bytes.add(unsigned.toByte())
            // split if seperator 0 is read
            if (unsigned == 0) {
                if (bytes.size > 1) { //not empty message
                    val msg = String(bytes.drop(1).toByteArray()) //skip seperator
                    messages.add(msg)
                }
                bytes.clear()
                bytes.add(0) // beginning of next message
            }
        }
        i += Character.charCount(codePoint)
    }

    // last message
    if (bytes.size > 1) {
        val msg = String(bytes.drop(1).toByteArray())
        messages.add(msg)
    }

    if (messages.isEmpty()) return ""

    // calculate avg length of messages (if 0 gets lost)
    val lengthCounts = messages.groupingBy { it.length }.eachCount()
    val targetLength = lengthCounts.maxByOrNull { it.value }!!.key

    //only acept messages with target length
    val filtered = messages.filter { it.length == targetLength }

    // calculate most common char at each position -> makes robust
    val result = StringBuilder()
    for (pos in 0 until targetLength) {
        val charsAtPos = filtered.map { it[pos] }
        val mostCommon = charsAtPos.groupingBy { it }.eachCount().maxByOrNull { it.value }!!.key
        result.append(mostCommon)
    }
    return result.toString()
}

/**
 * @param path (String): absolute file path
 * @return String with content of detected watermark
 */
fun decodeInvisibleTagsDocs(path: String):String{
    val completeText = extractTextFromDocx(path)
    return decodeInvisibleTags(completeText)
}




fun encryptAES256(plainText: String, key: String): String {
    val cipher = Cipher.getInstance("AES")
    val secretKey = SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES")
    cipher.init(Cipher.ENCRYPT_MODE, secretKey)

    val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
    return Base64.getEncoder().encodeToString(encryptedBytes)
}
fun log10BigDecimal(value: BigDecimal, precision: Int = 10): BigDecimal {
    val mc = MathContext(precision)
    val ln = naturalLog(value, mc)
    val ln10 = naturalLog(BigDecimal(10), mc)
    return ln.divide(ln10, mc)
}
// Näherung für ln(x)
fun naturalLog(x: BigDecimal, mc: MathContext): BigDecimal {
    val doubleVal = x.toDouble()
    val approx = kotlin.math.ln(doubleVal) // Näherung über Double
    return BigDecimal(approx, mc)
}
fun fast (){
    println("-;CDKLMVXcdijlvx".map { unicodeSingleBitMapping[it.code]?.toChar() }.joinToString(""))
}
