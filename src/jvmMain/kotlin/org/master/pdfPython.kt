package org.master

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.File

object PythonController {
    fun callPythonScript(pdfFilePath: String, watermark: String?, key: String?, repeat:String?):String? {
        val pythonExecutable = getPythonExecutable()
        val pythonScriptPath = File("scripts/pdfrwUseCase.py").absolutePath

        val processBuilder = ProcessBuilder(
            pythonExecutable,
            pythonScriptPath,
            pdfFilePath,
            watermark,
            key,
            repeat
        )

        processBuilder.redirectErrorStream(true)

        return try {
            val process = processBuilder.start()

            // read output from script
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val outputStringBuilder = StringBuilder() //save output here

            var line: String?
            while (reader.readLine().also { line = it } != null) {
                outputStringBuilder.appendLine(line) //transfer output from script to kotlin
            }

            //wait until finish
            val exitCode = process.waitFor()

            println("Python script exited with code $exitCode")

            //return script output
            outputStringBuilder.toString().trim()

        } catch (e: Exception) {
            print("script Error!")
            e.printStackTrace()
            null
        }
    }

    fun getPythonExecutable(): String {
        val os = System.getProperty("os.name")
        return if (os.startsWith("Windows")) {
            ".gradle\\python\\Scripts\\python.exe"
        } else {
            ".gradle/python/bin/python"
        }
    }
}

fun embedKerningPdf (pdfFilePath: String, watermark: String, key: String?="123", repeat:String?): String?{
    val result = PythonController.callPythonScript(pdfFilePath, watermark, key.toString(), repeat.toString())
    val filePath = result?.substringAfter("final:")
    return filePath
}

fun decodeKerningPdf (pdfFilePath: String, key: String?="123"): String? {
    val result = PythonController.callPythonScript(pdfFilePath, "", key.toString(), "")
    val extracted = result?.substringAfter("final:")
    return extracted
}

fun main(){
    val pdfFilePath = "src/jvmMain/resources/CoverTextFullFormated.pdf"
    val watermark = "Maximilian"
    val key = 123
    val repeat = 0
    val result = PythonController.callPythonScript(pdfFilePath, watermark, key.toString(), repeat.toString())
    val output = result?.substringAfter("final:")
    print("Kotlin result: $result \n")
    print("richtig: $output")

    if (output?.isNotEmpty() == true) {
        val result2 = PythonController.callPythonScript(output, "", key.toString(), "")
        val output2 = result2?.substringAfter("final:")
        print("soll $watermark \nresult: $output2")
    }
}