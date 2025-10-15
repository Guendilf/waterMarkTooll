import com.openstego.desktop.OpenStego
import com.openstego.desktop.OpenStegoPlugin
import com.openstego.desktop.util.PluginManager
import de.fraunhofer.isst.trend.watermarker.SupportedFileType.Text.watermarker
import de.fraunhofer.isst.trend.watermarker.Watermarker
import de.fraunhofer.isst.trend.watermarker.files.TextFile
import de.fraunhofer.isst.trend.watermarker.returnTypes.Result
import de.fraunhofer.isst.trend.watermarker.watermarks.Watermark
import org.docx4j.XmlUtils
import org.docx4j.jaxb.Context
import org.docx4j.wml.P
import org.docx4j.wml.R
import org.docx4j.wml.Text
import org.master.extractTextFromDocx
import org.master.openDocx
import org.master.saveDoc
import java.io.File

/**
 * Watermark should be dividable with 3 in its bitformat
 */
fun useSnow(watermarkFilePath:String?=null, password:String?=null, message:String?=null, compression:Boolean=false,
            extraInfo:Boolean=false, tellEmbeddingSpace:Boolean=false, lineLength:Int=80,
            coverFilePath:String, destinationFilePath:String?=null,): Pair<String, String> {
    //embed
    //-C  -m  "I am lying" -p "hello world" "src/cover.txt" "src/output.txt"
    //extract
    //-C -p "hello world" "src/output.txt"
    val args = mutableListOf<String>()
    if (compression) args.add("-C")
    if (extraInfo) args.add("-Q") //Quiet mode in doku
    if (tellEmbeddingSpace) args.add("-S")
    if (message != null){
        args.add("-m")
        args.add(message)
    }
    if (password != null){
        args.add("-p")
        args.add(password)
    }
    if (lineLength != 80){
        args.add("-l")
        args.add(lineLength.toString())
    }
    if (watermarkFilePath!= null){
        args.add("-f")
        args.add(watermarkFilePath)
    }
    args.add(coverFilePath)
    if (destinationFilePath != null) args.add(destinationFilePath)


    val process = ProcessBuilder(
        "java", "-cp", "libs/jsnow.jar", "Snow", *args.toTypedArray(),
    ).start()
    process.waitFor()
    //Snow.main(args.toTypedArray())
    val output = process.inputStream.bufferedReader().readText()
    val errors = process.errorStream.bufferedReader().readText()
    println(output)
    println()
    if (errors.isNotEmpty()) {
        System.err.println("\u001B[31m$errors\u001B[0m")
    }
    return Pair(output, errors)
}

//encoding docx in snow
/**
 * Takes the correct snow embedding shema, which is saved in an empty .txt file, and adds it at the end of the cover
 * .docx file. The linecount is estimated and therefore it can look bad. The watermark will be added to normal
 * paragraphs (excluding tables, images, titles)
 * @param tokenFilePath (String): Filepath with the embedding tokens + pathname for docx file
 * @param cover (Cover): Cover-object to add the finished watermarked cover file
 * @param  wordsPerLine (Int): an estimate on how many word fit in one rendered line in a Word document. (default = 10)
 * @param output (String?): desired filepath+name to write output to (default: [tokenFilePath]WatermarkedSnow.docx)
 * @return the cover object filled with the watermarked file.
 */
fun snowEmbeddingDocx(tokenFilePath: String, cover:Cover, wordsPerLine:Int = 10, output:String?=null): Cover{
    val watermarkSequenz = File(tokenFilePath).readText().split("\n")
    val tokens = mutableListOf<String>()

    //extract embedding chars (between two tabs) from snow into a list
    //TODO: extract as own methode to share with trendline?
    for (line in watermarkSequenz) {
        var i = 0
        val len = line.length
        var sb = StringBuilder()
        while (i < len) {
            sb.append(line[i])
            if (line[i] == '\t' || i == len - 1) {
                if (sb.toString() != "\t" && sb.contains("\t")){
                    sb.deleteAt(sb.lastIndex)
                }
                tokens.add(sb.toString().replace("\r", ""))
                if (tokens.last()=="") tokens.removeAt(tokens.size - 1)//if token consists of "\r" -> "" then delete hole token
                sb = StringBuilder()
            }
            i++
        }
    }

    val wordml = openDocx(cover.coverFile.path)
    if (wordml == null){
        println("Can't open docx file!")
        return cover
    }
    val doc = wordml.mainDocumentPart
    val paragraphs = doc.content
    val factory = Context.getWmlObjectFactory()

    //transfer the embedding from snow to the Word document, at the end of every paragraph
    var embeddingIndex = 0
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
                            var oldText = runContent.value
                            oldText = oldText.trimEnd { it == ' ' } //deletes whitespaces at the end -> conflicting with embedding
                            newText.value = oldText

                            var estimatedSpace = wordsPerLine - (oldText.length % wordsPerLine) //chars left in line
                            var firstBlockEmbeded = false //is already one block embedded in this line?
                            while (estimatedSpace - tokens[embeddingIndex % tokens.size].length >= 0) {
                                if (firstBlockEmbeded && embeddingIndex != 1) { //first tab is for signaling -> second embedding block is first data
                                    if (tokens[(embeddingIndex-1) % tokens.size] != "\t") {//previous should not only be \t
                                        newText.value += "\t"
                                    }
                                }
                                newText.value += tokens[embeddingIndex % tokens.size]

                                firstBlockEmbeded = true
                                estimatedSpace--
                                embeddingIndex++
                            }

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
    //add leftover tokens at the end of the file
    if (embeddingIndex <= tokens.size - 1) {
        println("Not enough space for embedding at the end of a paragraph. Added a new one at the end!")
        val newParagraph = factory.createP()
        val newRun = factory.createR()
        val newText = factory.createText()
        newText.space = "preserve"

        var sb = ""
        if (embeddingIndex == 0){
            sb = tokens[0] + tokens[1] + "\t"
            embeddingIndex = 2
        }else{
            sb += tokens[embeddingIndex]
            embeddingIndex++
        }
        //whitespace followed by \t but \t (representing 000) is not followed with additional \t
        while(embeddingIndex < tokens.size) {
            if (tokens[embeddingIndex-1] != "\t") {
                sb += "\t"
            }
            sb += tokens[embeddingIndex]
            embeddingIndex++
        }
        newText.value = sb
        newRun.content.add(newText)
        newParagraph.content.add(newRun)
        doc.content.add(newParagraph)
    }

    //save doc and put it into cover
    var outputPath = tokenFilePath.substringBeforeLast('.') + "WatermarkedSnow.docx"
    if (output != null) outputPath = output
    saveDoc(wordml, outputPath)
    cover.watermarkedCoverFile = File(outputPath)
    cover.watermarkedCoverFileType = FileType.Docx
    return cover
}

//decoding snow in docx
/**
 * Decodes Snow embedding from a docx file by extracting the text into .txt and then fall back to default
 * Snow implementation.
 * @param path (String): absolute file path to the docx file
 * @param output (String): desired filepath+name to write output to (default: snowRecovered.txt)
 * @return the files content created by snow
 */
fun decodingSnowDocx (path: String, output: String=""): String{
    val completeText = extractTextFromDocx(path)

    var txtPath = ""
    if (path.contains("/")) txtPath = path.substringBeforeLast('/') + "/snowExtractingDocx.txt"
    else txtPath = path.substringBeforeLast('\\') + "\\snowExtractingDocx.txt"
    val file = File(txtPath)
    file.writeText(completeText)
    var outputPath = ""
    if (path.contains("/")) outputPath = path.substringBeforeLast('/') + "/snowRecovered.txt"
    else outputPath = path.substringBeforeLast('\\') + "\\snowRecovered.txt"
    if(output.isNotEmpty()){
        outputPath = output
    }
    useSnow(
        //watermarkFilePath = ,
        //password = ,
        //message = ,
        //compression = ,
        //lineLength = 80,
        coverFilePath = txtPath,
        destinationFilePath = outputPath
    )
    //println(File(outputPath).readText())
    return File(outputPath).readText()
}

// splits the strings into words and compars if they are the same. Splits by unicods used by Innamark
fun checkWords(old:String, new:String):Boolean{
    val t1 = old.trim().split("\\s+".toRegex())
    val weirdSpaceRegex = Regex("[\\s\u0020\u00A0\u1680\u2000\u2001\u2002\u2003\u2004\u2005\u2006\u2007\u2008\u2009\u200A\u202F\u205F\u3000]+")
    val t2 = new.trim().split(weirdSpaceRegex)
    return t1 == t2
}

fun useTRENDFile(fielPath:String, secMess: String, skip:Int = 0){
    val watermark = Watermark.fromString(secMess)
    watermarker.addWatermark(TextFile.fromString(fielPath), watermark, skip)
}


fun useTRENDString(cover: String, secMess: String, skip:Int = 0): Result<String> {
    //val text = File("src/res/test.txt").readText()
    //val secretMessage = "hallo das ist meine geheime Nachricht"

    val watermark = Watermark.fromString(secMess)
    return Watermarker().textAddWatermark(cover, watermark.watermarkContent, skip)
}

/**
 * Decoding. Accepts only strings not paths
 * @cover (String): Watermarked string not path
 */
fun useTRENDString(cover: String): Pair<Result<List<Watermark>>, String> {
    var trendResult = Watermarker().textGetWatermarks(cover)
    var decodedStringMessage = ""
    try {
        decodedStringMessage =
            trendResult.value?.first()?.watermarkContent?.let {
                bitToString(it.joinToString("") {
                    it.toUByte().toString(2).padStart(8, '0')
                })
            }.toString()
        if (decodedStringMessage == null) {
            decodedStringMessage = ""
        }
    }catch (e:Exception){
        decodedStringMessage = "No detection"
    }
    return Pair(Watermarker().textGetWatermarks(cover), decodedStringMessage)
}

/**
 * Adds the watermark into the cover file as docx
 */
fun useTRENDDocx(cover: Cover, watermark: WatermarkPropertys, skip:Int = 2, output:String?=null): Cover{
    val wordml = openDocx(cover.coverFile.path)
    if (wordml == null){
        println("Can't open docx file!")
        return cover
    }
    val doc = wordml.mainDocumentPart
    val paragraphs = doc.content
    val factory = Context.getWmlObjectFactory()

    //extract text from docx as String -> use Trendline for Strings to embedd
    val extractedText = extractTextFromDocx(cover.coverFile.path)
    var trendCoded = useTRENDString(extractedText, watermark.stringMessage, skip)

    val test =false //TODO entfernen
    if (test){
        val text = trendCoded.value.toString()
        val (trendResult, decod) = useTRENDString(text)
        val decodedStringMessage = decod //trendResult.value?.first()?.watermarkContent?.let { bitToString(it.joinToString(""){ it.toUByte().toString(2).padStart(8, '0')  }) }
        if (decodedStringMessage.equals("Author Maxi, Date 20.01.2025")) {
            println("Correct decoded")
        }else println("ERROR!")
    }

    //check if success in Trendline and not empty
    if (trendCoded.isError || !trendCoded.isSuccess || trendCoded.value==null) {
        println("Something went wrong in TREND!")
        //return cover
    }
    if (trendCoded.status.isWarning){
        System.err.println("\u001B[31mInnermark Warning: ${trendCoded.getMessage()}\u001B[0m")
    }
    val trendCodedList = trendCoded.value!!.split("\n")
    var embeddingIndex = 0

    //replace old text with new text with embedded watermark TODO: kann man das nicht sharen mit SNOW?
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
                            if(!checkWords(oldText, trendCodedList.get(embeddingIndex))){
                                println("Something went wrong in traversing the docx file. Current Text does not match expected Text!")
                                return cover
                            }
                            newText.value = trendCodedList.get(embeddingIndex)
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
    //save doc and put it into cover
    var outputPath = ""
    if (cover.coverFile.path.contains("/")) outputPath = cover.coverFile.path.substringBeforeLast('/') + "/watermarkedInnermark.docx"
    else outputPath = cover.coverFile.path.substringBeforeLast('\\') + "\\watermarkedInnermark.docx"
    if (output != null) outputPath = output
    saveDoc(wordml, outputPath)
    cover.watermarkedCoverFile = File(outputPath)
    cover.watermarkedCoverFileType = FileType.Docx

    if (test){
        val text2 = extractTextFromDocx(cover.watermarkedCoverFile.path)
        val (trendResult2, decod2) = useTRENDString(text2)
        val decodedStringMessage2 = decod2 //trendResult2.value?.first()?.watermarkContent?.let { bitToString(it.joinToString(""){ it.toUByte().toString(2).padStart(8, '0')  }) }
        if (decodedStringMessage2.equals("Author Maxi, Date 20.01.2025")) {
            println("Correct decoded")
        }else println("ERROR!")
    }

    return cover
}

//TODO: rückgabe typ ist identisch zu useTRENDString
fun useTRENDDocx(cover: Cover): Pair<Result<List<Watermark>>, String> {
    val extractedText = extractTextFromDocx(cover.watermarkedCoverFile.path)
    return useTRENDString(extractedText)
}


/**
 * @param coverPath (String): Path to cover file (png or jpg)
 * @param watermarkPath (String): Path to watermarkFile (txt)
 * @param output (String): Where to save watermarked file. deafault=[coverPath]_OpenStegoWatermarked
 * @param password (String): optional password for watermark encryption
 * @return (String) Path to watermarked file
 */
fun useOpenstego(coverPath:String, watermarkPath:String, output:String?=null, password: String?=null): String {
    val cover = File(coverPath)
    val watermark = File(watermarkPath)

    var outputPath = ""
    val fileEnding = coverPath.substringAfterLast('.')
    outputPath = coverPath.substringBeforeLast('.') + "_OpenStegoWatermarked." + fileEnding
    if (output != null) {
        outputPath = output
    }


    // Plugin-Initialisierung
    PluginManager.loadPlugins()

    val plugin: OpenStegoPlugin<*> = PluginManager.getPluginByName("RandomLSB")
        ?: throw Exception("Plugin 'RandomLSB' could not be loaded!")

    //var config = OpenStegoConfig()
    plugin.resetConfig()
    var config = plugin.config
    config.isUseCompression = true
    config.isUseEncryption = false
    config.encryptionAlgorithm = "AES128"
    config.password = password

    val stego = OpenStego(plugin, config)

    val result = stego.embedData(watermark, cover, outputPath)

    File(outputPath).writeBytes(result)

    return outputPath
}


/**
 * decodes watermark in Picture with openStego and returns the extracted text in a txt file
 */
fun decodeOpenStego(watermarkedPath: String, output: String?=null, password:String?=null):String{
    var outputPath = ""
    val fileEnding = watermarkedPath.substringAfterLast('.')
    outputPath = watermarkedPath.substringBeforeLast('.') + "_OpenStegoExtracted.txt"
    if (output != null) {
        outputPath = output
    }

    PluginManager.loadPlugins()

    val plugin: OpenStegoPlugin<*> = PluginManager.getPluginByName("RandomLSB")
        ?: throw Exception("Plugin 'RandomLSB' konnte nicht geladen werden")

    //var config = OpenStegoConfig()
    plugin.resetConfig()
    var config = plugin.config
    config.isUseCompression = true
    config.isUseEncryption = false
    config.encryptionAlgorithm = "AES128"
    config.password = password

    val stego = OpenStego(plugin, config)
    try {
        val decoded = stego.extractData(File(watermarkedPath))

        val messageString = decoded[1]?.toString()
        val message = decoded[1] as ByteArray
        File(outputPath).writeBytes(message)
    }
    catch (e:Exception){
        return "ERROR: could not decode watermark! - ${e.message}"
    }


//    println(decoded[0])
//    println((decoded[1] as ByteArray).toString(Charsets.UTF_8))


    return outputPath
}