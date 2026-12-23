package lu.ios.vitral.tokens

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The cases `Tokens/tests/logic.json` holds for both platforms: the Swift package's
 * `SharedCasesTests` runs the same ones, so a control moves the same on Android and iOS.
 */
class SharedCasesTest {
    private val cases = JSONObject(checkNotNull(javaClass.getResource("/logic.json")).readText())

    private fun items(name: String) = cases.getJSONArray(name).objects().also { assertTrue(name, it.isNotEmpty()) }
    private fun JSONArray.objects() = (0 until length()).map(::getJSONObject)
    private fun JSONArray.doubles() = (0 until length()).map(::getDouble)

    private fun scale(json: JSONObject) = if (json.optString("preset") == "consoleGain") ValueScale.consoleGain() else ValueScale(
        range = json.getDouble("lower")..json.getDouble("upper"),
        step = if (json.has("step")) json.getDouble("step") else null,
        precision = json.getInt("precision"),
        taper = when (json.optString("taper")) {
            "logarithmic" -> ValueScale.Taper.Logarithmic
            "power" -> ValueScale.Taper.Power(json.getDouble("exponent"))
            "breakpoints" -> json.getJSONArray("points").let { points ->
                ValueScale.Taper.Breakpoints((0 until points.length()).map { points.getJSONArray(it).doubles() }.map { ValueScale.Breakpoint(it[0], it[1]) })
            }
            else -> ValueScale.Taper.Linear
        },
    )

    @Test
    fun scales() = items("scaleCases").forEach { case ->
        val scale = scale(cases.getJSONObject("scales").getJSONObject(case.getString("scale")))
        val input = case.getDouble("input")
        val found = when (case.getString("function")) {
            "fraction" -> listOf(scale.fractionOf(input))
            "value" -> listOf(scale.valueAt(input))
            "snapped" -> listOf(scale.snap(input))
            "stepped" -> listOf(scale.stepped(input, case.getInt("by")))
            "marks" -> scale.marks(input.toInt())
            "marksEvery" -> scale.marksEvery(input)
            else -> emptyList()
        }
        val expected = case.optJSONArray("expected")?.doubles() ?: listOf(case.getDouble("expected"))
        assertEquals("$case", expected.size, found.size)
        expected.zip(found).forEach { (a, b) -> assertEquals("$case", a, b, 0.0001) }
    }

    @Test
    fun geometry() {
        items("dialFractions").forEach {
            assertEquals("$it", it.getDouble("expected"), DialGeometry.fractionAt(it.getDouble("angle"), it.getDouble("start"), it.getDouble("end")), 1e-9)
        }
        items("dialTurns").forEach { assertEquals("$it", it.getDouble("expected"), DialGeometry.turn(it.getDouble("from"), it.getDouble("to")), 1e-9) }
        items("trackFractions").forEach {
            val found = TrackGeometry.fractionAt(it.getDouble("position"), it.getDouble("length"), it.getDouble("thumb"), it.getBoolean("reversed"))
            assertEquals("$it", it.getDouble("expected"), found, 1e-9)
        }
        items("detents").forEach { assertEquals("$it", it.getDouble("expected"), TrackGeometry.snap(it.getDouble("fraction"), it.getJSONArray("detents").doubles()), 1e-9) }
    }

    @Test
    fun names() {
        val colors = lightVitralColors()
        val palette: Map<String, Color> = mapOf(
            "washTeal" to colors.washTeal, "washViolet" to colors.washViolet, "washPink" to colors.washPink, "washAmber" to colors.washAmber,
            "washGreen" to colors.washGreen, "accent" to colors.accent, "counterAccent" to colors.counterAccent,
        )
        items("initials").forEach { assertEquals(it.getString("expected"), initialsOf(it.getString("name"))) }
        items("stableColours").forEach { assertEquals("$it", palette[it.getString("expected")], colors.stableColorFor(it.getString("name"))) }
    }
}
