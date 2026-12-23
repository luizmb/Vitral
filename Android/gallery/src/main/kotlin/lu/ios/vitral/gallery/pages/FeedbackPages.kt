package lu.ios.vitral.gallery.pages

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import lu.ios.vitral.Banner
import lu.ios.vitral.BannerStyle
import lu.ios.vitral.ButtonSize
import lu.ios.vitral.CodeBlock
import lu.ios.vitral.CodeSpan
import lu.ios.vitral.EmptyState
import lu.ios.vitral.ErrorState
import lu.ios.vitral.GlassPanel
import lu.ios.vitral.Illustration
import lu.ios.vitral.IllustrationImage
import lu.ios.vitral.PrimaryButton
import lu.ios.vitral.ProgressPanel
import lu.ios.vitral.SecondaryButton
import lu.ios.vitral.VitralIcons
import lu.ios.vitral.VitralTheme
import lu.ios.vitral.gallery.GalleryScope
import lu.ios.vitral.gallery.Sample
import lu.ios.vitral.tokens.CodeRole

@Composable
fun GalleryScope.BannersPage() {
    Sample("BannerStyle") {
        Banner(BannerStyle.Info) { Text("The solver uses the exact method.") }
        Banner(BannerStyle.Success) { Text("Saved.") }
        Banner(BannerStyle.Warning) { Text("Small steps take longer.") }
        Banner(BannerStyle.Error) { Text("The model has no intake.") }
        Banner(BannerStyle.Neutral) { Text("Edited yesterday.") }
    }
    Sample("BannerStyle.Custom") {
        Banner(BannerStyle.Custom(VitralTheme.colors.tints.violet.ink, VitralTheme.colors.tints.violet.surface, VitralIcons.Play)) { Text("Now playing: Kashmir") }
    }
    Sample("With an action") { Banner(BannerStyle.Error, trailing = { SecondaryButton({}, size = ButtonSize.Small) { Text("Retry") } }) { Text("Couldn't load the models.") } }
}

@Composable
fun GalleryScope.EmptyStatesPage() {
    val centred = Modifier.fillMaxWidth()
    Sample("EmptyState with an illustration and an action") {
        EmptyState("No models yet", centred, "Make one, or bring one in from a file.") { PrimaryButton({}) { Text("New model") } }
    }
    Sample("EmptyState with an icon") {
        EmptyState("No results", centred, "Nothing matches “plutonium”.", artwork = { Icon(painterResource(VitralIcons.Search), null, Modifier.size(48.dp)) })
    }
    Sample("ErrorState with a retry") { ErrorState("Couldn't load the models", centred, "The folder isn't there any more.", retryText = "Try again", onRetry = {}) }
    Sample("ErrorState without") { ErrorState("This file can't be read", centred, artwork = { IllustrationImage(Illustration.Offline) }) }
}

@Composable
fun GalleryScope.ProgressPage() {
    Sample("ProgressPanel, how far along") { ProgressPanel("Solving", detail = "Step 120 of 480", progress = { 0.25f }) }
    Sample("ProgressPanel, the task and the whole job") { ProgressPanel("Importing 3 of 8", detail = "U-238 Ingestion", progress = { 0.7f }, overall = { 0.35f }) }
    Sample("ProgressPanel, waiting") { ProgressPanel("Loading") }
}

/** A snippet, split by hand the way a highlighter would. */
private val Snippet = listOf(
    CodeSpan("/** What a compartment holds. */\n", CodeRole.DocComment), CodeSpan("@Immutable\n", CodeRole.Attribute), CodeSpan("data class ", CodeRole.Keyword), CodeSpan("Compartment", CodeRole.TypeDeclaration),
    CodeSpan("(\n    "), CodeSpan("val ", CodeRole.Keyword), CodeSpan("name", CodeRole.OtherDeclaration), CodeSpan(": "), CodeSpan("String", CodeRole.Type), CodeSpan(",\n    "),
    CodeSpan("val ", CodeRole.Keyword), CodeSpan("halfLife", CodeRole.OtherDeclaration), CodeSpan(": "), CodeSpan("Double", CodeRole.Type), CodeSpan(" = "), CodeSpan("2.45e5", CodeRole.Number),
    CodeSpan(", "), CodeSpan("// years", CodeRole.Comment), CodeSpan("\n)"),
)

@Composable
fun GalleryScope.CodePage() {
    Sample("CodeBlock") { CodeBlock(Snippet) }
    Sample("Plain") { CodeBlock(listOf(CodeSpan("./gradlew :gallery:installRelease"))) }
    Sample("SyntaxThemes.Neon, every role") { CodeBlock(CodeRole.entries.map { CodeSpan(it.name + "\n", it) }) }
    Sample("Inline, VitralTheme.typography.code") {
        GlassPanel { Text(buildAnnotatedString { append("Run "); withStyle(VitralTheme.typography.code.toSpanStyle()) { append("gradle check") }; append(" before a commit.") }) }
    }
}
