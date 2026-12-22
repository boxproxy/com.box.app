import java.io.FileInputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.Properties
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.about.libraries)
    alias(libs.plugins.about.libraries.android)
}

val keystorePropertiesFile = rootProject.file("app/keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

fun Properties.trimmed(name: String): String =
    getProperty(name)?.trim().orEmpty()

val versionPropertiesFile = rootProject.file("version.properties")
val versionProperties = Properties().apply {
    require(versionPropertiesFile.isFile) {
        "Missing version.properties. Define VERSION_CODE and VERSION_NAME."
    }
    FileInputStream(versionPropertiesFile).use(::load)
}

fun versionValue(name: String): String {
    val value = providers.gradleProperty(name).orNull
        ?: providers.environmentVariable(name).orNull
        ?: versionProperties.getProperty(name)
    return value?.trim()?.takeIf { it.isNotEmpty() }
        ?: error("Missing version value: $name")
}

fun versionOverride(name: String): String? =
    providers.gradleProperty(name).orNull
        ?: providers.environmentVariable(name).orNull

val buildTimestamp = versionOverride("BUILD_TIMESTAMP")
    ?.let { rawValue ->
        runCatching { LocalDateTime.parse(rawValue, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
            .getOrElse {
                error("BUILD_TIMESTAMP must use ISO local date-time format, for example 2026-07-10T15:51")
            }
    }
    ?: LocalDateTime.now()
val versionCodeBase = versionValue("VERSION_CODE_BASE").toIntOrNull()
    ?.takeIf { it > 0 }
    ?: error("VERSION_CODE_BASE must be a positive integer")
val versionTimeEpoch = runCatching {
    LocalDateTime.parse(versionValue("VERSION_TIME_EPOCH"), DateTimeFormatter.ISO_LOCAL_DATE_TIME)
}.getOrElse {
    error("VERSION_TIME_EPOCH must use ISO local date-time format")
}
val generatedVersionCode = versionCodeBase + ChronoUnit.MINUTES
    .between(versionTimeEpoch, buildTimestamp)
    .toInt()
val appVersionCode = versionOverride("VERSION_CODE")
    ?.toIntOrNull()
    ?.takeIf { it > 0 }
    ?: generatedVersionCode.takeIf { it >= versionCodeBase }
    ?: error("BUILD_TIMESTAMP must not be earlier than VERSION_TIME_EPOCH")
val appVersionName = versionOverride("VERSION_NAME")
    ?: buildTimestamp.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm", Locale.ROOT))
val apkBuildTimestamp = buildTimestamp.format(
    DateTimeFormatter.ofPattern("yyyyMMdd-HHmm", Locale.ROOT)
)

android {
    namespace = "com.box.app"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.boxproxy.box"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersionName

        ndk {
            abiFilters += "arm64-v8a"
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "brand"
    productFlavors {
        create("box") {
            dimension = "brand"
        }
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                keyAlias = keystoreProperties.trimmed("keyAlias")
                keyPassword = keystoreProperties.trimmed("keyPassword")
                storeFile = file(keystoreProperties.trimmed("storeFile"))
                storePassword = keystoreProperties.trimmed("storePassword")
            }
        }
    }

    buildTypes {
        debug {
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.jvm.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.jvm.get())
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    base {
        archivesName.set("BoxProxy-$appVersionName")
    }
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())
}

aboutLibraries {
    collect {
        filterVariants.addAll("boxRelease")
    }

    export {
        outputFile = layout.buildDirectory.file("generated/aboutlibraries/aboutlibraries.json").get().asFile
        variant = "boxRelease"
    }

    library {
        duplicationMode = com.mikepenz.aboutlibraries.plugin.DuplicateMode.MERGE
        duplicationRule = com.mikepenz.aboutlibraries.plugin.DuplicateRule.SIMPLE
    }
}

abstract class PrepareAboutLibrariesResTask : DefaultTask() {
    @get:InputFile
    abstract val inputJson: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val inFile = inputJson.get().asFile
        val outDir = outputDir.get().asFile
        outDir.mkdirs()
        inFile.copyTo(outDir.resolve("aboutlibraries.json"), overwrite = true)
    }
}

val prepareAboutLibrariesRes = tasks.register<PrepareAboutLibrariesResTask>("prepareAboutLibrariesRes") {
    dependsOn("exportLibraryDefinitions")
    inputJson.set(layout.buildDirectory.file("generated/aboutlibraries/aboutlibraries.json"))
    outputDir.set(layout.buildDirectory.dir("generated/aboutlibraries/res/raw"))
}

androidComponents {
    onVariants(selector().all()) { variant ->
        val variantName = variant.name
        val flavorName = variant.productFlavors.firstOrNull { it.first == "brand" }?.second.orEmpty()
        val apkPrefix = "BoxProxy"
        val apkOutputDir = if (flavorName.isBlank()) {
            variantName
        } else {
            "$flavorName/${variant.buildType}"
        }
        val variantNameCap = variantName.replaceFirstChar { c ->
            if (c.isLowerCase()) c.titlecase(Locale.ROOT) else c.toString()
        }
        val buildTypeName = variant.buildType
        val copyTaskName = "copy${variantNameCap}Apk"
        val assembleTaskName = "assemble${variantNameCap}"
        val apkFileName = "$apkPrefix-$apkBuildTimestamp-$buildTypeName.apk"

        variant.outputs.forEach { output ->
            output.outputFileName.set(apkFileName)
        }

        val copyTaskProvider = tasks.register<Copy>(copyTaskName) {
            val srcDir = layout.buildDirectory.dir("outputs/apk/$apkOutputDir")
            from(srcDir) {
                include("*.apk")
            }
            into(layout.buildDirectory.dir("outputs/apkRenamed/$variantName"))
            rename { _ -> apkFileName }
        }

        afterEvaluate {
            tasks.findByName(assembleTaskName)?.finalizedBy(copyTaskProvider)
        }

        variant.sources.res?.addGeneratedSourceDirectory(
            prepareAboutLibrariesRes,
            PrepareAboutLibrariesResTask::outputDir
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.androidx.compose.bom))
    implementation(platform(libs.okhttp.bom))
    implementation(platform(libs.sora.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.coil.svg)
    implementation(libs.material.kolor)
    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.icons)
    implementation(libs.miuix.navigation)
    implementation(libs.miuix.shader)
    implementation(libs.miuix.squircle)
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.vico.compose)
    implementation(libs.libsu.core)
    implementation(libs.okhttp)

    implementation(libs.aboutlibraries.core)
    implementation(libs.aboutlibraries.compose.core)
    implementation(libs.aboutlibraries.compose.m3)
    implementation(libs.sora.editor)
    implementation(libs.sora.language.textmate)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
