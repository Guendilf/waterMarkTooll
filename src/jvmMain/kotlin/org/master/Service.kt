package org.master

import Cover
import FileType
import WatermarkPropertys
import kotlinx.io.files.FileNotFoundException
import decodingSnowDocx
import org.maschine.csvAutoDecode
import org.maschine.startCSVWatermarking
import org.maschine.startXMLWatermarking
import org.image.startImageWatermarking
import useSnow
import useTRENDDocx
import useTRENDString
import java.io.File

//neu
//@Suppress("ACTUAL_WITHOUT_EXPECT")
//@KVService
//actual class AuswertungsService : IAuswertungsService {
//    override suspend fun auswertung(cover: String, watermark: String): String {
//        println("(jvMain-Service) Auswertung erhalten mit eingabe: $cover")
//        val (watermarked, leftover) = replaceUnicodeChars(cover, stringToBit(watermark))
//        return "Your watermarked Text: $watermarked \n -> \"${bitToString(leftover)}\" was not encoded in the cover medium."
//    }
//}

//@Suppress("ACTUAL_WITHOUT_EXPECT")
//@KVService
//actual class TestFunService : ITestFunService {
//    override suspend fun testFun(input: DataInput, options: Methods): String {
object TestFunService {

    private val covers = mutableListOf<Cover>()
    private val watermarks = mutableListOf<WatermarkPropertys>()
    private val coverNames = mutableListOf<String>()
    private val watermarkNames = mutableListOf<String>()

    fun getAllCovers(): List<Cover> = covers
    fun getAllWatermarks(): List<WatermarkPropertys> = watermarks
    fun getAllCoverNames(): List<String> = coverNames
    fun getAllWatermarkNames(): List<String> = watermarkNames

    fun deleteAllCovers(): Int {
        covers.clear()
        coverNames.clear()
        val folder = File("uploads/Cover")
        val deletedFiles = folder.listFiles()?.onEach { it.delete() }?.size ?: 0
        return deletedFiles
    }

    fun deleteAllWatermarks(): Int {
        watermarks.clear()
        watermarkNames.clear()
        val folder = File("uploads/Watermark")
        val deletedFiles = folder.listFiles()?.onEach { it.delete() }?.size ?: 0
        return deletedFiles
    }

    fun deleteCover(name: String): Boolean {
        val coverFile = File("uploads/Cover/$name")
        if (coverFile.exists()) {
            coverFile.delete()
            covers.removeIf { it.coverFile.name == name }
            coverNames.remove(name)
            return true
        }
        return false
    }

    fun testFun(input: DataInput, options: Methods, preferences: UserPreferences): String {
        // "downloads/CoverTextWatermarked(1).docx"
        var contentLength = 0
        var currentWatermark = WatermarkPropertys("")
        var coverFileList: List<File> = if (input.coverFilePath){
            File("uploads/Cover").listFiles()?.filter{ it.isFile }?: emptyList()
        }else{
            emptyList()
        }


        //make Watermark object
        if (input.watermarkFilePath){
            val watermarkFile: File? = File("uploads/Watermark").listFiles()?.firstOrNull{ it.isFile }
            if (watermarkFile==null || !watermarkFile.exists()){
                throw FileNotFoundException("Watermark file was not uploaded or went missing!")
            }

            val fileType = watermarkFile.name.substringAfterLast(".")
            when (fileType){
                "txt" ->{ currentWatermark = WatermarkPropertys(
                    watermarkFile.readText(),
                    stringToBit(watermarkFile.readText()))
                    currentWatermark.fileType=FileType.Txt
                    currentWatermark.watermarkFile = watermarkFile
                }
                "png" ->{ currentWatermark = WatermarkPropertys("")
                    currentWatermark.fileType=FileType.Png
                    currentWatermark.watermarkFile = watermarkFile
                }
                "jpg" ->{ currentWatermark = WatermarkPropertys("")
                    currentWatermark.fileType=FileType.Jpg
                    currentWatermark.watermarkFile = watermarkFile
                }
                else -> { println("ERROR. Only txt, png and jpg are allowed for watermarks and not $fileType")
                    throw IllegalArgumentException("Only txt, png and jpg are allowed for watermarks and not $fileType")
                }

            }
        }else if (input.watermark != null){
            currentWatermark = WatermarkPropertys(input.watermark,
                stringToBit(input.watermark))
            currentWatermark.fileType=FileType.PlainTetxt
        }else{
            println("ERROR. No watermark found")
            throw IllegalArgumentException("No watermark found")
        }

        //call embedding for cover(s)
        var cover:Cover
        if (input.coverFilePath) {
            val firstFile = coverFileList.firstOrNull()
            val coverFileType = identifyFiletype(firstFile!!.name)
            cover = Cover(coverFileType)
            cover.coverFile = firstFile
            if (coverFileType==FileType.Txt) cover.coverString = firstFile.readText()
            else if (coverFileType==FileType.Docx) cover.coverString = extractTextFromDocx(firstFile.path)
            cover = startWatermarking(cover, currentWatermark, options)

        }else{
            cover = Cover(FileType.PlainTetxt)
            cover.coverString = input.cover!!
            cover = startWatermarking(cover, currentWatermark, options)
        }
        //save cover under downloads
        println(cover.watermarkedCoverFile)
        println(cover.watermarkedCoverFileType)
        println(cover.watermarkedCoverString)
        try{
            File("downloads", cover.watermarkedCoverFile.name).delete()
        }catch (e: Exception){}
        val uploadPath = File("downloads", cover.watermarkedCoverFile.name)
        try{
            // moved = cover.watermarkedCoverFile.renameTo(uploadPath) //TODO: check for status in
            val moved = File(cover.watermarkedCoverFile.path).let { sourceFile ->
                sourceFile.copyTo(uploadPath)
                //sourceFile.delete()
            }
            println(moved)
        }catch (e:FileNotFoundException){
            println("could not move File in backend!\n${e.toString()}")
        }
        println("Backend gibt zurück ${uploadPath.path}")
        return uploadPath.path
    }

    /**
     * post /imgFun
     */
    fun encodeImg(input: DataInput, options: MethodsImg, preferences: UserPreferences): String{
        // "downloads/CoverTextWatermarked(1).docx"
        var contentLength = 0
        var currentWatermark = WatermarkPropertys("")
        var coverFileList: List<File> = if (input.coverFilePath){
            File("uploads/Cover").listFiles()?.filter{ it.isFile }?: emptyList()
        }else{
            emptyList()
        }

        //make Watermark object
        if (input.watermarkFilePath){
            val watermarkFile: File? = File("uploads/Watermark").listFiles()?.firstOrNull{ it.isFile }
            if (watermarkFile==null || !watermarkFile.exists()){
                throw FileNotFoundException("Watermark file was not uploaded or went missing!")
            }

            val fileType = watermarkFile.name.substringAfterLast(".")
            when (fileType){
                "txt" ->{ currentWatermark = WatermarkPropertys(
                    watermarkFile.readText(),
                    stringToBit(watermarkFile.readText()))
                    currentWatermark.fileType=FileType.Txt
                    currentWatermark.watermarkFile = watermarkFile
                }
                "png" ->{ currentWatermark = WatermarkPropertys("")
                    currentWatermark.fileType=FileType.Png
                    currentWatermark.watermarkFile = watermarkFile
                }
                else -> { println("ERROR. Only PNG and TXT are allowed for watermarks and not $fileType")
                    throw IllegalArgumentException("Only PNG and TXT are allowed for watermarks and not $fileType")
                }

            }
        }else{
            println("ERROR. No watermark found")
            throw IllegalArgumentException("No watermark found")
        }

        //call embedding for cover(s)
        var cover:Cover
        if (input.coverFilePath) {
            val firstFile = coverFileList.firstOrNull()
            val coverFileType = identifyFiletype(firstFile!!.name)
            cover = Cover(coverFileType)
            cover.coverFile = firstFile
            if (coverFileType==FileType.Png || coverFileType==FileType.Jpg){
                cover = startImageWatermarking(cover, currentWatermark, options, preferences)
            }


        }else {
            println("ERROR. No File uploaded for cover (PNG/JPG)!")
            throw IllegalArgumentException("No File uploaded for cover (PNG/JPG)!")
        }
        //save cover under downloads
        println(cover.watermarkedCoverFile)
        println(cover.watermarkedCoverFileType)
        try{
            File("downloads", cover.watermarkedCoverFile.name).delete()
        }catch (e: Exception){}
        val uploadPath = File("downloads", cover.watermarkedCoverFile.name)
        try{
            // moved = cover.watermarkedCoverFile.renameTo(uploadPath) //TODO: check for status in
            val moved = File(cover.watermarkedCoverFile.path).let { sourceFile ->
                sourceFile.copyTo(uploadPath)
                //sourceFile.delete()
            }
            println(moved)
        }catch (e:FileNotFoundException){
            println("could not move File in backend!\n${e.toString()}")
        }
        println("Backend gibt zurück ${uploadPath.path}")
        return uploadPath.path
    }



    /**
     * post /maschFun
     */
    fun encodeMasch(input: DataInput, options: MethodsMasch, preferences: UserPreferences): String{
        // "downloads/CoverTextWatermarked(1).docx"
        var contentLength = 0
        var currentWatermark = WatermarkPropertys("")
        var coverFileList: List<File> = if (input.coverFilePath){
            File("uploads/Cover").listFiles()?.filter{ it.isFile }?: emptyList()
        }else{
            emptyList()
        }

        //make Watermark object
        if (input.watermarkFilePath){
            val watermarkFile: File? = File("uploads/Watermark").listFiles()?.firstOrNull{ it.isFile }
            if (watermarkFile==null || !watermarkFile.exists()){
                throw FileNotFoundException("Watermark file was not uploaded or went missing!")
            }

            val fileType = watermarkFile.name.substringAfterLast(".")
            when (fileType){
//                "csv" ->{ currentWatermark = WatermarkPropertys(
//                    watermarkFile.readText(),
//                    stringToBit(watermarkFile.readText()))
//                    currentWatermark.fileType=FileType.Csv
//                    currentWatermark.watermarkFile = watermarkFile
//                }
//                "xml" ->{ currentWatermark = WatermarkPropertys("")
//                    currentWatermark.fileType=FileType.XML
//                    currentWatermark.watermarkFile = watermarkFile
//                }
                "txt" ->{ currentWatermark = WatermarkPropertys(
                    watermarkFile.readText(),
                    stringToBit(watermarkFile.readText()))
                    currentWatermark.fileType=FileType.Txt
                    currentWatermark.watermarkFile = watermarkFile
                }
                else -> { println("ERROR. Only CSV and XML are allowed for watermarks and not $fileType")
                    throw IllegalArgumentException("Only CSV and XML are allowed for watermarks and not $fileType")
                }

            }
        }else{
            println("ERROR. No watermark found")
            throw IllegalArgumentException("No watermark found")
        }

        //call embedding for cover(s)
        var cover:Cover
        if (input.coverFilePath) {
            val firstFile = coverFileList.firstOrNull()
            val coverFileType = identifyFiletype(firstFile!!.name)
            cover = Cover(coverFileType)
            cover.coverFile = firstFile
            if (coverFileType==FileType.Csv){
                cover.coverString = firstFile.readText()
                cover = startCSVWatermarking(cover, currentWatermark, options, preferences)
            }else if(coverFileType==FileType.XML){
                cover = startXMLWatermarking(cover, currentWatermark, options, preferences)
            }


        }else {
            println("ERROR. No File uploaded for cover (CSV/XML)!")
            throw IllegalArgumentException("No File uploaded for cover (CSV/XML)!")
        }
        //save cover under downloads
        println(cover.watermarkedCoverFile)
        println(cover.watermarkedCoverFileType)
        try{
            File("downloads", cover.watermarkedCoverFile.name).delete()
        }catch (e: Exception){}
        val uploadPath = File("downloads", cover.watermarkedCoverFile.name)
        try{
            // moved = cover.watermarkedCoverFile.renameTo(uploadPath) //TODO: check for status in
            val moved = File(cover.watermarkedCoverFile.path).let { sourceFile ->
                sourceFile.copyTo(uploadPath)
                //sourceFile.delete()
            }
            println(moved)
        }catch (e:FileNotFoundException){
            println("could not move File in backend!\n${e.toString()}")
        }
        println("Backend gibt zurück ${uploadPath.path}")
        return uploadPath.path
    }

    fun autoDecode(tmpFile:File?=null): MutableList<Pair<String, String>> {
        var result = mutableListOf<Pair<String, String>>()
        // check if file is uploaded

        var file: File?
        if (tmpFile!=null){ //check if a file is given (probably from csv watermarking)
            file = tmpFile
        } else{
            file = File("uploads/Watermarked").listFiles()?.firstOrNull{ it.isFile }
        }
        if (file==null || !file.exists()){
            throw FileNotFoundException("Watermarked file was not uploaded or went missing!")
        }
        val fileType = identifyFiletype(file.path)
        val watermarkOutputPathTxt = "downloads/extracted/extractedWatermark.txt"

        //text based
        if (fileType == FileType.PlainTetxt){
            //TODO: String muss vorher in datei geschrieben werden, weil vorher nach Datei in uploads gesucht wird
        }

        if (fileType == FileType.Txt) {
            val content = file.readText()
            val (status, innermark) = useTRENDString(content)
            val (snow, snowError) = useSnow(coverFilePath=file.path)
            val unicode = decodeUnicodeChars(content)
            val invisibleTags = decodeInvisibleTags(content)

//            println("trendline: $status - $innermark")
//            println("snow: $snow - $snowError")
//            println("unicode: $unicode")
//            println("invisibleTags: $invisibleTags")

            if (status.isSuccess && !innermark.contains("No detection")){
                result.add(Pair("Innamark", innermark))
            }
            if (snowError.isEmpty() && snow.isNotEmpty()){
                result.add(Pair("Snow", snow))
            }
            if (unicode.isNotEmpty() && unicode != ""){
                result.add(Pair("Unicode", unicode))
            }
            if (invisibleTags!=null && invisibleTags.isNotEmpty()){
                result.add(Pair("Invisible", invisibleTags))
            }
        }

        else if (fileType == FileType.Docx){
            val cover = Cover(FileType.Docx)
            cover.watermarkedCoverFile = file
            val (status, innermark) = useTRENDDocx(cover)
            val snow = decodingSnowDocx(file.path, watermarkOutputPathTxt)
            val unicodeFilePath = decodeUnicodeInMsWord(file.path)
            val invisibleTags = decodeInvisibleTagsDocs(file.path)
            val special = decodeSpecialVar(file.path)
            val vanish = decodeVanishText(file.path)

            if (status.isSuccess && !innermark.contains("No detection")){
                result.add(Pair("Innermark", innermark))
            }
            if (snow.isNotEmpty() && snow!=""){
                result.add(Pair("Snow", snow))
            }
            val unicode = File(unicodeFilePath).readText()
            if (unicode.isNotEmpty() && unicode!=""){
                result.add(Pair("Unicode", unicode))
            }
            if (invisibleTags!=null && invisibleTags.isNotEmpty()){
                result.add(Pair("Invisible", invisibleTags))
            }
            if (special!=null && special.isNotEmpty()){
                result.add(Pair("Special", special))
            }
            if (vanish!=null && vanish.isNotEmpty()){
                result.add(Pair("Vanish", vanish))
            }

        }

        else if (fileType == FileType.PDF){
            decodeKerningPdf(file.path)
        }

        else if (fileType == FileType.Png || fileType == FileType.Jpg){

        }

        else if (fileType == FileType.Csv){ //csv
            result = csvAutoDecode(file.path)
        }
        else{ //xml

        }

        if (result.isEmpty()){
            result.add(Pair("error", "Nothing detected!"))
        }

        print("\nBackend hat ergebnis für Text: \n $result\n")
        return result
    }
}

fun identifyFiletype(name:String): FileType {
    val ending = name.substringAfterLast(".")
    when (ending) {
        "txt" -> return FileType.Txt
        "docx" -> return FileType.Docx
        "pdf" -> return FileType.PDF
        "png" ->return FileType.Png
        "jpg" ->return FileType.Jpg
        "xml" ->return FileType.XML
        "csv" ->return FileType.Csv
        else -> return FileType.PlainTetxt
    }
}