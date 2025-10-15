package org.master

import Cover
import FileType
import WatermarkPropertys
import jakarta.xml.bind.JAXBElement
import org.docx4j.docProps.core.CoreProperties
import org.docx4j.docProps.core.dc.elements.SimpleLiteral
import org.docx4j.jaxb.Context
import org.docx4j.openpackaging.packages.WordprocessingMLPackage
import org.docx4j.wml.BooleanDefaultTrue
import decodingSnowDocx
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart
import org.docx4j.wml.ObjectFactory
import snowEmbeddingDocx
import useSnow
import useTRENDDocx
import useTRENDString
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.imageio.ImageIO
import javax.xml.namespace.QName
import kotlin.math.ceil


fun stringToBit(input:String, bits:Int = 8):String{
    //iterate over String Chars
    //code = Ascii
    //toString(2) = Bit
    //padStart = 8 ziffern für ein Char (1 Byte)
    return input.map {
        it.code.toString(2).padStart(bits, '0')
    }.joinToString("")
}

fun bitToString(bitString: String, bits:Int = 8): String {
    return bitString.chunked(bits) // Teile den String in 8-Bit-Blöcke
        .map { it.toInt(2).toChar() } // Konvertiere jeden 8-Bit-Block in eine Zahl und dann in ein Zeichen
        .joinToString("") // Füge die Zeichen zu einem String zusammen
}

private val bitChars = '0'..'1'
fun isBitOnly(input: String) = input.all { it in bitChars }

fun encodeSimpleImage (input:String, secretText:String):File{
    // Bilddatei lesen
    val inputFile = File(input) // Pfad zur Eingabedatei
    val image: BufferedImage = ImageIO.read(inputFile)

    val bitText = stringToBit(secretText)

    println("Erwartete Bits für 'A': " + stringToBit("A")) // Sollte 01000001 sein
    println("Erste 8 Bits der Nachricht: " + bitText.take(8))

    // Bildbearbeitung
    val width = image.width
    val height = image.height
    var k = 0

    for (y in 0 until height) {
        for (x in 0 until width) {
            val rgba = image.getRGB(x, y)
            val color = Color(rgba, true)

            // neue Farbe erstellen (letztes Bit = Watermark)
            var newRed = color.red.toString(2).padStart(8, '0') //binär -> auf 8 Stellen mit 0 auffüllen
            newRed = newRed.substring(0,7) + bitText[k % bitText.length]
            val newRedColour = Integer.parseInt(newRed, 2)
            k++
            var newGreen = color.green.toString(2).padStart(8, '0')
            newGreen = newGreen.substring(0,7) + bitText[k % bitText.length]
            val newGreenColour = Integer.parseInt(newGreen, 2)
            k++
            var newBlue = color.blue.toString(2).padStart(8, '0')
            newBlue = newBlue.substring(0,7) + bitText[k % bitText.length]
            val newBlueColour = Integer.parseInt(newBlue, 2)
            k++

            val newColor = Color(newRedColour, newGreenColour, newBlueColour, color.alpha)
            image.setRGB(x, y, newColor.rgb)
        }
    }

    // Bearbeitetes Bild speichern
    // TODO: jpg ändert die einzelnen Werte -> funktioniert nicht mehr
    val outputName = inputFile.name.toString().split('.')[0].plus("_marked.png")
    val outputFile = File("src/main/resources/$outputName") // Pfad zur Ausgabedatei
    ImageIO.write(image, "png", outputFile)

    println("Das Bild wurde erfolgreich bearbeitet und gespeichert.")
    return outputFile
}

fun decodeSimpleImage (file:File):String{
    var messageBits = ""
    val image: BufferedImage = ImageIO.read(file)
    val width = image.width
    val height = image.height

    for (y in 0 until height) {
        for (x in 0 until width) {
            val rgba = image.getRGB(x, y)
            val color = Color(rgba, true)



            val redBit = color.red.toString(2).padStart(8, '0').last()
            val greenBit = color.green.toString(2).padStart(8, '0').last()
            val blueBit = color.blue.toString(2).padStart(8, '0').last()

            messageBits += "$redBit$greenBit$blueBit"
        }
    }
    println("Gelesene ersten 8 Bits: " + messageBits.take(8))
    println("Gelesenes Zeichen: " + bitToString(messageBits.take(8)))
    val message = bitToString(messageBits)

    return message
}

fun startWatermarking(cover:Cover, watermark:WatermarkPropertys, methods:Methods): Cover {
    if (methods.snow) {
        if (watermark.fileType==FileType.Txt || watermark.fileType==FileType.PlainTetxt){
            if (cover.coverFileType == FileType.PlainTetxt || cover.coverFileType == FileType.Txt) {
                var destinationFilePath = "src/jvmMain/output/"
                var tmpFile = cover.coverFile
                if (cover.coverFileType == FileType.Txt) {
                    destinationFilePath += "watermarked${cover.coverFile.name}"
                }
                else if (cover.coverFileType == FileType.PlainTetxt){
                    destinationFilePath += "watermarkedSnow.txt"
                    tmpFile = File("src/jvmMain/output/snowTmp.txt")
                    tmpFile.writeText(cover.coverString)
                }
                else if (cover.coverFileType == FileType.Docx){
                    tmpFile = File("src/jvmMain/output/snowTmp.txt")
                    tmpFile.createNewFile() //make new empty file
                    destinationFilePath += "snowWatermarkContent.txt"
                }

                useSnow(
                    watermarkFilePath = if (watermark.fileType == FileType.Txt) watermark.watermarkFile.path else null,
                    //password = ,
                    message = if (watermark.fileType == FileType.PlainTetxt) watermark.stringMessage else null,
                    //compression = ,
                    lineLength = 80,
                    coverFilePath = tmpFile.path,
                    destinationFilePath = destinationFilePath
                )
                if (cover.coverFileType == FileType.Docx){
                    snowEmbeddingDocx(destinationFilePath, cover)
                }else {
                    cover.watermarkedCoverFile = File(destinationFilePath)
                    cover.watermarkedCoverString = cover.watermarkedCoverFile.path
                    cover.watermarkedCoverFileType =FileType.Txt
                }
            }else if(cover.coverFileType == FileType.PDF){

            }else{
                println("Snow only accepts textual cover files!")
            }
        }
    }
    if (methods.innamark) {
        if (watermark.fileType==FileType.Txt || watermark.fileType==FileType.PlainTetxt) {
            if (cover.coverFileType == FileType.PlainTetxt  || cover.coverFileType == FileType.Txt) {
                val result = useTRENDString(cover.coverString, watermark.stringMessage)
                val content = result.value.toString()
                cover.watermarkedCoverFile = File("src/jvmMain/output/innermarkWatermarkedText.txt")
                cover.watermarkedCoverFile.writeText(content)
                cover.watermarkedCoverString = cover.watermarkedCoverFile.path
                cover.watermarkedCoverFileType = FileType.Txt
                if (result.status.isWarning){
                    System.err.println("\u001B[31mInnermark Warning: ${result.getMessage()}\u001B[0m")
                }
            }
            else if (cover.coverFileType == FileType.Docx){
                val result = useTRENDDocx(cover, watermark)
                cover.watermarkedCoverFile = result.watermarkedCoverFile
                cover.watermarkedCoverFileType = FileType.Docx

            }
        }
    }
    //TODO
    if (methods.pdfKerning) {
        if (watermark.fileType == FileType.PlainTetxt || watermark.fileType == FileType.Txt) {
            if (cover.coverFileType == FileType.PDF) {
                val outputPath = embedKerningPdf(
                    cover.coverFile.path,
                    watermark.stringMessage,
                    key = null,
                    repeat = "10"
                )
                File("src/jvmMain/output/tagWatermarkedText.docx")
                Files.move(Path.of(outputPath), Path.of("src/jvmMain/output/pdfKerningWatermarked.pdf"), StandardCopyOption.REPLACE_EXISTING)
                cover.watermarkedCoverFile = File(outputPath)
                cover.watermarkedCoverFileType = FileType.PDF
            }
        }
    }
    //methods.sideMargin -> { }
    if (methods.unicodeEmbedding) {
        if (watermark.fileType == FileType.PlainTetxt || watermark.fileType == FileType.Txt) {
            if (cover.coverFileType == FileType.PlainTetxt || cover.coverFileType == FileType.Txt) {
                val (result, leftover) = replaceUnicodeChars(cover.coverString, watermark.bitMessage)
                if (leftover.length > 0) {
                    println(
                        "Watermark was not completly embedded. Only ${
                            bitToString(
                                watermark.bitMessage.dropLast(
                                    leftover.length
                                )
                            )
                        } is embedded."
                    )
                }
                cover.watermarkedCoverString = result
                cover.watermarkedCoverFile = saveStringInTxt(result, "src/jvmMain/output/unicodeWatermarkedText.txt")
                cover.watermarkedCoverFileType = FileType.Txt
            }
            else if (cover.coverFileType == FileType.Docx) {
                val outputPath = embedUnicodeInMsWord(
                    cover.coverFile.path,
                    watermark.stringMessage
                )//TODO: gebe ich den Path für cover richtig an?
                cover.watermarkedCoverFile = File(outputPath)
                cover.watermarkedCoverFileType = FileType.Docx
            }
            else if (cover.coverFileType == FileType.PDF) {
                //TODO
                println("Unicode Embedding is currently not implemented for pdf as cover medium!")
            }
            else println("Unicode Embedding only accepts txt, plain text, docx and pdf as cover!")
        }
        else println("Unicode Embedding only accepts txt and plain text as watermark!")
    }

    if (methods.unicodeTag) {
        if (watermark.fileType == FileType.PlainTetxt || watermark.fileType == FileType.Txt) {
            if (cover.coverFileType == FileType.PlainTetxt || cover.coverFileType == FileType.Txt) {
                val result = embedInvisibleTags(cover.coverString, watermark.stringMessage)
                cover.watermarkedCoverString = result
                cover.watermarkedCoverFile = saveStringInTxt(result, "src/jvmMain/output/tagWatermarkedText.txt")
                cover.watermarkedCoverFileType = FileType.Txt
            }
            else if (cover.coverFileType == FileType.Docx) {
                val status = embedInvisibleTagsDocx(cover.coverFile.path, watermark.stringMessage, overwrite = "src/jvmMain/output/tagWatermarkedText.docx")
                if (status == "ok") {
                    cover.watermarkedCoverFile = File("src/jvmMain/output/tagWatermarkedText.docx")
                    cover.watermarkedCoverFileType = FileType.Docx
                }
            }
            else if (cover.coverFileType == FileType.PDF) {
                //TODO
                println("Tag Embedding is currently not implemented for pdf as cover medium!")
            }
            else println("Tag Embedding only accepts txt, plain text, docx and pdf as cover!")
        }
        else println("Tag Embedding only accepts txt and plain text as watermark!")
    }


    if (methods.wordSpecialVar) {
        if (watermark.fileType == FileType.PlainTetxt || watermark.fileType == FileType.Txt) {
            if (watermark.fileType == FileType.Txt){
                watermark.stringMessage = watermark.watermarkFile.readText()

            }
            if (cover.coverFileType == FileType.Docx) {
                val outputPath = embedSpecialVar(cover.coverFile.path, watermark.stringMessage)
                cover.watermarkedCoverFile = File(outputPath)
                cover.watermarkedCoverFileType = FileType.Docx
            }
            else if (cover.coverFileType == FileType.Txt || cover.coverFileType == FileType.PlainTetxt) {
                //TODO: funktioniert nicht wegen txt2doc. Das embedding wird nicht richtig abgespeichert.
                println("Please upload the file as docx!")
                //transform to docx
                val content = cover.coverString

                val coverPath = "src/jvmMain/output/coverFromTxt.docx"
                txt2docx(content, coverPath)
                //embedd
                val outputPath = embedSpecialVar(coverPath, watermark.stringMessage)
                cover.watermarkedCoverFile = File(outputPath)
                cover.watermarkedCoverFileType = FileType.Docx
                File(coverPath).delete() //delete temporary transformed file
            }
        }
        else println("not implemented yet")
    }
    if (methods.lsb) {}
    return cover
}

fun saveStringInTxt(content:String, filePath:String):File{
    val file = File(filePath)
    file.parentFile?.mkdirs()
    file.writeText(content)
    return file
}

/**
 * content will be saved as docx file. One line is up to "\n".
 * Args:
 * @param content (String): String content to be written in docx
 * @param output (String): Path with filename where to save it
 * @return the created WordprocessingMLPackage of th docx file
 */
fun txt2docx(content: String, output: String): WordprocessingMLPackage {
    // Neues Word-Dokument erzeugen
    val wordMLPackage = WordprocessingMLPackage.createPackage()
    val mainDocumentPart: MainDocumentPart = wordMLPackage.mainDocumentPart
    val factory = ObjectFactory()

    // Content in Absätze aufteilen (Zeilenumbrüche berücksichtigen)
    val paragraphs = content.split("\n")

    for (line in paragraphs) {
        val p = factory.createP()
        val r = factory.createR()
        val t = factory.createText()
        t.value = line
        r.content.add(t)
        p.content.add(r)
        mainDocumentPart.content.add(p)
    }

    // Datei speichern
    val file = File(output)
    wordMLPackage.save(file)

    return wordMLPackage
}
fun txt2docx_old(content: String, path: String): WordprocessingMLPackage{
    // TODO: Datei sieht gut aus, aber änderungen im embedding werden nicht übernommen
    // TODO: funktioniert nicht, wenn nur leerzeichen von [encodeUnicode] benutzt werden
    val wordMLPackage = WordprocessingMLPackage.createPackage()
    val factory = Context.getWmlObjectFactory()

    //-----------------------------------------------------

    val appPart = wordMLPackage.docPropsExtendedPart
    if (appPart != null) {
        val appProps = appPart.contents
        if (appProps.application == null || appProps.application.isEmpty()) {
            appProps.application = "Microsoft Office Word"
        }
        if (appProps.appVersion == null || appProps.appVersion.isEmpty()) {
            appProps.appVersion = "16.0000"
        }
        appProps.template="Normal.dotm"
        appProps.company=""
        appProps.pages=ceil(content.split(" ").size/500.0).toInt()
        appProps.words=content.split(" ").size
        appProps.characters=content.replace(" ","").length
        appProps.lines=ceil(content.split(" ").size/20.0).toInt()
        appProps.paragraphs=0 //update while inserting text
        appProps.totalTime=0
        appProps.isScaleCrop=false
        appProps.isLinksUpToDate=false
        appProps.charactersWithSpaces=content.length
        appProps.isSharedDoc=false
        appProps.isHyperlinksChanged=false
        appProps.docSecurity=0
    }

    // Core Properties initialisieren
    var coreProps: CoreProperties = wordMLPackage.docPropsCorePart.jaxbElement

    var descLiteral = SimpleLiteral()
    descLiteral.content.add("")
    var descQName = QName("http://purl.org/dc/elements/1.1/", "description")
    var element = JAXBElement(descQName, SimpleLiteral::class.java, descLiteral)
    coreProps.description = element

    descLiteral = SimpleLiteral()
    descLiteral.content.add("")
    descQName = QName("http://purl.org/dc/elements/1.1/", "title")
    element = JAXBElement(descQName, SimpleLiteral::class.java, descLiteral)
    coreProps.title= element

    descLiteral = SimpleLiteral()
    descLiteral.content.add("")
    coreProps.subject= descLiteral

    descLiteral = SimpleLiteral()
    descLiteral.content.add("Max Mustermann")
    coreProps.creator= descLiteral

    descLiteral = SimpleLiteral()
    descLiteral.content.add(ZonedDateTime.now().format(DateTimeFormatter.ISO_INSTANT))
    coreProps.created= descLiteral

    descLiteral = SimpleLiteral()
    descLiteral.content.add(ZonedDateTime.now().format(DateTimeFormatter.ISO_INSTANT))
    coreProps.modified= descLiteral

    coreProps.lastModifiedBy = "Max Mustermann"
    coreProps.keywords = ""
    coreProps.category = ""
    coreProps.contentStatus = ""
    coreProps.revision = "1"

    //-----------------------------------------------------

    val lines = content.split('\n')
    var paras = 0
    for (line in lines) {
        val p = factory.createP()   // paragraph
        val r = factory.createR()    // run
        val t = factory.createText()     // text
        val rPr = factory.createRPr()   //rPr for embedding
        rPr.noProof = BooleanDefaultTrue()
        val lang = factory.createCTLanguage()
        lang.`val` = "en-US"
        rPr.lang = lang

        r.rPr = rPr
        t.value = line
        t.space = "preserve"
        r.content.add(t)
        p.content.add(r)

        wordMLPackage.mainDocumentPart.addObject(p)
        paras++
    }
    val appProps = appPart.contents
    appProps.paragraphs = paras

    try {
        wordMLPackage.save(File(path))
    }catch (e:Exception){
        println("word file not saved!")
    }
    return wordMLPackage
}

fun main(){

    val coverDocPath = "src/jvmMain/resources/CoverTextFullFormated.docx"
    val coverPDFPath = "src/jvmMain/resources/CoverTextFullFormated.pdf"
    val coverTXTPath = "src/jvmMain/resources/CoverText.txt"
    val coverStringPath = "Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet. Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet.\n" +
            "Hallo, das ist ein Absatz\n" +
            "und das ist ein schift-Absatz\n" +
            "2 Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet. Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet.\n" +
            "3 Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet. Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet.\n" +
            "4 Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet. Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet.\n" +
            "\n"
    val coverRgbPNGPath = ""
    val coverGrayPNGPath = ""
    val coverRgbJPGPath = ""
    val coverGrayJPGPath = ""

    val waterTXTPath = "src/jvmMain/resources/shortWatermark.txt"
    val waterStringPath = "Author Maxi, Date 20.01.2025"
    val waterBinPNGPath = ""

    var cover = Cover(FileType.Docx)
    cover.coverFile = File(coverDocPath)
    var watermark = WatermarkPropertys("")
    watermark.watermarkFile = File(waterTXTPath)
    watermark.fileType = FileType.Txt

    val t = useTRENDString(coverStringPath, "geheim")
    val t1 = useTRENDDocx(
        cover,
        watermark,
        2
    )
    embedInvisibleTagsDocx(coverDocPath, "geheim",overwrite = "src/jvmMain/resources/tagsTest.docx" )

    var a = t.value?.let { useTRENDString(it) }
    a = useTRENDString(coverStringPath)
    var c = Cover(FileType.Docx)
    c.coverFile = File(coverDocPath)
    a = useTRENDDocx(c)
    var (e,f) = useSnow(coverFilePath=coverTXTPath)
    var (g,h) = useSnow(coverFilePath=coverStringPath)
    var b = decodingSnowDocx(coverDocPath)
    var l = 0

    /**
     * data class Methods(
     *     //Text
     *     val unicodeEmbedding: Boolean = false,
     *     val snow: Boolean = false,
     *     val innamark: Boolean = false,
     *     val wordSpecialVar: Boolean = false,
     *     val sideMargin: Boolean = false, //Seitenrand
     *     val pdfKerning: Boolean = false,
     *     //Pics
     *     val lsb: Boolean = false,
     * )
     */

    // Methode: cover + watermark = watermarkedCover
    // special var: docx + txt = docx

    var cw = startWatermarking(cover, watermark, Methods(wordSpecialVar=true))
    var decodedText = decodeSpecialVar(cw.watermarkedCoverFile.path)
    var decodedBit = stringToBit(decodedText)
    var sollText = File(waterTXTPath).readText()
    var sollBit = stringToBit(sollText)
    if (decodedText.equals(File(waterTXTPath).readText())){
        println("Erfolgreich - special var: docx + txt = docx")
    }else{
        println("ist: $decodedText - soll: ${sollText}\n" +
        "soll: ${sollBit}\n"+
        "ist:  ${decodedBit}")
    }
    /**
    // special var: docx + string = docx
    watermark = WatermarkPropertys(waterStringPath)
    watermark.fileType = FileType.PlainTetxt
    cw = startWatermarking(cover, watermark, Methods(wordSpecialVar=true))
    decodedText = decodeSpecialVar(cw.watermarkedCoverFile.path)
    decodedBit = stringToBit(decodedText)
    sollText = File(waterTXTPath).readText()
    sollBit = stringToBit(sollText)
    if (decodedText.equals(File(waterTXTPath).readText())){
        println("Erfolgreich - special var: docx + string = docx")
    }else{
        println("ist: $decodedText - soll: ${sollText}\n" +
                "soll: ${sollBit}\n"+
                "ist:  ${decodedBit}")
    }
    */
    // special var: txt + string = docx
    val conversion = "src/jvmMain/output/manuellConversion.docx"
    val cover2: WordprocessingMLPackage = txt2docx(File(coverTXTPath).readText(), conversion)
    val embedded = embedSpecialVar("src/jvmMain/output/manuellConversion.docx", waterStringPath)
    val decoded = decodeSpecialVar("src/jvmMain/output/manuellConversion.docx")
    println("ist: ${stringToBit(decoded)} - soll: ${stringToBit(waterStringPath)}")

    /**
    // funktioniert nicht
    cover = Cover(FileType.Txt)
    cover.coverFile = File(coverTXTPath)
    watermark = WatermarkPropertys(waterStringPath)
    watermark.fileType = FileType.PlainTetxt
    var cw = startWatermarking(cover, watermark, Methods(wordSpecialVar=true))
    var decodedText = decodeSpecialVar(cw.watermarkedCoverFile.path)
    var decodedBit = stringToBit(decodedText)
    var sollText = File(waterTXTPath).readText()
    var sollBit = stringToBit(sollText)
    if (decodedText.equals(File(waterTXTPath).readText())){
        println("Erfolgreich - special var: txt + string = docx")
    }else{
        println("ist: $decodedText - soll: ${sollText}\n" +
                "soll: ${sollBit}\n"+
                "ist:  ${decodedBit}")
    }
    */

    // snow: txt + txt = txt
    watermark = WatermarkPropertys("")
    watermark.watermarkFile = File(waterTXTPath)
    watermark.fileType = FileType.Txt
    cover = Cover(FileType.Txt)
    cover.coverFile = File(coverTXTPath)
    cw = startWatermarking(cover, watermark, Methods(snow=true))

    if (decodedText.equals(File(waterTXTPath).readText())){
        println("Erfolgreich - special var: docx + string = docx")
    }else{
        println("ist: $decodedText - soll: ${sollText}\n" +
                "soll: ${sollBit}\n"+
                "ist:  ${decodedBit}")
    }

    // Methode: cover + watermark = watermarkedCover
    // trendline: docx + string = docx
    cover = Cover(FileType.Docx)
    cover.coverFile = File(coverDocPath)
    watermark = WatermarkPropertys(waterStringPath)
    watermark.watermarkFile = File(waterTXTPath)
    watermark.fileType = FileType.PlainTetxt
    cw = startWatermarking(cover, watermark, Methods(innamark=true))

    embedInvisibleTags(coverStringPath, waterStringPath)


    println("fertig")
}

fun main_test_Methods_from_paper() {

    val secretMessage = "Author Maxi, Date 20.01.2025"
    //val secretMessage = "abhilpdfwe"

    //val snow = SnowEncode()
    //snow.receive_bit("Mein geheimer Text", "Wasserzeichen123")
    println("hat geklappt")

    val allModi = listOf("test" ,"png2png", "txt2text", "wordUnicode", "wordSpecialVar", "snow", "trend")
    fast()
    val modi = 6
    println("using \"${allModi[modi]}\"")

    when (allModi[modi]) {
        "test" -> {
            //var coverFilePath = "src/jvmMain/resources/CoverTextFullFormated.docx"
            //val outputPath = embedSpecialVar(coverFilePath, secretMessage)

//            val coverFilePath = "src/jvmMain/resources/output.docx"
//            val outputFile = vanishText(coverFilePath, secretMessage, "SingleChar")
//            val decodedMessage = decodeVanishText(outputFile)
//
//            println("originale Message: $secretMessage")
//            println("recovered Message: $decodedMessage")

            //word2pdf("src/jvmMain/resources/CoverTextFullFormated.pdf")


        }
        "png2png" -> {
            //einfache png Bild
            try {
                val coverFilePath = "src/jvmMain/resources/clean.jpg"
                val outputFile = encodeSimpleImage(coverFilePath, secretMessage)
                val recover = decodeSimpleImage(outputFile)
                println("recovert watermark: \n $recover")

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        "txt2text" -> {}
        "wordUnicode" -> { //3
            //val coverFilePath = "src/jvmMain/resources/CoverText.docx"
            val coverFilePath = "src/jvmMain/resources/CoverTextFullFormated.docx"
            val fileName = embedUnicodeInMsWord(coverFilePath, secretMessage) //change unicode of some chars in word document
            val decodedFilePath = decodeUnicodeInMsWord(fileName)
            print("Decoded watermark saved under $decodedFilePath")
        }
        "wordSpecialVar" -> {
            val coverFilePath = "src/jvmMain/resources/CoverTextFullFormated.docx"
            val outputPath = embedSpecialVar(coverFilePath, secretMessage)
            val decodedMessage = decodeSpecialVar(outputPath)

            println("originale Message: $secretMessage")
            println("recovered Message: $decodedMessage")
        }
        // 5
        "snow" ->{
            //TODO: make correct arguments
            val coverFilePath = "src/jvmMain/resources/CoverTextFullFormated.docx"
            val destinationFilePath = "src/jvmMain/resources/CoverTextFullFormated.docx"
            useSnow(coverFilePath = coverFilePath, destinationFilePath = destinationFilePath)
        }
        "trend" -> {
            val secretMessage2 = "Maxi Must"
            val watermarkedText = useTRENDString("Das ist das cover, welches ich aus spaß jetzt erstelle. \n" +
                    "Es beträgt ein paar Zeilen ist aber nicht besonders cool zum lesen! \n" +
                    "Damit ich eine Nachricht einbetten kann benötige ich einige Wörte, die ich gerne" +
                    " jetzt nutze und ganz viel Wörter ohne Sinn schreibe!", secretMessage2)
            if (watermarkedText.isSuccess) {
                val decodedMessage = watermarkedText.value?.let { useTRENDString(it) }
                println("originale Message: $secretMessage2")
                println("recovered Message: $decodedMessage")
            }


        }
    }

    println("fertig")
}

