plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.roborazzi)
}

// The wallpapers live once, in the repository's Wallpapers folder, for any app to copy in; this is an
// app copying them in.
abstract class CopyWallpapers : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val images: DirectoryProperty

    @get:OutputDirectory
    abstract val resources: DirectoryProperty

    @TaskAction
    fun copy() {
        val folder = resources.get().dir("drawable-nodpi").asFile
        folder.deleteRecursively()
        folder.mkdirs()
        images.get().asFile.walk().filter { it.extension == "jpg" }.forEach { file ->
            val name = file.nameWithoutExtension.replace(Regex("[A-Z]")) { "_" + it.value.lowercase() }
            file.copyTo(folder.resolve("wallpaper_$name.jpg"))
        }
    }
}

// The pages' own source goes in with the app, so each sample can show the code it's made of.
abstract class CopySamples : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val pages: DirectoryProperty

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    @TaskAction
    fun copy() {
        val folder = assets.get().dir("samples").asFile
        folder.deleteRecursively()
        pages.get().asFile.copyRecursively(folder)
    }
}

val copyWallpapers = tasks.register<CopyWallpapers>("copyWallpapers") {
    images.set(layout.projectDirectory.dir("../../Wallpapers/Images"))
}
val copySamples = tasks.register<CopySamples>("copySamples") {
    pages.set(layout.projectDirectory.dir("src/main/kotlin/lu/ios/vitral/gallery/pages"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.res?.addGeneratedSourceDirectory(copyWallpapers, CopyWallpapers::resources)
        variant.sources.assets?.addGeneratedSourceDirectory(copySamples, CopySamples::assets)
    }
}

android {
    namespace = "lu.ios.vitral.gallery"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "lu.ios.vitral.gallery"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1"
    }
    buildTypes {
        // Compose is only as fast as it will be in a release build, so that's what's measured.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // Glass is drawn by the graphics pipeline, so the pictures have to come from it.
            all { it.systemProperty("robolectric.pixelCopyRenderMode", "hardware") }
        }
    }
    lint {
        warningsAsErrors = true
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable", "OldTargetApi")
    }
}

roborazzi { outputDir.set(layout.projectDirectory.dir("screenshots")) }

dependencies {
    implementation(project(":vitral"))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    testImplementation(libs.junit)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    debugImplementation(libs.compose.test.manifest)
}
