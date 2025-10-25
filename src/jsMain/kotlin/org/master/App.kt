package org.master

import io.kvision.Application
import io.kvision.CoreModule
import io.kvision.BootstrapModule
import io.kvision.BootstrapCssModule
import io.kvision.core.*
import io.kvision.form.Form
import io.kvision.form.FormPanel
import io.kvision.form.check.CheckBox
import io.kvision.form.number.Range
import io.kvision.form.text.Text
import io.kvision.form.text.TextArea
import io.kvision.form.text.textArea
import io.kvision.module
import io.kvision.startApplication
import io.kvision.html.*
import io.kvision.panel.*
import io.kvision.utils.auto
import io.kvision.utils.perc
import io.kvision.utils.px
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.w3c.dom.HTMLAnchorElement
import org.w3c.fetch.Headers
import org.w3c.fetch.RequestCredentials
import org.w3c.fetch.RequestInit
import org.w3c.fetch.SAME_ORIGIN
import org.w3c.files.File
import org.w3c.files.get
import org.w3c.xhr.FormData

//to start -> gradle -> kotlin browser - jsBrowserDevelopmentRun

val AppScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

//auskomentiert weil in commonMain/Service implementiert
//@Serializable
//data class DataInput(
//    val cover :String? = null,
//    val watermark:String? = null,
//    val coverFile: List<KFile>? = null,
//    val watermarkFile: List<KFile>? = null
//)
//@Serializable
//data class Methods(
//    //Text
//    val unicodeEmbedding: Boolean = false,
//    val snow: Boolean = false,
//    val innamark: Boolean = false,
//    val wordSpecialVar: Boolean = false,
//    val sideMargin: Boolean = false, //Seitenrand
//    val pdfKerning: Boolean = false,
//    //Pics
//    val lsb: Boolean = false,
//)
@Serializable
data class InputFormData(
    var cover: String? = null,
    var water: String? = null,
    var watermarked: String? = null,
    var imgWidth: String? = null,
    var imgHeight: String? = null
)


class App : Application() {

    override fun start(state: Map<String, Any>) {
        val root = root("kvapp") { //div id

        }

        val vertikal = Div {
            id = "Vertikal"
            vPanel {
                width = 90.perc
                marginLeft = auto
                marginRight = auto

                span("TODO Instruction for operation!!")

                tabPanel {
//                    tab("Beaty"){
//                        add(beautifulEmbedding())
//                    }
                    tab("Text Watermarking"){
                        add(experi())
                    }
                    tab("Extracting text watermark"){
                        add(decodeing("Text"))
                    }
                    tab("Image Watermarking"){
                        add(imgWatermarkingTab())
                    }
                    tab("Extracting image watermark"){
                        add(decodeing("Image"))
                    }
                    tab("Watermark machine data"){
                        add(maschineWatermarkingTab())
                    }
                    tab("Extract from machine data") {
                        add(decodeing("Machine"))
                    }

                }
            }
        }
        root.add(vertikal)



//        AppScope.launch {
//            val pingResult = Model.ping("Hello world from client!")
//            root.add(Span(pingResult))
//        }

    }

    fun experi():Component{
        var uploadedCoverFile = false
        var uploadedWatermarkFile = false

        val textCheckboxes = mapOf(
            "unicodeEmbedding" to CheckBox(label = "Unicode Embedding"),
            "snow" to CheckBox(label = "Snow"),
            "innamark" to CheckBox(label = "Innamark"),
            "wordSpecialVar" to CheckBox(label = "Word Special Var"),
            //"sideMargin" to CheckBox(label = "Seitenrand"),
            //"pdfKerning" to CheckBox(label = "PDF Kerning"),
        )
//        val imageCheckboxes = mapOf(
//            "lsb" to CheckBox(label = "LSB")
//        )

        //slider
        val invisibility = Range(value = 0, min = 0, max = 100, step = 1, name = "Invisibility")
        val robustness = Range(value = 0, min = 0, max = 100, step = 1, name = "Robustness")
        val capacity = Range(value = 0, min = 0, max = 100, step = 1, name = "Capacity")
        //show slider Value
        val invisibilityValue = Label("0%", className = "slider-value")
        val robustnessValue = Label("0%", className = "slider-value")
        val capacityValue = Label("0%", className = "slider-value")
        //update slider value
        invisibility.onEvent { input = { invisibilityValue.content = "${invisibility.value}%" } }
        robustness.onEvent { input = { robustnessValue.content = "${robustness.value}%" } }
        capacity.onEvent { input = { capacityValue.content = "${capacity.value}%" } }
        //configure slider layout
        val invisibilityPanel = VPanel(spacing = 4).apply {
            add(HPanel {
                span("Invisibility")
            })
            add(HPanel(spacing = 16){
                add(Label("0%"))
                add(invisibility)
                add(Label("100%"))
            })
            add(invisibilityValue)
        }
        val robustnessPanel = VPanel(spacing = 4).apply {
            add(HPanel {
                span("Robustness")
            })
            add(HPanel(spacing = 16){
                add(Label("0%"))
                add(robustness)
                add(Label("100%"))
            })
            add(robustnessValue)
        }
        val capacityPanel = VPanel(spacing = 4).apply {
           add(HPanel {
               span("Capacity")
           })
            add(HPanel(spacing = 16){
                add(Label("0%"))
                add(capacity)
                add(Label("100%"))
            })
            add(capacityValue)
        }
        val preferenceSlider = mapOf(
            "invisibility" to invisibilityPanel,
            "robustness"   to robustnessPanel,
            "capacity"     to capacityPanel
        )

        val tab = VPanel().apply{

            val formPanelCover = FormPanel<InputFormData>().apply {
                name="CoverFile"
                add(InputFormData::cover, TextArea(label = "Cover Text"){
                    rows = 8
                    placeholder = "Drop your text cover file here"
                    addCssClass("drop-panel")
                    dragAndDrop("Cover"){ uploadedCoverFile = it }
                })
            }

            val formPanelWattermark = FormPanel<InputFormData>().apply {
                name="Watermark"
                add(InputFormData::water, TextArea(label = "Watermark Text"){
                    rows = 8
                    placeholder = "Drop your watermark file here"
                    addCssClass("drop-panel")
                    dragAndDrop("Watermark"){ uploadedWatermarkFile = it }
                })
            }


            add(HPanel(spacing = 16).apply {
                formPanelCover.width = 50.perc
                formPanelWattermark.width = 50.perc
                add(formPanelCover)
                add(formPanelWattermark)
            })
            add(HPanel(spacing = 16).apply {
                add(VPanel(spacing = 8).apply {
                    span(className = "header") { content = "Watermarking for Text"}
                    textCheckboxes.values.forEach { add(it) }
                })
//                add(VPanel(spacing = 8).apply {
//                    span(className = "header") { content = "Watermarking for Images"}
//                    imageCheckboxes.values.forEach { add(it) }
//                })
                add(VPanel(spacing = 8).apply {
                    span(className = "header") { content = "Watermarking Preferences" }
                    preferenceSlider.values.forEach { add(it) }
                })
            })
            button("Analyse"){
                onClick {
                    AppScope.launch {
                        try {
                            //form data
                            val formDataC = formPanelCover.getData()
                            val formDataW = formPanelWattermark.getData()
                            console.log("data loaded from forms")
                            console.log(formDataC)
                            console.log(formDataW)
                            console.log(uploadedCoverFile)
                            console.log(uploadedWatermarkFile)
                            val combinedData = DataInput(
                                cover = formDataC.cover,
                                watermark = formDataW.water,
                                coverFilePath = uploadedCoverFile,//?.firstOrNull()?.name
                                watermarkFilePath = uploadedWatermarkFile
                            )
                            console.log("Combined Data:", combinedData)
                            //checkbox data
                            val options = Methods(
                                unicodeEmbedding = textCheckboxes["unicodeEmbedding"]?.value ?: false,
                                snow = textCheckboxes["snow"]?.value ?: false,
                                innamark = textCheckboxes["innamark"]?.value ?: false,
                                wordSpecialVar = textCheckboxes["wordSpecialVar"]?.value ?: false,
//                                sideMargin = textCheckboxes["sideMargin"]?.value ?: false,
//                                pdfKerning = textCheckboxes["pdfKerning"]?.value ?: false,
                            )
                            val pref = UserPreferences(
                                invisibility = (invisibility.value?.toDouble() ?: 0.0) / 100.0,
                                robustness   = (robustness.value?.toDouble() ?: 0.0) / 100.0,
                                capacity     = (capacity.value?.toDouble() ?: 0.0) / 100.0
                            )

                            val jsonBody = Json.encodeToString(
                                TestFunRequest(
                                    input = combinedData,
                                    options = options,
                                    pref = pref
                                )
                            )
                            window.fetch("http://localhost:8080//testfun", RequestInit(
                                method = "POST",
                                headers = Headers().apply {
                                    append("Content-Type", "application/json")
                                },
                                body = jsonBody,
                                credentials = RequestCredentials.SAME_ORIGIN
                            )).then { response ->
                                if (response.ok) {
                                    response.text().then { result ->
                                        console.log("Server response:", result)
                                        val resultTrim = result.trim('"')
                                        val backendUrl = "http://localhost:8080/"
                                        val url = backendUrl + resultTrim

                                        val downloadLink = document.createElement("a") as HTMLAnchorElement
                                        downloadLink.href = url
                                        downloadLink.download = "" // Browser nimmt den Dateinamen aus der URL
                                        downloadLink.style.display = "none"
                                        document.body?.appendChild(downloadLink)
                                        downloadLink.click()
                                        document.body?.removeChild(downloadLink)
//                                        val backendUrl = "http://localhost:8080/"
//                                        val url = backendUrl + resultTrim
//                                        val downloadLink = document.createElement("a") as HTMLAnchorElement
//                                        downloadLink.href = url
//                                        downloadLink.download = "" // leer = Browser nimmt Dateinamen aus URL
//                                        downloadLink.click()
                                    }
                                } else {
                                    console.error("Server error", response.status)
                                }
                            }


                        } catch (e: Exception) {
                            val stack = e.stackTraceToString()
                            print(stack)
                        }
                    }
                }
            }

        }
        return tab
    }

    /**
     * @param decodingType (String): only allowed: "Text", "Image", "Machine"
     */
    fun decodeing(decodingType: String):Component{
        var uploadedWatermarkedFile = false
        val outputContainer = Div().apply {
            addCssClass("output-container")
        }
        val tab = VPanel().apply{
            val formPanelCover = FormPanel<InputFormData>().apply {
                name="Watermarked"
                add(InputFormData::watermarked, TextArea(label = "Watermarked $decodingType"){
                    rows = 8
                    placeholder = "Pleas drop file here"
                    addCssClass("drop-panel")
                    dragAndDrop("Watermarked"){ uploadedWatermarkedFile = it }
                })
            }
            //user Input for image size
            val widthInput = Text(label = "Width").apply {
                type = InputType.NUMBER
                placeholder = "Enter width"
            }

            val heightInput = Text(label = "Height").apply {
                type = InputType.NUMBER
                placeholder = "Enter height"
            }
            if (decodingType == "Image") {
                add(HPanel(spacing = 8).apply {
                    add(widthInput)
                    add(heightInput)
                })
            }

            add(HPanel(spacing = 16).apply {
                formPanelCover.width = 80.perc
                add(formPanelCover)
            })
            button("Decode") {
                onClick {
                    AppScope.launch {
                        try {
                            var url = "http://localhost:8080/decode$decodingType"
                            if (decodingType=="Image"){
                                val width = widthInput.value?.toIntOrNull() ?: 0
                                val height = heightInput.value?.toIntOrNull() ?: 0

                                if (width <= 0) {
                                    outputContainer.removeAll()
                                    outputContainer.add(Span("Ungültige Parameter! Width > 0"))
                                    throw (Exception("Ungültige Parameter! Width > 0"))
                                }


                                url = "http://localhost:8080/decode$decodingType?width=$width&height=$height"
                            }
                            val response = window.fetch(url, RequestInit(
                                method = "GET",
                                headers = Headers().apply {
                                    append("Content-Type", "application/json")
                                },
                                credentials = RequestCredentials.SAME_ORIGIN
                            )).await()

                            if (response.ok) {
                                val data = response.text().await()
                                val results = Json.decodeFromString<List<DecodeResult>>(data)

                                outputContainer.removeAll()
                                delay(500)
                                results.forEach { entry ->
//                                    outputContainer.add(
//                                        Span("${entry.methode}: ${entry.result}"){
//                                            addCssClass("output-span")
//                                        })
                                    console.log(entry)
                                    if (decodingType == "Image") {
                                        val imageContainer = Div {
                                            addCssClass("image-result")
                                            add(Span(entry.methode) {
                                                addCssClass("image-label")
                                            })
                                            console.log("Image URL: ${entry.result}")
                                            add(Image(src = "http://localhost:8080/getImage?path=${entry.result}") {
                                                addCssClass("decoded-image")
                                            })
                                        }
                                        outputContainer.add(imageContainer)
                                    } else {
                                        // Standard: Textausgabe
                                        outputContainer.add(
                                            Span("${entry.methode}: ${entry.result}") {
                                                addCssClass("output-span")
                                            }
                                        )
                                    }
                                }

                            } else {
                                val errorText = response.text().await()
                                outputContainer.removeAll()
                                outputContainer.add(Span("Fehler vom Server: $errorText"))
                            }
                        }
                        catch (e:dynamic) {
                            outputContainer.removeAll()
                            outputContainer.add(Span("Netzwerkfehler oder ungültige Antwort:\n$e"))
                        }
                    }
                }
            }
            add(outputContainer)


        }
        return tab
    }

    fun sliderWithValueTracking(label: String): Pair<Range, Label> {
        val sliderMin=0
        val sliderMax=100
        val slider = Range(value = 0, min = sliderMin, max = sliderMax, step = 1)
        val valueLabel = Label("${slider.value}%", className = "slider-value")

        val sliderContainer = HPanel(spacing = 0).apply {
            width = 250.px
            add(slider)
            add(valueLabel)
        }

        // Event: Label unter dem Thumb tracken
        slider.onEvent {
            input = {
                val percent = slider.value?.toDouble()?.div(sliderMax - sliderMin) ?: 0.0
                val containerWidth = 250.0 // fix oder von sliderContainer.width.value ableiten
                val labelWidth = 30
                val offset = percent * containerWidth - labelWidth / 2
                valueLabel.style("position: absolute; top: 20px; left: ${offset}px;")
                valueLabel.content = "${slider.value}%"
            }
        }

        return slider to valueLabel
    }

    fun TextArea.dragAndDrop(
        folder: String,
        fileUploaded: (Boolean) -> Unit
    ){
        this.onEvent {
            dragover = {
                it.preventDefault()
                it.stopPropagation()
            }
            dragenter = {
                it.preventDefault()
                it.stopPropagation()
                this@dragAndDrop.border = Border(2.px, BorderStyle.SOLID, Color("grey"))
            }
            dragleave = {
                it.preventDefault()
                it.stopPropagation()
                this@dragAndDrop.border = Border(2.px, BorderStyle.SOLID, Color("black"))
            }
            drop = {
                this@dragAndDrop.border = Border(2.px, BorderStyle.SOLID, Color("yellow"))
                it.preventDefault()
                it.stopPropagation()


                val files = it.dataTransfer?.files
                if (files != null && files.length > 0) {
                    val file = files[0]
                    val formData = FormData()
                    if (file != null) {
                        formData.append("folder", folder)
                        formData.append("file", file)

                        window.fetch(
                            "http://localhost:8080/upload", RequestInit(
                                method = "POST",
                                body = formData
                            )
                        ).then { response ->
                            if (!response.ok) {
                                this@dragAndDrop.border = Border(2.px, BorderStyle.SOLID, Color("red"))
                                console.error("Upload canceled with code: ${response.status}")
                                return@then
                            }
                            response.text().then { fileName ->
                                this@dragAndDrop.border = Border(2.px, BorderStyle.SOLID, Color("green"))

                                if (folder == "Cover"){
                                    this@dragAndDrop.value = this@dragAndDrop.value.orEmpty() + "$fileName uploaded\n"
                                }else this@dragAndDrop.value= "$fileName uploaded\n"
//                                        droppedFiles1 = listOf(KFile(name = fileName, size = file.size.toInt()))
                                fileUploaded(true)
//                                window.alert("File received: ${file.name}")
                            }
                        }.catch { error ->
                            this@dragAndDrop.border = Border(2.px, BorderStyle.SOLID, Color("red"))
                            console.error("Upload failed!", error)
                        }
                    }
                }
                this@dragAndDrop.border = Border(2.px, BorderStyle.SOLID, Color("black"))
            }
        }
    }

}



fun main() {
    startApplication(
        ::App,
        module.hot,
        BootstrapModule,
        BootstrapCssModule,
        CoreModule
    )
}
