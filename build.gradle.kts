import org.gradle.kotlin.dsl.implementation
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    val kotlinVersion: String by System.getProperties()
    kotlin("plugin.serialization") version kotlinVersion
    kotlin("multiplatform") version kotlinVersion
    val kvisionVersion: String by System.getProperties()
    id("io.kvision") version kvisionVersion
    id("ru.vyarus.use-python") version "4.1.0" //python environment
}

python {
    installVirtualenv = true
    // pip-Dependencies deklarieren:
    pip("pymupdf:1.26.0")
    pip("pdfrw:0.4")
    pip("pikepdf:9.8.1")
    pip("fonttools:4.59.0") //fontAnalyser
    pip("pandas:2.2.2") //data analysis
    pip("PyWavelets:1.9.0")//dwt
    pip("numpy:2.3.3")//attack images
    pip("pillow:11.3.0")//attack images
    pip("scipy:1.16.2")//attack images
    pip("opencv-python:4.12.0.88")//attack images
}

group = "org.master"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://maven.pkg.jetbrains.space/kvision/p/kvision/maven") // << hinzufügen
}

// Versions
val kotlinVersion: String by System.getProperties()
val kvisionVersion: String by System.getProperties()
val ktorVersion: String by project
val logbackVersion: String by project

val mainClassName = "io.ktor.server.netty.EngineMain"

kotlin {
    jvmToolchain(21)
    jvm {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            freeCompilerArgs = listOf("-Xjsr305=strict")
        }
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        mainRun {
            mainClass.set(mainClassName)
        }
    }
    js(IR) {
        browser {
            commonWebpackConfig {
                outputFileName = "main.bundle.js"
                //sourceMaps = false

            }
            testTask {
                useKarma {
                    useChromeHeadless()
                }
            }
        }
        binaries.executable()
    }
    sourceSets {
        val commonMain by getting {
            dependencies {
                api("io.kvision:kvision-server-ktor-koin:$kvisionVersion")
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(kotlin("test-common"))
                implementation(kotlin("test-annotations-common"))
            }
        }
        val jvmMain by getting {
            dependencies {
                implementation(kotlin("reflect"))
                implementation("io.ktor:ktor-server-netty:$ktorVersion")
                implementation("io.ktor:ktor-server-auth:$ktorVersion")
                implementation("io.ktor:ktor-server-compression:$ktorVersion")

                implementation("io.ktor:ktor-server-core:$ktorVersion")
                implementation("io.ktor:ktor-server-call-logging:$ktorVersion")
                implementation("io.ktor:ktor-server-content-negotiation:$ktorVersion")
                implementation("io.ktor:ktor-serialization-kotlinx-json:$ktorVersion")
                implementation("io.ktor:ktor-server-cors:$ktorVersion") //Cross-Origin-Request
                implementation("ch.qos.logback:logback-classic:$logbackVersion")

                //origianl dependencies
                //testImplementation(kotlin("test"))
                implementation("org.docx4j:docx4j-JAXB-MOXy:11.5.2")
                //implementation("org.docx4j:docx4j-export-fo:11.5.2") //funktioniert kake
                //implementation("com.documents4j:documents4j-local:1.1.13") //convert to pdf with ms-office on windows
                implementation("org.docx4j:docx4j-documents4j-local:11.5.3") //pdf word
                implementation("ch.qos.logback:logback-classic:1.5.6")//remove doc4j logging in console

                //pdf
                implementation("org.apache.pdfbox:pdfbox:3.0.4")

                //implementation(files("libs/groupdocs-watermark-24.11.jar")) //https://github.com/groupdocs-watermark/GroupDocs.Watermark-for-Java/tree/master
                implementation(files("libs/jsnow.jar"))
                implementation(files("libs/watermarker-jvm-0.1.0-SNAPSHOT.jar"))
                implementation(files("libs/openstego.jar"))
                //implementation("fr.opensagres.xdocreport:fr.opensagres.poi.xwpf.converter.pdf:2.1.0") //PDf converter
                //implementation("fr.opensagres.xdocreport:fr.opensagres.xdocreport.converter.docx.xwpf:2.1.0")

                implementation("org.jetbrains.kotlin:kotlin-stdlib")
                implementation("org.jfree:jfreechart:1.5.4")
                implementation("com.opencsv:opencsv:5.7.1")

                implementation("org.apache.commons:commons-csv:1.14.0") //values in csv datein lesen

                implementation("dev.brachtendorf:JImageHash:1.0.0")//benchmarking pHash dHash

                implementation("com.google.code.gson:gson:2.10.1")//json in DFT Hamidi image watermarking

                implementation("me.tongfei:progressbar:0.10.1")//progress bar
                //implementation("org.opencv:opencv:4.12.0")//opencv needs local installation
                implementation("org.apache.commons:commons-text:1.12.0") //similarity for text
            }
            resources.srcDir("src/jvmMain/resources")
        }
        val jvmTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation(kotlin("test-junit"))
            }
        }
        val jsMain by getting {
            dependencies {
                implementation("io.kvision:kvision:$kvisionVersion")
                implementation("io.kvision:kvision-bootstrap:$kvisionVersion")  // Für Bootstrap-Komponenten
                //implementation("io.kvision:kvision.panel:$kvisionVersion")
            }
        }
        val jsTest by getting {
            dependencies {
                implementation(kotlin("test-js"))
                implementation("io.kvision:kvision-testutils:$kvisionVersion")
            }
        }
    }
}


//tasks.test {
//    useJUnitPlatform()
//}

tasks.register<JavaExec>("runServer") {
    group = "application"
    mainClass.set("io.ktor.server.netty.EngineMain")

    val jvmTarget = kotlin.targets.getByName("jvm")
    val jvmMainCompilation = jvmTarget.compilations.getByName("main")

    val runtimeDeps = jvmMainCompilation.runtimeDependencyFiles ?: files()
    val classesDirs = jvmMainCompilation.output.classesDirs
    val resourcesDir = tasks.named("jvmProcessResources").get().outputs.files

    classpath = runtimeDeps + classesDirs + resourcesDir


    jvmArgs = listOf("-Dio.ktor.development=true")
}

tasks.register("startFrontend") {
    group = "application"
    description = "Start the KVision-Dev-Server with Hot-Reload"
    dependsOn("jsBrowserDevelopmentRun")          // alias existiert dank io.kvision-Plugin
}

tasks.register("startAll") {
    group = "application"
    dependsOn("jsBrowserDevelopmentRun")
    finalizedBy("runServer")
}

tasks.register("setupPythonEnv") {
    dependsOn("pipInstall")
    doLast {
        println("Python environment and packages are ready.")
    }
}

//shadowJar problem
//tasks.named<Jar>("shadowJar") {
//    isZip64 = true
//}