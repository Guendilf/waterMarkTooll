package org.master

import io.ktor.http.*
import io.ktor.http.content.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.plugins.compression.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.util.cio.*
import io.ktor.utils.io.*
import java.io.File
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json


fun Application.main() {
    install(CORS) {
        allowHost("localhost:3000")  // only allow this requests
        allowMethod(HttpMethod.Post)
        allowHeader(HttpHeaders.ContentType)
    }

    install(ContentNegotiation) {
        json(
            Json {
                prettyPrint = true
                isLenient = true
                ignoreUnknownKeys = true
            }
        )
    }

    install(Compression)
    routing {
        //getAllServiceManagers().forEach { applyRoutes(it) }

        get("/"){
            call.respondText("Server is running")
        }

        post("/upload") {
            val multipart = call.receiveMultipart()
            var uploadedFileName: String? = null
            var folder = "Default"

            multipart.forEachPart { part ->
                if (part is PartData.FileItem) {
                    var fileName = part.originalFileName as String
                    val file = File("uploads/$folder/$fileName")
                    file.parentFile.mkdirs() //check if folder exists

                    // delete an already uploaded watermark file
                    if (folder == "Watermark"){
                        File("uploads/Watermark").listFiles()?.forEach { it.delete()}
                    }

                    part.provider().copyAndClose(file.writeChannel())
                    uploadedFileName = fileName
                }
                else if (part is PartData.FormItem) {
                    if (part.name == "folder") {
                        folder = part.value
                    }
                }
                part.dispose()
            }

            if (uploadedFileName != null) {
                call.respondText(uploadedFileName!!) // String mit Dateinamen
            } else {
                call.respond(HttpStatusCode.BadRequest, "Keine Datei empfangen")
            }
        }
        //encode
        post("/testfun"){
            val request = call.receive<TestFunRequest>()
            val result = TestFunService.testFun(request.input, request.options, request.pref)
            call.respondText(result)
        }
        post("/imgFun"){
            val request = call.receive<ImgFunRequest>()
            val result = TestFunService.encodeImg(request.input, request.options, request.pref)
            call.respondText(result)
        }
        post("/maschFun"){
            val request = call.receive<MachFunRequest>()
            val result = TestFunService.encodeMasch(request.input, request.options, request.pref)
            call.respondText(result)
        }

        get("/downloads/{filename}") {
            val filename = call.parameters["filename"]
            if (filename == null) {
                call.respond(HttpStatusCode.BadRequest, "Kein Dateiname angegeben")
                return@get
            }

            val file = File("downloads/$filename")
            if (!file.exists()) {
                call.respond(HttpStatusCode.NotFound, "Datei nicht gefunden")
                return@get
            }

            call.response.header(
                HttpHeaders.ContentDisposition,
                ContentDisposition.Attachment
                    .withParameter(ContentDisposition.Parameters.FileName, file.name)
                    .toString()
            )
            call.respondFile(file)
        }

//        get("/decode"){
//            val allResults = TestFunService.autoDecode()
//            val (methode, result) = allResults[0]
//            call.respondText(result)
//        }
        get("/decodeText") {
            val allResults = TestFunService.autoDecode()
                .map { (methode, result) -> DecodeResult(methode, result) }
            call.respond(allResults)
        }

        get("/decodeImage") {
            val allResults = TestFunService.autoDecode()
                .map { (methode, result) -> DecodeResult(methode, result) }
            call.respond(allResults)
        }

        get("/decodeMachine") {
            val allResults = TestFunService.autoDecode()
                .map { (methode, result) -> DecodeResult(methode, result) }
            call.respond(allResults)
        }

        get("/allCoverNames") {
            val coverNames = TestFunService.getAllCoverNames()
            val fileItems = coverNames.map { FileItem(it) }
            call.respond(fileItems)
        }

        get("/allWatermarkNames") {
            val watermarkNames = TestFunService.getAllWatermarkNames()
            val fileItems = watermarkNames.map { FileItem(it) }
            call.respond(fileItems)
        }

        delete("/allCovers") {
            val deletedFiles = TestFunService.deleteAllCovers()
            call.respond(HttpStatusCode.OK, "$deletedFiles Files deleted")
        }

        delete("/allWatermarks"){
            val deletedFiles = TestFunService.deleteAllWatermarks()
            call.respond(HttpStatusCode.OK, "$deletedFiles Files deleted")
        }

        delete("/cover/{coverFileName}") {
            val coverName = call.parameters["coverFileName"]
            if (coverName == null) {
                call.respond(HttpStatusCode.BadRequest, "No filename provided")
                return@delete
            }
            val status = TestFunService.deleteCover(coverName)
            if (status) {
                call.respond(HttpStatusCode.OK, "File $coverName deleted")
            } else {
                call.respond(HttpStatusCode.NotFound, "File $coverName not found")
            }
        }

        //TODO:

        get("/allCovers") {
            val covers = TestFunService.getAllCovers()
            call.respond(covers)
        }

        get("/allWatermarks") {
            val watermarks = TestFunService.getAllWatermarks()
            call.respondText(watermarks.joinToString("\n"))
        }

        //brauche ich das? ich habe doch eh nur ein wasserzeichen
        delete("/watermark/{watermarkFileName}") {
            val watermarkName = call.parameters["watermarkFileName"]
            if (watermarkName == null) {
                call.respond(HttpStatusCode.BadRequest, "Kein Watermarkname angegeben")
                return@delete
            }
            val file = File("uploads/Watermark/$watermarkName")
            if (!file.exists()) {
                call.respond(HttpStatusCode.NotFound, "Watermark nicht gefunden")
                return@delete
            }
            file.delete()
            call.respondText("Watermark $watermarkName gelöscht")
        }



        staticFiles("/downloads", File("downloads"))
    }
//    val module = module {
//        factoryOf(::AuswertungsService) //neu
//        factoryOf(::TestFunService) //neu
//    }
//    kvisionInit(module)
}
