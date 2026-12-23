import com.android.build.api.artifact.ScopedArtifact
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.api.variant.ScopedArtifacts
import java.util.jar.JarFile
import kotlinx.validation.api.dump
import kotlinx.validation.api.filterOutNonPublic
import kotlinx.validation.api.loadApiFromJvmClasses

buildscript {
    dependencies {
        classpath(libs.kotlin.gradle)
        classpath(libs.kotlin.metadata)
        classpath(libs.abi.validator)
    }
}
plugins {
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.roborazzi) apply false
}

/**
 * Writes a library's public API down in `api/`, or checks that it still says the same, so a change to
 * it is seen in review. Kotlin's own check doesn't know the Android plugin's built-in Kotlin yet.
 */
abstract class PublicApi : DefaultTask() {
    @get:Classpath
    abstract val jars: ListProperty<RegularFile>

    @get:Classpath
    abstract val folders: ListProperty<Directory>

    @get:Internal
    abstract val written: RegularFileProperty

    @get:Input
    abstract val updates: Property<Boolean>

    init {
        outputs.upToDateWhen { false }
    }

    @TaskAction
    fun run() {
        val inFolders = folders.get().flatMap { folder -> folder.asFile.walk().filter { it.extension == "class" }.map { it.readBytes() }.toList() }
        val inJars = jars.get().flatMap { jar ->
            JarFile(jar.asFile).use { file -> file.entries().toList().filter { it.name.endsWith(".class") }.map { entry -> file.getInputStream(entry).use { it.readBytes() } } }
        }
        val api = (inFolders + inJars).asSequence().map { it.inputStream() }.loadApiFromJvmClasses().filterOutNonPublic().dump(StringBuilder()).toString()
        val file = written.get().asFile
        if (updates.get()) {
            file.parentFile.mkdirs()
            file.writeText(api)
        } else if (!file.exists() || file.readText() != api) {
            throw GradleException("The public API isn't what ${file.name} says. If that's meant, run ./gradlew updateApi and commit it.")
        }
    }
}

subprojects {
    plugins.withId("com.android.library") {
        extensions.getByType<LibraryAndroidComponentsExtension>().onVariants(extensions.getByType<LibraryAndroidComponentsExtension>().selector().withBuildType("release")) { variant ->
            listOf("updateApi" to true, "checkApi" to false).forEach { (name, changes) ->
                val task = tasks.register<PublicApi>(name) {
                    updates.set(changes)
                    written.set(layout.projectDirectory.file("api/${project.name}.api"))
                }
                variant.artifacts.forScope(ScopedArtifacts.Scope.PROJECT).use(task).toGet(ScopedArtifact.CLASSES, PublicApi::jars, PublicApi::folders)
            }
        }
    }
}
