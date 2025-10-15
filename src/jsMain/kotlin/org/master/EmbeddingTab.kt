package org.master

import io.kvision.core.AlignItems
import io.kvision.core.FontWeight
import io.kvision.core.JustifyContent
import io.kvision.form.FormPanel
import io.kvision.html.ButtonStyle
import io.kvision.panel.VPanel
import io.kvision.utils.perc
import io.kvision.utils.px
//import from app.kt
import io.kvision.core.*
import io.kvision.form.check.CheckBox
import io.kvision.form.text.TextArea
import io.kvision.form.text.textArea
import io.kvision.html.*
import io.kvision.panel.*
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.*
import org.w3c.fetch.RequestInit
import org.w3c.files.get
//import app.kt finished
import org.master.InputFormData
import org.w3c.xhr.FormData
import kotlinx.serialization.json.Json
import kotlinx.coroutines.await
import kotlinx.serialization.decodeFromString

// Data-Klassen für die Dateiverwaltung


var coverFiles: MutableList<FileItem> = mutableListOf()
var watermarkFiles: MutableList<FileItem> = mutableListOf()

// Erweiterung der bestehenden FormPanels
val formPanelCover = FormPanel<InputFormData>().apply {
    name = "CoverFile"
//    add(InputFormData::cover, createFileUploadArea("Cover Text", "Cover"))
}

val formPanelWatermark = FormPanel<InputFormData>().apply {
    name = "Watermark"
//    add(InputFormData::water, createFileUploadArea("Watermark Text", "Watermark"))
}

fun beautifulEmbedding():Component{
    var uploadedCoverFile = false
    var uploadedWatermarkFile = false

    val textCheckboxes = mapOf(
        "unicodeEmbedding" to CheckBox(label = "Unicode Embedding"),
        "snow" to CheckBox(label = "Snow"),
        "innamark" to CheckBox(label = "Innamark"),
        "wordSpecialVar" to CheckBox(label = "Word Special Var"),
        "sideMargin" to CheckBox(label = "Seitenrand"),
        "pdfKerning" to CheckBox(label = "PDF Kerning"),
    )
    val imageCheckboxes = mapOf(
        "lsb" to CheckBox(label = "LSB")
    )

    //------------------------------

    val tab = VPanel().apply{
        add(HPanel(spacing = 16).apply {
            add(createFileUploadArea("Cover Text", "Cover"))
            add(createFileUploadArea("Watermark Text", "Watermark"))
        })
        // checkboxes
        add(HPanel(spacing = 16).apply {
            add(VPanel(spacing = 8).apply {
                span(className = "header") { content = "Watermarking for Text"}
                textCheckboxes.values.forEach { add(it) }
            })
            add(VPanel(spacing = 8).apply {
                span(className = "header") { content = "Watermarking for Images"}
                imageCheckboxes.values.forEach { add(it) }
            })
        })
    }

    return tab
}

// Hilfsfunktion zum Erstellen der Upload-Bereiche
fun createFileUploadArea(label: String, folder: String): VPanel {
    var uploadFile = false
    return VPanel {
        // Header mit Label und Refresh-Button
        hPanel {
            width = 100.perc
            justifyContent = JustifyContent.SPACEBETWEEN
            alignItems = AlignItems.CENTER
            marginBottom = 10.px

            span(label) {
                fontSize = 16.px
                fontWeight = FontWeight.BOLD
            }

            button("🔄", style = ButtonStyle.LINK) {
                padding = 5.px
                fontSize = 18.px
                title = "Dateien aktualisieren"
                onClick {
                    refreshFileList(folder, this@VPanel)
                }
            }
        }

        // Upload-Bereich
        textArea {
            rows = 3
            placeholder = "Enter Text or drop File"
            addCssClass("drop-panel")
            border = Border(2.px, BorderStyle.DASHED, Color("#ccc"))
//            backgroundColor = Color("#f9f9f9")

            dragAndDrop(folder) { uploadFile = it }
        }

        // Container für Dateiliste
        Div {
            id = "${folder.lowercase()}-file-list"
            marginTop = 15.px
        }

        // Delete All Button
        HPanel {
            width = 100.perc
            justifyContent = JustifyContent.CENTER
            marginTop = 15.px

            button("Delete All", style = ButtonStyle.DANGER) {
                addCssClass("delete-all-btn")
                onClick {
                    deleteAllFiles(folder, this@VPanel)
                }
            }
        }

        // Initial laden der Dateien
        refreshFileList(folder, this)
    }
}

// Funktion zum Aktualisieren der Dateiliste
fun refreshFileList(folder: String, container: VPanel) {
    try {
        val endpoint = when(folder) {
            "Cover" -> "http://localhost:8080/allCoverNames"
            "Watermark" -> "http://localhost:8080/allWatermarkNames"
            else -> return
        }

        window.fetch(endpoint).then { response -> response.text()
//            val fileNames = response.text()

//            // Finde den Container für die Dateiliste
//            val fileListContainer = container.getElementJQuery()?.find("#${folder.lowercase()}-file-list")?.get(0)
//            val fileListDiv = fileListContainer?.let { Div() } ?: return
//
//            // Container leeren
//            fileListDiv.removeAll()
//
//            // Dateikarten erstellen
//            fileNames.forEach { fileName ->
//                fileListDiv.add(createFileCard(fileName, folder, container))
//            }
        }.then { text ->
            // JSON in eine Liste umwandeln
            val fileItems: List<FileItem> = Json.decodeFromString(text)
            if(endpoint.contains("Cover")) {
                coverFiles.addAll(fileItems)
                console.log("CoverNames: ", coverFiles)
            }else{
                watermarkFiles.clear()
                watermarkFiles.addAll(fileItems)
                console.log("WatermarkNames: ", watermarkFiles)
            }
            updateFileListUI(folder, container)
        }

    } catch (e: Exception) {
        console.log("Fehler beim Laden der Dateien: ${e.message}")
    }
}



//Update UI with correct Files
fun updateFileListUI(folder: String, container: VPanel) {
    // Finde den Container für die Dateiliste
    val fileListDiv = container.getChildren().find {
        it is Div && it.id == "${folder.lowercase()}-file-list"
    } as? Div

    if (fileListDiv != null) {
        // Container leeren
        fileListDiv.removeAll()

        // Dateikarten erstellen
        if (folder == "Cover") {
            coverFiles.forEach { fileItem ->
                fileListDiv.add(createFileCard(fileItem.name, folder, container))
            }
        } else {
        watermarkFiles.forEach { fileItem ->
            fileListDiv.add(createFileCard(fileItem.name, folder, container))
        }}
    }
}

// Funktion zum Erstellen einer Dateikarte
fun createFileCard(fileName: String, folder: String, parentContainer: VPanel): Div {
    return Div {
        addCssClass("file-card")
        padding = 10.px
        marginBottom = 8.px
        border = Border(1.px, BorderStyle.SOLID, Color("#ddd"))
        borderRadius = 8.px
//        backgroundColor = Color("#ffffff")
        boxShadow = BoxShadow(CssSize(0,UNIT.px), CssSize(2,UNIT.px), CssSize(4,UNIT.px), color=Color("grey"))//0,0,0,0.1

        // Hover-Effekt
//        onMouseOver {
//            this.backgroundColor = Color("#f5f5f5")
//        }
//        onMouseOut {
//            this.backgroundColor = Color("#ffffff")
//        }

        hPanel {
            width = 100.perc
            justifyContent = JustifyContent.SPACEBETWEEN
            alignItems = AlignItems.CENTER

            // Datei-Info
            hPanel {
                alignItems = AlignItems.CENTER
                spacing = 10

                // Datei-Icon basierend auf Erweiterung
                span(getFileIcon(fileName)) {
                    fontSize = 20.px
                    color = getFileColor(fileName)
                }

                span(fileName) {
                    fontSize = 14.px
//                    fontWeight = FontWeight.MEDIUM
                    color = Color("#333")
                }
            }

            // Löschen-Button
            button("🗑️", style = ButtonStyle.LINK) {
                color = Color("#dc3545")
                fontSize = 16.px
                padding = 5.px
                title = "Datei löschen"

//                onMouseOver {
//                    this.backgroundColor = Color("#dc354520")
//                    this.borderRadius = 4.px
//                }
//                onMouseOut {
//                    this.backgroundColor = Color.TRANSPARENT
//                }

                onClick {
                    deleteFile(fileName, folder, parentContainer)
                }
            }
        }
    }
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

// Hilfsfunktionen für Datei-Icons und Farben
fun getFileIcon(fileName: String): String {
    return when (fileName.substringAfterLast('.').lowercase()) {
        "txt" -> "📄"
        "pdf" -> "📕"
        "png", "jpg", "jpeg", "gif", "bmp" -> "🖼️"
        "doc", "docx" -> "📘"
        "zip", "rar", "7z" -> "📦"
        else -> "📎"
    }
}

fun getFileColor(fileName: String): Color {
    return when (fileName.substringAfterLast('.').lowercase()) {
        "txt" -> Color("#6c757d")
        "pdf" -> Color("#dc3545")
        "png", "jpg", "jpeg", "gif", "bmp" -> Color("#17a2b8")
        "doc", "docx" -> Color("#007bff")
        "zip", "rar", "7z" -> Color("#6f42c1")
        else -> Color("#28a745")
    }
}

// Funktion zum Löschen einer einzelnen Datei
fun deleteFile(fileName: String, folder: String, container: VPanel) {
    try {
        val url = when (folder) {
            "Cover" -> "http://localhost:8080/cover/$fileName"
            "Watermark" -> "http://localhost:8080/watermark/$fileName"
            else -> return
        }

        window.fetch(url, RequestInit(method = "DELETE")).then { response ->
            if (response.ok) {
                // Erfolgreich gelöscht - Liste aktualisieren
                refreshFileList(folder, container)

                // Optional: Erfolgsmeldung anzeigen
                showNotification("Datei '$fileName' wurde erfolgreich gelöscht", "success")
            } else {
                showNotification("Fehler beim Löschen der Datei", "error")
                console.log("Delete error: ", response)
            }

        }
    } catch (e: Exception) {
        console.log("Fehler beim Löschen der Datei: ${e.message}")
        showNotification("Fehler beim Löschen der Datei", "error")
    }
}

// Funktion zum Löschen aller Dateien
fun deleteAllFiles(folder: String, container: VPanel) {
    try {
        val endpoint = when(folder) {
            "Cover" -> "http://localhost:8080/allCovers"
            "Watermark" -> "http://localhost:8080/allWatermarks"
            else -> return
        }

        // Bestätigung vor dem Löschen
        if (window.confirm("Sind Sie sicher, dass Sie alle ${folder}-Dateien löschen möchten?")) {
            window.fetch(endpoint, RequestInit(method = "DELETE")).then { response ->
                if (response.ok) {
                    val responseText = response.text()
                    refreshFileList(folder, container)
                    showNotification(responseText.toString(), "success")
                } else {
                    println(response)
                    showNotification("Fehler beim Löschen aller Dateien", "error")
                }
            }
        }

    } catch (e: Exception) {
        console.log("Fehler beim Löschen aller Dateien: ${e.message}")
        showNotification("Fehler beim Löschen aller Dateien", "error")
    }
}

// Hilfsfunktion für Benachrichtigungen
fun showNotification(message: String, type: String) {
    // Einfache Toast-Benachrichtigung
    val notification = Div {
        position = Position.FIXED
        top = 20.px
        right = 20.px
        padding = 15.px
        borderRadius = 5.px
        color = Color("white")
        fontSize = 14.px
        zIndex = 9999

//        backgroundColor = when(type) {
//            "success" -> Color("#28a745")
//            "error" -> Color("#dc3545")
//            else -> Color("#17a2b8")
//        }

        span(message)
    }

    notification.getElement()?.let { document.body?.appendChild(it) }

    // Nach 3 Sekunden entfernen
//    setTimeout({
//        notification.getElement()?.remove()
//    }, 3000)
}