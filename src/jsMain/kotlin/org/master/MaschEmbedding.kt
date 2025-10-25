package org.master

import io.kvision.core.Component
import io.kvision.core.onEvent
import io.kvision.form.FormPanel
import io.kvision.form.check.CheckBox
import io.kvision.form.number.Range
import io.kvision.form.text.TextArea
import io.kvision.html.Label
import io.kvision.html.button
import io.kvision.html.span
import io.kvision.panel.HPanel
import io.kvision.panel.VPanel
import io.kvision.utils.perc
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.w3c.dom.HTMLAnchorElement
import org.w3c.fetch.Headers
import org.w3c.fetch.RequestCredentials
import org.w3c.fetch.RequestInit
import org.w3c.fetch.SAME_ORIGIN

fun maschineWatermarkingTab():Component{
    var uploadedCoverFile = false
    var uploadedWatermarkFile = false

    val maschCheckboxes = mapOf(
        "le" to CheckBox(label = "Line Ending Embedding"),
        "dqc" to CheckBox(label = "Double Quotes Embedding"),
        "dsqc" to CheckBox(label = "Double Single Quotes Embedding"),
        "snow" to CheckBox(label = "Snow for CSV Embedding"),
        "unicode" to CheckBox(label = "Unicode for CSV Embedding"),
        "unicodeTags" to CheckBox(label = "Unicode Tags for CSV Embedding"),
        "innermark" to CheckBox(label = "Innermark for CSV Embedding"),
    )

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
            add(InputFormData::cover, TextArea(label = "Cover CSV or XML"){
                rows = 8
                placeholder = "Drop your CSV or XML cover file here"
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
                span(className = "header") { content = "Watermarking for maschine data"}
                maschCheckboxes.values.forEach { add(it) }
            })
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

                        val combinedData = DataInput(
                            cover = null,//formDataC.cover,
                            watermark = null,//formDataW.water,
                            coverFilePath = uploadedCoverFile,//?.firstOrNull()?.name
                            watermarkFilePath = uploadedWatermarkFile
                        )
                        //checkbox data
                        val options = MethodsMasch(
                            le = maschCheckboxes["le"]?.value ?: false,
                            dqc = maschCheckboxes["dqc"]?.value ?: false,
                            dsqc = maschCheckboxes["dsqc"]?.value ?: false,
                            snow = maschCheckboxes["snow"]?.value ?: false,
                            unicode = maschCheckboxes["unicode"]?.value ?: false,
                            unicodeTags = maschCheckboxes["unicodeTags"]?.value ?: false,
                            innermark = maschCheckboxes["innermark"]?.value ?: false,
                        )
                        val pref = UserPreferences(
                            invisibility = (invisibility.value?.toDouble() ?: 0.0) / 100.0,
                            robustness   = (robustness.value?.toDouble() ?: 0.0) / 100.0,
                            capacity     = (capacity.value?.toDouble() ?: 0.0) / 100.0
                        )

                        val jsonBody = Json.encodeToString(
                            MachFunRequest(
                                input = combinedData,
                                options = options,
                                pref = pref
                            )
                        )
                        window.fetch("http://localhost:8080//maschFun", RequestInit(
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