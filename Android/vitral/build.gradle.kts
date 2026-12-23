plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
}

// The textures live once in the repository, in the Swift package's asset catalogue; the build copies
// them into this library's resources under Android's names.
abstract class CopyTextures : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val catalogue: DirectoryProperty

    @get:OutputDirectory
    abstract val resources: DirectoryProperty

    @TaskAction
    fun copy() {
        val folder = resources.get().dir("drawable-nodpi").asFile
        folder.deleteRecursively()
        folder.mkdirs()
        catalogue.get().asFile.walk().filter { it.extension == "jpg" }.forEach { file ->
            val name = file.nameWithoutExtension
                .replace("-darkvariant-dark", "Dark")
                .removeSuffix("-light")
                .replace(Regex("[A-Z]")) { "_" + it.value.lowercase() }
            file.copyTo(folder.resolve("vitral_texture_$name.jpg"))
        }
    }
}

val copyTextures = tasks.register<CopyTextures>("copyTextures") {
    catalogue.set(layout.projectDirectory.dir("../../Sources/Vitral/Resources/Textures.xcassets"))
}

androidComponents {
    onVariants { variant -> variant.sources.res?.addGeneratedSourceDirectory(copyTextures, CopyTextures::resources) }
}

android {
    namespace = "lu.ios.vitral"
    resourcePrefix = "vitral_"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        minSdk = 28
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    lint {
        warningsAsErrors = true
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable", "OldTargetApi")
    }
}

kotlin { explicitApi() }

dependencies {
    api(project(":vitral-tokens"))
    api(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.compose.tooling.preview)
    debugImplementation(libs.compose.tooling)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.compose.test.manifest)
}
