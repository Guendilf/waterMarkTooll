import java.io.File

class Cover (coverFileTypeInput: FileType?){
    var coverString: String = ""
    var coverFile: File = File("")
    var coverFileType: FileType? = coverFileTypeInput

    var watermarkedCoverString: String = ""
    var watermarkedCoverFile: File = File("")
    var watermarkedCoverFileType: FileType? = null
}